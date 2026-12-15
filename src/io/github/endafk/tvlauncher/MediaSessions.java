package io.github.endafk.tvlauncher;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.List;

/**
 * Continue Watching source: reads the active media sessions and reports the
 * most relevant video session. Prefers a playing session, then any with
 * metadata. Works with MEDIA_CONTENT_CONTROL (system install) or with this
 * app's notification listener access (normal install).
 */
public final class MediaSessions {
    private static final String TAG = "TVLauncherMedia";

    /**
     * Packages whose MediaSession mirrors a remote device (KDE Connect) or is
     * not media playback; these must never become the last-watched card.
     */
    static boolean isIgnoredPackage(Context context, String pkg) {
        if (pkg == null || pkg.isEmpty() || pkg.equals(context.getPackageName())) {
            return true;
        }
        return "android".equals(pkg)
                || "com.android.systemui".equals(pkg)
                || "com.android.bluetooth".equals(pkg)
                || "org.kde.kdeconnect_tp".equals(pkg)
                || "com.oneterra.kdeconnecttv".equals(pkg);
    }

    public static final class Info {
        public final String packageName;
        public final String title;
        public final String subtitle;
        public final Bitmap artwork;
        public final long positionMs;
        public final long durationMs;
        public final boolean playing;

        public Info(String packageName, String title, String subtitle, Bitmap artwork,
                    long positionMs, long durationMs, boolean playing) {
            this.packageName = packageName;
            this.title = title;
            this.subtitle = subtitle;
            this.artwork = artwork;
            this.positionMs = positionMs;
            this.durationMs = durationMs;
            this.playing = playing;
        }
    }

    public interface Listener {
        void onSession(Info info);
    }

    private final Context context;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private MediaSessionManager manager;
    private MediaController controller;
    private ComponentName listenerArg;
    private boolean running;

    private final MediaSessionManager.OnActiveSessionsChangedListener activeListener =
            sessions -> refresh(sessions);

    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            refresh(null);
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            refresh(null);
        }

        @Override
        public void onSessionDestroyed() {
            refresh(null);
        }
    };

    public MediaSessions(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
    }

    /**
     * Starts or re-checks media access. Safe to call on every resume: if access
     * was granted while the launcher was paused, the listener is registered now.
     */
    public void start() {
        manager = MediaAccess.manager(context);
        if (manager == null) {
            Log.e(TAG, "no MediaSessionManager");
            deliver(null);
            return;
        }
        int mode = MediaAccess.mode(context);
        if (mode == MediaAccess.NONE) {
            stopInternal();
            deliver(null);
            return;
        }
        ComponentName arg = MediaAccess.sessionListenerArg(context, mode);
        boolean sameArg = arg == null ? listenerArg == null : arg.equals(listenerArg);
        if (running && sameArg) {
            refresh(null);
            return;
        }
        stopInternal();
        Log.d(TAG, "start mode=" + mode);
        try {
            listenerArg = arg;
            manager.addOnActiveSessionsChangedListener(activeListener, listenerArg);
            running = true;
            refresh(manager.getActiveSessions(listenerArg));
        } catch (SecurityException e) {
            Log.w(TAG, "media session access denied", e);
            stopInternal();
            deliver(null);
        }
    }

    public void stop() {
        stopInternal();
        main.removeCallbacksAndMessages(null);
    }

    private void stopInternal() {
        running = false;
        try {
            if (manager != null) {
                manager.removeOnActiveSessionsChangedListener(activeListener);
            }
        } catch (Throwable ignored) {
        }
        listenerArg = null;
        detach();
    }

    private void refresh(List<MediaController> sessions) {
        if (!running) {
            return;
        }
        if (sessions == null) {
            try {
                sessions = manager == null ? null : manager.getActiveSessions(listenerArg);
            } catch (SecurityException e) {
                sessions = null;
            }
        }
        if (sessions == null) {
            detach();
            deliver(null);
            return;
        }

        MediaController best = null;
        Info bestInfo = null;
        int bestRank = -1;
        Info cached = Prefs.cachedContinue(context);
        for (MediaController candidate : sessions) {
            Info info = read(candidate);
            if (info == null) {
                continue;
            }
            int rank;
            if (info.playing) {
                rank = 2;
            } else if (matches(cached, info)) {
                rank = 1;
            } else {
                // Paused leftovers from unrelated apps must not replace the
                // last thing that actually played.
                continue;
            }
            if (bestInfo == null || rank > bestRank
                    || (rank == bestRank && info.durationMs > 0 && bestInfo.durationMs == 0)) {
                best = candidate;
                bestInfo = info;
                bestRank = rank;
            }
            if (rank == 2) {
                break;
            }
        }

        if (best == null) {
            detach();
            deliver(null);
            return;
        }
        if (best != controller) {
            detach();
            controller = best;
            try {
                controller.registerCallback(callback);
            } catch (Throwable ignored) {
            }
        }
        deliver(bestInfo);
    }

    private static boolean matches(Info cached, Info info) {
        return cached != null && info != null
                && cached.packageName.equals(info.packageName)
                && cached.title.equals(info.title);
    }

    private Info read(MediaController session) {
        try {
            if (isIgnoredPackage(context, session.getPackageName())) {
                return null;
            }
            MediaMetadata metadata = session.getMetadata();
            PlaybackState state = session.getPlaybackState();
            if (metadata == null && state == null) {
                return null;
            }
            CharSequence title = null;
            CharSequence subtitle = null;
            Bitmap artwork = null;
            long duration = 0;
            if (metadata != null) {
                if (metadata.getDescription() != null) {
                    title = metadata.getDescription().getTitle();
                    subtitle = metadata.getDescription().getSubtitle();
                    artwork = metadata.getDescription().getIconBitmap();
                }
                if (title == null) {
                    title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
                }
                if (subtitle == null) {
                    subtitle = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST);
                }
                if (artwork == null) {
                    artwork = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                }
                if (artwork == null) {
                    artwork = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
                }
                duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION);
            }
            long position = state == null ? 0 : state.getPosition();
            boolean playing = state != null && (state.getState() == PlaybackState.STATE_PLAYING
                    || state.getState() == PlaybackState.STATE_BUFFERING);
            boolean hasTitle = title != null && !title.toString().trim().isEmpty();
            if (!hasTitle && artwork == null && duration <= 0) {
                return null;
            }
            String name = hasTitle ? title.toString() : session.getPackageName();
            if (name.startsWith("/")) {
                name = name.substring(name.lastIndexOf('/') + 1);
            }
            String sub = subtitle == null ? "" : subtitle.toString();
            return new Info(session.getPackageName(), name, sub, artwork,
                    Math.max(0, position), Math.max(0, duration), playing);
        } catch (Throwable t) {
            Log.e(TAG, "session read failed", t);
            return null;
        }
    }

    private void detach() {
        if (controller != null) {
            try {
                controller.unregisterCallback(callback);
            } catch (Throwable ignored) {
            }
            controller = null;
        }
    }

    private void deliver(final Info info) {
        main.post(() -> listener.onSession(info));
    }
}
