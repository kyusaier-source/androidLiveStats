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
import android.os.SystemClock;
import android.widget.RemoteViews;

import java.util.List;

/**
 * Compact live-stats widget, 5 switchable themes (see Themes /
 * ThemeRenderer). Whole widget rendered to a bitmap each tick;
 * transparent tap zones handle next/prev/launch.
 * Left 2x2: CPU temp / upload / battery temp / download.
 * Right: circular game bubble (installed games only), slides up/down,
 * FPS badge bottom-left, tap bubble launches game.
 *
 * Refresh: AlarmManager 1s tick while at least one widget exists
 * (updatePeriodMillis minimum is 30 min, far too slow for live stats).
 * Tradeoff: small battery cost while widget is on the home screen;
 * cancelled when the last widget is removed.
 */
public class WidgetProvider extends AppWidgetProvider {

    static final String ACTION_TICK = "com.thao.pocowidget.TICK";
    static final String ACTION_NEXT = "com.thao.pocowidget.NEXT_GAME";
    static final String ACTION_PREV = "com.thao.pocowidget.PREV_GAME";
    static final String ACTION_LAUNCH = "com.thao.pocowidget.LAUNCH_GAME";

    private static final String PREFS = "poco_widget";
    private static final String KEY_INDEX = "game_index";

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        updateAll(ctx);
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
        if (ACTION_NEXT.equals(action)) {
            moveIndex(ctx, +1); // slide down to next game
            updateAll(ctx);
        } else if (ACTION_PREV.equals(action)) {
            moveIndex(ctx, -1); // slide up to previous game
            updateAll(ctx);
        } else if (ACTION_LAUNCH.equals(action)) {
            launchCurrent(ctx);
        } else if (ACTION_TICK.equals(action)) {
            updateAll(ctx);
            scheduleTick(ctx);
        }
    }

    // ---- game selection ----

    private static int currentIndex(Context ctx, int count) {
        if (count <= 0) return 0;
        int idx = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_INDEX, 0);
        idx = ((idx % count) + count) % count;
        return idx;
    }

    private static void moveIndex(Context ctx, int delta) {
        int count = GameCatalog.installedGames(ctx).size();
        if (count <= 0) return;
        int idx = currentIndex(ctx, count) + delta;
        idx = ((idx % count) + count) % count;
        SharedPreferences.Editor e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putInt(KEY_INDEX, idx);
        e.apply();
    }

    private static void launchCurrent(Context ctx) {
        List<GameCatalog.Game> games = GameCatalog.installedGames(ctx);
        if (games.isEmpty()) {
            Intent i = new Intent(ctx, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return;
        }
        GameCatalog.Game game = games.get(currentIndex(ctx, games.size()));
        Intent i = GameCatalog.launchIntent(ctx, game);
        if (i != null) ctx.startActivity(i);
    }

    // ---- rendering ----

    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews views = buildViews(ctx);
        for (int id : ids) {
            mgr.updateAppWidget(id, views);
        }
    }

    private static RemoteViews buildViews(Context ctx) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_layout);

        Stats.CpuTemp cpu = Stats.cpuTempC(ctx);
        float batt = Stats.batteryTempC(ctx);
        Stats.NetSpeed net = Stats.netSpeed();

        ThemeRenderer.Frame frame = new ThemeRenderer.Frame();
        frame.cpuTemp = Stats.formatTemp(cpu.celsius) + (cpu.estimated ? "~" : "");
        frame.batteryTemp = Stats.formatTemp(batt);
        frame.download = Stats.formatMbps(net.downMbps);
        frame.upload = Stats.formatMbps(net.upMbps);

        List<GameCatalog.Game> games = GameCatalog.installedGames(ctx);
        frame.games = games;
        if (!games.isEmpty()) {
            int idx = currentIndex(ctx, games.size());
            frame.index = idx;
            frame.icon = GameCatalog.circularIcon(ctx, games.get(idx), 320);
            if (games.size() > 1) {
                int prev = (idx - 1 + games.size()) % games.size();
                int next = (idx + 1) % games.size();
                frame.prevIcon = GameCatalog.circularIcon(ctx, games.get(prev), 160);
                frame.nextIcon = GameCatalog.circularIcon(ctx, games.get(next), 160);
            }
        }

        Bitmap bmp = ThemeRenderer.render(Themes.current(ctx), frame);
        v.setImageViewBitmap(R.id.widget_image, bmp);

        v.setOnClickPendingIntent(R.id.btn_down, broadcast(ctx, ACTION_NEXT, 1));
        v.setOnClickPendingIntent(R.id.btn_up, broadcast(ctx, ACTION_PREV, 2));
        v.setOnClickPendingIntent(R.id.btn_launch, broadcast(ctx, ACTION_LAUNCH, 3));
        return v;
    }

    private static PendingIntent broadcast(Context ctx, String action, int code) {
        Intent i = new Intent(ctx, WidgetProvider.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(ctx, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ---- 1s tick ----

    private static PendingIntent tickIntent(Context ctx) {
        return broadcast(ctx, ACTION_TICK, 0);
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
