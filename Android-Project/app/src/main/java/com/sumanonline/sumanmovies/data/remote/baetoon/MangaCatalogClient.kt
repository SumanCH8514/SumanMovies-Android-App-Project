package com.sumanonline.sumanmovies.data.remote.baetoon

interface MangaCatalogClient {
    suspend fun fetchHomeFeed(): BaeToonHomeFeed
    suspend fun fetchLatest(page: Int = 1): BaeToonPage
    suspend fun fetchByGenre(genreSlug: String, page: Int = 1): BaeToonPage
    suspend fun search(query: String, page: Int = 1): BaeToonPage
    suspend fun fetchSeriesDetails(slugPathOrUrl: String): BaeToonSeriesDetails?
    suspend fun fetchChapterPages(chapterIdOrUrl: String): BaeToonChapterPages?
    fun customTabs(): List<BaeToonGenre> = emptyList()
    suspend fun fetchByTab(tabKey: String, page: Int = 1): BaeToonPage? = null
}
