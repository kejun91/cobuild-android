package com.example.cobuild

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class DictRepo(context: Context) {
    private val appContext = context.applicationContext
    private val cacheRoot = File(context.filesDir, "cobuild").also { it.mkdirs() }
    private val tabs = mutableMapOf<TabId, TabState>()

    private val http = OkHttpClient.Builder()
        .followRedirects(true)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    val state: MutableStateFlow<Map<TabId, TabState>> = MutableStateFlow(emptyMap())

    init {
        TabId.values().forEach { tabs[it] = TabState.Idle }
        state.value = tabs.toMap()
    }

    private fun cacheFile(tab: TabId): File = File(cacheRoot, "${tab.name.lowercase()}.json")

    fun isCached(tab: TabId): Boolean = cacheFile(tab).exists() && cacheFile(tab).length() > 0

    suspend fun load(tab: TabId, force: Boolean = false): TabState = withContext(Dispatchers.IO) {
        if (!force) {
            val current = tabs[tab]
            if (current is TabState.Loaded) return@withContext current
        }
        update(tab, TabState.Loading(progressPct = 0, message = "Preparing…"))
        try {
            val cached = cacheFile(tab)
            val jsonText = when {
                cached.exists() && cached.length() > 0 && !force ->
                    cached.readText(Charsets.UTF_8)
                hasBundledAsset(tab) ->
                    extractFromAssets(tab, cached)
                else ->
                    downloadAndExtract(tab, cached)
            }
            update(tab, TabState.Loading(progressPct = 95, message = "Parsing…"))
            val data = json.decodeFromString(DictionaryData.serializer(), jsonText)
            val sorted = data.entries.sortedBy { it.headword.lowercase() }
            val loaded = TabState.Loaded(sorted)
            update(tab, loaded)
            loaded
        } catch (t: Throwable) {
            Log.e(TAG, "load($tab) failed", t)
            val errored = TabState.Error(t.message ?: t.javaClass.simpleName)
            update(tab, errored)
            errored
        }
    }

    private fun hasBundledAsset(tab: TabId): Boolean = try {
        appContext.assets.list("")?.contains(tab.file) == true
    } catch (_: Throwable) { false }

    private suspend fun extractFromAssets(tab: TabId, outJson: File): String {
        update(tab, TabState.Loading(progressPct = 30, message = "Extracting bundled ${tab.file}…"))
        appContext.assets.open(tab.file).buffered().use { input ->
            ZipInputStream(input).use { zip ->
                zip.nextEntry ?: throw RuntimeException("Empty bundled zip for $tab")
                FileOutputStream(outJson).use { fos ->
                    val buf = ByteArray(64 * 1024)
                    var n: Int
                    while (zip.read(buf).also { n = it } != -1) fos.write(buf, 0, n)
                }
            }
        }
        update(tab, TabState.Loading(progressPct = 90, message = "Loading…"))
        return outJson.readText(Charsets.UTF_8)
    }

    private suspend fun downloadAndExtract(tab: TabId, outJson: File): String {
        val url = "$BASE_URL/${tab.file}"
        update(tab, TabState.Loading(progressPct = 1, message = "Downloading ${tab.file}…"))
        val request = Request.Builder().url(url).get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw RuntimeException("HTTP ${response.code} for $url")
            val body = response.body ?: throw RuntimeException("Empty body for $url")
            val total = body.contentLength().takeIf { it > 0 } ?: -1L
            val zipTmp = File(outJson.parentFile, "${tab.name.lowercase()}.zip.tmp")
            body.byteStream().use { input ->
                FileOutputStream(zipTmp).use { output ->
                    val buf = ByteArray(64 * 1024)
                    var read: Int
                    var copied = 0L
                    var lastPct = -1
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        copied += read
                        if (total > 0) {
                            val pct = ((copied * 90) / total).toInt().coerceIn(0, 90)
                            if (pct != lastPct) {
                                lastPct = pct
                                update(tab, TabState.Loading(progressPct = pct,
                                    message = "Downloading ${formatBytes(copied)} / ${formatBytes(total)}"))
                            }
                        }
                    }
                }
            }
            update(tab, TabState.Loading(progressPct = 92, message = "Decompressing…"))
            ZipInputStream(zipTmp.inputStream().buffered()).use { zip ->
                val entry = zip.nextEntry ?: throw RuntimeException("Empty zip $url")
                FileOutputStream(outJson).use { fos ->
                    val buf = ByteArray(64 * 1024)
                    var n: Int
                    while (zip.read(buf).also { n = it } != -1) fos.write(buf, 0, n)
                }
            }
            zipTmp.delete()
        }
        return outJson.readText(Charsets.UTF_8)
    }

    private fun update(tab: TabId, s: TabState) {
        tabs[tab] = s
        state.value = tabs.toMap()
    }

    fun search(tab: TabId, query: String, limit: Int = 200): List<DictEntry> {
        val entries = (tabs[tab] as? TabState.Loaded)?.entries ?: return emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            // Default browse: alphabetical (data is already sorted by headword).
            // Returning the whole corpus — LazyColumn renders lazily and the
            // alphabet jump bar needs the full list to find each letter's first index.
            return entries
        }

        // Prefix matches first, then contains, sorted by frequency.
        val prefix = ArrayList<DictEntry>()
        val contains = ArrayList<DictEntry>()
        for (e in entries) {
            val hw = e.headword.lowercase()
            when {
                hw == q -> prefix.add(0, e)
                hw.startsWith(q) -> prefix.add(e)
                hw.contains(q) -> contains.add(e)
            }
        }
        prefix.sortWith(compareBy({ it.headword.length }, { -(it.frequency ?: 0) }))
        contains.sortByDescending { it.frequency ?: 0 }
        return (prefix + contains).take(limit)
    }

    fun resolve(tab: TabId, headword: String): DictEntry? {
        val entries = (tabs[tab] as? TabState.Loaded)?.entries ?: return null
        val low = headword.lowercase()
        return entries.firstOrNull { it.headword.equals(headword, ignoreCase = true) }
            ?: entries.firstOrNull { it.headword.lowercase() == low }
    }

    private fun formatBytes(b: Long): String {
        if (b < 1024) return "${b}B"
        if (b < 1024 * 1024) return "${b / 1024}KB"
        return "%.1fMB".format(b / 1024.0 / 1024.0)
    }

    companion object {
        const val BASE_URL = "https://cobuild.kejun.org/data"
        const val AUDIO_BASE_URL = "https://cobuild-audio.kejun.org"
        private const val TAG = "DictRepo"
    }
}

sealed class TabState {
    data object Idle : TabState()
    data class Loading(val progressPct: Int, val message: String) : TabState()
    data class Loaded(val entries: List<DictEntry>) : TabState()
    data class Error(val message: String) : TabState()
}
