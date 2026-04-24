/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.data.artist

// ArtistCoverProvider: hợp đồng cung cấp ảnh cover cho nghệ sĩ.
interface ArtistCoverProvider {

    // getDefaultCoverUrl: trả ảnh mặc định khi không tìm thấy cover riêng.
    fun getDefaultCoverUrl(): String?

    // getAllCovers: trả toàn bộ map cover theo tên nghệ sĩ.
    fun getAllCovers(): Map<String, String>

    // getCoverUrl: trả ảnh của một nghệ sĩ nếu có.
    fun getCoverUrl(artistName: String?): String?
}

// StaticArtistCoverProvider: nguồn cover cố định bằng data class.
data class StaticArtistCoverProvider(
    private val defaultCoverUrl: String?,
    private val coverMap: Map<String, String>
) : ArtistCoverProvider {

    // getDefaultCoverUrl: trả ảnh fallback mặc định.
    override fun getDefaultCoverUrl(): String? = defaultCoverUrl

    // getAllCovers: trả map cover tĩnh cho toàn bộ nghệ sĩ.
    override fun getAllCovers(): Map<String, String> = coverMap

    // getCoverUrl: trả cover theo tên nghệ sĩ nếu tồn tại.
    override fun getCoverUrl(artistName: String?): String? = coverMap[artistName]
}
