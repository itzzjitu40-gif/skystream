package dev.akash.cloudstream.mihon

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import dalvik.system.PathClassLoader
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory

data class LoadedMihonExtension(
    val pkgName: String,
    val name: String,
    val versionName: String,
    val sources: List<Source>,
    val isNsfw: Boolean
)

class MihonLoader(private val context: Context) {

    companion object {
        private const val EXTENSION_FEATURE = "tachiyomi.extension"
        private const val METADATA_SOURCE_CLASS = "tachiyomi.extension.class"
        private const val METADATA_NSFW = "tachiyomi.extension.nsfw"
    }

    fun loadInstalledExtensions(): List<LoadedMihonExtension> {
        val pm = context.packageManager
        val flags = PackageManager.GET_CONFIGURATIONS or PackageManager.GET_META_DATA

        val installedPackages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(flags)
        }

        val results = mutableListOf<LoadedMihonExtension>()

        for (pkgInfo in installedPackages) {
            if (!isMihonExtension(pkgInfo)) continue
            loadExtension(pm, pkgInfo)?.let { results.add(it) }
        }

        return results
    }

    private fun isMihonExtension(pkgInfo: PackageInfo): Boolean {
        return pkgInfo.reqFeatures.orEmpty().any { it.name == EXTENSION_FEATURE }
    }

    private fun loadExtension(pm: PackageManager, pkgInfo: PackageInfo): LoadedMihonExtension? {
        return try {
            val appInfo = pkgInfo.applicationInfo ?: return null
            val metaData = appInfo.metaData ?: return null
            val sourceClassNames = metaData.getString(METADATA_SOURCE_CLASS) ?: return null
            val isNsfw = metaData.getInt(METADATA_NSFW, 0) == 1

            val classLoader = PathClassLoader(
                appInfo.sourceDir,
                appInfo.nativeLibraryDir,
                context.classLoader
            )

            val sources = sourceClassNames.split(";").flatMap { rawName ->
                val className = rawName.trim().let {
                    if (it.startsWith(".")) pkgInfo.packageName + it else it
                }
                when (val obj = Class.forName(className, false, classLoader).getDeclaredConstructor().newInstance()) {
                    is Source -> listOf(obj)
                    is SourceFactory -> obj.createSources()
                    else -> emptyList()
                }
            }

            if (sources.isEmpty()) return null

            LoadedMihonExtension(
                pkgName = pkgInfo.packageName,
                name = pm.getApplicationLabel(appInfo).toString(),
                versionName = pkgInfo.versionName ?: "1.0",
                sources = sources,
                isNsfw = isNsfw
            )
          } catch (e: Throwable) {
                  throw RuntimeException("Load failed (${pkgInfo.packageName}): ${e.javaClass.simpleName}: ${e.message}\n${e.stackTrace.take(5).joinToString("\n")}", e)
                  
        }
    }
}

