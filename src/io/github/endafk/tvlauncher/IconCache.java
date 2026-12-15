package io.github.endafk.tvlauncher;

import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.Map;

/** Per-package, per-size app icon cache. Never loads the same icon twice. */
public final class IconCache {
    private final Map<String, Bitmap> cache = new HashMap<>();

    public Bitmap load(PackageManager pm, AppEntry app, int sizePx) {
        String key = app.packageName + "@" + sizePx;
        Bitmap cached = cache.get(key);
        if (cached != null) {
            return cached;
        }

        Drawable drawable = null;
        try {
            drawable = pm.getActivityIcon(app.component);
        } catch (Throwable ignored) {
        }
        if (drawable == null) {
            try {
                drawable = pm.getApplicationIcon(app.packageName);
            } catch (Throwable ignored) {
            }
        }
        if (drawable == null) {
            return null;
        }

        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, sizePx, sizePx);
        drawable.draw(canvas);
        cache.put(key, bitmap);
        return bitmap;
    }
}
