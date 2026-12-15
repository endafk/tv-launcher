package io.github.endafk.tvlauncher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.util.List;

/**
 * Lightweight background watcher for Continue Watching. It polls the active
 * media sessions and records whatever is actually playing. When nothing is
 * playing it leaves the stored record untouched, so a video that was closed
 * gracefully stays on the home screen.
 */
public final class WatchService extends Service {
    private static final String TAG = "TVLauncherWatch";
    private static final String CHANNEL_ID = "continue_watching";
    private static final int NOTIFICATION_ID = 11;
    private static final long POLL_MS = 30_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaSessionManager manager;
    private ComponentName listenerArg;
    private boolean registered;

    private final MediaSessionManager.OnActiveSessionsChangedListener listener =
            sessions -> capture();

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            capture();
            handler.postDelayed(this, POLL_MS);
        }
    };

    public static void start(Context context) {
        if (!MediaAccess.canWatch(context)) {
            return;
        }
        Intent intent = new Intent(context, WatchService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Throwable t) {
            Log.e(TAG, "service start failed", t);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NOTIFICATION_ID, notification());
        int mode = MediaAccess.mode(this);
        manager = MediaAccess.manager(this);
        if (manager == null || mode == MediaAccess.NONE) {
            stopSelf();
            return;
        }
        listenerArg = MediaAccess.sessionListenerArg(this, mode);
        try {
            manager.addOnActiveSessionsChangedListener(listener, listenerArg);
            registered = true;
        } catch (Throwable t) {
            Log.e(TAG, "cannot register session listener", t);
        }
        handler.post(poll);
    }

    private Notification notification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                        "Continue Watching", NotificationManager.IMPORTANCE_MIN);
                channel.setShowBadge(false);
                channel.setSound(null, null);
                nm.createNotificationChannel(channel);
            }
        }
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pending = PendingIntent.getActivity(this, 0, open, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Continue Watching")
                .setContentText("Remembering what you watched")
                .setContentIntent(pending)
                .setOngoing(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!MediaAccess.canWatch(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        handler.removeCallbacks(poll);
        handler.post(poll);
        return START_STICKY;
    }

    private void capture() {
        if (manager == null) {
            return;
        }
        try {
            int mode = MediaAccess.mode(this);
            if (mode == MediaAccess.NONE) {
                return;
            }
            ComponentName arg = MediaAccess.sessionListenerArg(this, mode);
            List<MediaController> sessions = manager.getActiveSessions(arg);
            if (sessions == null || sessions.isEmpty()) {
                return;
            }
            for (MediaController controller : sessions) {
                if (MediaSessions.isIgnoredPackage(this, controller.getPackageName())) {
                    continue;
                }
                PlaybackState state = controller.getPlaybackState();
                if (state == null) {
                    continue;
                }
                boolean playing = state.getState() == PlaybackState.STATE_PLAYING
                        || state.getState() == PlaybackState.STATE_BUFFERING;
                if (!playing) {
                    continue;
                }
                MediaMetadata metadata = controller.getMetadata();
                if (metadata == null) {
                    continue;
                }
                CharSequence title = null;
                if (metadata.getDescription() != null) {
                    title = metadata.getDescription().getTitle();
                }
                if (title == null) {
                    title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
                }
                if (title == null || title.toString().trim().isEmpty()
                        || title.toString().equals(controller.getPackageName())
                        || controller.getPackageName().equals(getPackageName())) {
                    continue;
                }
                long duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION);
                long position = Math.max(0, state.getPosition());
                String label = title.toString();
                if (label.startsWith("/")) {
                    label = label.substring(label.lastIndexOf('/') + 1);
                }
                Prefs.cacheContinue(this, new MediaSessions.Info(
                        controller.getPackageName(), label, "", null,
                        position, Math.max(0, duration), true));
                Log.d(TAG, "cached " + controller.getPackageName() + " \""
                        + label + "\" " + position + "/" + duration);
                return;
            }
        } catch (Throwable t) {
            Log.d(TAG, "poll failed", t);
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(poll);
        if (registered && manager != null) {
            try {
                manager.removeOnActiveSessionsChangedListener(listener);
            } catch (Throwable ignored) {
            }
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
