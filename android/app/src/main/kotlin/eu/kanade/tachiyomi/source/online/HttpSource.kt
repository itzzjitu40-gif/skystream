package eu.kanade.tachiyomi.source.online

import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import rx.Observable
import uy.kohesive.injekt.injectLazy
import java.security.MessageDigest

abstract class HttpSource : CatalogueSource {
    protected val network: NetworkHelper by injectLazy()
    abstract val baseUrl: String
    open val versionId: Int = 1

    override val id: Long by lazy {
        val key = "${name.lowercase()}/$lang/$versionId"
        val bytes = MessageDigest.getInstance("MD5").digest(key.toByteArray())
        (0..7).map { bytes[it].toLong() and 0xff shl 8 * (7 - it) }.reduce(Long::or) and Long.MAX_VALUE
    }

    open val headers: Headers by lazy { headersBuilder().build() }
    open val client: OkHttpClient get() = network.client

    protected open fun headersBuilder(): Headers.Builder = Headers.Builder().apply {
        add("User-Agent", network.defaultUserAgentProvider())
    }

    override fun fetchPopularManga(page: Int): Observable<MangasPage> = Observable.empty()
    override fun fetchLatestUpdates(page: Int): Observable<MangasPage> = Observable.empty()
    override fun fetchSearchManga(page: Int, query: String, filters: FilterList): Observable<MangasPage> = Observable.empty()
    override fun fetchMangaDetails(manga: SManga): Observable<SManga> = Observable.just(manga)
    override fun fetchChapterList(manga: SManga): Observable<List<SChapter>> = Observable.just(emptyList())
    override fun fetchPageList(chapter: SChapter): Observable<List<Page>> = Observable.just(emptyList())

    protected open fun popularMangaRequest(page: Int): Request = throw UnsupportedOperationException()
    protected open fun popularMangaParse(response: Response): MangasPage = throw UnsupportedOperationException()
    protected open fun latestUpdatesRequest(page: Int): Request = throw UnsupportedOperationException()
    protected open fun latestUpdatesParse(response: Response): MangasPage = throw UnsupportedOperationException()
    protected open fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request = throw UnsupportedOperationException()
    protected open fun searchMangaParse(response: Response): MangasPage = throw UnsupportedOperationException()
    protected open fun mangaDetailsParse(response: Response): SManga = throw UnsupportedOperationException()
    protected open fun chapterListParse(response: Response): List<SChapter> = throw UnsupportedOperationException()
    protected open fun pageListParse(response: Response): List<Page> = throw UnsupportedOperationException()
 open fun fetchImageUrl(page: Page): Observable<String> = Observable.just(page.imageUrl ?: page.url)
 protected open fun imageUrlParse(response: Response): String = throw UnsupportedOperationException()
}
