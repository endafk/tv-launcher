package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** M3 linear progress indicator: 4 dp track, rounded primary indicator. */
public class MaterialProgress extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progress;

    public MaterialProgress(Context context) {
        super(context);
        trackPaint.setColor(Md.OUTLINE_VARIANT);
        indicatorPaint.setColor(Md.PRIMARY);
    }

    public void setProgress(float value) {
        progress = Math.max(0f, Math.min(1f, value));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float h = getHeight();
        float r = h / 2f;
        float y = h / 2f;
        rect.set(0, y - h / 2f, getWidth(), y + h / 2f);
        canvas.drawRoundRect(rect, r, r, trackPaint);
        if (progress > 0f) {
            rect.set(0, y - h / 2f, Math.max(h, getWidth() * progress), y + h / 2f);
            canvas.drawRoundRect(rect, r, r, indicatorPaint);
        }
    }
}
