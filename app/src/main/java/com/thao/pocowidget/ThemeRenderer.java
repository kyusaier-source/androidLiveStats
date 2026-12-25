package com.thao.pocowidget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.List;
import java.util.Random;

/**
 * Renders the ENTIRE widget (background, cards, text, game bubble, FPS
 * badge, dots, arrows) into one Bitmap per tick.
 *
 * Why full-bitmap instead of RemoteViews text overlay: themes need
 * gradients, grids, sparkles, cut corners and frosted glass, which
 * RemoteViews drawables cannot express per-theme without 5x layout sets.
 * One Canvas render (900x405 bitmap) each second is cheap and pixel-exact.
 * Tap zones stay as transparent RemoteViews overlays on top
 * (see widget_layout.xml), so next/prev/launch keep working.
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
        public List<GameCatalog.Game> games;
        public int index = 0;
        public Bitmap icon;      // current game, circular
        public Bitmap prevIcon;  // peek top, may be null
        public Bitmap nextIcon;  // peek bottom, may be null
    }

    private static final class Palette {
        int bg;
        int card;
        int cardStroke;
        int border;
        int label;
        int[] values; // cpu, upload, battery, download
        int divider;
        int fpsBg;
        int fpsText;
        int accent;   // dots / arrows
        int bubbleRing;
        Typeface typeface;
        boolean squareCells;
    }

    private static Palette palette(int theme) {
        Palette p = new Palette();
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
        switch (theme) {
            case Themes.LIQUID_GLASS:
                p.bg = Color.rgb(90, 140, 205);
                p.card = Color.argb(70, 255, 255, 255);
                p.cardStroke = Color.argb(170, 255, 255, 255);
                p.border = Color.argb(220, 255, 255, 255);
                p.label = Color.rgb(245, 250, 255);
                p.values = new int[]{Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE};
                p.divider = Color.argb(180, 255, 255, 255);
                p.fpsBg = Color.argb(90, 255, 255, 255);
                p.fpsText = Color.WHITE;
                p.accent = Color.WHITE;
                p.bubbleRing = Color.WHITE;
                break;
            case Themes.RETRO_ARCADE:
                p.bg = Color.rgb(30, 20, 54);
                p.card = Color.rgb(42, 28, 74);
                p.cardStroke = Color.rgb(80, 220, 255);
                p.border = Color.rgb(255, 220, 80);
                p.label = Color.rgb(255, 220, 80);
                p.values = new int[]{Color.rgb(255, 120, 90), Color.rgb(255, 140, 230),
                        Color.rgb(140, 255, 170), Color.rgb(110, 225, 255)};
                p.divider = Color.rgb(255, 220, 80);
                p.fpsBg = Color.rgb(40, 20, 70);
                p.fpsText = Color.rgb(140, 255, 170);
                p.accent = Color.rgb(255, 220, 80);
                p.bubbleRing = Color.rgb(255, 220, 80);
                p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
                p.squareCells = true;
                break;
            case Themes.FANTASY_RPG:
                p.bg = Color.rgb(24, 38, 28);
                p.card = Color.rgb(46, 58, 44);
                p.cardStroke = Color.argb(170, 212, 175, 55);
                p.border = Color.rgb(212, 175, 55);
                p.label = Color.rgb(232, 220, 180);
                p.values = new int[]{Color.rgb(255, 190, 110), Color.rgb(200, 180, 255),
                        Color.rgb(150, 255, 180), Color.rgb(150, 215, 255)};
                p.divider = Color.argb(180, 212, 175, 55);
                p.fpsBg = Color.rgb(34, 64, 42);
                p.fpsText = Color.rgb(170, 255, 205);
                p.accent = Color.rgb(212, 175, 55);
                p.bubbleRing = Color.rgb(212, 175, 55);
                p.typeface = Typeface.create("serif", Typeface.BOLD);
                break;
            case Themes.CYBERPUNK_HUD:
                p.bg = Color.rgb(12, 22, 28);
                p.card = Color.rgb(16, 34, 42);
                p.cardStroke = Color.argb(150, 0, 255, 220);
                p.border = Color.rgb(0, 255, 220);
                p.label = Color.rgb(160, 240, 230);
                p.values = new int[]{Color.rgb(255, 210, 60), Color.rgb(255, 90, 200),
                        Color.rgb(90, 255, 170), Color.rgb(80, 220, 255)};
                p.divider = Color.argb(170, 0, 255, 220);
                p.fpsBg = Color.rgb(10, 50, 44);
                p.fpsText = Color.rgb(140, 255, 200);
                p.accent = Color.rgb(0, 255, 220);
                p.bubbleRing = Color.rgb(0, 255, 220);
                p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
                break;
            default: // DEFAULT navy/gold (original design)
                p.bg = Color.rgb(20, 24, 38);
                p.card = Color.rgb(30, 36, 56);
                p.cardStroke = Color.argb(60, 255, 255, 255);
                p.border = Color.rgb(255, 190, 70);
                p.label = Color.rgb(170, 182, 205);
                p.values = new int[]{Color.rgb(255, 170, 90), Color.rgb(190, 160, 255),
                        Color.rgb(120, 255, 170), Color.rgb(120, 200, 255)};
                p.divider = Color.argb(170, 255, 190, 70);
                p.fpsBg = Color.rgb(24, 64, 44);
                p.fpsText = Color.rgb(140, 255, 185);
                p.accent = Color.rgb(255, 210, 110);
                p.bubbleRing = Color.WHITE;
                break;
        }
        return p;
    }

    public static Bitmap render(int theme, Frame f) {
        Palette p = palette(theme);
        Bitmap bmp = Bitmap.createBitmap(BITMAP_W, BITMAP_H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(BITMAP_W / (float) W, BITMAP_H / (float) H);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        drawBackground(c, paint, theme, p);
        drawCells(c, paint, p, f);
        drawDivider(c, paint, p);
        drawGameSection(c, paint, p, f);
        drawFrame(c, paint, theme, p);
        return bmp;
    }

    // ---- background + theme decorations ----

    private static void drawBackground(Canvas c, Paint paint, int theme, Palette p) {
        paint.setStyle(Paint.Style.FILL);
        if (theme == Themes.LIQUID_GLASS) {
            paint.setShader(new LinearGradient(0, 0, W, H,
                    Color.rgb(80, 150, 220), Color.rgb(235, 150, 200),
                    Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, paint);
            paint.setShader(null);
            // soft colour blobs under the frosted glass
            int[][] blobs = {{180, 90, 200, Color.argb(110, 120, 220, 255)},
                    {880, 420, 230, Color.argb(100, 255, 160, 220)},
                    {620, 70, 160, Color.argb(90, 160, 255, 210)},
                    {120, 430, 170, Color.argb(90, 255, 210, 160)}};
            for (int[] b : blobs) {
                paint.setShader(new RadialGradient(b[0], b[1], b[2],
                        b[3], Color.TRANSPARENT, Shader.TileMode.CLAMP));
                c.drawCircle(b[0], b[1], b[2], paint);
            }
            paint.setShader(null);
            // frosted sheet + top sheen
            paint.setColor(Color.argb(46, 255, 255, 255));
            c.drawRoundRect(new RectF(14, 14, W - 14, H - 14), 46, 46, paint);
            paint.setColor(Color.argb(34, 255, 255, 255));
            c.drawRoundRect(new RectF(14, 14, W - 14, 140), 46, 46, paint);
            return;
        }

        paint.setColor(p.bg);
        if (theme == Themes.CYBERPUNK_HUD) {
            c.drawPath(cutCornerPath(14, 14, W - 14, H - 14, 44), paint);
        } else if (theme == Themes.RETRO_ARCADE) {
            c.drawRect(14, 14, W - 14, H - 14, paint);
        } else {
            c.drawRoundRect(new RectF(14, 14, W - 14, H - 14), 44, 44, paint);
        }

        if (theme == Themes.RETRO_ARCADE) {
            paint.setStrokeWidth(1f);
            for (int x = 14; x < W - 14; x += 34) {
                paint.setColor(Color.argb(40, 255, 80, 180));
                c.drawLine(x, 14, x, H - 14, paint);
            }
            for (int y = 14; y < H - 14; y += 34) {
                paint.setColor(Color.argb(40, 80, 220, 255));
                c.drawLine(14, y, W - 14, y, paint);
            }
        } else if (theme == Themes.CYBERPUNK_HUD) {
            paint.setStrokeWidth(1f);
            paint.setColor(Color.argb(30, 0, 255, 220));
            for (int x = 14; x < W - 14; x += 56) c.drawLine(x, 14, x, H - 14, paint);
            for (int y = 14; y < H - 14; y += 56) c.drawLine(14, y, W - 14, y, paint);
        } else if (theme == Themes.FANTASY_RPG) {
            Random rnd = new Random(42L); // deterministic sparkles
            paint.setColor(Color.argb(160, 255, 230, 160));
            for (int i = 0; i < 90; i++) {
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
            paint.setStrokeWidth(6f);
            c.drawRect(17, 17, W - 17, H - 17, paint);
            paint.setColor(Color.rgb(255, 80, 180));
            paint.setStrokeWidth(3f);
            c.drawRect(30, 30, W - 30, H - 30, paint);
        } else if (theme == Themes.CYBERPUNK_HUD) {
            paint.setStrokeWidth(3f);
            c.drawPath(cutCornerPath(14, 14, W - 14, H - 14, 44), paint);
        } else if (theme == Themes.FANTASY_RPG) {
            paint.setStrokeWidth(4f);
            c.drawRoundRect(new RectF(16, 16, W - 16, H - 16), 36, 36, paint);
            paint.setColor(Color.argb(150, 212, 175, 55));
            paint.setStrokeWidth(2f);
            c.drawRoundRect(new RectF(30, 30, W - 30, H - 30), 28, 28, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(p.border);
            float[][] corners = {{48, 48}, {W - 48, 48}, {48, H - 48}, {W - 48, H - 48}};
            for (float[] xy : corners) {
                Path diamond = new Path();
                diamond.moveTo(xy[0], xy[1] - 16);
                diamond.lineTo(xy[0] + 12, xy[1]);
                diamond.lineTo(xy[0], xy[1] + 16);
                diamond.lineTo(xy[0] - 12, xy[1]);
                diamond.close();
                c.drawPath(diamond, paint);
            }
        } else {
            paint.setStrokeWidth(3f);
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
            paint.setColor(p.card);
            if (p.squareCells) {
                c.drawRect(cell, paint);
            } else {
                c.drawRoundRect(cell, 30, 30, paint);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(p.cardStroke);
            paint.setStrokeWidth(p.squareCells ? 4f : 2f);
            if (p.squareCells) {
                c.drawRect(cell, paint);
                paint.setStrokeWidth(2f);
                c.drawRect(new RectF(x + 8, y + 8, x + cw - 8, y + ch - 8), paint);
            } else {
                c.drawRoundRect(cell, 30, 30, paint);
            }
            paint.setStyle(Paint.Style.FILL);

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

            // level bar under the value
            float frac = levelFraction(i, values[i]);
            paint.setColor(Color.argb(50, 255, 255, 255));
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

    // ---- right game bubble section ----

    private static void drawGameSection(Canvas c, Paint paint, Palette p, Frame f) {
        float cx = 872f;
        float cy = 228f;
        float r = 126f;

        boolean hasGames = f.games != null && !f.games.isEmpty();
        GameCatalog.Game game = hasGames ? f.games.get(f.index) : null;

        // peek bubbles (previous above, next below) - vertical slide hint
        drawPeek(c, paint, p, cx, 34f, f.prevIcon);
        drawPeek(c, paint, p, cx, H - 34f, f.nextIcon);

        // glow
        paint.setShader(new RadialGradient(cx, cy, r + 34,
                Color.argb(70, 120, 180, 255), Color.TRANSPARENT,
                Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r + 34, paint);
        paint.setShader(null);

        // bubble body: real icon, or placeholder
        if (f.icon != null) {
            c.drawBitmap(f.icon, null,
                    new RectF(cx - r, cy - r, cx + r, cy + r), paint);
        } else {
            paint.setColor(Color.argb(160, 70, 90, 140));
            c.drawCircle(cx, cy, r, paint);
            paint.setColor(Color.WHITE);
            paint.setTypeface(p.typeface);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(84f);
            c.drawText("?", cx, cy + 30, paint);
        }
        // gloss highlight
        paint.setColor(Color.argb(52, 255, 255, 255));
        c.drawOval(new RectF(cx - r + 22, cy - r + 16, cx + r - 48, cy - 36), paint);
        // ring
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(p.bubbleRing);
        paint.setStrokeWidth(4f);
        c.drawCircle(cx, cy, r, paint);
        paint.setStyle(Paint.Style.FILL);

        // game name pill across bubble bottom
        String name = game != null ? game.name : "No games found";
        paint.setTypeface(p.typeface);
        paint.setTextAlign(Paint.Align.CENTER);
        float nameSize = 30f;
        paint.setTextSize(nameSize);
        while (paint.measureText(name) > 2 * r - 36 && nameSize > 18f) {
            nameSize -= 2f;
            paint.setTextSize(nameSize);
        }
        float nameW = paint.measureText(name);
        paint.setColor(Color.argb(165, 8, 10, 18));
        c.drawRoundRect(new RectF(cx - nameW / 2 - 16, cy + r - 58,
                cx + nameW / 2 + 16, cy + r - 12), 20, 20, paint);
        paint.setColor(Color.WHITE);
        c.drawText(name, cx, cy + r - 24, paint);

        // FPS badge bottom-left of right section
        String fps = game != null ? ("● " + game.fps + " FPS") : "-- FPS";
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(33f);
        float fpsW = paint.measureText(fps) + 44;
        RectF badge = new RectF(716, H - 92, 716 + fpsW, H - 36);
        paint.setColor(p.fpsBg);
        if (p.squareCells) {
            c.drawRect(badge, paint);
        } else {
            c.drawRoundRect(badge, 22, 22, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(p.fpsText);
        paint.setStrokeWidth(2f);
        if (p.squareCells) {
            c.drawRect(badge, paint);
        } else {
            c.drawRoundRect(badge, 22, 22, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(p.fpsText);
        c.drawText(fps, badge.centerX(), badge.centerY() + 12, paint);

        // vertical dots + up/down arrows on the far right
        int count = hasGames ? f.games.size() : 1;
        float dotsX = 1030f;
        float dotsTop = cy - (count - 1) * 17f;
        for (int i = 0; i < count; i++) {
            boolean active = hasGames && i == f.index;
            paint.setColor(active ? p.accent : Color.argb(140, 150, 160, 185));
            c.drawCircle(dotsX, dotsTop + i * 34f, active ? 9f : 7f, paint);
        }
        drawTriangle(c, paint, p.accent, dotsX, 108f, true);
        drawTriangle(c, paint, p.accent, dotsX, H - 108f, false);
    }

    private static void drawPeek(Canvas c, Paint paint, Palette p,
                                 float cx, float cy, Bitmap icon) {
        float r = 52f;
        if (icon != null) {
            paint.setAlpha(110);
            c.drawBitmap(icon, null, new RectF(cx - r, cy - r, cx + r, cy + r), paint);
            paint.setAlpha(255);
        } else {
            paint.setColor(Color.argb(70, 160, 175, 205));
            c.drawCircle(cx, cy, r, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.argb(110, 255, 255, 255));
        paint.setStrokeWidth(2f);
        c.drawCircle(cx, cy, r, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static void drawTriangle(Canvas c, Paint paint, int color,
                                     float cx, float cy, boolean up) {
        paint.setColor(color);
        Path tri = new Path();
        if (up) {
            tri.moveTo(cx, cy - 16);
            tri.lineTo(cx + 18, cy + 12);
            tri.lineTo(cx - 18, cy + 12);
        } else {
            tri.moveTo(cx, cy + 16);
            tri.lineTo(cx + 18, cy - 12);
            tri.lineTo(cx - 18, cy - 12);
        }
        tri.close();
        c.drawPath(tri, paint);
    }
}
