package com.thao.pocowidget;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.List;

/** Known games + FPS prediction for Poco X7 Pro (Dimensity 8400 Ultra).
 *  Only games actually installed on the phone are returned. */
public final class GameCatalog {

    public static final class Game {
        public final String pkg;
        public final String name;
        public final int fps;

        Game(String pkg, String name, int fps) {
            this.pkg = pkg;
            this.name = name;
            this.fps = fps;
        }
    }

    private static final Game[] CATALOG = new Game[]{
            new Game("com.mobile.legends", "Mobile Legends", 120),
            new Game("com.tencent.ig", "PUBG Mobile", 90),
            new Game("com.miHoYo.GenshinImpact", "Genshin Impact", 60),
            new Game("com.activision.callofduty.shooter", "COD Mobile", 90),
            new Game("com.dts.freefireth", "Free Fire", 90),
            new Game("com.dts.freefiremax", "Free Fire MAX", 90),
            new Game("com.levelinfinite.sgameGlobal", "Honor of Kings", 120),
            new Game("com.HoYoverse.Nap", "Zenless Zone Zero", 60),
            new Game("com.kurogame.wutheringwaves.global", "Wuthering Waves", 60),
            new Game("com.roblox.client", "Roblox", 120),
            new Game("com.mojang.minecraftpe", "Minecraft", 120),
            new Game("jp.konami.pesam", "eFootball", 60),
            new Game("com.ea.gp.fifamobile", "FC Mobile", 60),
            new Game("com.HoYoverse.hkrpgoversea", "Honkai: Star Rail", 60),
            new Game("com.proximabeta.mf.uamo", "Arena Breakout", 90),
            new Game("com.proximabeta.deltaforce", "Delta Force", 90),
    };

    private GameCatalog() {
    }

    public static List<Game> installedGames(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<Game> out = new ArrayList<>();
        for (Game g : CATALOG) {
            try {
                pm.getPackageInfo(g.pkg, 0);
                if (pm.getLaunchIntentForPackage(g.pkg) != null) {
                    out.add(g);
                }
            } catch (PackageManager.NameNotFoundException ignored) {
                // not installed -> not shown
            }
        }
        return out;
    }

    public static Intent launchIntent(Context ctx, Game game) {
        Intent i = ctx.getPackageManager().getLaunchIntentForPackage(game.pkg);
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return i;
    }

    /** Real app icon, circular-cropped for the bubble. Null on failure. */
    public static Bitmap circularIcon(Context ctx, Game game, int sizePx) {
        try {
            Drawable d = ctx.getPackageManager().getApplicationIcon(game.pkg);
            Bitmap src = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(src);
            d.setBounds(0, 0, sizePx, sizePx);
            d.draw(c);

            Bitmap out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            oc.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            oc.drawBitmap(src, new Rect(0, 0, sizePx, sizePx),
                    new Rect(0, 0, sizePx, sizePx), paint);
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
