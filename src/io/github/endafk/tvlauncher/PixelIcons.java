package io.github.endafk.tvlauncher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Canvas-drawn Pixel/Material glyphs, so no icon font or image assets are needed. */
final class PixelIcons {
    static final int GEAR = 0;
    static final int BLUETOOTH = 1;
    static final int WIFI = 2;

    static void draw(Canvas canvas, int glyph, float cx, float cy, float r, int color, int bg) {
        switch (glyph) {
            case GEAR:
                gear(canvas, cx, cy, r, color, bg);
                break;
            case BLUETOOTH:
                bluetooth(canvas, cx, cy, r, color);
                break;
            case WIFI:
                wifi(canvas, cx, cy, r, color);
                break;
            default:
                break;
        }
    }

    private static Paint stroke(float width, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        return p;
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    private static void gear(Canvas c, float cx, float cy, float r, int color, int bg) {
        Paint p = fill(color);
        Paint hole = fill(bg);
        c.save();
        c.translate(cx, cy);
        float toothW = r * 0.30f;
        float toothH = r * 0.38f;
        RectF tooth = new RectF(-toothW / 2f, -r, toothW / 2f, -r + toothH);
        for (int i = 0; i < 8; i++) {
            c.save();
            c.rotate(i * 45f);
            c.drawRoundRect(tooth, toothW * 0.22f, toothW * 0.22f, p);
            c.restore();
        }
        Paint ring = stroke(r * 0.44f, color);
        c.drawCircle(0, 0, r * 0.55f, ring);
        c.drawCircle(0, 0, r * 0.14f, hole);
        c.restore();
    }

    private static void bluetooth(Canvas c, float cx, float cy, float r, int color) {
        Path path = new Path();
        path.moveTo(cx, cy - r * 0.92f);
        path.lineTo(cx + r * 0.58f, cy - r * 0.46f);
        path.lineTo(cx - r * 0.58f, cy + r * 0.46f);
        path.lineTo(cx, cy + r * 0.92f);
        path.lineTo(cx, cy - r * 0.92f);
        path.lineTo(cx - r * 0.58f, cy - r * 0.46f);
        path.lineTo(cx + r * 0.58f, cy + r * 0.46f);
        c.drawPath(path, stroke(r * 0.15f, color));
    }

    private static void wifi(Canvas c, float cx, float cy, float r, int color) {
        Paint p = stroke(r * 0.15f, color);
        RectF rect = new RectF();
        for (int i = 1; i <= 3; i++) {
            float radius = r * 0.32f * i;
            rect.set(cx - radius, cy + r * 0.42f - radius, cx + radius, cy + r * 0.42f + radius);
            c.drawArc(rect, 225f, 90f, false, p);
        }
        c.drawCircle(cx, cy + r * 0.55f, r * 0.12f, fill(color));
    }

    static void play(Canvas c, float cx, float cy, float r, int color) {
        Path p = new Path();
        p.moveTo(cx - r * 0.35f, cy - r * 0.55f);
        p.lineTo(cx + r * 0.62f, cy);
        p.lineTo(cx - r * 0.35f, cy + r * 0.55f);
        p.close();
        c.drawPath(p, fill(color));
    }

    /** Draws a WMO weather code glyph inside a square of the given size. */
    static void weather(Canvas c, int code, float cx, float cy, float size, int color, int accent) {
        float r = size * 0.5f;
        if (code == 0) {
            sun(c, cx, cy, r * 0.92f, accent, color);
        } else if (code == 1 || code == 2) {
            sun(c, cx + r * 0.30f, cy - r * 0.34f, r * 0.62f, accent, color);
            cloud(c, cx - r * 0.10f, cy + r * 0.16f, r * 0.92f, color);
        } else if (code == 3) {
            cloud(c, cx, cy - r * 0.20f, r * 0.92f, color);
            cloud(c, cx + r * 0.20f, cy + r * 0.24f, r * 0.78f, accent);
        } else if (code == 45 || code == 48) {
            cloud(c, cx, cy - r * 0.24f, r * 0.92f, color);
            Paint p = stroke(r * 0.11f, accent);
            for (int i = -1; i <= 1; i++) {
                float y = cy + r * 0.34f + i * r * 0.22f;
                c.drawLine(cx - r * 0.55f, y, cx + r * 0.55f, y, p);
            }
        } else if (code >= 71 && code <= 77 || code == 85 || code == 86) {
            cloud(c, cx, cy - r * 0.26f, r * 0.92f, color);
            Paint p = fill(accent);
            for (int i = -1; i <= 1; i++) {
                c.drawCircle(cx + i * r * 0.36f, cy + r * 0.40f, r * 0.09f, p);
                c.drawCircle(cx + i * r * 0.36f, cy + r * 0.72f, r * 0.07f, p);
            }
        } else if (code >= 95) {
            cloud(c, cx, cy - r * 0.26f, r * 0.92f, color);
            Path bolt = new Path();
            bolt.moveTo(cx + r * 0.06f, cy + r * 0.18f);
            bolt.lineTo(cx - r * 0.24f, cy + r * 0.60f);
            bolt.lineTo(cx + r * 0.02f, cy + r * 0.60f);
            bolt.lineTo(cx - r * 0.10f, cy + r * 0.94f);
            bolt.lineTo(cx + r * 0.30f, cy + r * 0.48f);
            bolt.lineTo(cx + r * 0.04f, cy + r * 0.48f);
            bolt.close();
            c.drawPath(bolt, fill(accent));
        } else {
            cloud(c, cx, cy - r * 0.26f, r * 0.92f, color);
            Paint p = stroke(r * 0.10f, accent);
            for (int i = -1; i <= 1; i++) {
                float x = cx + i * r * 0.36f;
                c.drawLine(x, cy + r * 0.34f, x - r * 0.12f, cy + r * 0.74f, p);
            }
        }
    }

    private static void sun(Canvas c, float cx, float cy, float r, int accent, int rayColor) {
        c.drawCircle(cx, cy, r * 0.52f, fill(accent));
        Paint p = stroke(r * 0.14f, rayColor);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45);
            float x1 = cx + (float) Math.cos(a) * r * 0.68f;
            float y1 = cy + (float) Math.sin(a) * r * 0.68f;
            float x2 = cx + (float) Math.cos(a) * r * 0.96f;
            float y2 = cy + (float) Math.sin(a) * r * 0.96f;
            c.drawLine(x1, y1, x2, y2, p);
        }
    }

    private static void cloud(Canvas c, float cx, float cy, float size, int color) {
        Paint p = fill(color);
        float r = size * 0.5f;
        c.drawCircle(cx - r * 0.38f, cy + r * 0.10f, r * 0.30f, p);
        c.drawCircle(cx + r * 0.02f, cy - r * 0.10f, r * 0.42f, p);
        c.drawCircle(cx + r * 0.42f, cy + r * 0.12f, r * 0.26f, p);
        RectF base = new RectF(cx - r * 0.62f, cy + r * 0.02f, cx + r * 0.62f, cy + r * 0.38f);
        c.drawRoundRect(base, r * 0.18f, r * 0.18f, p);
    }

    private PixelIcons() {
    }
}
