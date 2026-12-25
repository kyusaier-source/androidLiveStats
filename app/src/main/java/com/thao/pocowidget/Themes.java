package com.thao.pocowidget;

import android.content.Context;
import android.content.SharedPreferences;

/** Switchable widget themes. Choice persisted in SharedPreferences. */
public final class Themes {

    public static final int DEFAULT = 0;
    public static final int LIQUID_GLASS = 1;
    public static final int RETRO_ARCADE = 2;
    public static final int FANTASY_RPG = 3;
    public static final int CYBERPUNK_HUD = 4;

    public static final String[] NAMES = {
            "Default — Navy Gold",
            "A — Liquid Glass",
            "B — Retro Arcade",
            "C — Fantasy RPG",
            "D — Cyberpunk HUD",
    };

    public static final String[] DESCRIPTIONS = {
            "Transparent glass, navy tint, gold border",
            "Frosted translucent glass, white tint",
            "Transparent purple glass, neon pink/cyan, square borders",
            "Transparent emerald glass, gold trim, serif, sparkles",
            "Transparent teal glass, cyan tech frame, cut corners",
    };

    private static final String PREFS = "poco_widget";
    private static final String KEY_THEME = "theme_id";

    private Themes() {
    }

    public static int current(Context ctx) {
        int id = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_THEME, DEFAULT);
        if (id < 0 || id >= NAMES.length) return DEFAULT;
        return id;
    }

    public static void set(Context ctx, int id) {
        if (id < 0 || id >= NAMES.length) id = DEFAULT;
        SharedPreferences.Editor e =
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putInt(KEY_THEME, id);
        e.apply();
    }
}
