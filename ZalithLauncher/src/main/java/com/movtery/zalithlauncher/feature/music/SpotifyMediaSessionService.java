package com.movtery.zalithlauncher.feature.music;

import android.service.notification.NotificationListenerService;

/**
 * Grants KZ Launcher access to active media sessions after the user explicitly
 * enables Notification Access in Android settings. No notification contents
 * are read or stored by this service.
 */
public final class SpotifyMediaSessionService extends NotificationListenerService {
}
