package com.thao.pocowidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.SystemClock;
import android.widget.RemoteViews;

import java.util.List;

/**
 * Compact live-stats widget, transparent background, 5 switchable themes.
 * Left 2x2: CPU temp / upload / battery temp / download, rendered into a
 * transparent bitmap layer. Right: scrollable ListView of installed
 * games (slide up/down natively), 3D bubble + name + small FPS per row,
 * tap to launch.
 *
 * Scroll preservation: the 1s tick uses partiallyUpdateAppWidget with
 * ONLY the stats bitmap, so the ListView adapter/scroll position is
 * never touched. A full update (adapter + template) happens on widget
 * placement/system update; notifyAppWidgetViewDataChanged only when
 * the theme or the installed-games set actually changes.
 *
 * Refresh: AlarmManager 1s tick while at least one widget exists.
 * Tradeoff: small battery cost; cancelled when last widget removed.
 */
public class WidgetProvider extends AppWidgetProvider {

    static final String ACTION_TICK = "com.thao.pocowidget.TICK";
    static final String ACTION_LAUNCH = "com.thao.pocowidget.LAUNCH_GAME";
    static final String EXTRA_PKG = "pkg";

    private static final String PREFS = "poco_widget";
    private static final String KEY_GAMES_SIG = "games_signature";
    private static final String KEY_THEME_SIG = "theme_signature";

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        fullUpdate(ctx, mgr, ids, false);
        scheduleTick(ctx);
    }

    @Override
    public void onEnabled(Context ctx) {
        scheduleTick(ctx);
    }

    @Override
    public void onDisabled(Context ctx) {
        cancelTick(ctx);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        String action = intent.getAction();
        if (action == null) return;
        if (ACTION_LAUNCH.equals(action)) {
            launch(ctx, intent.getStringExtra(EXTRA_PKG));
        } else if (ACTION_TICK.equals(action)) {
            tickUpdate(ctx);
            scheduleTick(ctx);
        }
    }

    private static void launch(Context ctx, String pkg) {
        if (pkg != null && !pkg.isEmpty()) {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                return;
            }
        }
        Intent i = new Intent(ctx, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
    }

    // ---- updates ----

    /** Full update + list refresh. Called by MainActivity on theme pick. */
    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        if (ids == null || ids.length == 0) return;
        fullUpdate(ctx, mgr, ids, true);
    }

    private static void fullUpdate(Context ctx, AppWidgetManager mgr,
                                   int[] ids, boolean refreshList) {
        for (int id : ids) {
            mgr.updateAppWidget(id, buildFullViews(ctx, id));
        }
        if (refreshList) {
            mgr.notifyAppWidgetViewDataChanged(ids, R.id.game_list);
        }
        saveSignatures(ctx);
    }

    /**
     * 1s tick: partial update of the stats bitmap ONLY, unless the
     * installed-games set or theme changed since last full update.
     */
    private static void tickUpdate(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        if (ids == null || ids.length == 0) return;

        if (signaturesChanged(ctx)) {
            fullUpdate(ctx, mgr, ids, true);
            return;
        }
        RemoteViews partial = new RemoteViews(ctx.getPackageName(),
                R.layout.widget_layout);
        partial.setImageViewBitmap(R.id.widget_image, statsBitmap(ctx));
        for (int id : ids) {
            mgr.partiallyUpdateAppWidget(id, partial);
        }
    }

    private static RemoteViews buildFullViews(Context ctx, int widgetId) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_layout);
        v.setImageViewBitmap(R.id.widget_image, statsBitmap(ctx));

        Intent svc = new Intent(ctx, GameListService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        // Unique data URI per widget so each gets its own factory.
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        v.setRemoteAdapter(R.id.game_list, svc);
        v.setEmptyView(R.id.game_list, R.id.game_empty);

        Intent template = new Intent(ctx, WidgetProvider.class);
        template.setAction(ACTION_LAUNCH);
        // FLAG_MUTABLE is required so row fill-in intents can add the pkg.
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 10, template,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        v.setPendingIntentTemplate(R.id.game_list, pi);
        return v;
    }

    private static Bitmap statsBitmap(Context ctx) {
        Stats.CpuTemp cpu = Stats.cpuTempC(ctx);
        float batt = Stats.batteryTempC(ctx);
        Stats.NetSpeed net = Stats.netSpeed();

        ThemeRenderer.Frame frame = new ThemeRenderer.Frame();
        frame.cpuTemp = Stats.formatTemp(cpu.celsius) + (cpu.estimated ? "~" : "");
        frame.batteryTemp = Stats.formatTemp(batt);
        frame.download = Stats.formatMbps(net.downMbps);
        frame.upload = Stats.formatMbps(net.upMbps);
        return ThemeRenderer.renderBackground(Themes.current(ctx), frame);
    }

    // ---- change detection (installed set + theme) ----

    private static String gamesSignature(Context ctx) {
        StringBuilder sb = new StringBuilder();
        for (GameCatalog.Game g : GameCatalog.installedGames(ctx)) {
            sb.append(g.pkg).append(';');
        }
        return sb.toString();
    }

    private static boolean signaturesChanged(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String savedGames = prefs.getString(KEY_GAMES_SIG, null);
        int savedTheme = prefs.getInt(KEY_THEME_SIG, -1);
        return savedGames == null
                || !savedGames.equals(gamesSignature(ctx))
                || savedTheme != Themes.current(ctx);
    }

    private static void saveSignatures(Context ctx) {
        SharedPreferences.Editor e =
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putString(KEY_GAMES_SIG, gamesSignature(ctx));
        e.putInt(KEY_THEME_SIG, Themes.current(ctx));
        e.apply();
    }

    // ---- 1s tick ----

    private static PendingIntent tickIntent(Context ctx) {
        Intent i = new Intent(ctx, WidgetProvider.class);
        i.setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void scheduleTick(Context ctx) {
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long at = SystemClock.elapsedRealtime() + 1000L;
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, tickIntent(ctx));
        } catch (Exception ignored) {
            // widget still updates on interaction / system update
        }
    }

    private static void cancelTick(Context ctx) {
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(tickIntent(ctx));
        } catch (Exception ignored) {
        }
    }
}
