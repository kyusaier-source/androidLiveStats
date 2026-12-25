package com.thao.pocowidget;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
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

    /**
     * Real app icon at its ORIGINAL aspect ratio, fitted whole inside a
     * sizePx box. Never stretched/cropped/zoomed (v2 stretched Minecraft;
     * thao flagged it). ThemeRenderer pads it inside the 3D bubble.
     */
    public static Bitmap iconBitmap(Context ctx, Game game, int sizePx) {
        try {
            Drawable d = ctx.getPackageManager().getApplicationIcon(game.pkg);
            int iw = d.getIntrinsicWidth();
            int ih = d.getIntrinsicHeight();
            if (iw <= 0 || ih <= 0) {
                iw = sizePx;
                ih = sizePx;
            }
            float scale = Math.min(sizePx / (float) iw, sizePx / (float) ih);
            int w = Math.max(1, Math.round(iw * scale));
            int h = Math.max(1, Math.round(ih * scale));
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            d.setBounds(0, 0, w, h);
            d.draw(c);
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
