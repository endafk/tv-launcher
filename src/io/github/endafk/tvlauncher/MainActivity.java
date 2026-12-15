package io.github.endafk.tvlauncher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextClock;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Home screen on the Material 3 / Pixel visual system: the Pixel Weather
 * widget, the At a Glance pill, the Pixel clocks, Continue Watching and the
 * custom three-up app wheel.
 */
public class MainActivity extends Activity {
    private static final String TAG = "TVLauncher";
    private static final String EXTRA_WEATHER_CITY = "weather_city";

    private FrameLayout root;
    private int screenW;
    private int screenH;
    private PixelClockView clockView;
    private PixelWeatherWidget weatherWidget;
    private PixelAtAGlance atAGlance;
    private AppWheelView wheelView;
    private ContinueCard continueCard;
    private TextClock digitalClock;
    private MediaSessions mediaSessions;
    private boolean resumed;
    private boolean weatherLoading;
    private boolean canWatchMedia;
    private final IconCache iconCache = new IconCache();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable greetingTicker = new Runnable() {
        @Override
        public void run() {
            updateGreetingDate();
            handler.postDelayed(this, 60000);
        }
    };
    private final Runnable weatherTicker = new Runnable() {
        @Override
        public void run() {
            loadWeather();
            handler.postDelayed(this, 30 * 60 * 1000);
        }
    };
    private final Runnable weatherRetry = new Runnable() {
        @Override
        public void run() {
            loadWeather();
        }
    };

