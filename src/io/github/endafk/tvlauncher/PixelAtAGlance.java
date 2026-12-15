package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.View;

/**
 * The Pixel At a Glance pill, two lines: the greeting and weather icon on top,
 * the date beneath, on a dynamic Material You tonal background.
 */
public class PixelAtAGlance extends View {
    private static final float PAD = 30f;
    private static final float HEIGHT = 120f;
    private static final float ICON = 32f;

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint medium = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tempPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private String greeting = "";
    private String date = "";
    private Weather.Info info;

    public PixelAtAGlance(Context context) {
        super(context);
        bg.setColor(Md.SECONDARY_CONTAINER);
        medium.setTypeface(Md.MEDIUM);
        small.setTypeface(Md.REGULAR);
        tempPaint.setTypeface(Md.MEDIUM);
    }

    public void setGreeting(String value) {
        greeting = value == null ? "" : value;
        requestLayout();
        invalidate();
    }

    public void setDate(String value) {
        date = value == null ? "" : value;
        requestLayout();
        invalidate();
    }

    public void setWeather(Weather.Info value) {
        info = value;
        requestLayout();
        invalidate();
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                getResources().getDisplayMetrics());
    }

    private float line1Size() {
        return sp(28);
    }

    private float line2Size() {
        return sp(20);
    }

    private float temperatureWidth() {
        if (info == null) {
            return 0f;
        }
        tempPaint.setTextSize(sp(24));
        return tempPaint.measureText(Math.round(info.tempC) + "°");
    }

    private float line1Width() {
        medium.setTextSize(line1Size());
        float width = medium.measureText(greeting);
        if (info != null) {
            width += Md.dpf(getContext(), 32) + Md.dpf(getContext(), ICON)
                    + Md.dpf(getContext(), 6) + temperatureWidth();
        }
        return width;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        small.setTextSize(line2Size());
        float width = Md.dpf(getContext(), PAD) * 2
                + Math.max(line1Width(), small.measureText(date));
        int height = Math.round(Md.dpf(getContext(), HEIGHT));
        setMeasuredDimension(resolveSize(Math.round(width), widthSpec),
                resolveSize(height, heightSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, h / 2f, h / 2f, bg);

        float pad = Md.dpf(getContext(), PAD);
        medium.setTextSize(line1Size());
        small.setTextSize(line2Size());
        Paint.FontMetrics fm1 = medium.getFontMetrics();
        Paint.FontMetrics fm2 = small.getFontMetrics();
        float lineGap = Md.dpf(getContext(), 6);
        float total = (fm1.descent - fm1.ascent) + lineGap + (fm2.descent - fm2.ascent);
        float top = (h - total) / 2f;
        float baseline1 = top - fm1.ascent;
        float baseline2 = top + (fm1.descent - fm1.ascent) + lineGap - fm2.ascent;

        int on = Md.ON_SECONDARY_CONTAINER;
        medium.setColor(on);
        canvas.drawText(greeting, pad, baseline1, medium);

        if (info != null) {
            String value = Math.round(info.tempC) + "°";
            float icon = Md.dpf(getContext(), ICON);
            float tempW = temperatureWidth();
            float right = w - pad;
            tempPaint.setColor(on);
            tempPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(value, right, baseline1, tempPaint);
            tempPaint.setTextAlign(Paint.Align.LEFT);
            float line1Center = baseline1 - (fm1.ascent + fm1.descent) / 2f;
            PixelIcons.weather(canvas, info.code,
                    right - tempW - Md.dpf(getContext(), 6) - icon / 2f,
                    line1Center, icon, on, Md.TERTIARY);
        }

        small.setColor(Md.withAlpha(on, 0.72f));
        canvas.drawText(date, pad, baseline2, small);
    }
}
