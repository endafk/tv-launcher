package io.github.endafk.tvlauncher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

/**
 * The custom five-up app scroll (centre, two side icons and two tiny outer
 * icons): a wrapping carousel of app tiles driven by the D-pad.
 */
public class AppWheelView extends View {
    private static final long REPEAT_DELAY = 300;
    private static final long REPEAT_INTERVAL = 120;
    private static final float SPACING_DP = 165f;
    // Outer icon centre offset from the middle: the free gap is split 40/60,
    // giving ~22dp to the side icon and ~34dp to the chevron.
    private static final float OUTER_DP = 258f;
    private static final float TILE_DP = 140f;
    static final float CORE_HEIGHT_DP = 210f;
    static final float VIEW_HEIGHT_DP = 240f;
    private static final float ALPHABET_Y_DP = 222f;
    private static final float ALPHABET_SPACING_DP = 84f;
    private static final char[] ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#".toCharArray();

    private final Paint tilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chevronPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path iconClip = new Path();
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint alphabetPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Rect bitmapRect = new Rect();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable repeat = new Runnable() {
        @Override
        public void run() {
            step(lastDir);
            handler.postDelayed(this, REPEAT_INTERVAL);
        }
    };

    private List<AppEntry> apps = new ArrayList<>();
    private int[] appInitials = new int[0];
    private IconCache icons;
    private PackageManager packageManager;
    private int current;
    private float animOffset;
    private int pendingDir;
    private int lastDir;
    private boolean animating;
    private ValueAnimator animator;

