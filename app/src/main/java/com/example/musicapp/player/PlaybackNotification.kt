/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.player

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.ui.PlayerNotificationManager

// PlaybackNotificationProvider: hợp đồng tạo notification playback.
interface PlaybackNotificationProvider {

    // create: cấu hình và trả về PlayerNotificationManager.
    fun create(
        context: Context,
        session: MediaSession,
        player: ExoPlayer,
        channelId: String,
        notificationId: Int
    ): PlayerNotificationManager
}

// DefaultPlaybackNotificationProvider: triển khai mặc định cho media notification.
data class DefaultPlaybackNotificationProvider(
    private val appName: String = "MusicApp"
) : PlaybackNotificationProvider {

    // create: dựng PlayerNotificationManager cho service phát nhạc.
    override fun create(
        context: Context,
        session: MediaSession,
        player: ExoPlayer,
        channelId: String,
        notificationId: Int
    ): PlayerNotificationManager {
        return PlayerNotificationManager.Builder(context, notificationId, channelId)
            .setChannelImportance(NotificationManager.IMPORTANCE_LOW)
            .setMediaDescriptionAdapter(
                DefaultMediaDescriptionAdapter(context = context, appName = appName)
            )
            .build()
            .apply {
                setSmallIcon(android.R.drawable.ic_media_play)
                @Suppress("DEPRECATION")
                setMediaSessionToken(session.sessionCompatToken)
                setPlayer(player)
            }
    }
}

// DefaultMediaDescriptionAdapter: mô tả bài hát trên notification.
data class DefaultMediaDescriptionAdapter(
    private val context: Context,
    private val appName: String
) : PlayerNotificationManager.MediaDescriptionAdapter {

    // getCurrentContentTitle: trả tiêu đề hiển thị trên notification.
    override fun getCurrentContentTitle(player: Player): CharSequence {
        return player.mediaMetadata.title ?: appName
    }

    // createCurrentContentIntent: mở app khi người dùng chạm notification.
    override fun createCurrentContentIntent(player: Player): PendingIntent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
    }

    // getCurrentContentText: trả tên nghệ sĩ nếu có.
    override fun getCurrentContentText(player: Player): CharSequence? {
        return player.mediaMetadata.artist
    }

    // getCurrentLargeIcon: chưa dùng ảnh lớn trên notification.
    override fun getCurrentLargeIcon(
        player: Player,
        callback: PlayerNotificationManager.BitmapCallback
    ): android.graphics.Bitmap? = null
}
