/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.MediaSession
import androidx.media3.ui.PlayerNotificationManager
import com.example.musicapp.di.appContainerInstance
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.player.PlaybackState
import com.example.musicapp.domain.player.PlayerController
import com.example.musicapp.domain.usecase.UpdateLastPlayedUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val CHANNEL_ID = "music_channel"
private const val NOTIFICATION_ID = 1001

// MusicService: implementation Android của PlayerController.
class MusicService : Service(), PlayerController {

    inner class LocalBinder : Binder() {
        // getService: trả về chính service hiện tại cho activity bind.
        fun getService() = this@MusicService
    }

    private val binder = LocalBinder()
    private val updateLastPlayedUseCase: UpdateLastPlayedUseCase by lazy {
        appContainerInstance(applicationContext).updateLastPlayedUseCase
    }
    private val playbackNotificationProvider: PlaybackNotificationProvider by lazy {
        appContainerInstance(applicationContext).playbackNotificationProvider
    }

    private lateinit var player: ExoPlayer
    private var session: MediaSession? = null
    private var notifier: PlayerNotificationManager? = null
    private var playlist: List<Song> = emptyList()
    private var noisyReceiverRegistered = false

    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    // noisyAudioReceiver: tam dung nhac khi tai nghe bi rut hoac audio route bi mat.
    private val noisyAudioReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && player.isPlaying) {
                pause()
            }
        }
    }

    // onCreate: khởi tạo channel, player, session và notifier.
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        createPlayer()
        registerNoisyAudioReceiver()
        session = MediaSession.Builder(this, player).build()
        notifier = playbackNotificationProvider.create(
            context = this,
            session = checkNotNull(session),
            player = player,
            channelId = CHANNEL_ID,
            notificationId = NOTIFICATION_ID
        )
        attachPlayerListener()
        publishPlaybackState()
    }

    // onStartCommand: giữ service sống khi hệ thống cần khởi động lại.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    // onBind: trả binder cho activity hoặc fragment đã bind.
    override fun onBind(intent: Intent?): IBinder = binder

    // onDestroy: giải phóng tài nguyên player và notification.
    override fun onDestroy() {
        unregisterNoisyAudioReceiver()
        hideNotification()
        notifier?.setPlayer(null)
        session?.release()
        player.release()
        super.onDestroy()
    }

    // setPlaylist: nạp danh sách mới vào player và phát nếu cần.
    override fun setPlaylist(list: List<Song>, startIndex: Int, playNow: Boolean) {
        playlist = list
        val mediaItems = list.map { song ->
            MediaItem.Builder()
                .setUri(Uri.parse(song.mediaUri))
                .setMediaId(song.id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album ?: "")
                        .build()
                )
                .build()
        }

        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        if (playNow) {
            player.play()
        }
        publishPlaybackState()
    }

    // play: tiếp tục phát nhạc.
    override fun play() = player.play().also { publishPlaybackState() }

    // pause: tạm dừng nhạc.
    override fun pause() = player.pause().also { publishPlaybackState() }

    // toggle: đổi giữa play và pause.
    override fun toggle() {
        if (player.isPlaying) pause() else play()
    }

    // next: chuyển sang bài tiếp theo hoặc quay đầu danh sách.
    override fun next() {
        if (player.hasNextMediaItem()) {
            player.seekToNext()
        } else if (player.mediaItemCount > 0) {
            player.seekToDefaultPosition(0)
        }
        publishPlaybackState()
    }

    // previous: chuyển về bài trước hoặc nhảy cuối danh sách.
    override fun previous() {
        if (player.hasPreviousMediaItem()) {
            player.seekToPrevious()
        } else {
            val lastIndex = player.mediaItemCount - 1
            if (lastIndex >= 0) {
                player.seekToDefaultPosition(lastIndex)
            }
        }
        publishPlaybackState()
    }

    // seekTo: tua tới vị trí mili giây chỉ định.
    override fun seekTo(ms: Int) {
        player.seekTo(ms.toLong())
        publishPlaybackState()
    }

    // toggleShuffle: đảo trạng thái shuffle.
    override fun toggleShuffle() {
        val turnedOn = !player.shuffleModeEnabled
        player.shuffleModeEnabled = turnedOn
        if (turnedOn) {
            reshuffleKeepCurrent()
        }
        publishPlaybackState()
    }

    // toggleRepeatOne: đảo trạng thái repeat một bài.
    override fun toggleRepeatOne() {
        player.repeatMode = if (player.repeatMode == Player.REPEAT_MODE_ONE) {
            Player.REPEAT_MODE_OFF
        } else {
            Player.REPEAT_MODE_ONE
        }
        publishPlaybackState()
    }

    // stopAllAndQuit: dừng hẳn player và tự tắt service.
    fun stopAllAndQuit() {
        runCatching { player.stop() }
        stopForegroundCompat(removeNotification = true)
        stopSelf()
        publishPlaybackState()
    }

    // createNotificationChannel: tạo kênh thông báo phát nhạc cho Android 8+.
    private fun createNotificationChannel() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    // createPlayer: khởi tạo ExoPlayer với audio attribute cho media.
    private fun createPlayer() {
        player = ExoPlayer.Builder(this).build().apply {
            val attrs = androidx.media3.common.AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build()
            setAudioAttributes(attrs, true)
        }
    }

    // registerNoisyAudioReceiver: lang nghe su kien am thanh sap phat ra loa ngoai.
    private fun registerNoisyAudioReceiver() {
        if (noisyReceiverRegistered) return
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(noisyAudioReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(noisyAudioReceiver, filter)
        }
        noisyReceiverRegistered = true
    }

    // unregisterNoisyAudioReceiver: huy receiver dong khi service bi giai phong.
    private fun unregisterNoisyAudioReceiver() {
        if (!noisyReceiverRegistered) return
        unregisterReceiver(noisyAudioReceiver)
        noisyReceiverRegistered = false
    }

    // attachPlayerListener: cập nhật notification và state khi player thay đổi.
    private fun attachPlayerListener() {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                notifier?.setPlayer(player)
                if (isPlaying) {
                    showForegroundNow("Đang phát nhạc")
                } else {
                    stopForeground(false)
                }
                publishPlaybackState()
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED || state == Player.STATE_IDLE) {
                    notifier?.setPlayer(null)
                    hideNotification()
                }
                publishPlaybackState()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val song = playlist.getOrNull(player.currentMediaItemIndex) ?: return
                updateLastPlayedUseCase(song.id, System.currentTimeMillis())
                playlist = playlist.map {
                    if (it.id == song.id) it.copy(lastPlayedAt = System.currentTimeMillis()) else it
                }
                publishPlaybackState()
            }

            override fun onEvents(player: Player, events: Player.Events) {
                publishPlaybackState()
            }
        })
    }

    // reshuffleKeepCurrent: tạo shuffle order mới nhưng giữ bài hiện tại.
    private fun reshuffleKeepCurrent() {
        val count = player.mediaItemCount
        if (count <= 1) return
        player.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(count, System.currentTimeMillis()))
    }

    // publishPlaybackState: đẩy trạng thái player hiện tại sang StateFlow.
    private fun publishPlaybackState() {
        _playbackState.value = PlaybackState(
            currentSong = playlist.getOrNull(player.currentMediaItemIndex),
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.toInt().coerceAtLeast(0),
            durationMs = player.duration.toInt().coerceAtLeast(0),
            shuffleOn = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            hasPrevious = player.hasPreviousMediaItem(),
            hasNext = player.hasNextMediaItem()
        )
    }

    // showForegroundNow: đưa service lên foreground bằng notification gọn.
    private fun showForegroundNow(text: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Hòa đẹp trai siêu cấp vippro 9x ")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    // hideNotification: xóa notification và bỏ foreground service.
    private fun hideNotification() {
        stopForegroundCompat(removeNotification = true)
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    // stopForegroundCompat: gom xử lý foreground service tương thích theo phiên bản Android.
    @Suppress("DEPRECATION")
    private fun stopForegroundCompat(removeNotification: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(
                if (removeNotification) Service.STOP_FOREGROUND_REMOVE
                else Service.STOP_FOREGROUND_DETACH
            )
        } else {
            stopForeground(removeNotification)
        }
    }
}
