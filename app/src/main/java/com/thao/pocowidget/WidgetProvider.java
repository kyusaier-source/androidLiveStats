package com.thao.pocowidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Stats-only live widget, transparent background, 23 switchable designs.
 * Shows CPU temp, battery temp, download and upload speed, rendered as
 * one transparent bitmap each second. Tap opens the app (design picker).
 *
 * Refresh: AlarmManager 1s tick while at least one widget exists.
 * Tradeoff: small battery cost; cancelled when last widget removed.
 */
public class WidgetProvider extends AppWidgetProvider {

    static final String ACTION_TICK = "com.thao.pocowidget.TICK";

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        updateWidgets(ctx, mgr, ids);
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
        if (ACTION_TICK.equals(intent.getAction())) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            int[] ids = mgr.getAppWidgetIds(
                    new ComponentName(ctx, WidgetProvider.class));
            if (ids != null && ids.length > 0) {
                updateWidgets(ctx, mgr, ids);
                scheduleTick(ctx);
            }
        }
    }

    /** Called by MainActivity when a design is picked: redraw now. */
    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        if (ids == null || ids.length == 0) return;
        updateWidgets(ctx, mgr, ids);
    }

    private static void updateWidgets(Context ctx, AppWidgetManager mgr, int[] ids) {
        Bitmap bmp = statsBitmap(ctx);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(ctx.getPackageName(),
                    R.layout.widget_layout);
            v.setImageViewBitmap(R.id.widget_image, bmp);
            Intent open = new Intent(ctx, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(R.id.widget_image, pi);
            mgr.updateAppWidget(id, v);
        }
    }

    /** Build the current stats frame (shared with MainActivity preview). */
    static DesignRenderer.Frame currentFrame(Context ctx) {
        Stats.CpuTemp cpu = Stats.cpuTempC(ctx);
        float batt = Stats.batteryTempC(ctx);
        Stats.NetSpeed net = Stats.netSpeed();

        DesignRenderer.Frame f = new DesignRenderer.Frame();
        f.cpu = Stats.formatTemp(cpu.celsius) + (cpu.estimated ? "~" : "");
        f.battery = Stats.formatTemp(batt);
        f.download = Stats.formatMbps(net.downMbps);
        f.upload = Stats.formatMbps(net.upMbps);
        f.cpuF = DesignRenderer.tempFraction(cpu.celsius);
        f.batteryF = DesignRenderer.tempFraction(batt);
        f.downloadF = DesignRenderer.speedFraction(net.downMbps);
        f.uploadF = DesignRenderer.speedFraction(net.upMbps);
        f.clock = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        return f;
    }

    private static Bitmap statsBitmap(Context ctx) {
        return DesignRenderer.render(Designs.current(ctx), currentFrame(ctx));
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
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at,
                    tickIntent(ctx));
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
