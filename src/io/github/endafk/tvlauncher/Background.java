package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

/** Decodes the bundled wallpaper. */
final class Background {
    static Bitmap wallpaper(Context c, int res) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        o.inScaled = false;
        return BitmapFactory.decodeResource(c.getResources(), res, o);
    }

    private Background() {
    }
}
