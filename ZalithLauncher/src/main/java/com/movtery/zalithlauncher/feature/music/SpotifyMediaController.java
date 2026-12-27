package com.movtery.zalithlauncher.feature.music;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.provider.Settings;
import android.text.TextUtils;

import java.util.List;

/** Minimal Spotify-only bridge to the Android MediaSession API. */
public final class SpotifyMediaController {
    private static final String SPOTIFY_PACKAGE = "com.spotify.music";

    private SpotifyMediaController() { }

    public static boolean hasNotificationAccess(Context context) {
        String enabled = Settings.Secure.getString(
                context.getContentResolver(),
                "enabled_notification_listeners"
        );
        return !TextUtils.isEmpty(enabled)
                && enabled.contains(context.getPackageName() + "/");
    }

    public static MediaController getController(Context context) {
        if (!hasNotificationAccess(context)) return null;
        try {
            MediaSessionManager manager = (MediaSessionManager)
                    context.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (manager == null) return null;
            ComponentName listener = new ComponentName(
                    context, SpotifyMediaSessionService.class);
            List<MediaController> sessions = manager.getActiveSessions(listener);
            for (MediaController controller : sessions) {
                if (SPOTIFY_PACKAGE.equals(controller.getPackageName())) {
                    return controller;
                }
            }
        } catch (SecurityException ignored) {
            // Notification access can be revoked while the launcher is open.
        }
        return null;
    }

    public static String getTitle(MediaController controller) {
        MediaMetadata metadata = controller == null ? null : controller.getMetadata();
        CharSequence value = metadata == null ? null
                : metadata.getText(MediaMetadata.METADATA_KEY_TITLE);
        return value == null ? "Spotify chưa phát nhạc" : value.toString();
    }

    public static String getArtist(MediaController controller) {
        MediaMetadata metadata = controller == null ? null : controller.getMetadata();
        CharSequence value = metadata == null ? null
                : metadata.getText(MediaMetadata.METADATA_KEY_ARTIST);
        return value == null ? "Mở Spotify để chọn bài hát" : value.toString();
    }

    public static Bitmap getArtwork(MediaController controller) {
        MediaMetadata metadata = controller == null ? null : controller.getMetadata();
        if (metadata == null) return null;
        Bitmap artwork = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
        return artwork != null ? artwork
                : metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
    }

    public static boolean isPlaying(MediaController controller) {
        if (controller == null || controller.getPlaybackState() == null) return false;
        return controller.getPlaybackState().getState() == PlaybackState.STATE_PLAYING
                || controller.getPlaybackState().getState() == PlaybackState.STATE_BUFFERING;
    }

    public static void previous(MediaController controller) {
        if (controller != null) controller.getTransportControls().skipToPrevious();
    }

    public static void toggle(MediaController controller) {
        if (controller == null) return;
        if (isPlaying(controller)) controller.getTransportControls().pause();
        else controller.getTransportControls().play();
    }

    public static void next(MediaController controller) {
        if (controller != null) controller.getTransportControls().skipToNext();
    }
}
