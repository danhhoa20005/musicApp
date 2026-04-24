/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.library

import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.musicapp.domain.model.SongFilter
import com.example.musicapp.ui.song.createSongListFragment

// LibraryPagerAdapter - cung cấp Fragment cho từng tab theo bộ lọc tương ứng.
class LibraryPagerAdapter(
    parent: Fragment,
    private val pages: List<Pair<Int, SongFilter>>
) : FragmentStateAdapter(parent) {

    override fun getItemCount(): Int = pages.size

    override fun createFragment(position: Int): Fragment {
        return createSongListFragment(pages[position].second)
    }
}