    public AppWheelView(Context context) {
        super(context);
        setFocusable(true);
        setClickable(false);
        focusPaint.setStyle(Paint.Style.STROKE);
        focusPaint.setStrokeWidth(Md.dpf(context, 3));
        focusPaint.setColor(Md.PRIMARY);
        chevronPaint.setStyle(Paint.Style.STROKE);
        chevronPaint.setStrokeWidth(Md.dpf(context, 9));
        chevronPaint.setStrokeCap(Paint.Cap.ROUND);
        chevronPaint.setStrokeJoin(Paint.Join.ROUND);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(Md.dpf(context, 1));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Md.dpf(context, 1.5f));
        indicatorPaint.setStyle(Paint.Style.STROKE);
        indicatorPaint.setStrokeWidth(Md.dpf(context, 3));
        indicatorPaint.setStrokeCap(Paint.Cap.ROUND);
        labelPaint.setShadowLayer(Md.dpf(context, 4), 0, Md.dpf(context, 1), 0xB3000000);
        letterPaint.setTypeface(Md.MEDIUM);
        letterPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Md.MEDIUM);
        alphabetPaint.setTextAlign(Paint.Align.CENTER);
        alphabetPaint.setTypeface(Md.MEDIUM);
    }

    public void setApps(List<AppEntry> values, IconCache iconCache, PackageManager pm) {
        apps = values == null ? new ArrayList<>() : new ArrayList<>(values);
        recomputeInitials();
        icons = iconCache;
        packageManager = pm;
        current = 0;
        animOffset = 0f;
        pendingDir = 0;
        if (animator != null) {
            animator.cancel();
        }
        animating = false;
        announce();
        invalidate();
    }

    /**
     * Replaces the app list while keeping the currently selected app selected,
     * so a refresh after an install/uninstall does not jump back to the start.
     */
    public void updateApps(List<AppEntry> values, IconCache iconCache, PackageManager pm) {
        AppEntry selected = currentApp();
        ComponentName component = selected == null ? null : selected.component;
        setApps(values, iconCache, pm);
        if (component == null) {
            return;
        }
        for (int i = 0; i < apps.size(); i++) {
            if (component.equals(apps.get(i).component)) {
                current = i;
                announce();
                invalidate();
                return;
            }
        }
    }

    public AppEntry currentApp() {
        return apps.isEmpty() ? null : apps.get(Math.min(current, apps.size() - 1));
    }

    private void recomputeInitials() {
        appInitials = new int[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            appInitials[i] = initialIndex(apps.get(i).label);
        }
    }

    private static int initialIndex(String label) {
        if (label == null) {
            return ALPHABET.length - 1;
        }
        String value = label.trim();
        if (value.isEmpty()) {
            return ALPHABET.length - 1;
        }
        char c = Character.toUpperCase(value.charAt(0));
        if (c >= 'A' && c <= 'Z') {
            return c - 'A';
        }
        return ALPHABET.length - 1;
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                getResources().getDisplayMetrics());
    }

    private void step(int dir) {
        if (apps.size() <= 1) {
            return;
        }
        if (animating) {
            pendingDir = dir;
            return;
        }
        lastDir = dir;
        animating = true;
        animator = ValueAnimator.ofFloat(0f, dir);
        animator.setDuration(170);
        animator.setInterpolator(new DecelerateInterpolator(1.8f));
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                animOffset = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                current = WheelIndex.next(current, apps.size(), dir);
                animOffset = 0f;
                animating = false;
                announce();
                invalidate();
                if (pendingDir != 0) {
                    int queued = pendingDir;
                    pendingDir = 0;
                    step(queued);
                }
            }
        });
        animator.start();
    }

    private void announce() {
        AppEntry app = currentApp();
        if (app != null) {
            setContentDescription("App wheel, " + app.label);
        }
    }

    private void launch() {
        AppEntry app = currentApp();
        if (app == null || app.launchIntent == null) {
            return;
        }
        // Launchers must start apps in their own task; some apps (e.g. those
        // with a splash screen) abort when started inside the HOME task.
        Intent intent = new Intent(app.launchIntent)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
        }
    }

    private void startRepeat(int dir) {
        stopRepeat();
        lastDir = dir;
        handler.postDelayed(repeat, REPEAT_DELAY);
    }

    private void stopRepeat() {
        handler.removeCallbacks(repeat);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (apps.size() > 1) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (event.getRepeatCount() == 0) {
                    step(-1);
                    startRepeat(-1);
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getRepeatCount() == 0) {
                    step(1);
                    startRepeat(1);
                }
                return true;
            }
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() == 0) {
                launch();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            stopRepeat();
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        if (!gainFocus) {
            stopRepeat();
        }
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopRepeat();
        if (animator != null) {
            animator.cancel();
        }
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
        if (apps.isEmpty()) {
            labelPaint.setTextSize(sp(20));
            labelPaint.setColor(Md.ON_SURFACE_VARIANT);
            canvas.drawText("No apps", w / 2f, h / 2f, labelPaint);
            return;
        }

        float cx = w / 2f;
        float cy = Md.dpf(getContext(), 78);
        float spacing = Md.dpf(getContext(), SPACING_DP);
        float baseSize = Md.dpf(getContext(), TILE_DP);

        glowPaint.setShader(new RadialGradient(cx, cy, Md.dpf(getContext(), 120),
                new int[]{Md.withAlpha(Md.PRIMARY, isFocused() ? 0.20f : 0.10f),
                        Md.withAlpha(Md.PRIMARY, 0f)}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, Md.dpf(getContext(), 120), glowPaint);

        float lineY = Md.dpf(getContext(), 196);
        linePaint.setShader(new LinearGradient(Md.dpf(getContext(), 40), 0,
                w - Md.dpf(getContext(), 40), 0,
                new int[]{Md.withAlpha(Md.ON_SURFACE_VARIANT, 0f),
                        Md.withAlpha(Md.ON_SURFACE_VARIANT, 0.45f),
                        Md.withAlpha(Md.ON_SURFACE_VARIANT, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawLine(Md.dpf(getContext(), 40), lineY,
                w - Md.dpf(getContext(), 40), lineY, linePaint);
        linePaint.setShader(null);
        indicatorPaint.setColor(Md.withAlpha(Md.PRIMARY, 0.92f));
        indicatorPaint.setStrokeWidth(Md.dpf(getContext(), 8));
        float indicatorHalf = baseSize / 2f;
        canvas.drawLine(cx - indicatorHalf, lineY, cx + indicatorHalf, lineY, indicatorPaint);

        float base = current + animOffset;
        int floor = (int) Math.floor(base);
        float frac = base - floor;

        for (int k = -3; k <= 3; k++) {
            float dist = k - frac;
            float abs = Math.abs(dist);
            if (abs > 2.8f) {
                continue;
            }
            int index = WheelIndex.next(floor + k, apps.size(), 0);
            AppEntry app = apps.get(index);
            float scale = 1f - 0.33f * Math.min(2f, abs);
            float alpha;
            if (abs <= 1f) {
                alpha = 1f;
            } else if (abs <= 2f) {
                alpha = 1f - 0.15f * (abs - 1f);
            } else {
                alpha = Math.max(0f, 0.85f * (2.8f - abs) / 0.8f);
            }
            if (alpha < 0.05f) {
                continue;
            }
            float size = baseSize * scale;
            float x = cx + slotOffset(dist, spacing);
            drawTile(canvas, app, x, cy, size, alpha, abs < 0.5f);
        }

        chevronPaint.setColor(Md.withAlpha(Md.ON_SURFACE, isFocused() ? 0.9f : 0.62f));
        chevron(canvas, Md.dpf(getContext(), 30), cy, false);
        chevron(canvas, w - Md.dpf(getContext(), 30), cy, true);
        drawAlphabet(canvas, w, base);
    }

    /**
     * Three-letter alphabet wheel below the bold indicator bar (previous,
     * current, next app initials). It scrolls horizontally in lockstep with
     * the icon wheel; the centre letter is highlighted and the neighbours fade
     * toward the edges like a scope dial.
     */
    private void drawAlphabet(Canvas canvas, int w, float base) {
        int count = apps.size();
        if (count == 0 || appInitials.length != count) {
            return;
        }
        float cx = w / 2f;
        float spacing = Md.dpf(getContext(), ALPHABET_SPACING_DP);
        float centerY = Md.dpf(getContext(), ALPHABET_Y_DP);

        // Keep the nearest app centred; the three visible slots slide by shift
        // (in [-0.5, 0.5]) so only three letters ever appear at once.
        int center = Math.round(base);
        float shift = base - center;
        int visible = Math.min(3, count);

        float normalSize = sp(11);
        float activeSize = sp(13);
        alphabetPaint.setTextSize(normalSize);
        Paint.FontMetrics normalFm = alphabetPaint.getFontMetrics();
        alphabetPaint.setTextSize(activeSize);
        Paint.FontMetrics activeFm = alphabetPaint.getFontMetrics();
        float normalBaseline = centerY - (normalFm.ascent + normalFm.descent) / 2f;
        float activeBaseline = centerY - (activeFm.ascent + activeFm.descent) / 2f;

        int first = visible == 3 ? -1 : 0;
        int last = visible == 3 ? 1 : visible - 1;
        for (int k = first; k <= last; k++) {
            float dist = k - shift;
            float abs = Math.abs(dist);
            boolean active = k == 0;
            if (!active && abs > 1.55f) {
                continue;
            }
            float alpha = active ? 1f : Math.max(0f,
                    Math.min(1f, (1.55f - abs) / 0.55f) * 0.80f);
            if (alpha < 0.04f) {
                continue;
            }
            int index = WheelIndex.next(center + k, count, 0);
            int letter = appInitials[index];
            float x = cx + dist * spacing;
            if (active) {
                alphabetPaint.setTextSize(activeSize);
                alphabetPaint.setColor(Md.PRIMARY);
                canvas.drawText(ALPHABET, letter, 1, x, activeBaseline, alphabetPaint);
            } else {
                alphabetPaint.setTextSize(normalSize);
                alphabetPaint.setColor(Md.withAlpha(Md.ON_SURFACE, alpha));
                canvas.drawText(ALPHABET, letter, 1, x, normalBaseline, alphabetPaint);
            }
        }
    }

    private void drawTile(Canvas canvas, AppEntry app, float x, float y, float size,
                          float alpha, boolean center) {
        float radius = size * 0.24f;
        rect.set(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f);

        Bitmap icon = null;
        if (icons != null && packageManager != null && app.component != null) {
            icon = icons.load(packageManager, app, 128);
        }
        if (icon != null) {
            iconClip.reset();
            iconClip.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(iconClip);
            float zoom = size * 1.08f;
            bitmapRect.set(Math.round(x - zoom / 2f), Math.round(y - zoom / 2f),
                    Math.round(x + zoom / 2f), Math.round(y + zoom / 2f));
            iconPaint.setAlpha(Math.round(255 * alpha));
            canvas.drawBitmap(icon, null, bitmapRect, iconPaint);
            iconPaint.setAlpha(255);
            canvas.restore();
            edgePaint.setColor(Md.withAlpha(Md.ON_SURFACE, 0.14f * alpha));
            canvas.drawRoundRect(rect, radius, radius, edgePaint);
        } else {
            tilePaint.setColor(Md.withAlpha(center ? Md.SURFACE_CONTAINER_HIGHEST
                    : Md.SURFACE_CONTAINER_HIGH, alpha));
            canvas.drawRoundRect(rect, radius, radius, tilePaint);
            letterPaint.setTextSize(size * 0.42f);
            letterPaint.setColor(Md.withAlpha(Md.ON_SURFACE, alpha));
            Paint.FontMetrics fm = letterPaint.getFontMetrics();
            float baseline = y - (fm.ascent + fm.descent) / 2f;
            String letter = app.label.isEmpty() ? "?" : app.label.substring(0, 1).toUpperCase();
            canvas.drawText(letter, x, baseline, letterPaint);
        }

        if (size > Md.dpf(getContext(), 70)) {
            labelPaint.setTypeface(Md.MEDIUM);
            labelPaint.setTextSize(sp(center ? 18 : 13));
            labelPaint.setColor(Md.withAlpha(Md.ON_SURFACE, Math.min(1f, alpha + 0.25f)));
            CharSequence label = TextUtils.ellipsize(app.label, labelPaint,
                    Md.dpf(getContext(), center ? 170 : 130), TextUtils.TruncateAt.END);
            canvas.drawText(label.toString(), x,
                    y + size / 2f + Md.dpf(getContext(), center ? 30 : 24), labelPaint);
        }
    }

    /**
     * Horizontal offset for a slot distance. The two outer (tiny) icons sit
     * between the side icons and the fixed chevrons at 30dp from each edge.
     */
    private float slotOffset(float dist, float spacing) {
        float abs = Math.abs(dist);
        float sign = dist < 0f ? -1f : 1f;
        float outer = Md.dpf(getContext(), OUTER_DP);
        float offset;
        if (abs <= 1f) {
            offset = abs * spacing;
        } else if (abs <= 2f) {
            offset = spacing + (abs - 1f) * (outer - spacing);
        } else {
            offset = outer + (abs - 2f) * spacing;
        }
        return sign * offset;
    }

    private void chevron(Canvas canvas, float x, float y, boolean right) {
        float arm = Md.dpf(getContext(), 15);
        float depth = Md.dpf(getContext(), 10);
        float sign = right ? 1 : -1;
        canvas.drawLine(x - sign * depth, y - arm, x + sign * depth, y, chevronPaint);
        canvas.drawLine(x + sign * depth, y, x - sign * depth, y + arm, chevronPaint);
    }
}
