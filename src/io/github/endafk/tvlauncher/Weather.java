package io.github.endafk.tvlauncher;

// Weather lookup logic adapted from tvOS Launcher (Copyright 2026 techgenius),
// licensed under the Apache License 2.0.

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Keyless weather from Open-Meteo. By default the location is resolved
 * automatically from the public IP, so the user never has to enter a city.
 * An optional city override can be stored with the {@code weather_city} extra.
 */
public final class Weather {
    private static final String TAG = "TVLauncherWeather";
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static final class Hour {
        public final String label;
        public final double tempC;
        public final int code;

        public Hour(String label, double tempC, int code) {
            this.label = label;
            this.tempC = tempC;
            this.code = code;
        }
    }

    public static final class Info {
        public final String city;
        public final double tempC;
        public final int code;
        public final String description;
        public final long updatedAt;
        public final double feelsLikeC;
        public final double highC;
        public final double lowC;
        public final Hour[] hours;

        public Info(String city, double tempC, int code, long updatedAt) {
            this(city, tempC, code, updatedAt, tempC, Double.NaN, Double.NaN, new Hour[0]);
        }

        public Info(String city, double tempC, int code, long updatedAt,
                    double feelsLikeC, double highC, double lowC, Hour[] hours) {
            this.city = city;
            this.tempC = tempC;
            this.code = code;
            this.description = describe(code);
            this.updatedAt = updatedAt;
            this.feelsLikeC = feelsLikeC;
            this.highC = highC;
            this.lowC = lowC;
            this.hours = hours == null ? new Hour[0] : hours;
        }
    }

    public interface Callback {
        void onWeather(Info info);
    }

    public static void load(final Context context, final String cityOverride, Callback callback) {
        final String override = cityOverride == null ? "" : cityOverride.trim();
        EXEC.execute(() -> {
            final Info info = fetch(override);
            if (info != null) {
                Prefs.cacheWeather(context, info);
            }
            MAIN.post(() -> callback.onWeather(info));
        });
    }

    private static Info fetch(String override) {
        try {
            double latitude;
            double longitude;
            String city;
            if (!override.isEmpty()) {
                JSONObject place = geocode(override);
                if (place == null) {
                    Log.e(TAG, "override geocode failed: " + override);
                    return null;
                }
                latitude = coord(place, "latitude");
                longitude = coord(place, "longitude");
                city = cityLabel(place);
            } else {
                JSONObject ip = ipLocation();
                if (ip == null) {
                    Log.e(TAG, "ip location failed");
                    return null;
                }
                latitude = coord(ip, "latitude");
                longitude = coord(ip, "longitude");
                city = ip.optString("city", "");
                if (city == null || city.trim().isEmpty()) {
                    city = "Here";
                }
            }
            if (!validCoords(latitude, longitude)) {
                Log.e(TAG, "invalid coordinates for " + city);
                return null;
            }

            String url = "https://api.open-meteo.com/v1/forecast"
                    + "?latitude=" + latitude + "&longitude=" + longitude
                    + "&current=temperature_2m,apparent_temperature,weather_code"
                    + "&hourly=temperature_2m,weather_code"
                    + "&daily=temperature_2m_max,temperature_2m_min"
                    + "&forecast_days=2&timezone=auto";
            JSONObject weather = getJson(url);
            if (weather == null) {
                try {
                    Thread.sleep(800);
                } catch (InterruptedException ignored) {
                }
                weather = getJson(url);
            }
            if (weather == null || !weather.has("current")) {
                Log.e(TAG, "open-meteo failed for " + city);
                return null;
            }
            JSONObject current = weather.getJSONObject("current");
            double temperature = current.getDouble("temperature_2m");
            int code = current.getInt("weather_code");
            double feels = current.optDouble("apparent_temperature", temperature);
            double high = Double.NaN;
            double low = Double.NaN;
            try {
                JSONObject daily = weather.getJSONObject("daily");
                high = daily.getJSONArray("temperature_2m_max").getDouble(0);
                low = daily.getJSONArray("temperature_2m_min").getDouble(0);
            } catch (Throwable ignored) {
            }
            Hour[] hours = parseHours(weather, current);
            Log.d(TAG, city + " " + Math.round(temperature) + "C code=" + code
                    + " feels=" + Math.round(feels) + " hours=" + hours.length);
            return new Info(city, temperature, code, System.currentTimeMillis(),
                    feels, high, low, hours);
        } catch (Throwable t) {
            Log.e(TAG, "weather failed: " + t);
            return null;
        }
    }

