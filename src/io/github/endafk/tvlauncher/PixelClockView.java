package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.util.Calendar;

/**
 * Numeral clock in the Pixel style: a dark circular face with the blocky
 * 12/3/6/9 numerals and rounded hands. One tick per second while running.
 */
public class PixelClockView extends View {
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint numeralPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hourHand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minuteHand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secondHand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint center = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Calendar calendar = Calendar.getInstance();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            invalidate();
            if (running) {
                handler.postDelayed(this, 1000);
            }
        }
    };
    private boolean running;

    public PixelClockView(Context context) {
        super(context);
        setFocusable(false);
        face.setColor(Md.SURFACE_CONTAINER_HIGH);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Md.dpf(context, 1));
        rim.setColor(Md.OUTLINE_VARIANT);
        numeralPaint.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        numeralPaint.setTextAlign(Paint.Align.CENTER);
        hourHand.setColor(Md.ON_SURFACE);
        hourHand.setStrokeCap(Paint.Cap.ROUND);
        minuteHand.setColor(Md.ON_SURFACE);
        minuteHand.setStrokeCap(Paint.Cap.ROUND);
        secondHand.setColor(Md.TERTIARY);
        secondHand.setStrokeCap(Paint.Cap.ROUND);
        center.setColor(Md.ON_SURFACE);
    }

    public void start() {
        if (!running) {
            running = true;
            handler.post(ticker);
        }
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) / 2f - Md.dpf(getContext(), 4);

        canvas.drawCircle(cx, cy, r, face);
        canvas.drawCircle(cx, cy, r, rim);

        numeralPaint.setTextSize(r * 0.38f);
        numeralPaint.setColor(Md.withAlpha(Md.PRIMARY, 0.55f));
        Paint.FontMetrics fm = numeralPaint.getFontMetrics();
        float numeralOffset = r * 0.62f;
        drawNumeral(canvas, "12", cx, cy - numeralOffset, fm);
        drawNumeral(canvas, "3", cx + numeralOffset, cy, fm);
        drawNumeral(canvas, "6", cx, cy + numeralOffset, fm);
        drawNumeral(canvas, "9", cx - numeralOffset, cy, fm);

        calendar.setTimeInMillis(System.currentTimeMillis());
        int hour = calendar.get(Calendar.HOUR);
        int minute = calendar.get(Calendar.MINUTE);
        int second = calendar.get(Calendar.SECOND);

        double hourAngle = Math.toRadians((hour + minute / 60f) * 30 - 90);
        double minuteAngle = Math.toRadians((minute + second / 60f) * 6 - 90);
        double secondAngle = Math.toRadians(second * 6 - 90);

        hourHand.setStrokeWidth(r * 0.075f);
        minuteHand.setStrokeWidth(r * 0.052f);
        secondHand.setStrokeWidth(r * 0.014f);
        canvas.drawLine(cx, cy, cx + (float) Math.cos(hourAngle) * r * 0.42f,
                cy + (float) Math.sin(hourAngle) * r * 0.42f, hourHand);
        canvas.drawLine(cx, cy, cx + (float) Math.cos(minuteAngle) * r * 0.60f,
                cy + (float) Math.sin(minuteAngle) * r * 0.60f, minuteHand);
        canvas.drawLine(cx, cy, cx + (float) Math.cos(secondAngle) * r * 0.72f,
                cy + (float) Math.sin(secondAngle) * r * 0.72f, secondHand);
        canvas.drawCircle(cx, cy, r * 0.045f, center);
    }

    private void drawNumeral(Canvas canvas, String value, float x, float centerY,
                             Paint.FontMetrics fm) {
        float baseline = centerY - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(value, x, baseline, numeralPaint);
    }
}
