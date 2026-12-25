package com.thao.pocowidget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Locale;
import java.util.Random;

/**
 * Renders the 23 stats-only widget designs into a transparent bitmap.
 *
 * Design space is 900x540 (matching thao's preview PNGs); the bitmap is
 * rendered at up to ~1080px wide (810x486 default) for RemoteViews limits
 * on the 1-second tick. Background is fully transparent in every design:
 * the wallpaper shows through, only text and design elements are drawn,
 * with soft shadows for readability. The only "objects" are the potion
 * bottles and VHS scanlines, which are the design itself.
 *
 * Stat order everywhere (matching previews):
 *   0 CPU temp, 1 upload, 2 battery temp, 3 download.
 *
 * Ping (v2.2.0, thao's option B): the design area is scaled uniformly
 * into the top 460 of the 540 design height, and ping gets its own
 * strip row at the bottom (divider + "PING" label + value), drawn by
 * the render() wrapper so all 23 designs get it unchanged.
 */
public final class DesignRenderer {

    private DesignRenderer() {
    }

    public static final int DESIGN_W = 900;
    public static final int DESIGN_H = 540;
    /** Design area height; bottom 80px of design space is the ping strip. */
    public static final int DESIGN_AREA_H = 460;
    private static final int BITMAP_W = 810;
    private static final int BITMAP_H = 486;

    /** One frame of live stats, formatted + normalized. */
    public static final class Frame {
        public String cpu = "--.-°C";
        public String upload = "0 Kbps";
        public String battery = "--.-°C";
        public String download = "0 Kbps";
        /** Normalized 0..1 fractions for bars/levels. */
        public float cpuF, uploadF, batteryF, downloadF;
        /** Wall clock "HH:MM:SS" for the VHS design. */
        public String clock = "0:00:00";
        /** Ping display string, e.g. "23 ms" or "-- ms". */
        public String ping = "-- ms";
        /** Raw ping ms; -1 unknown, -2 timeout (see Stats). */
        public int pingMs = -1;
        /**
         * Ping fraction 0..1 where LOWER ping = FULLER:
         * clamp(1 - ms/300). 0ms -> 1.0, 150ms -> 0.5, 300ms+ -> 0.
         * Unknown/timeout -> 0.
         */
        public float pingF;
        /** Ping color: green <50ms, yellow 50-120ms, red >120ms. */
        public int pingColor = Color.argb(200, 255, 255, 255);

        String value(int i) {
            switch (i) {
                case 0: return cpu;
                case 1: return upload;
                case 2: return battery;
                default: return download;
            }
        }

        float fraction(int i) {
            switch (i) {
                case 0: return cpuF;
                case 1: return uploadF;
                case 2: return batteryF;
                default: return downloadF;
            }
        }
    }

    private static final String[] LABELS = {
            "CPU TEMP", "UPLOAD", "BATTERY TEMP", "DOWNLOAD"};
    private static final int[] ACCENTS = {
            Color.rgb(255, 190, 120),   // CPU orange
            Color.rgb(220, 190, 255),   // upload purple
            Color.rgb(150, 255, 190),   // battery green
            Color.rgb(150, 220, 255)};  // download blue
    private static final int WHITE = Color.WHITE;
    private static final int LABEL_WHITE = Color.argb(225, 255, 255, 255);
    private static final int CREAM = Color.rgb(255, 230, 170);

    // Typefaces approximating the preview fonts.
    private static final Typeface BOLD = Typeface.DEFAULT_BOLD;
    private static final Typeface MONO = Typeface.MONOSPACE;
    private static final Typeface SERIF = Typeface.create("serif", Typeface.BOLD_ITALIC);
    private static final Typeface THIN = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    private static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private static final Typeface CONDENSED =
            Typeface.create("sans-serif-condensed", Typeface.BOLD);

    public static Bitmap render(int designId, Frame f) {
        return render(designId, f, BITMAP_W, BITMAP_H);
    }

