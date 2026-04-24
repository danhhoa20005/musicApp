/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.song

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.musicapp.R
import com.example.musicapp.databinding.RecyclerSongsBinding
import com.example.musicapp.di.appContainerInstance
import com.example.musicapp.domain.model.SongFilter
import com.example.musicapp.player.MusicService
import com.example.musicapp.presentation.viewmodel.ServiceConnectionViewModel
import com.example.musicapp.presentation.viewmodel.SongListViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlinx.coroutines.launch

private const val ARG_FILTER = "filter"

// createSongListFragment: tạo fragment theo bộ lọc cần hiển thị.
fun createSongListFragment(filter: SongFilter): SongListFragment {
    return SongListFragment().apply {
        arguments = Bundle().apply {
            putString(ARG_FILTER, filter.name)
        }
    }
}

// SongListFragment: hiển thị danh sách bài hát cho từng tab.
class SongListFragment : Fragment() {

    private var _binding: RecyclerSongsBinding? = null
    private val binding get() = _binding!!

    private val serviceVM: ServiceConnectionViewModel by activityViewModels()
    private val viewModel: SongListViewModel by viewModels()
    private lateinit var adapter: SongAdapter

    private val filter: SongFilter by lazy {
        val name = arguments?.getString(ARG_FILTER) ?: SongFilter.ALL.name
        runCatching { SongFilter.valueOf(name) }.getOrDefault(SongFilter.ALL)
    }

    // onCreateView: inflate layout danh sách bài hát.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = RecyclerSongsBinding.inflate(inflater, container, false)
        return binding.root
    }

    // onViewCreated: setup adapter, filter và collector dữ liệu.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindDependencies()
        setupRecyclerView()
        viewModel.setFilter(filter)

        if (!hasReadPermission()) {
            Toast.makeText(requireContext(), R.string.permission_audio_needed, Toast.LENGTH_SHORT)
                .show()
            showEmptyState(R.string.permission_audio_needed)
            return
        }

        collectSongs()
    }

    // bindDependencies: tiêm tay dependency từ AppContainer vào ViewModel.
    private fun bindDependencies() {
        val appContainer = appContainerInstance(requireContext())
        viewModel.bindDependencies(
            refreshLibraryUseCase = appContainer.refreshLibraryUseCase,
            musicRepository = appContainer.musicRepository
        )
    }

    // refreshSongs: cho fragment cha gọi khi cần đọc lại thư viện.
    fun refreshSongs() {
        if (hasReadPermission()) {
            viewModel.refresh()
        }
    }

    // setupRecyclerView: dựng RecyclerView với SongAdapter.
    private fun setupRecyclerView() {
        val appContainer = appContainerInstance(requireContext())
        adapter = SongAdapter(
            artworkResolver = appContainer.artworkResolver,
            defaultCoverUrl = appContainer.artistCoverProvider.getDefaultCoverUrl(),
            onClick = { _, position -> playSongAt(position) }
        )

        binding.recycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SongListFragment.adapter
        }
    }

    // playSongAt: phát bài hát tại vị trí đang chọn và mở player.
    private fun playSongAt(position: Int) {
        startMusicServiceIfNeeded()
        val service = serviceVM.controller.value
        val songs = adapter.currentList

        if (service == null) {
            Toast.makeText(requireContext(), R.string.service_not_ready, Toast.LENGTH_SHORT).show()
            return
        }

        service.setPlaylist(songs, position, true)
        expandNowPlayingSheet()
    }

    // expandNowPlayingSheet: hiển thị full player sau khi chọn bài.
    private fun expandNowPlayingSheet() {
        val sheet = requireActivity().findViewById<View>(R.id.nowPlayingSheet)
        val behavior = BottomSheetBehavior.from(sheet)
        sheet.visibility = View.VISIBLE
        behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    // collectSongs: lắng nghe flow bài hát và cập nhật giao diện.
    private fun collectSongs() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.songs.collect { songs ->
                    adapter.submitList(songs)
                    binding.textEmpty.isVisible = songs.isEmpty()
                }
            }
        }
    }

    // showEmptyState: hiển thị trạng thái rỗng với thông báo ngắn.
    private fun showEmptyState(@StringRes messageRes: Int) {
        adapter.submitList(emptyList())
        binding.textEmpty.setText(messageRes)
        binding.textEmpty.isVisible = true
    }

    // hasReadPermission: kiểm tra quyền đọc thư viện nhạc.
    private fun hasReadPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // startMusicServiceIfNeeded: đảm bảo MusicService đã được khởi chạy.
    private fun startMusicServiceIfNeeded() {
        val context = requireContext().applicationContext
        val intent = Intent(context, MusicService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            context.startService(intent)
        }
    }

    // onDestroyView: giải phóng binding của fragment.
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
