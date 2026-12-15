package io.github.endafk.tvlauncher;

import android.Manifest;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.provider.Settings;

import java.util.List;

/**
 * Resolves how the launcher is allowed to read other apps' media sessions.
 *
 * Privileged/system installs (MEDIA_CONTENT_CONTROL) need no user action.
 * Any other install can use this app's NotificationListenerService: once
 * notification access is granted, the framework lets that listener read the
 * active media sessions.
 */
final class MediaAccess {
    static final int NONE = 0;
    static final int PRIVILEGED = 1;
    static final int NOTIFICATION_LISTENER = 2;

    static ComponentName listenerComponent(Context context) {
        return new ComponentName(context, MediaNotificationListener.class);
    }

    static int mode(Context context) {
        if (hasPrivilegedAccess(context)) {
            return PRIVILEGED;
        }
        if (isNotificationAccessGranted(context)) {
            return NOTIFICATION_LISTENER;
        }
        return NONE;
    }

    static boolean canWatch(Context context) {
        return mode(context) != NONE;
    }

    /** The ComponentName argument for MediaSessionManager, or null for privileged access. */
    static ComponentName sessionListenerArg(Context context, int mode) {
        return mode == NOTIFICATION_LISTENER ? listenerComponent(context) : null;
    }

    static MediaSessionManager manager(Context context) {
        return (MediaSessionManager) context.getSystemService(Context.MEDIA_SESSION_SERVICE);
    }

    static boolean hasPrivilegedAccess(Context context) {
        if (context.checkCallingOrSelfPermission(Manifest.permission.MEDIA_CONTENT_CONTROL)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        MediaSessionManager manager = manager(context);
        if (manager == null) {
            return false;
        }
        try {
            manager.getActiveSessions(null);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean isNotificationAccessGranted(Context context) {
        ComponentName component = listenerComponent(context);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                NotificationManager nm = context.getSystemService(NotificationManager.class);
                if (nm != null) {
                    return nm.isNotificationListenerAccessGranted(component);
                }
            }
            String enabled = Settings.Secure.getString(context.getContentResolver(),
                    "enabled_notification_listeners");
            if (enabled == null || enabled.isEmpty()) {
                return false;
            }
            for (String item : enabled.split(":")) {
                if (component.equals(ComponentName.unflattenFromString(item))) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    static boolean hasPlayingSession(Context context) {
        int mode = mode(context);
        if (mode == NONE) {
            return false;
        }
        MediaSessionManager manager = manager(context);
        if (manager == null) {
            return false;
        }
        try {
            List<MediaController> sessions =
                    manager.getActiveSessions(sessionListenerArg(context, mode));
            if (sessions == null) {
                return false;
            }
            for (MediaController controller : sessions) {
                PlaybackState state = controller.getPlaybackState();
                if (state == null) {
                    continue;
                }
                int value = state.getState();
                if (value == PlaybackState.STATE_PLAYING
                        || value == PlaybackState.STATE_BUFFERING) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private MediaAccess() {
    }
}
