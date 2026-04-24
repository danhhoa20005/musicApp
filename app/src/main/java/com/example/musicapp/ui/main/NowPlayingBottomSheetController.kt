/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.main

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.musicapp.R
import com.example.musicapp.databinding.ActivityMainBinding
import com.example.musicapp.di.appContainerInstance
import com.example.musicapp.presentation.viewmodel.NowPlayingViewModel
import com.example.musicapp.presentation.viewmodel.ServiceConnectionViewModel
import com.example.musicapp.ui.player.PlayerFragment
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlinx.coroutines.launch

// NowPlayingBottomSheetController: điều khiển mini player và full player ở MainActivity.
class NowPlayingBottomSheetController(
    private val activity: AppCompatActivity,
    private val binding: ActivityMainBinding,
    private val nowVM: NowPlayingViewModel,
    private val serviceVM: ServiceConnectionViewModel
) {

    private lateinit var bottomSheetBehavior: BottomSheetBehavior<*>

    // init: khởi tạo bottom sheet và collector UI.
    fun init() {
        setupBottomSheet()
        observeState()
    }

    // expand: mở full player từ activity hoặc fragment.
    fun expand() {
        binding.nowPlayingSheet.post {
            if (::bottomSheetBehavior.isInitialized) {
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            }
        }
    }

    // setupBottomSheet: cấu hình behavior, mini control và fragment player.
    private fun setupBottomSheet() {
        val sheet = binding.nowPlayingSheet
        val peekBinding = binding.peek
        val peekRoot = peekBinding.root

        bottomSheetBehavior = BottomSheetBehavior.from(sheet).apply {
            isDraggable = true
            isFitToContents = true
            isHideable = true
            state = BottomSheetBehavior.STATE_HIDDEN
            try {
                setPeekHeight(
                    activity.resources.getDimensionPixelSize(R.dimen.peek_68dp),
                    true
                )
            } catch (_: Throwable) {
            }
        }

        sheet.visibility = View.GONE
        peekRoot.visibility = View.GONE
        peekRoot.alpha = 0f

        bottomSheetBehavior.addBottomSheetCallback(object :
            BottomSheetBehavior.BottomSheetCallback() {
            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                peekRoot.alpha = 1f - slideOffset.coerceIn(0f, 1f)
            }

            override fun onStateChanged(bottomSheet: View, newState: Int) {
                when (newState) {
                    BottomSheetBehavior.STATE_EXPANDED -> {
                        peekRoot.visibility = View.GONE
                        peekRoot.alpha = 0f
                    }
                    BottomSheetBehavior.STATE_COLLAPSED -> {
                        peekRoot.visibility = View.VISIBLE
                        peekRoot.alpha = 1f
                    }
                    BottomSheetBehavior.STATE_HIDDEN -> {
                        sheet.visibility = View.GONE
                        peekRoot.visibility = View.GONE
                        peekRoot.alpha = 0f
                    }
                }
            }
        })

        sheet.setOnClickListener {
            bottomSheetBehavior.state =
                if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_COLLAPSED) {
                    BottomSheetBehavior.STATE_EXPANDED
                } else {
                    BottomSheetBehavior.STATE_COLLAPSED
                }
        }

        if (activity.supportFragmentManager.findFragmentById(R.id.playerSheetContainer) == null) {
            activity.supportFragmentManager.beginTransaction()
                .replace(R.id.playerSheetContainer, PlayerFragment())
                .commit()
        }

        peekBinding.btnPrev.setOnClickListener {
            serviceVM.controller.value?.previous()
            updatePrevNextEnabled()
        }
        peekBinding.buttonPlayPause.setOnClickListener {
            serviceVM.controller.value?.toggle()
            updatePlayPauseIcon(!nowVM.isPlaying.value)
        }
        peekBinding.btnNext.setOnClickListener {
            serviceVM.controller.value?.next()
            updatePrevNextEnabled()
        }
    }

    // observeState: collect flow từ ViewModel và cập nhật mini player.
    private fun observeState() {
        val appContainer = appContainerInstance(activity)
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    nowVM.currentSong.collect { song ->
                        val sheet = binding.nowPlayingSheet
                        val peekBinding = binding.peek
                        val peekRoot = peekBinding.root

                        val visible = song != null
                        sheet.visibility = if (visible) View.VISIBLE else View.GONE

                        if (!visible) {
                            runCatching { bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN }
                            peekRoot.visibility = View.GONE
                            peekRoot.alpha = 0f
                            return@collect
                        }

                        if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_HIDDEN) {
                            bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                            peekRoot.visibility = View.VISIBLE
                            peekRoot.alpha = 1f
                        }

                        peekBinding.nowPlayingTitle.text =
                            song.title.ifBlank { activity.getString(R.string.song_title_placeholder) }
                        peekBinding.nowPlayingArtist.text =
                            song.artist ?: activity.getString(R.string.artist_placeholder)

                        Glide.with(peekBinding.nowPlayingCover)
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
                            .into(peekBinding.nowPlayingCover)

                        updatePrevNextEnabled()
                    }
                }

                launch {
                    nowVM.isPlaying.collect(::updatePlayPauseIcon)
                }

                launch {
                    serviceVM.controller.collect {
                        updatePlayPauseIcon(nowVM.isPlaying.value)
                        updatePrevNextEnabled()
                    }
                }
            }
        }
    }

    // updatePlayPauseIcon: đổi icon mini player theo trạng thái phát.
    private fun updatePlayPauseIcon(playing: Boolean) {
        binding.peek.buttonPlayPause.setImageResource(
            if (playing) R.drawable.ic_pause else R.drawable.ic_play
        )
        binding.peek.buttonPlayPause.contentDescription = activity.getString(
            if (playing) R.string.pause else R.string.play
        )
    }

    // updatePrevNextEnabled: bật tắt nút prev và next của mini player.
    private fun updatePrevNextEnabled() {
        val hasPrev = nowVM.hasPrevious.value
        val hasNext = nowVM.hasNext.value

        binding.peek.btnPrev.isEnabled = hasPrev
        binding.peek.btnNext.isEnabled = hasNext
        binding.peek.btnPrev.alpha = if (hasPrev) 1f else 0.4f
        binding.peek.btnNext.alpha = if (hasNext) 1f else 0.4f
    }
}
