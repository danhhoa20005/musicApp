/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.musicapp.R
import com.example.musicapp.databinding.FragmentLibraryBinding
import com.example.musicapp.domain.model.SongFilter
import com.example.musicapp.di.appContainerInstance
import com.example.musicapp.presentation.viewmodel.LibraryViewModel
import com.example.musicapp.ui.artist.ArtistAdapter
import com.example.musicapp.ui.song.SongListFragment
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

// LibraryFragment: màn thư viện chính gồm tab bài hát và danh sách nghệ sĩ.
class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    private val libraryVM: LibraryViewModel by activityViewModels()

    private lateinit var pagerAdapter: LibraryPagerAdapter
    private lateinit var artistAdapter: ArtistAdapter

    private val pages by lazy {
        listOf(
            R.string.tab_all_songs to SongFilter.ALL,
            R.string.tab_favorites to SongFilter.FAVORITE,
            R.string.tab_recent to SongFilter.RECENT
        )
    }

    // onCreateView: inflate layout thư viện.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    // onViewCreated: setup ViewPager, artist row, refresh và collectors.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindDependencies()
        setupViewPager()
        setupArtistRow()
        setupSwipeRefresh()
        collectArtists()
        binding.swipeRefresh.isRefreshing = true
        libraryVM.refresh()
    }

    // bindDependencies: tiêm tay dependency từ AppContainer vào ViewModel.
    private fun bindDependencies() {
        val appContainer = appContainerInstance(requireContext())
        libraryVM.bindDependencies(
            refreshLibraryUseCase = appContainer.refreshLibraryUseCase,
            musicRepository = appContainer.musicRepository
        )
    }

    // setupViewPager: gắn tab và fragment cho từng bộ lọc.
    private fun setupViewPager() {
        pagerAdapter = LibraryPagerAdapter(this, pages)
        binding.viewPager.adapter = pagerAdapter
        binding.viewPager.isUserInputEnabled = true
        binding.viewPager.offscreenPageLimit = pages.size

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = getString(pages[position].first)
        }.attach()
    }

    // setupArtistRow: dựng RecyclerView ngang cho danh sách nghệ sĩ.
    private fun setupArtistRow() {
        val appContainer = appContainerInstance(requireContext())
        artistAdapter = ArtistAdapter { artist ->
            findNavController().navigate(
                R.id.action_libraryFragment_to_artistFragment,
                bundleOf(
                    "artistName" to artist.name,
                    "artistCoverUrl" to (artist.coverUrl ?: "")
                )
            )
        }

        binding.rcTacGia.apply {
            layoutManager = LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false)
            adapter = artistAdapter
            setHasFixedSize(true)
            itemAnimator = null
        }

        artistAdapter.setCoverMap(appContainer.artistCoverProvider.getAllCovers())
        artistAdapter.setDefaultCoverUrl(appContainer.artistCoverProvider.getDefaultCoverUrl())
    }

    // setupSwipeRefresh: nạp lại thư viện khi người dùng kéo làm mới.
    private fun setupSwipeRefresh() {
        val density = resources.displayMetrics.density
        binding.swipeRefresh.setDistanceToTriggerSync((200f * density).toInt())
        binding.swipeRefresh.setOnRefreshListener {
            binding.swipeRefresh.isRefreshing = true
            libraryVM.refresh()
            childFragmentManager.fragments.forEach { fragment ->
                if (fragment is SongListFragment) {
                    fragment.refreshSongs()
                }
            }
        }
    }

    // collectArtists: lắng nghe flow nghệ sĩ và cập nhật UI.
    private fun collectArtists() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                libraryVM.artists.collect { artists ->
                    artistAdapter.submitArtists(artists)
                    binding.authorSection.isVisible = artists.isNotEmpty()
                    binding.swipeRefresh.isRefreshing = false
                }
            }
        }
    }

    // onDestroyView: giải phóng binding để tránh leak.
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