    /**
     * Render into a bitmap of the widget's own aspect ratio. The design
     * is scaled UNIFORMLY (never stretched) and centered; any leftover
     * space stays transparent, so a wide/tall widget letterboxes the
     * design instead of pulling the text sideways.
     */
    public static Bitmap render(int designId, Frame f, int targetW, int targetH) {
        if (targetW <= 0) targetW = BITMAP_W;
        if (targetH <= 0) targetH = BITMAP_H;
        Bitmap bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float scale = Math.min((float) targetW / DESIGN_W,
                (float) targetH / DESIGN_H);
        c.translate((targetW - DESIGN_W * scale) / 2f,
                (targetH - DESIGN_H * scale) / 2f);
        c.scale(scale, scale);
        // Transparent: no background fill at all.
        // Reserve the bottom strip for ping: scale the design uniformly
        // into the top DESIGN_AREA_H (460) of the 540 height, centered
        // horizontally. Individual design methods are unchanged.
        c.save();
        float areaScale = (float) DESIGN_AREA_H / DESIGN_H;
        c.translate((DESIGN_W - DESIGN_W * areaScale) / 2f, 0f);
        c.scale(areaScale, areaScale);
        switch (designId) {
            case 0: minimal(c, f); break;
            case 1: stacked(c, f); break;
            case 2: terminal(c, f); break;
            case 3: hero(c, f); break;
            case 4: potions(c, f); break;
            case 5: vhs(c, f); break;
            case 6: weather(c, f); break;
            case 7: hearts(c, f); break;
            case 8: corners(c, f); break;
            case 9: splitHero(c, f); break;
            case 10: brackets(c, f); break;
            case 11: slash(c, f); break;
            case 12: ruler(c, f); break;
            case 13: stagger(c, f); break;
            case 14: dotGrid(c, f); break;
            case 15: splitLine(c, f); break;
            case 16: lowercase(c, f); break;
            case 17: timeline(c, f); break;
            case 18: bigUnits(c, f); break;
            case 19: wave(c, f); break;
            case 20: diamonds(c, f); break;
            case 21: crossGrid(c, f); break;
            case 22: thinList(c, f); break;
            default: minimal(c, f); break;
        }
        c.restore();
        drawPingStrip(c, f);
        return bmp;
    }

    // ---- shared helpers ----

