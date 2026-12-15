package io.github.endafk.tvlauncher;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

/**
 * Notification-listener fallback for unprivileged installs.
 *
 * Once the user grants notification access (or the installer grants it via
 * adb), the framework allows this listener to read active media sessions.
 * Playback notifications are also parsed directly for apps that post media
 * controls without exposing a MediaSession.
 */
public final class MediaNotificationListener extends NotificationListenerService {
    private static final String TAG = "TVLauncherMedia";

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        WatchService.start(this);
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active != null) {
                for (StatusBarNotification notification : active) {
                    captureIfPlaying(notification);
                }
            }
        } catch (Throwable t) {
            Log.d(TAG, "active notifications unavailable", t);
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        captureIfPlaying(sbn);
    }

    private void captureIfPlaying(StatusBarNotification sbn) {
        if (sbn == null) {
            return;
        }
        String pkg = sbn.getPackageName();
        if (MediaSessions.isIgnoredPackage(this, pkg)) {
            return;
        }
        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) {
            return;
        }
        Bundle extras = notification.extras;
        boolean media = Notification.CATEGORY_TRANSPORT.equals(notification.category)
                || extras.containsKey(Notification.EXTRA_MEDIA_SESSION);
        if (!media) {
            return;
        }
        // Active MediaSessions carry live state and artwork; only use the
        // notification as a fallback when no session is playing.
        if (MediaAccess.hasPlayingSession(this)) {
            return;
        }
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        if (isEmpty(title)) {
            title = extras.getCharSequence(Notification.EXTRA_TITLE_BIG);
        }
        if (isEmpty(title)) {
            title = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        }
        if (isEmpty(title)) {
            return;
        }
        String label = title.toString().trim();
        if (label.startsWith("/")) {
            label = label.substring(label.lastIndexOf('/') + 1);
        }
        if (label.isEmpty() || label.equals(pkg)) {
            return;
        }
        long position = 0;
        long duration = 0;
        int progress = extras.getInt(Notification.EXTRA_PROGRESS, -1);
        int max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0);
        if (progress >= 0 && max > 0) {
            position = progress;
            duration = max;
        }
        MediaSessions.Info cached = Prefs.cachedContinue(this);
        boolean matchesCached = cached != null && cached.packageName.equals(pkg)
                && cached.title.equals(label);
        boolean ongoing = sbn.isOngoing()
                || (notification.flags & Notification.FLAG_ONGOING_EVENT) != 0;
        if (!ongoing && !matchesCached) {
            return;
        }
        Prefs.cacheContinue(this, new MediaSessions.Info(
                pkg, label, "", null, position, duration, true));
        Log.d(TAG, "cached notification " + pkg + " \"" + label + "\"");
    }

    private static boolean isEmpty(CharSequence value) {
        return value == null || value.toString().trim().isEmpty();
    }
}
