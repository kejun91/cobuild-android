package com.example.cobuild.audio

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.zip.ZipFile

/**
 * Copies the bundled `audio.zip` from APK assets to filesDir on first launch
 * (one-time, ~565 MB), then random-accesses individual MP3 entries through
 * java.util.zip.ZipFile. Each played clip is extracted to a small cache file
 * the first time it's requested; subsequent plays read from cache instantly.
 */
class AudioRepo(context: Context) {

    private val app = context.applicationContext
    private val targetZip = File(app.filesDir, "audio.zip")
    private val cacheDir = File(app.cacheDir, "audio").also { it.mkdirs() }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _setupState = MutableStateFlow<SetupState>(SetupState.Checking)
    val setupState: StateFlow<SetupState> = _setupState

    @Volatile
    private var zipFile: ZipFile? = null

    init {
        scope.launch { initialise() }
    }

    private suspend fun initialise() {
        try {
            if (targetZip.exists() && verifySignature(targetZip)) {
                openZip()
                return
            }
            copyFromAssets()
            openZip()
        } catch (t: Throwable) {
            Log.e(TAG, "audio setup failed", t)
            _setupState.value = SetupState.Failed(t.message ?: t.javaClass.simpleName)
        }
    }

    private suspend fun copyFromAssets() = withContext(Dispatchers.IO) {
        val total = try {
            app.assets.openFd(ASSET_NAME).use { it.length }
        } catch (_: Throwable) { -1L }
        var copied = 0L
        _setupState.value = SetupState.Copying(0, total)
        app.assets.open(ASSET_NAME).buffered(BUFFER).use { input ->
            FileOutputStream(targetZip).use { out ->
                val buf = ByteArray(BUFFER)
                var read: Int
                var lastReportedPct = -1
                while (input.read(buf).also { read = it } != -1) {
                    out.write(buf, 0, read)
                    copied += read
                    if (total > 0) {
                        val pct = ((copied * 100) / total).toInt()
                        if (pct != lastReportedPct) {
                            lastReportedPct = pct
                            _setupState.value = SetupState.Copying(copied, total)
                        }
                    }
                }
                out.fd.sync()
            }
        }
    }

    private fun verifySignature(f: File): Boolean = try {
        f.inputStream().use { input ->
            val sig = ByteArray(2)
            input.read(sig)
            sig[0] == 'P'.code.toByte() && sig[1] == 'K'.code.toByte()
        }
    } catch (_: Throwable) { false }

    private fun openZip() {
        zipFile = ZipFile(targetZip)
        _setupState.value = SetupState.Ready(zipFile!!.size())
    }

    /** Resolve a headword to its MP3 entry path inside the bundled zip. */
    fun audioPath(headword: String): String {
        val safe = headword
            .replace(' ', '_')
            .replace('/', '_')
            .replace('\\', '_')
            .replace(",", "")
            .replace("'", "")
            .replace("\"", "")
            .replace(":", "")
            .replace("?", "")
            .replace("*", "")
        val letter = safe.firstOrNull()?.uppercaseChar()?.toString() ?: "_"
        return "$letter/$safe.mp3"
    }

    /** Web-fallback URL (used only if local zip isn't ready or entry missing). */
    fun fallbackUrl(headword: String): String {
        val path = audioPath(headword)
        val (letter, file) = path.split('/', limit = 2)
        return "$REMOTE_BASE/$letter/${URLEncoder.encode(file, "UTF-8").replace("+", "%20")}"
    }

    /** Returns a playable cache file for [headword] or null if not bundled. */
    suspend fun resolveCacheFile(headword: String): File? = withContext(Dispatchers.IO) {
        val zf = zipFile ?: return@withContext null
        val path = audioPath(headword)
        val cache = File(cacheDir, path.replace('/', '_'))
        if (cache.exists() && cache.length() > 0) return@withContext cache
        val entry = zf.getEntry(path) ?: return@withContext null
        zf.getInputStream(entry).use { input ->
            FileOutputStream(cache).use { out -> input.copyTo(out) }
        }
        cache
    }

    fun close() {
        runCatching { zipFile?.close() }
        zipFile = null
    }

    sealed class SetupState {
        data object Checking : SetupState()
        data class Copying(val bytesDone: Long, val bytesTotal: Long) : SetupState() {
            val progressFraction: Float =
                if (bytesTotal > 0) (bytesDone.toFloat() / bytesTotal.toFloat()).coerceIn(0f, 1f) else 0f
        }
        data class Ready(val entryCount: Int) : SetupState()
        data class Failed(val message: String) : SetupState()
    }

    companion object {
        private const val TAG = "AudioRepo"
        private const val ASSET_NAME = "audio.zip"
        private const val BUFFER = 256 * 1024
        const val REMOTE_BASE = "https://cobuild-audio.kejun.org"
    }
}

/** Lightweight player around MediaPlayer with single-shot semantics. */
class CobuildPlayer {
    private var mp: MediaPlayer? = null
    @Volatile var currentlyPlaying: String? = null
        private set

    fun play(headword: String, file: File, onFinished: () -> Unit) {
        stop()
        currentlyPlaying = headword
        try {
            mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    currentlyPlaying = null
                    onFinished()
                    it.release()
                    if (mp == it) mp = null
                }
                setOnErrorListener { p, _, _ ->
                    currentlyPlaying = null
                    onFinished()
                    p.release()
                    if (mp == p) mp = null
                    true
                }
                prepareAsync()
            }
        } catch (_: Throwable) {
            currentlyPlaying = null
            onFinished()
        }
    }

    fun stop() {
        mp?.let {
            runCatching { if (it.isPlaying) it.stop() }
            runCatching { it.release() }
        }
        mp = null
        currentlyPlaying = null
    }
}