    private static Hour[] parseHours(JSONObject weather, JSONObject current) {
        try {
            JSONObject hourly = weather.optJSONObject("hourly");
            if (hourly == null) {
                return new Hour[0];
            }
            JSONArray times = hourly.getJSONArray("time");
            JSONArray temps = hourly.getJSONArray("temperature_2m");
            JSONArray codes = hourly.getJSONArray("weather_code");
            String now = current.optString("time", "");
            if (now.length() > 13) {
                now = now.substring(0, 13);
            }
            int start = 0;
            for (int i = 0; i < times.length(); i++) {
                if (!now.isEmpty() && times.getString(i).startsWith(now)) {
                    start = i;
                    break;
                }
            }
            int count = Math.max(0, Math.min(4, times.length() - start));
            Hour[] hours = new Hour[count];
            for (int i = 0; i < count; i++) {
                int index = start + i;
                String label = i == 0 ? "Now" : hourLabel(times.getString(index));
                hours[i] = new Hour(label, temps.getDouble(index), codes.getInt(index));
            }
            return hours;
        } catch (Throwable t) {
            Log.e(TAG, "hourly parse failed: " + t);
            return new Hour[0];
        }
    }

    private static String hourLabel(String iso) {
        try {
            int hour = Integer.parseInt(iso.substring(11, 13));
            int h12 = hour % 12;
            if (h12 == 0) {
                h12 = 12;
            }
            return h12 + (hour < 12 ? " AM" : " PM");
        } catch (Throwable t) {
            return "";
        }
    }

    private static JSONObject ipLocation() {
        try {
            JSONObject j = getJson("https://ipwho.is/");
            if (j != null && j.optBoolean("success", false) && hasCoords(j)) {
                return j;
            }
        } catch (Throwable ignored) {
        }
        try {
            JSONObject j = getJson("https://get.geojs.io/v1/ip/geo.json");
            if (hasCoords(j)) {
                return j;
            }
        } catch (Throwable ignored) {
        }
        try {
            JSONObject j = getJson("https://freeipapi.com/api/json");
            if (hasCoords(j)) {
                String city = j.optString("cityName", "");
                if (!city.isEmpty()) {
                    j.put("city", city);
                }
                return j;
            }
        } catch (Throwable ignored) {
        }
        try {
            JSONObject j = getJson("https://ipapi.co/json/");
            if (j != null && !j.optBoolean("error", false) && hasCoords(j)) {
                return j;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static JSONObject geocode(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        try {
            String query = URLEncoder.encode(name.trim(), "UTF-8");
            JSONObject j = getJson("https://geocoding-api.open-meteo.com/v1/search"
                    + "?count=1&language=en&name=" + query);
            if (j == null || !j.has("results")) {
                return null;
            }
            JSONArray results = j.getJSONArray("results");
            return results.length() == 0 ? null : results.getJSONObject(0);
        } catch (Throwable t) {
            Log.e(TAG, "geocode failed: " + t);
            return null;
        }
    }

    private static String cityLabel(JSONObject place) {
        String name = place.optString("name", "");
        String country = place.optString("country", "");
        if (country == null || country.isEmpty()) {
            return name;
        }
        return name + ", " + country;
    }

    private static boolean hasCoords(JSONObject object) {
        if (object == null) {
            return false;
        }
        return validCoords(coord(object, "latitude"), coord(object, "longitude"));
    }

    private static boolean validCoords(double latitude, double longitude) {
        return !Double.isNaN(latitude) && !Double.isNaN(longitude)
                && latitude >= -90 && latitude <= 90
                && longitude >= -180 && longitude <= 180;
    }

    private static double coord(JSONObject object, String key) {
        try {
            return Double.parseDouble(object.get(key).toString());
        } catch (Throwable t) {
            return Double.NaN;
        }
    }

    private static JSONObject getJson(String address) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "TVLauncher/1.0");
            int status = connection.getResponseCode();
            if (status != 200) {
                Log.d(TAG, "http " + status + " " + address);
                return null;
            }
            try (InputStream in = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                return new JSONObject(body.toString());
            }
        } catch (Throwable t) {
            Log.d(TAG, "request failed " + address + ": " + t);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static String describe(int code) {
        if (code == 0) return "Clear sky";
        if (code == 1) return "Mainly clear";
        if (code == 2) return "Partly cloudy";
        if (code == 3) return "Overcast";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 57) return "Drizzle";
        if (code >= 61 && code <= 67) return "Rain";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Showers";
        if (code == 85 || code == 86) return "Snow showers";
        if (code >= 95) return "Thunderstorm";
        return "Weather";
    }

    private Weather() {
    }
}
