/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.song

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.musicapp.R
import com.example.musicapp.databinding.ItemSongBinding
import com.example.musicapp.domain.model.Song
import com.example.musicapp.ui.util.ArtworkResolver
import java.util.concurrent.TimeUnit

private val songDiffCallback = SongDiffCallback()

// SongAdapter: hiển thị danh sách bài hát bằng ListAdapter.
class SongAdapter(
    private val artworkResolver: ArtworkResolver,
    private val defaultCoverUrl: String?,
    private val onClick: (Song, Int) -> Unit
) : ListAdapter<Song, SongAdapter.SongViewHolder>(songDiffCallback) {

    // init: bật stable id để giảm nhấp nháy item.
    init {
        setHasStableIds(true)
    }

    // getItemId: trả về id ổn định cho bài hát.
    override fun getItemId(position: Int): Long = getItem(position).id.hashCode().toLong()

    // SongViewHolder: giữ binding của item bài hát.
    inner class SongViewHolder(val binding: ItemSongBinding) :
        RecyclerView.ViewHolder(binding.root) {

        // bind: đổ dữ liệu bài hát lên item view.
        fun bind(song: Song) {
            val ctx = binding.root.context
            val artistFallback = ctx.getString(R.string.artist_placeholder)

            // tiêu đề + nghệ sĩ
            binding.textTitle.text = song.title
            binding.textSubtitle.text = buildSubtitle(song, artistFallback)

            // thời lượng m:ss (ẩn nếu không có)
            val dur = formatDuration(song.durationMs)
            binding.textDuration.text = dur ?: ""
            binding.textDuration.isVisible = !dur.isNullOrEmpty()

            // Ảnh bìa: nghệ sĩ -> artworkUri -> default
            val art = artworkResolver.resolveArtwork(song, defaultCoverUrl)
            Glide.with(ctx)
                .load(art)
                .placeholder(R.drawable.ic_logo)
                .error(R.drawable.ic_logo)
                .fallback(R.drawable.ic_logo)
                .transition(DrawableTransitionOptions.withCrossFade())
                .centerCrop()
                .into(binding.imageArt)

            // click item
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onClick(song, pos)
            }
        }
    }

    // onCreateViewHolder: tạo view holder mới cho RecyclerView.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val binding = ItemSongBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SongViewHolder(binding)
    }

    // onBindViewHolder: bind dữ liệu cho vị trí hiện tại.
    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // onViewRecycled: dọn request ảnh khi item bị tái sử dụng.
    override fun onViewRecycled(holder: SongViewHolder) {
        Glide.with(holder.binding.imageArt).clear(holder.binding.imageArt)
        super.onViewRecycled(holder)
    }

    // buildSubtitle: tạo dòng mô tả phụ cho item.
    private fun buildSubtitle(song: Song, artistFallback: String): String {
        val parts = mutableListOf<String>()
        if (!song.artist.isNullOrBlank()) parts += song.artist
        return if (parts.isEmpty()) artistFallback else parts.joinToString(" • ")
    }

    // formatDuration: đổi thời lượng từ ms sang m:ss.
    private fun formatDuration(durationMs: Long): String? {
        if (durationMs <= 0) return null
        val m = TimeUnit.MILLISECONDS.toMinutes(durationMs)
        val s = TimeUnit.MILLISECONDS.toSeconds(durationMs) % 60
        return "%d:%02d".format(m, s)
    }
}

// SongDiffCallback: so sánh item bài hát cho ListAdapter.
class SongDiffCallback : DiffUtil.ItemCallback<Song>() {

    // areItemsTheSame: kiểm tra hai item có cùng id hay không.
    override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean {
        return oldItem.id == newItem.id
    }

    // areContentsTheSame: kiểm tra nội dung item có thay đổi không.
    override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean {
        return oldItem == newItem
    }
}
