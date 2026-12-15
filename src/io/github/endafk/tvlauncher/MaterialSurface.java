package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.widget.FrameLayout;

/**
 * A Material 3 surface: filled rounded container with tonal elevation, an
 * optional outline, a pressed state layer and a primary focus ring. Replaces
 * the glass panels for every widget.
 */
public class MaterialSurface extends FrameLayout {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint statePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private int fill = Md.SURFACE_CONTAINER;
    private int outline = 0;
    private float radius = Md.RADIUS_L;
    private boolean pressed;

    public MaterialSurface(Context context) {
        super(context);
        setWillNotDraw(false);
        setFocusable(true);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Md.dpf(context, 1));
        focusPaint.setStyle(Paint.Style.STROKE);
        focusPaint.setStrokeWidth(Md.dpf(context, 3));
        focusPaint.setColor(Md.PRIMARY);
        statePaint.setColor(Md.withAlpha(Md.ON_SURFACE, 0.12f));
    }

    public void setFill(int color) {
        fill = color;
        invalidate();
    }

    public void setOutline(int color) {
        outline = color;
        invalidate();
    }

    public void setShape(float radiusPx) {
        radius = radiusPx;
        invalidate();
    }

    public void setContent(View content, LayoutParams params) {
        removeAllViews();
        addView(content, params);
    }

    @Override
    public void setPressed(boolean value) {
        pressed = value;
        super.setPressed(value);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        bounds.set(0, 0, w, h);
        fillPaint.setColor(fill);
        canvas.drawRoundRect(bounds, radius, radius, fillPaint);
        if (pressed) {
            canvas.drawRoundRect(bounds, radius, radius, statePaint);
        }
        if (outline != 0) {
            float inset = strokePaint.getStrokeWidth() / 2f;
            bounds.set(inset, inset, w - inset, h - inset);
            strokePaint.setColor(outline);
            canvas.drawRoundRect(bounds, radius, radius, strokePaint);
        }
        if (isFocused()) {
            float inset = focusPaint.getStrokeWidth() / 2f + Md.dpf(getContext(), 1);
            bounds.set(inset, inset, w - inset, h - inset);
            canvas.drawRoundRect(bounds, radius, radius, focusPaint);
        }
    }
}