    /**
     * Scale the whole design to the display: the layout is authored for a
     * 1920x1080 logical screen, so 720p, 1080p, 4K and phone screens keep the
     * same proportions instead of overlapping or clipping.
     */
    @Override
    protected void attachBaseContext(Context base) {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) base.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null && wm.getDefaultDisplay() != null) {
            wm.getDefaultDisplay().getRealMetrics(metrics);
        } else {
            metrics = base.getResources().getDisplayMetrics();
        }
        int width = Math.max(metrics.widthPixels, metrics.heightPixels);
        int height = Math.min(metrics.widthPixels, metrics.heightPixels);
        float scale = Math.min(width / 1920f, height / 1080f);
        if (scale <= 0f) {
            scale = 1f;
        }
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.densityDpi = Math.round(scale * DisplayMetrics.DENSITY_DEFAULT);
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        DisplayMetrics real = new DisplayMetrics();
        WindowManager wm = getWindowManager();
        if (wm != null && wm.getDefaultDisplay() != null) {
            wm.getDefaultDisplay().getRealMetrics(real);
        } else {
            real = getResources().getDisplayMetrics();
        }
        screenW = Math.max(real.widthPixels, real.heightPixels);
        screenH = Math.min(real.widthPixels, real.heightPixels);

        Bitmap wallpaper = Background.wallpaper(this, R.drawable.wallpaper_main);
        Md.useWallpaper(wallpaper);

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        root.setClipChildren(false);

        ImageView background = new ImageView(this);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        background.setImageBitmap(wallpaper);
        root.addView(background, new FrameLayout.LayoutParams(-1, -1));

        View scrim = new View(this);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x40000000, 0x14000000, 0x59000000}));
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        int edge = Md.dp(this, 64);
        int top = Md.dp(this, 56);

        // Pixel Weather widget, top-left.
        weatherWidget = new PixelWeatherWidget(this);
        weatherWidget.setFocusable(false);
        weatherWidget.setContentDescription("Weather");
        addAt(weatherWidget, edge, top, Md.dp(this, 470), Md.dp(this, 240));

        // Greeting card, top-right: greeting + weather, date below.
        atAGlance = new PixelAtAGlance(this);
        FrameLayout.LayoutParams glanceLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        glanceLp.topMargin = top;
        glanceLp.rightMargin = edge;
        root.addView(atAGlance, glanceLp);

        // Blocky digital clock, top-centre.
        digitalClock = new TextClock(this);
        digitalClock.setFormat12Hour("HH:mm");
        digitalClock.setFormat24Hour("HH:mm");
        digitalClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 72);
        digitalClock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        digitalClock.setTextColor(Md.ON_SURFACE);
        digitalClock.setLetterSpacing(0.02f);
        digitalClock.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams digitalLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        digitalLp.topMargin = top;
        root.addView(digitalClock, digitalLp);

        // Numeral clock, centred between the greeting and the wheel.
        int clockSize = Md.dp(this, 320);
        clockView = new PixelClockView(this);
        addAt(clockView, (screenW - clockSize) / 2, Md.dp(this, 168), clockSize, clockSize);

        // Apps for the wheel, and Continue Watching beside it at bottom-right.
        List<AppEntry> apps = AppRepository.load(this);
        int cardW = Md.dp(this, 500);
        int cardH = Md.dp(this, 240);
        int rightX = screenW - edge - cardW;
        continueCard = new ContinueCard(this);
        addAt(continueCard, rightX, screenH - edge - cardH, cardW, cardH);
        continueCard.setOnClickListener(v -> onContinueClicked());
        canWatchMedia = MediaAccess.canWatch(this);
        if (!canWatchMedia) {
            continueCard.showSetup();
        } else {
            MediaSessions.Info saved = Prefs.cachedContinue(this);
            if (saved != null && appInstalled(saved.packageName)) {
                showContinue(saved, false);
            }
        }
        mediaSessions = new MediaSessions(this, this::onMedia);

        // The custom three-up wheel, floating without a background.
        wheelView = new AppWheelView(this);
        wheelView.setApps(apps, iconCache, getPackageManager());
        int wheelW = Md.dp(this, 720);
        addAt(wheelView, (screenW - wheelW) / 2,
                screenH - edge - Md.dp(this, AppWheelView.CORE_HEIGHT_DP),
                wheelW, Md.dp(this, AppWheelView.VIEW_HEIGHT_DP));

        setContentView(root);
        root.post(wheelView::requestFocus);
        handleCityIntent(getIntent());
        mediaSessions.start();
        WatchService.start(this);
    }

    private void addAt(View view, int x, int y, int w, int h) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h);
        lp.leftMargin = x;
        lp.topMargin = y;
        root.addView(view, lp);
    }

    /**
     * Re-queries installed apps. The HOME activity is singleTask and is not
     * recreated when the user installs an app and presses Home, so the list
     * has to be reloaded on every resume; the wheel keeps its selection.
     */
    private void refreshApps() {
        if (wheelView == null) {
            return;
        }
        wheelView.updateApps(AppRepository.load(this), iconCache, getPackageManager());
    }

    private void onMedia(MediaSessions.Info info) {
        if (info == null) {
            if (!canWatchMedia) {
                continueCard.showSetup();
                return;
            }
            MediaSessions.Info saved = Prefs.cachedContinue(this);
            if (saved != null && appInstalled(saved.packageName)) {
                showContinue(saved, false);
            } else {
                continueCard.hide();
            }
            return;
        }
        MediaSessions.Info cached = Prefs.cachedContinue(this);
        boolean sameAsCached = cached != null
                && cached.packageName.equals(info.packageName)
                && cached.title.equals(info.title);
        if (info.title != null && !info.title.trim().isEmpty()
                && !info.title.equals(info.packageName)
                && (info.playing || sameAsCached)) {
            Prefs.cacheContinue(this, info);
        }
        showContinue(info, true);
    }

    private void showContinue(MediaSessions.Info info, boolean live) {
        Bitmap art = info.artwork != null ? info.artwork : appIcon(info.packageName);
        continueCard.show(info, art, appLabel(info.packageName), live);
    }

    private void onContinueClicked() {
        if (continueCard.isSetup()) {
            openNotificationAccessSettings();
        } else {
            launchContinue();
        }
    }

    private void openNotificationAccessSettings() {
        String action = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1
                ? Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS : Settings.ACTION_SETTINGS;
        try {
            Intent intent = new Intent(action);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            try {
                Intent fallback = new Intent(Settings.ACTION_SETTINGS);
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(fallback);
            } catch (Throwable ignored) {
            }
        }
    }

    private void launchContinue() {
        MediaSessions.Info info = continueCard.current();
        if (info == null) {
            return;
        }
        Intent launch = getPackageManager().getLeanbackLaunchIntentForPackage(info.packageName);
        if (launch == null) {
            launch = getPackageManager().getLaunchIntentForPackage(info.packageName);
        }
        if (launch != null) {
            try {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
            } catch (Throwable t) {
                Log.e(TAG, "launch failed", t);
            }
        }
    }

    private boolean appInstalled(String packageName) {
        try {
            getPackageManager().getApplicationInfo(packageName, 0);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private String appLabel(String packageName) {
        try {
            ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            return getPackageManager().getApplicationLabel(info).toString();
        } catch (Throwable ignored) {
            return packageName;
        }
    }

    private Bitmap appIcon(String packageName) {
        try {
            Drawable drawable = getPackageManager().getApplicationIcon(packageName);
            int size = Md.dp(this, 160);
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            drawable.setBounds(0, 0, size, size);
            drawable.draw(canvas);
            return bitmap;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void focusWheel() {
        if (wheelView != null) {
            wheelView.requestFocus();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        View focused = getCurrentFocus();
        if (focused == null) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                focusWheel();
            }
            return true;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }
        int key = event.getKeyCode();
        if (key == KeyEvent.KEYCODE_DPAD_UP) {
            if (focused == wheelView) {
                if (continueCard.getVisibility() == View.VISIBLE
                        && (continueCard.current() != null || continueCard.isSetup())) {
                    continueCard.requestFocus();
                }
                return true;
            }
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (focused == wheelView) {
                return true;
            }
            if (focused == continueCard) {
                focusWheel();
                return true;
            }
            return super.dispatchKeyEvent(event);
        }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (focused == continueCard) {
                focusWheel();
                return true;
            }
            return super.dispatchKeyEvent(event);
        }
        return super.dispatchKeyEvent(event);
    }

    private void updateGreetingDate() {
        Calendar now = Calendar.getInstance();
        if (atAGlance != null) {
            atAGlance.setGreeting(TimeGreeting.greeting(now.get(Calendar.HOUR_OF_DAY)));
            atAGlance.setDate(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
                    .format(new Date()));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        refreshApps();
        updateGreetingDate();
        handler.removeCallbacks(greetingTicker);
        handler.postDelayed(greetingTicker, 60000);
        canWatchMedia = MediaAccess.canWatch(this);
        loadWeather();
        handler.removeCallbacks(weatherTicker);
        handler.postDelayed(weatherTicker, 30 * 60 * 1000);
        if (clockView != null) {
            clockView.start();
        }
        if (mediaSessions != null) {
            mediaSessions.start();
        }
        WatchService.start(this);
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (clockView != null) {
            clockView.stop();
        }
        handler.removeCallbacks(greetingTicker);
        handler.removeCallbacks(weatherTicker);
        handler.removeCallbacks(weatherRetry);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (mediaSessions != null) {
            mediaSessions.stop();
        }
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleCityIntent(intent);
        refreshApps();
    }

    private void handleCityIntent(Intent intent) {
        if (intent != null && intent.hasExtra(EXTRA_WEATHER_CITY)) {
            Prefs.setWeatherCity(this, intent.getStringExtra(EXTRA_WEATHER_CITY));
            loadWeather();
        }
    }

    private void applyWeather(Weather.Info info) {
        weatherWidget.setInfo(info);
        atAGlance.setWeather(info);
    }

    private void showWeatherUnavailable() {
        weatherWidget.setUnavailable();
        atAGlance.setWeather(null);
    }

    private void loadWeather() {
        if (weatherLoading) {
            return;
        }
        final String override = Prefs.weatherCity(this);
        final Weather.Info cached = Prefs.cachedWeather(this);
        if (cached != null) {
            applyWeather(cached);
        }
        handler.removeCallbacks(weatherRetry);
        weatherLoading = true;
        Weather.load(this, override, info -> {
            weatherLoading = false;
            if (info != null) {
                applyWeather(info);
            } else {
                if (cached == null) {
                    showWeatherUnavailable();
                }
                if (resumed) {
                    handler.postDelayed(weatherRetry, 60000);
                }
            }
        });
    }
}
