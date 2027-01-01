package dev.akash.cloudstream.mihon

import android.app.Application
import android.os.Handler
import android.os.Looper
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import java.util.concurrent.Executors

object MihonBridge {
    private const val CHANNEL = "dev.akash.skystream/mihon"
    private val executor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cachedExtensions: List<LoadedMihonExtension> = emptyList()

    fun register(messenger: BinaryMessenger, app: Application) {
        var initError: String? = null
try {
    MihonInjekt.init(app)
} catch (e: Throwable) {
    initError = "${e.javaClass.simpleName}: ${e.message}"
}
val loader = MihonLoader(app)

        MethodChannel(messenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "getExtensions" -> {
                    if (initError != null) {
    result.error("INIT_ERROR", initError, null)
    return@setMethodCallHandler
                    }
                    executor.execute {
                        try {
                            cachedExtensions = loader.loadInstalledExtensions()
                            val data = cachedExtensions.map { ext ->
                                mapOf(
                                    "pkgName" to ext.pkgName,
                                    "name" to ext.name,
                                    "versionName" to ext.versionName,
                                    "isNsfw" to ext.isNsfw,
                                    "sources" to ext.sources.map { src ->
                                        mapOf(
                                            "id" to src.id.toString(),
                                            "name" to src.name,
                                            "lang" to ((src as? CatalogueSource)?.lang ?: "")
                                        )
                                    }
                                )
                            }
                            mainHandler.post { result.success(data) }
                        } catch (e: Throwable) {
                            mainHandler.post { result.error("LOAD_ERROR", e.message, null) }
                        }
                    }
                }

                "search" -> {
                    val sourceId = call.argument<String>("sourceId")?.toLongOrNull()
                    val query = call.argument<String>("query") ?: ""
                    val page = call.argument<Int>("page") ?: 1
                    executor.execute {
                        try {
                            val source = findSource(loader, sourceId) as? CatalogueSource
                                ?: throw IllegalStateException("Source not found")
                            val mangasPage = source.fetchSearchManga(page, query, source.getFilterList())
                                .toBlocking().first()
                            val list = mangasPage.mangas.map { m ->
                                mapOf(
                                    "url" to m.url,
                                    "title" to m.title,
                                    "thumbnailUrl" to (m.thumbnail_url ?: "")
                                )
                            }
                            mainHandler.post { result.success(list) }
                        } catch (e: Throwable) {
                            mainHandler.post { result.error("SEARCH_ERROR", e.message, null) }
                        }
                    }
                }

                "getChapters" -> {
                    val sourceId = call.argument<String>("sourceId")?.toLongOrNull()
                    val mangaUrl = call.argument<String>("mangaUrl") ?: ""
                    val mangaTitle = call.argument<String>("mangaTitle") ?: ""
                    executor.execute {
                        try {
                            val source = findSource(loader, sourceId)
                                ?: throw IllegalStateException("Source not found")
                            val manga = SManga.create().apply {
                                url = mangaUrl
                                title = mangaTitle
                            }
                            val chapters = source.fetchChapterList(manga).toBlocking().first()
                            val list = chapters.map { c ->
                                mapOf(
                                    "url" to c.url,
                                    "name" to c.name,
                                    "chapterNumber" to c.chapter_number.toDouble(),
                                    "dateUpload" to c.date_upload
                                )
                            }
                            mainHandler.post { result.success(list) }
                        } catch (e: Throwable) {
                            mainHandler.post { result.error("CHAPTER_ERROR", e.message, null) }
                        }
                    }
                }

                "getPages" -> {
                    val sourceId = call.argument<String>("sourceId")?.toLongOrNull()
                    val chapterUrl = call.argument<String>("chapterUrl") ?: ""
                    val chapterName = call.argument<String>("chapterName") ?: ""
                    executor.execute {
                        try {
                            val source = findSource(loader, sourceId)
                                ?: throw IllegalStateException("Source not found")
                            val chapter = SChapter.create().apply {
                                url = chapterUrl
                                name = chapterName
                            }
                            val pages = source.fetchPageList(chapter).toBlocking().first()
                            val urls = pages.mapNotNull { p ->
                                if (!p.imageUrl.isNullOrEmpty()) {
                                    p.imageUrl
                                } else if (source is HttpSource) {
                                    try {
                                        source.fetchImageUrl(p).toBlocking().first()
                                    } catch (_: Throwable) {
                                        null
                                    }
                                } else {
                                    null
                                }
                            }
                            mainHandler.post { result.success(urls) }
                        } catch (e: Throwable) {
                            mainHandler.post { result.error("PAGE_ERROR", e.message, null) }
                        }
                    }
                }

                else -> result.notImplemented()
            }
        }
    }

    private fun findSource(loader: MihonLoader, sourceId: Long?): Source? {
        if (sourceId == null) return null
        if (cachedExtensions.isEmpty()) {
            cachedExtensions = loader.loadInstalledExtensions()
        }
        return cachedExtensions.flatMap { it.sources }.firstOrNull { it.id == sourceId }
    }
}
