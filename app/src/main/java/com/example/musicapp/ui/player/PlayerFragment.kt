/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.player

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.musicapp.R
import com.example.musicapp.databinding.FragmentPlayerBinding
import com.example.musicapp.di.appContainerInstance
import com.example.musicapp.presentation.viewmodel.NowPlayingViewModel
import com.example.musicapp.presentation.viewmodel.ServiceConnectionViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlin.math.abs
import kotlinx.coroutines.launch

// PlayerFragment: hiển thị full player và nhận thao tác điều khiển.
class PlayerFragment : Fragment() {

    private var _binding: FragmentPlayerBinding? = null
    private val binding get() = _binding!!

    private val serviceVM: ServiceConnectionViewModel by activityViewModels()
    private val nowVM: NowPlayingViewModel by activityViewModels()

    // onCreateView: inflate layout player.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlayerBinding.inflate(inflater, container, false)
        return binding.root
    }

    // onViewCreated: setup listener UI và collect state player.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupBackHandling()
        setupActions()
        setupSeekBar()
        attachSwipeOnCover()
        collectPlayerState()
        collectServiceState()
    }

    // setupBackHandling: thu bottom sheet khi người dùng bấm back.
    private fun setupBackHandling() {
        val sheet = requireActivity().findViewById<View>(R.id.nowPlayingSheet)
        val behavior = BottomSheetBehavior.from(sheet)

        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (behavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                        behavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    } else {
                        isEnabled = false
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )

        binding.buttonBack.setOnClickListener {
            behavior.state = BottomSheetBehavior.STATE_COLLAPSED
        }
    }

        // setupActions: gắn click listener cho các nút điều khiển.
    private fun setupActions() {
        binding.buttonLove.setOnClickListener { nowVM.toggleFavorite() }
        binding.buttonPlayPause.setOnClickListener { serviceVM.controller.value?.toggle() }
        binding.buttonNext.setOnClickListener { serviceVM.controller.value?.next() }
        binding.buttonPrev.setOnClickListener { serviceVM.controller.value?.previous() }
        binding.buttonShuffle.setOnClickListener { serviceVM.controller.value?.toggleShuffle() }
        binding.buttonRepeat.setOnClickListener { serviceVM.controller.value?.toggleRepeatOne() }
    }

    // setupSeekBar: cho phép tua bài hát từ giao diện.
    private fun setupSeekBar() {
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    serviceVM.controller.value?.seekTo(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    // collectPlayerState: lắng nghe toàn bộ state để cập nhật UI.
    private fun collectPlayerState() {
        val appContainer = appContainerInstance(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    nowVM.currentSong.collect { song ->
                        binding.textTitle.text =
                            song?.title ?: getString(R.string.song_title_placeholder)
                        binding.textArtist.text =
                            song?.artist ?: getString(R.string.artist_placeholder)
                        binding.textTitle.isSelected = true
                        binding.textArtist.isSelected = true

                        Glide.with(binding.imageCover)
                            .load(
                                appContainer.artworkResolver.resolveArtwork(
                                    song,
                                    appContainer.artistCoverProvider.getDefaultCoverUrl()
                                )
                            )
                            .placeholder(R.drawable.ic_logo)
                            .error(R.drawable.ic_logo)
                            .fallback(R.drawable.ic_logo)
                            .transition(DrawableTransitionOptions.withCrossFade())
                            .centerCrop()
                            .into(binding.imageCover)

                        updateLoveIcon(song?.isFavorite == true)
                    }
                }

                launch {
                    nowVM.isPlaying.collect { playing ->
                        binding.buttonPlayPause.setImageResource(
                            if (playing) R.drawable.ic_pause else R.drawable.ic_play
                        )
                    }
                }

                launch {
                    nowVM.shuffleOn.collect { enabled ->
                        binding.buttonShuffle.isSelected = enabled
                        binding.buttonShuffle.imageAlpha = if (enabled) 255 else 120
                    }
                }

                launch {
                    nowVM.repeatMode.collect { mode ->
                        val repeatOne = mode == Player.REPEAT_MODE_ONE
                        binding.buttonRepeat.setImageResource(
                            if (repeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                        )
                        binding.buttonRepeat.imageAlpha = if (repeatOne) 255 else 120
                    }
                }

                launch {
                    nowVM.durationMs.collect { duration ->
                        val safeDuration = duration.coerceAtLeast(0)
                        binding.seekBar.max = safeDuration
                        binding.textDuration.text = formatTime(safeDuration)
                    }
                }

                launch {
                    nowVM.positionMs.collect { position ->
                        if (binding.seekBar.max > 0) {
                            binding.seekBar.progress = position
                            binding.textElapsed.text = formatTime(position)
                        } else {
                            binding.textElapsed.text = "0:00"
                        }
                    }
                }
            }
        }
    }

    // collectServiceState: bật tắt control khi service thay đổi.
    private fun collectServiceState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                serviceVM.controller.collect { controller ->
                    setControlsEnabled(controller != null)
                }
            }
        }
    }

    // setControlsEnabled: khóa mở các nút khi service chưa sẵn sàng.
    private fun setControlsEnabled(enabled: Boolean) {
        binding.buttonPlayPause.isEnabled = enabled
        binding.buttonNext.isEnabled = enabled
        binding.buttonPrev.isEnabled = enabled
        binding.buttonShuffle.isEnabled = enabled
        binding.buttonRepeat.isEnabled = enabled
        binding.seekBar.isEnabled = enabled

        val alpha = if (enabled) 1f else 0.5f
        binding.buttonPlayPause.alpha = alpha
        binding.buttonNext.alpha = alpha
        binding.buttonPrev.alpha = alpha
        binding.buttonShuffle.alpha = alpha
        binding.buttonRepeat.alpha = alpha
        binding.seekBar.alpha = alpha
    }

    // attachSwipeOnCover: vuốt ảnh trái phải để chuyển bài.
    private fun attachSwipeOnCover() {
        var downX = 0f
        val threshold = 80f

        binding.imageCover.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val deltaX = event.x - downX
                    if (abs(deltaX) > threshold) {
                        if (deltaX < 0) {
                            serviceVM.controller.value?.next()
                        } else {
                            serviceVM.controller.value?.previous()
                        }
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    // updateLoveIcon: đổi icon yêu thích theo state hiện tại.
    private fun updateLoveIcon(isFavorite: Boolean) {
        binding.buttonLove.setImageResource(
            if (isFavorite) R.drawable.ic_love2 else R.drawable.ic_love1
        )
    }

    // formatTime: đổi mili giây sang chuỗi m:ss.
    private fun formatTime(ms: Int): String {
        val totalSeconds = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }

    // onDestroyView: giải phóng binding của player.
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
