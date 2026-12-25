package com.thao.pocowidget;

import android.content.Context;
import android.content.SharedPreferences;

/** Registry of the 23 switchable stats-only widget designs. */
public final class Designs {

    private Designs() {
    }

    public static final String[] NAMES = {
            "1. Minimal Text",
            "2. Stacked List",
            "3. Terminal",
            "4. Hero CPU",
            "5. Potion Bottles",
            "6. VHS Overlay",
            "7. Weather Forecast",
            "8. Pixel Hearts",
            "9. Corner Anchored",
            "10. Split Hero",
            "11. Brackets",
            "12. Slash Inline",
            "13. Tick Ruler",
            "14. Staggered Sizes",
            "15. Dot Grid",
            "16. Split Line",
            "17. Lowercase Casual",
            "18. Timeline",
            "19. Big Units",
            "20. Wave Underline",
            "21. Diamond List",
            "22. Cross Grid",
            "23. Thin List",
    };

    public static final int COUNT = NAMES.length;

    private static final String PREFS = "poco_widget";
    private static final String KEY_DESIGN = "design_id";

    /** Currently selected design index, clamped to a valid range. */
    public static int current(Context ctx) {
        SharedPreferences prefs =
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int id = prefs.getInt(KEY_DESIGN, 0);
        if (id < 0 || id >= COUNT) id = 0;
        return id;
    }

    public static void set(Context ctx, int id) {
        if (id < 0 || id >= COUNT) id = 0;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_DESIGN, id).apply();
    }
}
