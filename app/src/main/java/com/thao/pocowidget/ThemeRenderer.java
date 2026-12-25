package com.thao.pocowidget;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.List;
import java.util.Random;

/**
 * Renders the widget's TRANSPARENT background layer (faint glass cells,
 * thin border/divider, live stat text) into a Bitmap each tick, plus the
 * 3D glossy game bubble used by each row of the scrollable game list.
 *
 * v3 design (thao's approved preview): wallpaper shows through — no
 * opaque background in any theme. Themes only tint the glass, text and
 * bubble. The game section itself is a real ListView (GameListService)
 * floating over this background, so sliding up/down is native scrolling
 * and the 1s stats update never touches the list adapter.
 */
public final class ThemeRenderer {

    // Design space 1080x486; bitmap rendered at 900x405 to keep the
    // RemoteViews payload comfortably inside binder limits on the 1s tick.
    private static final int W = 1080;
    private static final int H = 486;
    private static final int BITMAP_W = 900;
    private static final int BITMAP_H = 405;

    private ThemeRenderer() {
    }

    /** Everything the renderer needs for one frame. */
    public static final class Frame {
        public String cpuTemp = "--";
        public String batteryTemp = "--";
        public String download = "--";
        public String upload = "--";
        // Preview-only (MainActivity): first installed game shown in the
        // right section. The real widget draws games via the ListView.
        public List<GameCatalog.Game> games;
        public Bitmap icon; // whole, aspect-preserved app icon
    }

    private static final class Palette {
        int glass;        // semi-transparent cell fill
        int glassStroke;
        int border;
        int label;
        int[] values;     // cpu, upload, battery, download
        int divider;
        int fpsText;
        int accent;
        int bubbleLight;  // 3D sphere gradient stops
        int bubbleMid;
        int bubbleDark;
        int bubbleRim;
        Typeface typeface;
        boolean squareCells;
    }

