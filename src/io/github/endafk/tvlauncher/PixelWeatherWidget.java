package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

/**
 * A Pixel Weather-style forecast widget: condition-tinted gradient card, city
 * and condition, feels-like and high/low, a large temperature, and a compact
 * three-hour strip. Drawn with Canvas for the 1 GB TV.
 */
public class PixelWeatherWidget extends View {
    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private Weather.Info info;
    private boolean unavailable;

    public PixelWeatherWidget(Context context) {
        super(context);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Md.dpf(context, 1));
        border.setColor(Md.withAlpha(Md.ON_SURFACE, 0.10f));
        strip.setColor(Md.withAlpha(Md.ON_SURFACE, 0.10f));
        focusPaint.setStyle(Paint.Style.STROKE);
        focusPaint.setStrokeWidth(Md.dpf(context, 3));
        focusPaint.setColor(Md.PRIMARY);
    }

    private void drawFocus(Canvas canvas, int w, int h) {
        if (!isFocused()) {
            return;
        }
        float inset = Md.dpf(getContext(), 2);
        rect.set(inset, inset, w - inset, h - inset);
        canvas.drawRoundRect(rect, Md.RADIUS_L, Md.RADIUS_L, focusPaint);
    }

    public void setInfo(Weather.Info value) {
        info = value;
        unavailable = false;
        invalidate();
    }

    public void setUnavailable() {
        info = null;
        unavailable = true;
        invalidate();
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float radius = Md.RADIUS_L;
        int code = info == null ? 3 : info.code;
        int[] gradient = gradient(code);
        bg.setShader(new LinearGradient(0, 0, w * 0.35f, h, gradient[0], gradient[1],
                Shader.TileMode.CLAMP));
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, radius, radius, bg);
        bg.setShader(null);
        canvas.drawRoundRect(rect, radius, radius, border);

        float pad = Md.dpf(getContext(), 24);
        if (info == null) {
            text.setTypeface(Md.MEDIUM);
            text.setTextSize(sp(17));
            text.setTextAlign(Paint.Align.LEFT);
            text.setColor(Md.ON_SURFACE);
            canvas.drawText("Weather", pad, pad + sp(20), text);
            text.setTypeface(Md.REGULAR);
            text.setTextSize(sp(15));
            text.setColor(Md.ON_SURFACE_VARIANT);
            canvas.drawText(unavailable ? "Unavailable" : "Loading…", pad, pad + sp(48), text);
            drawFocus(canvas, w, h);
            return;
        }

        int accent = accent(code);
        float illustration = Md.dpf(getContext(), 66);
        PixelIcons.weather(canvas, code, w - pad - illustration / 2f,
                pad + illustration / 2f, illustration, Md.ON_SURFACE, accent);

        text.setTypeface(Md.MEDIUM);
        text.setTextSize(sp(17));
        text.setTextAlign(Paint.Align.LEFT);
        text.setColor(Md.ON_SURFACE);
        canvas.drawText(info.city, pad, pad + sp(21), text);

        text.setTypeface(Md.REGULAR);
        text.setTextSize(sp(14));
        text.setColor(Md.withAlpha(Md.ON_SURFACE, 0.82f));
        canvas.drawText(info.description, pad, pad + sp(45), text);

        text.setTextSize(sp(13));
        text.setColor(Md.withAlpha(Md.ON_SURFACE, 0.66f));
        canvas.drawText("Feels like " + Math.round(info.feelsLikeC) + "°",
                pad, pad + sp(68), text);
        if (!Double.isNaN(info.highC) && !Double.isNaN(info.lowC)) {
            canvas.drawText("H:" + Math.round(info.highC) + "°   L:" + Math.round(info.lowC) + "°",
                    pad, pad + sp(88), text);
        }

        text.setTypeface(Md.LIGHT);
        text.setTextSize(sp(58));
        text.setTextAlign(Paint.Align.RIGHT);
        text.setColor(Md.ON_SURFACE);
        canvas.drawText(Math.round(info.tempC) + "°", w - pad, h - sp(96), text);

        int count = info.hours.length;
        if (count > 0) {
            float stripH = Md.dpf(getContext(), 64);
            float left = Md.dpf(getContext(), 16);
            float top = h - pad - stripH;
            rect.set(left, top, w - left, top + stripH);
            canvas.drawRoundRect(rect, Md.RADIUS_M, Md.RADIUS_M, strip);
            float cell = (w - left * 2f) / count;
            Paint.Align[] aligns = {Paint.Align.LEFT, Paint.Align.CENTER,
                    Paint.Align.CENTER, Paint.Align.RIGHT};
            for (int i = 0; i < count; i++) {
                Weather.Hour hour = info.hours[i];
                float cx = left + cell * i + cell / 2f;
                Paint.Align align = count == 1 ? Paint.Align.CENTER : aligns[i];
                float anchor = align == Paint.Align.LEFT ? cx - cell * 0.32f
                        : align == Paint.Align.RIGHT ? cx + cell * 0.32f : cx;
                text.setTypeface(Md.REGULAR);
                text.setTextSize(sp(11));
                text.setTextAlign(align);
                text.setColor(Md.withAlpha(Md.ON_SURFACE, 0.72f));
                canvas.drawText(hour.label, anchor, top + sp(19), text);
                PixelIcons.weather(canvas, hour.code, cx, top + sp(35),
                        Md.dpf(getContext(), 22), Md.ON_SURFACE, accent(hour.code));
                text.setTypeface(Md.MEDIUM);
                text.setTextSize(sp(13));
                text.setColor(Md.ON_SURFACE);
                canvas.drawText(Math.round(hour.tempC) + "°", anchor, top + sp(56), text);
            }
        }
        drawFocus(canvas, w, h);
    }

    private static int[] gradient(int code) {
        if (code == 0 || code == 1) {
            return new int[]{0xFF3D5A78, 0xFF1B1A22};
        }
        if (code == 2) {
            return new int[]{0xFF39434F, 0xFF1B1A21};
        }
        if (code == 3) {
            return new int[]{0xFF363A42, 0xFF19181D};
        }
        if (code == 45 || code == 48) {
            return new int[]{0xFF3A3D40, 0xFF1A1A1C};
        }
        if (code >= 71 && code <= 77 || code == 85 || code == 86) {
            return new int[]{0xFF3C4750, 0xFF1B1B20};
        }
        if (code >= 95) {
            return new int[]{0xFF302A44, 0xFF16141C};
        }
        if (code >= 51) {
            return new int[]{0xFF24384A, 0xFF15161C};
        }
        return new int[]{0xFF34343B, 0xFF17161C};
    }

    private static int accent(int code) {
        if (code == 0 || code == 1 || code == 2) {
            return 0xFFFFD27A;
        }
        if (code >= 71 && code <= 77 || code == 85 || code == 86) {
            return 0xFFDDE7F0;
        }
        if (code >= 95) {
            return 0xFFC9B8FF;
        }
        if (code >= 51) {
            return 0xFF8AB4F8;
        }
        return 0xFFCAC4D0;
    }
}
