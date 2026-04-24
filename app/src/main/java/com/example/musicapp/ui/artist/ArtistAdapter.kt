/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.artist

import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.example.musicapp.R
import com.example.musicapp.databinding.ItemArtistBinding
import com.example.musicapp.domain.model.Artist
import java.text.Normalizer
import java.util.Locale

private val artistDiffCallback = ArtistDiffCallback()

// ArtistAdapter: hiển thị danh sách nghệ sĩ bằng ListAdapter.
class ArtistAdapter(
    private val onItemClick: (Artist) -> Unit
) : ListAdapter<Artist, ArtistAdapter.ArtistViewHolder>(artistDiffCallback) {

    private var defaultCoverUri: Uri? = null
    private var forceUseDefaultForAll = false
    private val coverMap = mutableMapOf<String, Uri>()

    // ArtistViewHolder: giữ binding của item nghệ sĩ.
    inner class ArtistViewHolder(val binding: ItemArtistBinding) :
        RecyclerView.ViewHolder(binding.root)

    // onCreateViewHolder: tạo view holder cho item nghệ sĩ.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtistViewHolder {
        val binding = ItemArtistBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ArtistViewHolder(binding)
    }

    // onBindViewHolder: bind dữ liệu nghệ sĩ vào item view.
    override fun onBindViewHolder(holder: ArtistViewHolder, position: Int) {
        val item = getItem(position)
        val binding = holder.binding
        val context = binding.root.context

        binding.tvName.text = item.name
        binding.tvSubtitle.text = "${item.count} bài"

        val placeholder = ColorDrawable(
            ContextCompat.getColor(context, R.color.surface_card)
        )
        val radiusPx = context.resources.getDimensionPixelSize(R.dimen.card_radius_12dp)
        val loadUri = when {
            forceUseDefaultForAll -> defaultCoverUri
            else -> {
                val key = normalizeName(item.name)
                coverMap[key] ?: item.coverUrl?.let(Uri::parse) ?: defaultCoverUri
            }
        }

        Glide.with(binding.imgCover)
            .load(loadUri)
            .placeholder(placeholder)
            .error(placeholder)
            .fallback(placeholder)
            .transform(CenterCrop(), RoundedCorners(radiusPx))
            .into(binding.imgCover)

        binding.root.setOnClickListener { onItemClick(item) }
    }

    // onViewRecycled: dọn request ảnh khi item bị tái sử dụng.
    override fun onViewRecycled(holder: ArtistViewHolder) {
        Glide.with(holder.binding.imgCover).clear(holder.binding.imgCover)
        super.onViewRecycled(holder)
    }

    // submitArtists: nạp danh sách mới đã gắn cover nếu cần.
    fun submitArtists(items: List<Artist>, overwrite: Boolean = false) {
        submitList(applyCoversToItems(items, overwrite))
    }

    // setDefaultCoverUrl: đặt ảnh fallback mặc định.
    fun setDefaultCoverUrl(url: String?) {
        defaultCoverUri = url?.let(Uri::parse)
        submitList(applyCoversToItems(currentList))
    }

    // setForceUseDefaultForAll: ép toàn bộ item dùng ảnh mặc định.
    fun setForceUseDefaultForAll(enable: Boolean) {
        forceUseDefaultForAll = enable
        submitList(applyCoversToItems(currentList))
    }

    // setCoverMap: cập nhật map ảnh theo tên nghệ sĩ.
    fun setCoverMap(map: Map<String, String?>) {
        coverMap.clear()
        map.forEach { (name, url) ->
            if (!url.isNullOrBlank()) {
                coverMap[normalizeName(name)] = Uri.parse(url)
            }
        }
        submitList(applyCoversToItems(currentList))
    }

    // applyCoversToItems: hợp nhất cover từ map với danh sách hiện tại.
    private fun applyCoversToItems(items: List<Artist>, overwrite: Boolean = false): List<Artist> {
        return items.map { item ->
            when {
                forceUseDefaultForAll -> item.copy(coverUrl = defaultCoverUri?.toString())
                else -> {
                    val mappedCover = coverMap[normalizeName(item.name)] ?: defaultCoverUri
                    if ((overwrite || item.coverUrl == null) && mappedCover != null) {
                        item.copy(coverUrl = mappedCover.toString())
                    } else {
                        item
                    }
                }
            }
        }
    }

    // normalizeName: chuẩn hóa tên nghệ sĩ để map ổn định.
    private fun normalizeName(name: String?): String {
        if (name.isNullOrBlank()) return ""
        val lowered = name.trim().lowercase(Locale.ROOT)
        val nfd = Normalizer.normalize(lowered, Normalizer.Form.NFD)
        return nfd.replace("\\p{M}+".toRegex(), "").replace("\\s+".toRegex(), " ")
    }
}

// ArtistDiffCallback: so sánh item nghệ sĩ cho ListAdapter.
class ArtistDiffCallback : DiffUtil.ItemCallback<Artist>() {

    // areItemsTheSame: kiểm tra hai nghệ sĩ có cùng tên hay không.
    override fun areItemsTheSame(oldItem: Artist, newItem: Artist): Boolean {
        return oldItem.name == newItem.name
    }

    // areContentsTheSame: kiểm tra nội dung item có thay đổi không.
    override fun areContentsTheSame(oldItem: Artist, newItem: Artist): Boolean {
        return oldItem == newItem
    }
}