    private static Palette palette(int theme) {
        Palette p = new Palette();
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
        switch (theme) {
            case Themes.LIQUID_GLASS:
                p.glass = Color.argb(52, 255, 255, 255);
                p.glassStroke = Color.argb(150, 255, 255, 255);
                p.border = Color.argb(170, 255, 255, 255);
                p.label = Color.rgb(245, 250, 255);
                p.values = new int[]{Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE};
                p.divider = Color.argb(140, 255, 255, 255);
                p.fpsText = Color.rgb(190, 255, 220);
                p.accent = Color.WHITE;
                p.bubbleLight = Color.rgb(190, 230, 255);
                p.bubbleMid = Color.rgb(90, 170, 245);
                p.bubbleDark = Color.rgb(40, 90, 180);
                p.bubbleRim = Color.WHITE;
                break;
            case Themes.RETRO_ARCADE:
                p.glass = Color.argb(96, 42, 28, 74);
                p.glassStroke = Color.argb(200, 80, 220, 255);
                p.border = Color.rgb(255, 220, 80);
                p.label = Color.rgb(255, 220, 80);
                p.values = new int[]{Color.rgb(255, 120, 90), Color.rgb(255, 140, 230),
                        Color.rgb(140, 255, 170), Color.rgb(110, 225, 255)};
                p.divider = Color.argb(200, 255, 220, 80);
                p.fpsText = Color.rgb(140, 255, 170);
                p.accent = Color.rgb(255, 220, 80);
                p.bubbleLight = Color.rgb(255, 170, 235);
                p.bubbleMid = Color.rgb(205, 70, 180);
                p.bubbleDark = Color.rgb(110, 30, 120);
                p.bubbleRim = Color.rgb(255, 220, 80);
                p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
                p.squareCells = true;
                break;
            case Themes.FANTASY_RPG:
                p.glass = Color.argb(92, 34, 52, 38);
                p.glassStroke = Color.argb(170, 212, 175, 55);
                p.border = Color.rgb(212, 175, 55);
                p.label = Color.rgb(240, 228, 190);
                p.values = new int[]{Color.rgb(255, 190, 110), Color.rgb(200, 180, 255),
                        Color.rgb(150, 255, 180), Color.rgb(150, 215, 255)};
                p.divider = Color.argb(180, 212, 175, 55);
                p.fpsText = Color.rgb(170, 255, 205);
                p.accent = Color.rgb(212, 175, 55);
                p.bubbleLight = Color.rgb(170, 235, 190);
                p.bubbleMid = Color.rgb(52, 140, 88);
                p.bubbleDark = Color.rgb(22, 70, 44);
                p.bubbleRim = Color.rgb(212, 175, 55);
                p.typeface = Typeface.create("serif", Typeface.BOLD);
                break;
            case Themes.CYBERPUNK_HUD:
                p.glass = Color.argb(92, 10, 34, 42);
                p.glassStroke = Color.argb(170, 0, 255, 220);
                p.border = Color.rgb(0, 255, 220);
                p.label = Color.rgb(180, 248, 238);
                p.values = new int[]{Color.rgb(255, 210, 60), Color.rgb(255, 90, 200),
                        Color.rgb(90, 255, 170), Color.rgb(80, 220, 255)};
                p.divider = Color.argb(180, 0, 255, 220);
                p.fpsText = Color.rgb(140, 255, 200);
                p.accent = Color.rgb(0, 255, 220);
                p.bubbleLight = Color.rgb(170, 250, 240);
                p.bubbleMid = Color.rgb(20, 150, 160);
                p.bubbleDark = Color.rgb(8, 60, 80);
                p.bubbleRim = Color.rgb(0, 255, 220);
                p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
                break;
            default: // DEFAULT navy/gold, now transparent glass
                p.glass = Color.argb(78, 10, 14, 28);
                p.glassStroke = Color.argb(90, 255, 255, 255);
                p.border = Color.argb(210, 255, 200, 90);
                p.label = Color.rgb(225, 232, 245);
                p.values = new int[]{Color.rgb(255, 190, 120), Color.rgb(220, 190, 255),
                        Color.rgb(150, 255, 190), Color.rgb(150, 220, 255)};
                p.divider = Color.argb(150, 255, 255, 255);
                p.fpsText = Color.rgb(160, 255, 200);
                p.accent = Color.rgb(255, 215, 120);
                p.bubbleLight = Color.rgb(170, 215, 255);
                p.bubbleMid = Color.rgb(70, 140, 235);
                p.bubbleDark = Color.rgb(30, 70, 150);
                p.bubbleRim = Color.WHITE;
                break;
        }
        return p;
    }

    public static int fpsTextColor(int theme) {
        return palette(theme).fpsText;
    }

    /**
     * Background layer for the widget: transparent, glass cells + stats
     * + divider + border. Right section left empty for the game ListView.
     */
    public static Bitmap renderBackground(int theme, Frame f) {
        return render(theme, f, false);
    }

    /** Full preview for MainActivity (includes one game bubble). */
    public static Bitmap renderPreview(int theme, Frame f) {
        return render(theme, f, true);
    }

