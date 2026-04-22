package com.example.musicapp.ui.artist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.musicapp.R
import com.example.musicapp.databinding.FragmentArtistSongsBinding
import com.example.musicapp.domain.model.Song
import com.example.musicapp.presentation.viewmodel.ArtistSongsViewModel
import com.example.musicapp.presentation.viewmodel.ServiceConnectionViewModel
import com.example.musicapp.ui.common.appContainer
import com.example.musicapp.ui.main.MainActivity
import com.example.musicapp.ui.song.SongAdapter
import kotlinx.coroutines.launch

// ArtistFragment: hiển thị bài hát của một nghệ sĩ.
@Suppress("DEPRECATION")
class ArtistFragment : Fragment() {

    private var _binding: FragmentArtistSongsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ArtistSongsViewModel by viewModels()
    private val serviceVM: ServiceConnectionViewModel by activityViewModels()

    private lateinit var songAdapter: SongAdapter
    private var currentSongs: List<Song> = emptyList()
    private var artistName: String = ""
    private var artistCoverUrl: String? = null

    // onCreate: đọc tham số điều hướng và chuẩn bị state ban đầu.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
        artistName = arguments?.getString("artistName").orEmpty()
        artistCoverUrl = arguments?.getString("artistCoverUrl")?.takeIf { it.isNotBlank() }
        viewModel.setArtistName(artistName)
    }

    // onCreateView: inflate layout chi tiết nghệ sĩ.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentArtistSongsBinding.inflate(inflater, container, false)
        return binding.root
    }

    // onViewCreated: setup header, recycler và collectors.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindDependencies()
        setupHeader()
        setupRecyclerView()
        collectSongs()
        handleBackPressed()
    }

    // bindDependencies: tiêm tay dependency từ AppContainer vào ViewModel.
    private fun bindDependencies() {
        viewModel.bindDependencies(requireContext().appContainer().getSongsByArtistUseCase)
    }

    // setupHeader: hiển thị tên và ảnh nghệ sĩ.
    private fun setupHeader() {
        binding.textArtistName.text = artistName.ifBlank {
            getString(R.string.artist_placeholder)
        }

        Glide.with(binding.imageArtistCover)
            .load(artistCoverUrl)
            .placeholder(R.drawable.ic_logo)
            .error(R.drawable.ic_logo)
            .fallback(R.drawable.ic_logo)
            .transition(DrawableTransitionOptions.withCrossFade())
            .centerCrop()
            .into(binding.imageArtistCover)
    }

    // setupRecyclerView: dựng danh sách bài hát của nghệ sĩ.
    private fun setupRecyclerView() {
        val appContainer = requireContext().appContainer()
        songAdapter = SongAdapter(
            artworkResolver = appContainer.artworkResolver,
            defaultCoverUrl = appContainer.artistCoverProvider.getDefaultCoverUrl(),
            onClick = { _, index -> playArtistSong(index) }
        )

        binding.recyclerArtistSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
            setHasFixedSize(true)
        }
    }

    // playArtistSong: phát bài hát của nghệ sĩ và mở player.
    private fun playArtistSong(index: Int) {
        val service = serviceVM.controller.value ?: return
        if (currentSongs.isEmpty()) return

        service.setPlaylist(
            list = currentSongs,
            startIndex = index,
            playNow = true
        )
        (activity as? MainActivity)?.expandNowPlaying()
    }

    // collectSongs: lắng nghe flow bài hát của nghệ sĩ và cập nhật UI.
    private fun collectSongs() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.songs.collect { songs ->
                    currentSongs = songs
                    songAdapter.submitList(songs)
                    binding.textArtistSubtitle.text = "${songs.size} bài hát"
                }
            }
        }
    }

    // handleBackPressed: điều hướng quay lại khi bấm back.
    private fun handleBackPressed() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    findNavController().navigateUp()
                }
            }
        )
    }

    // onCreateOptionsMenu: inflate menu tiêu đề cũ để giữ UI hiện tại.
    @Deprecated("Giữ API menu cũ để không thay đổi UI hiện tại.")
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_main, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    // onDestroyView: giải phóng binding của fragment.
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