    private static Paint paint(int color, float size, Typeface tf) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(size);
        p.setTypeface(tf);
        return p;
    }

    /** Text with soft shadow; y is the TOP of the text (preview coords). */
    private static void text(Canvas c, String s, float x, float yTop,
                             float size, int color, Typeface tf, Paint.Align align) {
        Paint p = paint(color, size, tf);
        p.setTextAlign(align);
        p.setShadowLayer(6f, 0f, 3f, Color.argb(160, 0, 0, 0));
        c.drawText(s, x, yTop + size * 0.82f, p);
    }

    private static void left(Canvas c, String s, float x, float y,
                             float size, int color, Typeface tf) {
        text(c, s, x, y, size, color, tf, Paint.Align.LEFT);
    }

    private static void right(Canvas c, String s, float x, float y,
                              float size, int color, Typeface tf) {
        text(c, s, x, y, size, color, tf, Paint.Align.RIGHT);
    }

    private static void center(Canvas c, String s, float x, float y,
                               float size, int color, Typeface tf) {
        text(c, s, x, y, size, color, tf, Paint.Align.CENTER);
    }

    private static void line(Canvas c, float x1, float y1, float x2, float y2,
                             int color, float width) {
        Paint p = paint(color, 1f, BOLD);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setShadowLayer(4f, 0f, 2f, Color.argb(120, 0, 0, 0));
        c.drawLine(x1, y1, x2, y2, p);
    }

    private static void circle(Canvas c, float cx, float cy, float r,
                               int color, boolean fill, float strokeWidth) {
        Paint p = paint(color, 1f, BOLD);
        p.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
        p.setStrokeWidth(strokeWidth);
        c.drawCircle(cx, cy, r, p);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** Temp fraction: /80C clamped (per spec). */
    public static float tempFraction(float celsius) {
        if (Float.isNaN(celsius)) return 0f;
        return clamp01(celsius / 80f);
    }

    /** Speed fraction: log scale, 0..50 Mbps. */
    public static float speedFraction(double mbps) {
        if (mbps <= 0) return 0f;
        double v = Math.log10(1.0 + mbps) / Math.log10(51.0);
        return clamp01((float) v);
    }

    /** Ping fraction: lower ping = fuller. clamp(1 - ms/300). */
    public static float pingFraction(int ms) {
        if (ms < 0) return 0f;
        return clamp01(1f - ms / 300f);
    }

    /** Green <50ms, yellow 50-120ms, red >120ms, pale if unknown. */
    public static int pingColor(int ms) {
        if (ms < 0) return Color.argb(200, 255, 255, 255);
        if (ms < 50) return Color.rgb(150, 255, 200);
        if (ms <= 120) return Color.rgb(255, 220, 120);
        return Color.rgb(255, 120, 110);
    }

    /**
     * Bottom ping strip (preview option B): thin divider, "PING" label
     * left, big bold value right, both in the ping color. The divider's
     * colored segment length shows pingF (fuller = lower ping).
     */
    private static void drawPingStrip(Canvas c, Frame f) {
        float dividerY = DESIGN_AREA_H + 14f;   // 474
        line(c, 60, dividerY, DESIGN_W - 60, dividerY,
                Color.argb(160, 255, 255, 255), 3f);
        if (f.pingF > 0f) {
            line(c, 60, dividerY, 60 + (DESIGN_W - 120) * f.pingF, dividerY,
                    f.pingColor, 3f);
        }
        left(c, "PING", 60, dividerY + 16f, 24f, f.pingColor, BOLD);
        right(c, f.ping, DESIGN_W - 60, dividerY + 6f, 52f, f.pingColor, BOLD);
    }

    private static final float[][] POS2X2 = {
            {60, 60}, {480, 60}, {60, 300}, {480, 300}};

    // ---- 1. Minimal Text ----
    private static void minimal(Canvas c, Frame f) {
        for (int i = 0; i < 4; i++) {
            float x = POS2X2[i][0], y = POS2X2[i][1];
            left(c, LABELS[i], x, y, 26f, LABEL_WHITE, BOLD);
            left(c, f.value(i), x, y + 44, 72f, ACCENTS[i], BOLD);
            line(c, x, y + 140, x + 300f * f.fraction(i), y + 140, ACCENTS[i], 6f);
            line(c, x + 300f * f.fraction(i), y + 140, x + 300, y + 140,
                    Color.argb(70, 255, 255, 255), 6f);
        }
    }

    // ---- 2. Stacked List ----
    private static void stacked(Canvas c, Frame f) {
        float y = 60;
        for (int i = 0; i < 4; i++) {
            circle(c, 82, y + 30, 12, ACCENTS[i], true, 0);
            left(c, LABELS[i], 120, y, 28f, LABEL_WHITE, BOLD);
            right(c, f.value(i), DESIGN_W - 70, y - 8, 48f, ACCENTS[i], BOLD);
            line(c, 120, y + 78, DESIGN_W - 70, y + 78,
                    Color.argb(60, 255, 255, 255), 2f);
            line(c, 120, y + 78, 120 + (DESIGN_W - 190) * f.fraction(i), y + 78,
                    ACCENTS[i], 4f);
            y += 118;
        }
    }

    // ---- 3. Terminal ----
    private static void terminal(Canvas c, Frame f) {
        String[] names = {"cpu_temp", "battery ", "download", "upload  "};
        String[] vals = {f.cpu, f.battery, f.download, f.upload};
        int[] cols = {ACCENTS[0], ACCENTS[2], ACCENTS[3], ACCENTS[1]};
        float y = 90;
        for (int i = 0; i < 4; i++) {
            left(c, "> " + names[i] + "    " + vals[i], 80, y, 44f, cols[i], MONO);
            y += 92;
        }
        Paint p = paint(Color.rgb(150, 255, 190), 1f, MONO);
        c.drawRect(80, y + 6, 112, y + 46, p);
    }

    // ---- 4. Hero CPU ----
    private static void hero(Canvas c, Frame f) {
        center(c, f.cpu, DESIGN_W / 2f, 110, 120f, ACCENTS[0], BOLD);
        center(c, "CPU TEMP", DESIGN_W / 2f, 252, 28f, LABEL_WHITE, BOLD);
        float[] xs = {70, DESIGN_W / 2f, DESIGN_W - 70};
        String[] labels = {"BATTERY", "DOWNLOAD", "UPLOAD"};
        String[] vals = {f.battery, f.download, f.upload};
        int[] cols = {ACCENTS[2], ACCENTS[3], ACCENTS[1]};
        for (int i = 0; i < 3; i++) {
            Paint.Align a = i == 0 ? Paint.Align.LEFT
                    : (i == 1 ? Paint.Align.CENTER : Paint.Align.RIGHT);
            text(c, vals[i], xs[i], 400, 44f, cols[i], BOLD, a);
            text(c, labels[i], xs[i], 458, 22f, LABEL_WHITE, BOLD, a);
        }
    }

    // ---- 5. Potion Bottles (liquid level = value, bubbles) ----
    private static void potions(Canvas c, Frame f) {
        int[] liquid = {
                Color.rgb(255, 110, 90), Color.rgb(190, 150, 255),
                Color.rgb(120, 255, 170), Color.rgb(110, 200, 255)};
        for (int i = 0; i < 4; i++) {
            float cx = 150 + i * 200;
            // cork
            Paint cork = paint(Color.argb(230, 200, 180, 150), 1f, BOLD);
            c.drawRoundRect(new RectF(cx - 26, 60, cx + 26, 110), 10, 10, cork);
            Paint corkEdge = paint(Color.rgb(90, 70, 50), 1f, BOLD);
            corkEdge.setStyle(Paint.Style.STROKE);
            corkEdge.setStrokeWidth(3f);
            c.drawRoundRect(new RectF(cx - 26, 60, cx + 26, 110), 10, 10, corkEdge);
            // bottle outline path
            Path bottle = new Path();
            bottle.moveTo(cx - 26, 110);
            bottle.lineTo(cx + 26, 110);
            bottle.lineTo(cx + 78, 190);
            bottle.lineTo(cx + 78, 400);
            bottle.lineTo(cx - 78, 400);
            bottle.lineTo(cx - 78, 190);
            bottle.close();
            Paint glass = paint(Color.argb(50, 255, 255, 255), 1f, BOLD);
            c.drawPath(bottle, glass);
            // liquid, clipped to bottle
            float lh = 200f * Math.max(f.fraction(i), 0.12f);
            c.save();
            c.clipPath(bottle);
            Paint liq = paint(Color.argb(200, Color.red(liquid[i]),
                    Color.green(liquid[i]), Color.blue(liquid[i])), 1f, BOLD);
            c.drawRect(cx - 68, 400 - lh, cx + 68, 392, liq);
            // bubbles (deterministic per bottle so they don't jitter wildly)
            Random rnd = new Random(1000 + i * 77);
            Paint bub = paint(Color.argb(150, 255, 255, 255), 1f, BOLD);
            for (int b = 0; b < 7; b++) {
                float bx = cx + (rnd.nextInt(97) - 48);
                float by = 400 - (16 + rnd.nextInt(Math.max(20, (int) lh)));
                c.drawCircle(bx, by, 7, bub);
            }
            c.restore();
            Paint edge = paint(Color.argb(190, 255, 255, 255), 1f, BOLD);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(3f);
            c.drawPath(bottle, edge);
            center(c, f.value(i), cx, 424, 34f, liquid[i], BOLD);
            center(c, LABELS[i], cx, 470, 19f, LABEL_WHITE, BOLD);
        }
    }

    // ---- 6. VHS Overlay ----
    private static void vhs(Canvas c, Frame f) {
        left(c, "▶ PLAY", 60, 50, 52f, WHITE, MONO);
        right(c, "SP " + f.clock, DESIGN_W - 60, 50, 44f, WHITE, MONO);
        float y = 170;
        for (int i = 0; i < 4; i++) {
            String s = LABELS[i] + "  " + f.value(i);
            // chromatic offset ghost
            left(c, s, 64, y + 3, 44f, Color.argb(170, 255, 80, 200), MONO);
            left(c, s, 60, y, 44f, WHITE, MONO);
            y += 78;
        }
        // scanlines
        Paint scan = paint(Color.argb(36, 0, 0, 0), 1f, MONO);
        scan.setStrokeWidth(2f);
        for (int yy = 0; yy < DESIGN_H; yy += 6) {
            c.drawLine(0, yy, DESIGN_W, yy, scan);
        }
    }

    // ---- 7. Weather Forecast ----
    private static void weather(Canvas c, Frame f) {
        // Big CPU number like a temperature readout ("57.1°" style).
        String big = f.cpu.replace("°C", "°");
        left(c, big, 70, 56, 120f, WHITE, BOLD);
        left(c, "CPU TEMP · FEELS HOT", 76, 196, 28f, LABEL_WHITE, BOLD);
        String[] labels = {"BATTERY", "DOWNLOAD", "UPLOAD"};
        String[] vals = {f.battery, f.download, f.upload};
        float[] xs = {70, 360, 650};
        for (int i = 0; i < 3; i++) {
            line(c, xs[i], 306, xs[i] + 200, 306, Color.argb(120, 255, 255, 255), 2f);
            left(c, labels[i], xs[i], 330, 22f, LABEL_WHITE, BOLD);
            left(c, vals[i], xs[i], 368, 44f, WHITE, BOLD);
        }
    }

    // ---- 8. Pixel Hearts ----
    private static void hearts(Canvas c, Frame f) {
        float y = 66;
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i], 70, y, 28f, Color.argb(240, 255, 255, 255), MONO);
            right(c, f.value(i), DESIGN_W - 70, y, 36f, ACCENTS[i], MONO);
            for (int h = 0; h < 10; h++) {
                float cx = 92 + h * 74;
                float cy = y + 74;
                boolean on = h < 10 * f.fraction(i);
                Path heart = new Path();
                heart.moveTo(cx, cy + 22);
                heart.lineTo(cx - 24, cy - 4);
                heart.lineTo(cx - 12, cy - 22);
                heart.lineTo(cx, cy - 8);
                heart.lineTo(cx + 12, cy - 22);
                heart.lineTo(cx + 24, cy - 4);
                heart.close();
                Paint p = paint(on ? ACCENTS[i] : Color.argb(60, 255, 255, 255), 1f, BOLD);
                c.drawPath(heart, p);
            }
            y += 118;
        }
    }

    // ---- 9. Corner Anchored ----
    private static void corners(Canvas c, Frame f) {
        float[][] pos = {{56, 44}, {DESIGN_W - 56, 44},
                {56, DESIGN_H - 150}, {DESIGN_W - 56, DESIGN_H - 150}};
        for (int i = 0; i < 4; i++) {
            Paint.Align a = (i % 2 == 0) ? Paint.Align.LEFT : Paint.Align.RIGHT;
            text(c, LABELS[i], pos[i][0], pos[i][1], 21f, LABEL_WHITE, BOLD, a);
            text(c, f.value(i), pos[i][0], pos[i][1] + 36, 60f, WHITE, BOLD, a);
        }
    }

    // ---- 10. Split Hero ----
    private static void splitHero(Canvas c, Frame f) {
        left(c, "CPU", 60, 60, 90f, Color.argb(120, 255, 255, 255), BOLD);
        left(c, f.cpu, 60, 160, 110f, WHITE, BOLD);
        line(c, 64, 300, 836, 300, Color.argb(160, 255, 255, 255), 2f);
        String[] labels = {"BATTERY", "DOWNLOAD", "UPLOAD"};
        String[] vals = {f.battery, f.download, f.upload};
        float[] xs = {64, 360, 640};
        for (int i = 0; i < 3; i++) {
            left(c, labels[i], xs[i], 340, 20f, LABEL_WHITE, BOLD);
            left(c, vals[i], xs[i], 376, 46f, WHITE, BOLD);
        }
    }

    // ---- 11. Brackets ----
    private static void brackets(Canvas c, Frame f) {
        for (int i = 0; i < 4; i++) {
            float x = POS2X2[i][0], y = POS2X2[i][1];
            left(c, "[ " + LABELS[i] + " ]", x, y, 24f, CREAM, MONO);
            left(c, f.value(i), x, y + 44, 64f, WHITE, BOLD);
        }
    }

    // ---- 12. Slash Inline ----
    private static void slash(Canvas c, Frame f) {
        left(c, f.cpu, 60, 110, 96f, WHITE, BOLD);
        left(c, "CPU TEMP", 64, 224, 24f, LABEL_WHITE, BOLD);
        left(c, f.battery + "  /  " + f.download + "  /  " + f.upload,
                60, 330, 52f, WHITE, BOLD);
        left(c, "BATTERY  /  DOWNLOAD  /  UPLOAD", 64, 402, 22f, LABEL_WHITE, BOLD);
    }

    // ---- 13. Tick Ruler ----
    private static void ruler(Canvas c, Frame f) {
        float y = 76;
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i], 70, y, 22f, LABEL_WHITE, BOLD);
            right(c, f.value(i), DESIGN_W - 70, y - 16, 50f, WHITE, BOLD);
            for (int t = 0; t < 31; t++) {
                float x = 70 + t * 25;
                float h = (t % 5 == 0) ? 26 : 14;
                int col = (t / 30f <= f.fraction(i))
                        ? ACCENTS[i] : Color.argb(90, 255, 255, 255);
                line(c, x, y + 64, x, y + 64 + h, col, 3f);
            }
            y += 118;
        }
    }

    // ---- 14. Staggered Sizes ----
    private static void stagger(Canvas c, Frame f) {
        float[][] pos = {{60, 40}, {520, 90}, {60, 300}, {520, 330}};
        float[] sizes = {120f, 64f, 84f, 64f};
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i], pos[i][0], pos[i][1], 19f, LABEL_WHITE, BOLD);
            left(c, f.value(i), pos[i][0], pos[i][1] + 30, sizes[i], WHITE, THIN);
        }
    }

    // ---- 15. Dot Grid ----
    private static void dotGrid(Canvas c, Frame f) {
        float y = 70;
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i], 70, y, 22f, LABEL_WHITE, BOLD);
            right(c, f.value(i), DESIGN_W - 70, y - 14, 50f, WHITE, BOLD);
            for (int r = 0; r < 2; r++) {
                for (int col = 0; col < 24; col++) {
                    float cx = 78 + col * 32;
                    float cy = y + 66 + r * 24;
                    boolean on = (r * 24 + col) < 48 * f.fraction(i);
                    circle(c, cx, cy, 6,
                            on ? ACCENTS[i] : Color.argb(70, 255, 255, 255), true, 0);
                }
            }
            y += 118;
        }
    }

    // ---- 16. Split Line ----
    private static void splitLine(Canvas c, Frame f) {
        line(c, DESIGN_W / 2f, 50, DESIGN_W / 2f, DESIGN_H - 50,
                Color.argb(170, 255, 255, 255), 3f);
        int[] leftIdx = {0, 2};
        int[] rightIdx = {3, 1};
        for (int i = 0; i < 2; i++) {
            float y = 110 + i * 220;
            right(c, LABELS[leftIdx[i]], DESIGN_W / 2f - 50, y, 22f, LABEL_WHITE, BOLD);
            right(c, f.value(leftIdx[i]), DESIGN_W / 2f - 50, y + 38, 66f, WHITE, BOLD);
            left(c, LABELS[rightIdx[i]], DESIGN_W / 2f + 50, y, 22f, LABEL_WHITE, BOLD);
            left(c, f.value(rightIdx[i]), DESIGN_W / 2f + 50, y + 38, 66f, WHITE, BOLD);
        }
    }

    // ---- 17. Lowercase Casual ----
    private static void lowercase(Canvas c, Frame f) {
        float[][] pos = {{60, 70}, {480, 70}, {60, 310}, {480, 310}};
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i].toLowerCase(Locale.US), pos[i][0], pos[i][1],
                    26f, LABEL_WHITE, BOLD);
            left(c, f.value(i).toLowerCase(Locale.US), pos[i][0], pos[i][1] + 42,
                    72f, WHITE, LIGHT);
        }
    }

    // ---- 18. Timeline ----
    private static void timeline(Canvas c, Frame f) {
        line(c, 90, 270, DESIGN_W - 90, 270, Color.argb(190, 255, 255, 255), 4f);
        for (int i = 0; i < 4; i++) {
            float cx = 150 + i * 200;
            boolean up = (i % 2 == 0);
            float y = up ? 120 : 330;
            line(c, cx, 270, cx, up ? y + 86 : y - 16,
                    Color.argb(140, 255, 255, 255), 3f);
            circle(c, cx, 270, 16, ACCENTS[i], true, 0);
            circle(c, cx, 270, 16, WHITE, false, 4f);
            center(c, LABELS[i], cx, y, 20f, LABEL_WHITE, BOLD);
            center(c, f.value(i), cx, y + 34, 48f, WHITE, BOLD);
        }
    }

    // ---- 19. Big Units ----
    private static void bigUnits(Canvas c, Frame f) {
        // Split each value into number + unit; unit drawn big in cream.
        for (int i = 0; i < 4; i++) {
            float x = POS2X2[i][0], y = POS2X2[i][1];
            String v = f.value(i);
            int sp = v.indexOf(' ');
            String num = sp > 0 ? v.substring(0, sp) : v;
            String unit = sp > 0 ? v.substring(sp + 1) : "";
            // Temps come as "57.1°C" (no space): split at degree sign.
            int deg = v.indexOf('°');
            if (sp < 0 && deg > 0) {
                num = v.substring(0, deg);
                unit = v.substring(deg);
            }
            left(c, LABELS[i], x, y, 22f, LABEL_WHITE, BOLD);
            left(c, num, x, y + 40, 92f, WHITE, THIN);
            left(c, unit, x + 210, y + 84, 40f, CREAM, BOLD);
        }
    }

    // ---- 20. Wave Underline ----
    private static void wave(Canvas c, Frame f) {
        for (int i = 0; i < 4; i++) {
            float x = POS2X2[i][0], y = POS2X2[i][1];
            left(c, LABELS[i], x, y, 22f, LABEL_WHITE, BOLD);
            left(c, f.value(i), x, y + 38, 74f, WHITE, LIGHT);
            Path p = new Path();
            for (int s = 0; s < 26; s++) {
                float px = x + s * 12;
                float py = y + 140 + (float) (8 * Math.sin(s * 0.9));
                if (s == 0) p.moveTo(px, py);
                else p.lineTo(px, py);
            }
            Paint paint = paint(ACCENTS[i], 1f, BOLD);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawPath(p, paint);
        }
    }

    // ---- 21. Diamond List ----
    private static void diamonds(Canvas c, Frame f) {
        float y = 72;
        for (int i = 0; i < 4; i++) {
            Path d = new Path();
            d.moveTo(92, y + 26);
            d.lineTo(112, y + 48);
            d.lineTo(92, y + 70);
            d.lineTo(72, y + 48);
            d.close();
            Paint p = paint(ACCENTS[i], 1f, BOLD);
            c.drawPath(d, p);
            left(c, LABELS[i], 140, y, 24f, LABEL_WHITE, BOLD);
            right(c, f.value(i), DESIGN_W - 80, y - 10, 56f, WHITE, SERIF);
            y += 114;
        }
    }

    // ---- 22. Cross Grid ----
    private static void crossGrid(Canvas c, Frame f) {
        line(c, DESIGN_W / 2f, 44, DESIGN_W / 2f, DESIGN_H - 44,
                Color.argb(130, 255, 255, 255), 3f);
        line(c, 44, DESIGN_H / 2f, DESIGN_W - 44, DESIGN_H / 2f,
                Color.argb(130, 255, 255, 255), 3f);
        float[][] pos = {{80, 80}, {520, 80}, {80, 330}, {520, 330}};
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i], pos[i][0], pos[i][1], 22f, LABEL_WHITE, BOLD);
            left(c, f.value(i), pos[i][0], pos[i][1] + 42, 64f, WHITE, BOLD);
        }
    }

    // ---- 23. Thin List ----
    private static void thinList(Canvas c, Frame f) {
        float y = 64;
        for (int i = 0; i < 4; i++) {
            left(c, LABELS[i], 80, y, 34f, Color.argb(235, 255, 255, 255), LIGHT);
            right(c, f.value(i), DESIGN_W - 80, y - 10, 58f, WHITE, LIGHT);
            line(c, 80, y + 78, DESIGN_W - 80, y + 78,
                    Color.argb(110, 255, 255, 255), 2f);
            y += 112;
        }
    }
}