    private static Bitmap render(int theme, Frame f, boolean includeGame) {
        Palette p = palette(theme);
        Bitmap bmp = Bitmap.createBitmap(BITMAP_W, BITMAP_H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(BITMAP_W / (float) W, BITMAP_H / (float) H);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        drawDecorations(c, paint, theme, p);
        drawCells(c, paint, p, f);
        drawDivider(c, paint, p);
        if (includeGame) drawPreviewGame(c, paint, theme, p, f);
        drawFrame(c, paint, theme, p);
        return bmp;
    }

    // ---- faint theme decorations over transparency ----

    private static void drawDecorations(Canvas c, Paint paint, int theme, Palette p) {
        paint.setStyle(Paint.Style.FILL);
        // Very faint tint wash inside the frame; wallpaper still shows.
        int wash;
        switch (theme) {
            case Themes.LIQUID_GLASS:
                wash = Color.argb(26, 255, 255, 255);
                break;
            case Themes.RETRO_ARCADE:
                wash = Color.argb(30, 60, 30, 100);
                break;
            case Themes.FANTASY_RPG:
                wash = Color.argb(30, 30, 70, 44);
                break;
            case Themes.CYBERPUNK_HUD:
                wash = Color.argb(30, 0, 80, 80);
                break;
            default:
                wash = Color.argb(26, 255, 255, 255);
                break;
        }
        paint.setColor(wash);
        if (theme == Themes.CYBERPUNK_HUD) {
            c.drawPath(cutCornerPath(14, 14, W - 14, H - 14, 44), paint);
        } else if (theme == Themes.RETRO_ARCADE) {
            c.drawRect(14, 14, W - 14, H - 14, paint);
        } else {
            c.drawRoundRect(new RectF(14, 14, W - 14, H - 14), 46, 46, paint);
        }

        if (theme == Themes.LIQUID_GLASS) {
            // top sheen
            paint.setColor(Color.argb(30, 255, 255, 255));
            c.drawRoundRect(new RectF(14, 14, W - 14, 140), 46, 46, paint);
        } else if (theme == Themes.RETRO_ARCADE) {
            paint.setStrokeWidth(1f);
            for (int x = 14; x < W - 14; x += 34) {
                paint.setColor(Color.argb(34, 255, 80, 180));
                c.drawLine(x, 14, x, H - 14, paint);
            }
            for (int y = 14; y < H - 14; y += 34) {
                paint.setColor(Color.argb(34, 80, 220, 255));
                c.drawLine(14, y, W - 14, y, paint);
            }
        } else if (theme == Themes.CYBERPUNK_HUD) {
            paint.setStrokeWidth(1f);
            paint.setColor(Color.argb(28, 0, 255, 220));
            for (int x = 14; x < W - 14; x += 56) c.drawLine(x, 14, x, H - 14, paint);
            for (int y = 14; y < H - 14; y += 56) c.drawLine(14, y, W - 14, y, paint);
        } else if (theme == Themes.FANTASY_RPG) {
            Random rnd = new Random(42L); // deterministic sparkles
            paint.setColor(Color.argb(150, 255, 230, 160));
            for (int i = 0; i < 70; i++) {
                float x = 20 + rnd.nextFloat() * (W - 40);
                float y = 20 + rnd.nextFloat() * (H - 40);
                float r = 1f + rnd.nextFloat() * 2.2f;
                c.drawCircle(x, y, r, paint);
            }
        }
    }

    private static void drawFrame(Canvas c, Paint paint, int theme, Palette p) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(p.border);
        if (theme == Themes.RETRO_ARCADE) {
            paint.setStrokeWidth(5f);
            c.drawRect(17, 17, W - 17, H - 17, paint);
            paint.setColor(Color.argb(200, 255, 80, 180));
            paint.setStrokeWidth(2f);
            c.drawRect(29, 29, W - 29, H - 29, paint);
        } else if (theme == Themes.CYBERPUNK_HUD) {
            paint.setStrokeWidth(3f);
            c.drawPath(cutCornerPath(14, 14, W - 14, H - 14, 44), paint);
        } else if (theme == Themes.FANTASY_RPG) {
            paint.setStrokeWidth(3f);
            c.drawRoundRect(new RectF(16, 16, W - 16, H - 16), 36, 36, paint);
            paint.setColor(Color.argb(130, 212, 175, 55));
            paint.setStrokeWidth(2f);
            c.drawRoundRect(new RectF(29, 29, W - 29, H - 29), 28, 28, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(p.border);
            float[][] corners = {{48, 48}, {W - 48, 48}, {48, H - 48}, {W - 48, H - 48}};
            for (float[] xy : corners) {
                Path diamond = new Path();
                diamond.moveTo(xy[0], xy[1] - 14);
                diamond.lineTo(xy[0] + 11, xy[1]);
                diamond.lineTo(xy[0], xy[1] + 14);
                diamond.lineTo(xy[0] - 11, xy[1]);
                diamond.close();
                c.drawPath(diamond, paint);
            }
        } else {
            paint.setStrokeWidth(2.5f);
            c.drawRoundRect(new RectF(15, 15, W - 15, H - 15), 46, 46, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private static Path cutCornerPath(float l, float t, float r, float b, float cut) {
        Path path = new Path();
        path.moveTo(l + cut, t);
        path.lineTo(r - cut, t);
        path.lineTo(r, t + cut);
        path.lineTo(r, b - cut);
        path.lineTo(r - cut, b);
        path.lineTo(l + cut, b);
        path.lineTo(l, b - cut);
        path.lineTo(l, t + cut);
        path.close();
        return path;
    }

    // ---- left 2x2 stat cells ----

    private static void drawCells(Canvas c, Paint paint, Palette p, Frame f) {
        String[] labels = {"CPU TEMP", "UPLOAD", "BATTERY TEMP", "DOWNLOAD"};
        String[] values = {f.cpuTemp, f.upload, f.batteryTemp, f.download};
        float[][] pos = {{44, 44}, {364, 44}, {44, 262}, {364, 262}};
        float cw = 304f;
        float ch = 200f;

        for (int i = 0; i < 4; i++) {
            float x = pos[i][0];
            float y = pos[i][1];
            RectF cell = new RectF(x, y, x + cw, y + ch);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(p.glass);
            if (p.squareCells) {
                c.drawRect(cell, paint);
            } else {
                c.drawRoundRect(cell, 30, 30, paint);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(p.glassStroke);
            paint.setStrokeWidth(p.squareCells ? 4f : 2f);
            if (p.squareCells) {
                c.drawRect(cell, paint);
                paint.setStrokeWidth(2f);
                c.drawRect(new RectF(x + 8, y + 8, x + cw - 8, y + ch - 8), paint);
            } else {
                c.drawRoundRect(cell, 30, 30, paint);
            }
            paint.setStyle(Paint.Style.FILL);

            // Text shadow keeps values readable on bright wallpapers.
            paint.setShadowLayer(6f, 0f, 2f, Color.argb(170, 0, 0, 0));
            paint.setTypeface(p.typeface);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(p.label);
            paint.setTextSize(25f);
            c.drawText(labels[i], x + 26, y + 52, paint);

            paint.setColor(p.values[i]);
            float size = 56f;
            paint.setTextSize(size);
            while (paint.measureText(values[i]) > cw - 48 && size > 30f) {
                size -= 4f;
                paint.setTextSize(size);
            }
            c.drawText(values[i], x + 26, y + 128, paint);
            paint.clearShadowLayer();

            // level bar under the value
            float frac = levelFraction(i, values[i]);
            paint.setColor(Color.argb(70, 255, 255, 255));
            c.drawRoundRect(new RectF(x + 26, y + ch - 34, x + cw - 26, y + ch - 24),
                    5, 5, paint);
            paint.setColor(p.values[i]);
            c.drawRoundRect(new RectF(x + 26, y + ch - 34,
                    x + 26 + (cw - 52) * frac, y + ch - 24), 5, 5, paint);
        }
    }

    /** Rough 0..1 fill for the cell level bar, parsed from the value text. */
    private static float levelFraction(int cell, String value) {
        try {
            String num = value.replaceAll("[^0-9.]", "");
            if (num.isEmpty()) return 0.1f;
            float v = Float.parseFloat(num);
            float frac;
            if (cell == 0 || cell == 2) {          // temperatures, ~0-90C
                frac = v / 90f;
            } else {                                 // speeds, log-ish to 100 Mbps
                if (value.contains("Kbps")) v = v / 1000f;
                frac = (float) (Math.log10(1 + v) / 2.0);
            }
            if (frac < 0.04f) frac = 0.04f;
            if (frac > 1f) frac = 1f;
            return frac;
        } catch (Exception e) {
            return 0.1f;
        }
    }

    private static void drawDivider(Canvas c, Paint paint, Palette p) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(p.divider);
        c.drawRect(692, 48, 695, H - 48, paint);
    }

    // ---- 3D glossy bubble (game list rows + preview) ----

    /**
     * One 3D bubble bitmap: radial-gradient sphere, gloss highlight,
     * drop shadow, light rim. The app icon is fitted WHOLE inside with
     * padding at its original aspect ratio — never stretched, cropped
     * or zoomed (thao's v2 complaint).
     */
    public static Bitmap renderBubble(int theme, Bitmap icon) {
        Palette p = palette(theme);
        int size = 360;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = size / 2f;
        float cy = size / 2f - 8f;
        float r = size / 2f - 26f;

        // drop shadow
        paint.setColor(Color.argb(140, 0, 0, 0));
        paint.setMaskFilter(new BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL));
        c.drawOval(new RectF(cx - r + 14, cy + r - 30, cx + r - 14, cy + r + 24), paint);
        paint.setMaskFilter(null);

        // sphere body: light from top-left
        paint.setShader(new RadialGradient(
                cx - r * 0.38f, cy - r * 0.42f, r * 1.75f,
                new int[]{p.bubbleLight, p.bubbleMid, p.bubbleDark},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, paint);
        paint.setShader(null);

        // icon fitted whole, aspect preserved, padded inside the sphere
        if (icon != null && icon.getWidth() > 0 && icon.getHeight() > 0) {
            float box = r * 1.18f; // max icon width/height
            float scale = Math.min(box / icon.getWidth(), box / icon.getHeight());
            float dw = icon.getWidth() * scale;
            float dh = icon.getHeight() * scale;
            RectF dst = new RectF(cx - dw / 2f, cy - dh / 2f - 6f,
                    cx + dw / 2f, cy + dh / 2f - 6f);
            c.save();
            Path clip = new Path();
            float corner = Math.min(dw, dh) * 0.18f;
            clip.addRoundRect(dst, corner, corner, Path.Direction.CW);
            c.clipPath(clip);
            paint.setFilterBitmap(true);
            c.drawBitmap(icon, null, dst, paint);
            c.restore();
        } else {
            paint.setColor(Color.WHITE);
            paint.setTypeface(p.typeface);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(120f);
            c.drawText("?", cx, cy + 42, paint);
        }

        // gloss highlight, top-left
        paint.setColor(Color.argb(96, 255, 255, 255));
        paint.setMaskFilter(new BlurMaskFilter(16f, BlurMaskFilter.Blur.NORMAL));
        c.drawOval(new RectF(cx - r + 30, cy - r + 20, cx + 36, cy - 52), paint);
        paint.setMaskFilter(null);

        // rim + bottom accent arc
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(p.bubbleRim);
        paint.setStrokeWidth(4f);
        c.drawCircle(cx, cy, r, paint);
        paint.setColor(p.accent);
        paint.setStrokeWidth(6f);
        c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), 25f, 130f, false, paint);
        paint.setStyle(Paint.Style.FILL);
        return bmp;
    }

    /** Preview-only right section: bubble + name + small plain FPS. */
    private static void drawPreviewGame(Canvas c, Paint paint, int theme,
                                        Palette p, Frame f) {
        float cx = 886f;
        float cy = 216f;
        float r = 126f;
        Bitmap bubble = renderBubble(theme, f.icon);
        c.drawBitmap(bubble, null,
                new RectF(cx - r - 24, cy - r - 24, cx + r + 24, cy + r + 24), paint);

        boolean hasGames = f.games != null && !f.games.isEmpty();
        String name = hasGames ? f.games.get(0).name : "No games found";
        String fps = hasGames ? (f.games.get(0).fps + " FPS") : "-- FPS";

        paint.setShadowLayer(6f, 0f, 2f, Color.argb(180, 0, 0, 0));
        paint.setTypeface(p.typeface);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(Color.WHITE);
        float nameSize = 30f;
        paint.setTextSize(nameSize);
        while (paint.measureText(name) > 330f && nameSize > 18f) {
            nameSize -= 2f;
            paint.setTextSize(nameSize);
        }
        c.drawText(name, cx, cy + r + 44, paint);

        // small plain FPS text, no badge box
        paint.setColor(p.fpsText);
        paint.setTextSize(25f);
        c.drawText(fps, cx, cy + r + 82, paint);
        paint.clearShadowLayer();
    }
}
