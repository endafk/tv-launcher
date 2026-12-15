package io.github.endafk.tvlauncher;

import android.content.Context;
import android.content.SharedPreferences;

/** Launcher preferences: cached weather and the last watched media item. */
public final class Prefs {
    private static final String FILE = "tv_launcher";
    private static final String KEY_WEATHER_CITY = "weather_city";
    private static final String KEY_CACHE_CITY = "weather_cache_city";
    private static final String KEY_CACHE_TEMP = "weather_cache_temp";
    private static final String KEY_CACHE_CODE = "weather_cache_code";
    private static final String KEY_CACHE_UPDATED = "weather_cache_updated";
    private static final String KEY_CACHE_FEELS = "weather_cache_feels";
    private static final String KEY_CACHE_HIGH = "weather_cache_high";
    private static final String KEY_CACHE_LOW = "weather_cache_low";
    private static final String KEY_CACHE_HOURS = "weather_cache_hours";
    private static final String KEY_CONTINUE_PACKAGE = "continue_package";
    private static final String KEY_CONTINUE_TITLE = "continue_title";
    private static final String KEY_CONTINUE_POSITION = "continue_position";
    private static final String KEY_CONTINUE_DURATION = "continue_duration";
    private static final String KEY_CONTINUE_UPDATED = "continue_updated";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String weatherCity(Context context) {
        return prefs(context).getString(KEY_WEATHER_CITY, "");
    }

    public static void setWeatherCity(Context context, String city) {
        prefs(context).edit().putString(KEY_WEATHER_CITY, city == null ? "" : city).commit();
    }

    public static void cacheWeather(Context context, Weather.Info info) {
        StringBuilder hours = new StringBuilder();
        for (Weather.Hour hour : info.hours) {
            if (hours.length() > 0) {
                hours.append(';');
            }
            hours.append(hour.label.replace('|', ' ')).append('|')
                    .append(hour.tempC).append('|').append(hour.code);
        }
        prefs(context).edit()
                .putString(KEY_CACHE_CITY, info.city)
                .putFloat(KEY_CACHE_TEMP, (float) info.tempC)
                .putInt(KEY_CACHE_CODE, info.code)
                .putLong(KEY_CACHE_UPDATED, info.updatedAt)
                .putFloat(KEY_CACHE_FEELS, (float) info.feelsLikeC)
                .putFloat(KEY_CACHE_HIGH, (float) info.highC)
                .putFloat(KEY_CACHE_LOW, (float) info.lowC)
                .putString(KEY_CACHE_HOURS, hours.toString())
                .commit();
    }

    public static Weather.Info cachedWeather(Context context) {
        SharedPreferences p = prefs(context);
        long updated = p.getLong(KEY_CACHE_UPDATED, 0L);
        if (updated == 0L) {
            return null;
        }
        float temp = p.getFloat(KEY_CACHE_TEMP, 0f);
        java.util.List<Weather.Hour> hours = new java.util.ArrayList<>();
        String encoded = p.getString(KEY_CACHE_HOURS, "");
        if (encoded != null && !encoded.isEmpty()) {
            for (String part : encoded.split(";")) {
                String[] fields = part.split("\\|", -1);
                if (fields.length == 3) {
                    try {
                        hours.add(new Weather.Hour(fields[0], Double.parseDouble(fields[1]),
                                Integer.parseInt(fields[2])));
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        return new Weather.Info(
                p.getString(KEY_CACHE_CITY, ""),
                temp,
                p.getInt(KEY_CACHE_CODE, 0),
                updated,
                p.getFloat(KEY_CACHE_FEELS, temp),
                p.getFloat(KEY_CACHE_HIGH, Float.NaN),
                p.getFloat(KEY_CACHE_LOW, Float.NaN),
                hours.toArray(new Weather.Hour[0]));
    }

    /**
     * Writes synchronously with commit(), not apply(), so the last watched item
     * is already on disk if the device is powered off right after playback.
     */
    public static void cacheContinue(Context context, MediaSessions.Info info) {
        prefs(context).edit()
                .putString(KEY_CONTINUE_PACKAGE, info.packageName)
                .putString(KEY_CONTINUE_TITLE, info.title)
                .putLong(KEY_CONTINUE_POSITION, info.positionMs)
                .putLong(KEY_CONTINUE_DURATION, info.durationMs)
                .putLong(KEY_CONTINUE_UPDATED, System.currentTimeMillis())
                .commit();
    }

    public static MediaSessions.Info cachedContinue(Context context) {
        SharedPreferences p = prefs(context);
        long updated = p.getLong(KEY_CONTINUE_UPDATED, 0L);
        String packageName = p.getString(KEY_CONTINUE_PACKAGE, "");
        String title = p.getString(KEY_CONTINUE_TITLE, "");
        if (updated == 0L || packageName == null || packageName.isEmpty()
                || title == null || title.isEmpty()) {
            return null;
        }
        return new MediaSessions.Info(packageName, title, "", null,
                p.getLong(KEY_CONTINUE_POSITION, 0L),
                p.getLong(KEY_CONTINUE_DURATION, 0L), false);
    }

    private Prefs() {
    }
}
