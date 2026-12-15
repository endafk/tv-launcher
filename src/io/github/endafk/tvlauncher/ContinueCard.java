package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Continue Watching card: artwork, title, app/state, and a progress bar. It is
 * hidden when no media session is available and launches the owning app on OK.
 */
public final class ContinueCard extends MaterialSurface {
    private final TextView label;
    private final TextView title;
    private final TextView subtitle;
    private final ArtworkView artwork;
    private final MaterialProgress progress;
    private final Paint gradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF gradientRect = new RectF();
    private int gradientTop = Md.PRIMARY_CONTAINER;
    private int gradientBottom = 0xFF141218;
    private MediaSessions.Info info;
    private boolean setup;

    public ContinueCard(Context context) {
        super(context);
        setFill(0x00000000);
        setOutline(0);
        setShape(Md.RADIUS_L);
        setFocusable(true);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Md.dpf(context, 1));
        borderPaint.setColor(Md.withAlpha(Md.ON_SURFACE, 0.10f));

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(Md.dp(context, 26), Md.dp(context, 22),
                Md.dp(context, 178), Md.dp(context, 44));

        label = new TextView(context);
        label.setText("CONTINUE WATCHING");
        Md.label(label);

        title = new TextView(context);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Md.MEDIUM);
        title.setTextColor(Md.ON_SURFACE);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Md.dp(context, 8);

        subtitle = new TextView(context);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        subtitle.setTypeface(Md.REGULAR);
        subtitle.setTextColor(Md.ON_SURFACE_VARIANT);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Md.dp(context, 4);

        column.addView(label);
        column.addView(title, titleLp);
        column.addView(subtitle, subtitleLp);
        setContent(column, new FrameLayout.LayoutParams(-1, -1));

        artwork = new ArtworkView(context);
        FrameLayout.LayoutParams artLp = new FrameLayout.LayoutParams(
                Md.dp(context, 150), Md.dp(context, 86), Gravity.END | Gravity.TOP);
        artLp.topMargin = Md.dp(context, 22);
        artLp.rightMargin = Md.dp(context, 24);
        addView(artwork, artLp);

        progress = new MaterialProgress(context);
        FrameLayout.LayoutParams progressLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Md.dp(context, 5), Gravity.BOTTOM);
        progressLp.leftMargin = Md.dp(context, 26);
        progressLp.rightMargin = Md.dp(context, 26);
        progressLp.bottomMargin = Md.dp(context, 24);
        addView(progress, progressLp);

        setContentDescription("Continue watching");
        setVisibility(GONE);
    }

    public void show(MediaSessions.Info value, Bitmap art, String appName, boolean live) {
        setup = false;
        info = value;
        artwork.setVisibility(VISIBLE);
        progress.setVisibility(VISIBLE);
        title.setText(value.title);
        String state = live ? (value.playing ? "Playing" : "Paused") : "Last watched";
        subtitle.setText(appName == null || appName.isEmpty()
                ? state : appName + " · " + state);
        progress.setProgress(value.durationMs > 0
                ? Math.max(0f, Math.min(1f, value.positionMs / (float) value.durationMs)) : 0f);
        artwork.setBitmap(art);
        updateGradient(art);
        setContentDescription("Continue watching " + value.title + ", " + state);
        setVisibility(VISIBLE);
    }

    /**
     * Shown on unprivileged installs until notification access is granted, so
     * Continue Watching works without root or an installer script.
     */
    public void showSetup() {
        setup = true;
        info = null;
        artwork.setVisibility(GONE);
        progress.setVisibility(GONE);
        title.setText("Enable access");
        subtitle.setText("Tap OK to allow notification access");
        updateGradient(null);
        setContentDescription("Enable notification access for Continue Watching");
        setVisibility(VISIBLE);
    }

    public boolean isSetup() {
        return setup;
    }

    private void updateGradient(Bitmap art) {
        int top = Md.PRIMARY_CONTAINER;
        if (art != null && !art.isRecycled()) {
            try {
                Bitmap small = Bitmap.createScaledBitmap(art, 12, 12, false);
                int[] pixels = new int[small.getWidth() * small.getHeight()];
                small.getPixels(pixels, 0, small.getWidth(), 0, 0,
                        small.getWidth(), small.getHeight());
                if (small != art) {
                    small.recycle();
                }
                int[] palette = Palette.from(pixels);
                top = palette[1];
            } catch (Throwable ignored) {
            }
        }
        gradientTop = top;
        gradientBottom = 0xFF141218;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w > 0 && h > 0) {
            gradientRect.set(0, 0, w, h);
            gradientPaint.setShader(new LinearGradient(0, 0, w * 0.38f, h,
                    gradientTop, gradientBottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(gradientRect, Md.RADIUS_L, Md.RADIUS_L, gradientPaint);
            gradientPaint.setShader(null);
            canvas.drawRoundRect(gradientRect, Md.RADIUS_L, Md.RADIUS_L, borderPaint);
        }
        super.onDraw(canvas);
    }

    public void hide() {
        info = null;
        setup = false;
        setVisibility(GONE);
    }

    public MediaSessions.Info current() {
        return info;
    }

    /** Rounded center-cropped artwork, with a play glyph fallback. */
    private static final class ArtworkView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF rect = new RectF();
        private final Rect src = new Rect();
        private Bitmap bitmap;

        ArtworkView(Context context) {
            super(context);
            fill.setColor(Md.SURFACE_CONTAINER_HIGHEST);
        }

        void setBitmap(Bitmap value) {
            bitmap = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            float radius = Md.dpf(getContext(), 10);
            rect.set(0, 0, w, h);
            clip.reset();
            clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            canvas.drawRect(rect, fill);
            if (bitmap != null && !bitmap.isRecycled()) {
                float bw = bitmap.getWidth();
                float bh = bitmap.getHeight();
                float scale = Math.max(w / bw, h / bh);
                float sw = w / scale;
                float sh = h / scale;
                float sx = (bw - sw) / 2f;
                float sy = (bh - sh) / 2f;
                src.set(Math.round(sx), Math.round(sy),
                        Math.round(sx + sw), Math.round(sy + sh));
                canvas.drawBitmap(bitmap, src, rect, paint);
            } else {
                PixelIcons.play(canvas, w / 2f, h / 2f, h * 0.26f, Md.ON_SURFACE_VARIANT);
            }
            canvas.restore();
        }
    }
}
