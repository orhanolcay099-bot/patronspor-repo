package com.patronspor

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*

class PatronsporProvider : MainAPI() {
    override var mainUrl = "https://patronvip32.cfd"
    override var name = "Patronspor"
    override val supportedTypes = setOf(TvType.Live)
    override var lang = "tr"
    override val hasMainPage = true

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val doc = app.get(mainUrl).document
        val items = doc.select("a").mapNotNull { element ->
            val title = element.text().trim()
            if (title.isEmpty()) return@mapNotNull null
            val link = element.attr("href")
            if (!link.startsWith("http")) return@mapNotNull null

            newLiveSearchResponse(title, link, TvType.Live) {
                this.posterUrl = null
            }
        }.distinctBy { it.url }

        return newHomePageResponse(listOf(HomePageList("Canlı Maçlar", items)))
    }

    override suspend fun load(url: String): LoadResponse {
        val doc = app.get(url).document
        val title = doc.select("title").text().ifEmpty { "Canlı Yayın" }

        return newLiveStreamLoadResponse(title, url, TvType.Live, url) {
            this.posterUrl = null
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val doc = app.get(data).document
        val scriptContent = doc.select("script").html()
        
        val m3u8Regex = Regex("""https?://[^\s"']+\.m3u8""")
        val match = m3u8Regex.find(scriptContent)?.value ?: data

        callback.invoke(
            ExtractorLink(
                source = this.name,
                name = this.name,
                url = match,
                referer = "$mainUrl/",
                quality = Qualities.Unknown.value,
                isHls = true
            )
        )
        return true
    }
}
