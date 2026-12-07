package dev.patrickgold.florisboard.dictate.overlay

import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import dev.patrickgold.florisboard.clipboardManager
import dev.patrickgold.florisboard.ime.clipboard.provider.ItemType
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Saves recent images when Android grants access to the clipboard. */
internal class OverlayClipboardImages(private val context: Context) {
    private data class Image(val uri: Uri, val mimeType: String, val addedAt: Long = 0)
    private data class Snapshot(val timestamp: Long, val uris: List<Uri>)

    private val clipboard by context.clipboardManager()
    private val prefs by FlorisPreferenceStore
    // The app clears its cache directory on startup. This directory is private and outside the backup allowlist.
    private val directory = File(context.filesDir, "dictation-clipboard-images")
    private val cacheLock = Mutex()
    private val storedCount = MutableStateFlow(0)
    val savedCount = storedCount.asStateFlow()
    private var lastCached: Snapshot? = null
    private var lastImages = emptyList<Image>()
    private var cycleOrigin: Snapshot? = null
    private var cycle = emptyList<Image>()
    private var screenshots = emptyList<Image>()
    private var cycleScreenshots = emptyList<Image>()
    private var index = 0
    private var cycleLimit = 0
    private val limit get() = prefs.dictate.overlayClipboardImageLimit.get().coerceIn(MIN_IMAGES, MAX_IMAGES)
    val screenshotFolderConnected get() = prefs.dictate.overlayScreenshotFolder.get().isNotEmpty()

    val hasPasted: Boolean get() = index > 0
    val nextPosition: Int? get() = (index + 1).takeIf { index < cycle.size }

    fun reset() {
        cycle = emptyList()
        cycleScreenshots = emptyList()
        index = 0
    }

    suspend fun refreshStoredCount() = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            lastCached = null
            lastImages = emptyList()
            screenshots = readScreenshotFolder()
            trimHistory()
        }
    }

    suspend fun remember(clip: ClipData) {
        if (clip.snapshot() != null && !clip.isSensitive()) {
            withContext(Dispatchers.IO) { cacheLock.withLock { rememberCurrent(clip) } }
        }
    }

    suspend fun refreshScreenshots() = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            screenshots = readScreenshotFolder()
            updateSavedCount(cachedFiles())
        }
    }

    suspend fun next(primary: ClipData?): ClipData? {
        val snapshot = primary?.snapshot()
        val requestedLimit = limit
        val selection = withContext(Dispatchers.IO) {
            cacheLock.withLock {
                screenshots = readScreenshotFolder()
                val files = cachedFiles()
                updateSavedCount(files)
                if (cycle.isNotEmpty() && requestedLimit == cycleLimit && cycleScreenshots == screenshots &&
                    (snapshot == null || snapshot == cycleOrigin)
                ) {
                    null
                } else {
                    val current = primary?.let {
                        if (snapshot != null) rememberCurrent(it) else emptyList()
                    }.orEmpty()
                    val saved = cachedFiles().mapNotNull { file ->
                        runCatching {
                            val uri = fileUri(file)
                            val mime = context.contentResolver.getType(uri)?.takeIf { it.startsWith("image/") }
                            mime?.let { Image(uri, it, file.lastModified()) }
                        }.getOrNull()
                    }
                    val history = clipboard.currentHistory.all.mapNotNull { item ->
                        val uri = item.uri?.takeIf { item.type == ItemType.IMAGE && it.scheme == "content" }
                        val mime = item.mimeTypes.firstOrNull { it.startsWith("image/") }
                        if (uri != null && mime != null) Image(uri, mime, item.creationTimestampMs) else null
                    }
                    val ownSelection = if (saved.isEmpty() && history.isEmpty() && snapshot == null) {
                        primary?.let(::readImages).orEmpty()
                    } else {
                        emptyList()
                    }
                    val available = (current + saved + screenshots + history + ownSelection).distinctBy { it.uri }
                    // Within one clipboard entry Android supplies items in order. Kotlin's stable sort keeps it.
                    available.sortedByDescending { it.addedAt }.take(requestedLimit) to screenshots
                }
            }
        }
        if (selection != null) {
            cycle = selection.first
            cycleScreenshots = selection.second
            cycleOrigin = snapshot
            cycleLimit = requestedLimit
            index = 0
        }
        val image = cycle.getOrNull(index) ?: return null
        return pasteClip(image.uri, image.mimeType)
    }

    fun advance() {
        index++
    }

    val exhausted: Boolean get() = cycle.isNotEmpty() && index >= cycle.size

    private fun rememberCurrent(clip: ClipData): List<Image> {
        val snapshot = clip.snapshot() ?: return emptyList()
        if (clip.isSensitive()) return readImages(clip)
        if (snapshot == lastCached) return lastImages
        lastImages = readImages(clip).map { image ->
            cache(image)?.let { image.copy(uri = it) } ?: image
        }
        lastCached = snapshot
        trimHistory()
        return lastImages
    }

    private fun readImages(clip: ClipData): List<Image> {
        val format = clip.description.filterMimeTypes("image/*")?.firstOrNull() ?: return emptyList()
        val addedAt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) clip.description.timestamp else 0L
        return (0 until clip.itemCount).asSequence().mapNotNull { i ->
            val uri = clip.getItemAt(i).uri?.takeIf { it.scheme == "content" } ?: return@mapNotNull null
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: format
            if (mime.startsWith("image/")) Image(uri, mime, addedAt) else null
        }.distinctBy { it.uri }.take(limit).toList()
    }

    private fun ClipData.snapshot(): Snapshot? {
        if (description.label?.toString() == CLIP_LABEL || !description.hasMimeType("image/*")) return null
        val timestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) description.timestamp else 0L
        return Snapshot(timestamp, (0 until itemCount).mapNotNull { getItemAt(it).uri })
    }

    private fun ClipData.isSensitive(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true

    private fun cachedFiles(): List<File> =
        directory.listFiles().orEmpty().filter { it.isFile && it.name.startsWith("image-") }
            .sortedByDescending { it.lastModified() }

    private fun trimHistory() {
        val files = cachedFiles()
        val removed = files.drop(limit).count { it.delete() }
        storedCount.value = (files.size - removed + screenshots.size).coerceAtMost(limit)
    }

    private fun updateSavedCount(files: List<File>) {
        storedCount.value = (files.size + screenshots.size).coerceAtMost(limit)
    }

    /** Reads only document metadata from the directory selected in the system file picker. */
    private fun readScreenshotFolder(): List<Image> {
        val configured = prefs.dictate.overlayScreenshotFolder.get()
        if (configured.isEmpty()) return emptyList()
        val folder = Uri.parse(configured)
        val resolver = context.contentResolver
        return runCatching {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            val columns = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
            )
            resolver.query(children, columns, null, null, null)?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val mime = cursor.getString(1) ?: continue
                        if (!mime.startsWith("image/") || (!cursor.isNull(3) && cursor.getLong(3) == 0L)) continue
                        val uri = DocumentsContract.buildDocumentUriUsingTree(folder, cursor.getString(0))
                        add(Image(uri, mime, cursor.getLong(2)))
                    }
                }.sortedByDescending { it.addedAt }.take(limit)
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun fileUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.provider.file", file)

    private fun cache(image: Image): Uri? {
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(image.mimeType) ?: return null
        if (!directory.isDirectory && !directory.mkdirs()) return null
        val pending = File(directory, "pending.tmp")
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val input = context.contentResolver.openInputStream(image.uri) ?: throw IOException("Image is unavailable")
            input.use { source ->
                pending.outputStream().use { target ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var remaining = CACHE_BYTES_PER_IMAGE
                    while (true) {
                        val size = source.read(buffer)
                        if (size < 0) break
                        remaining -= size
                        if (remaining < 0) throw IOException("Image is larger than the cache limit")
                        target.write(buffer, 0, size)
                        digest.update(buffer, 0, size)
                    }
                }
            }
            val key = digest.digest().joinToString("") { "%02x".format(it) }
            val file = File(directory, "image-$key.$extension")
            if (!file.exists() && !pending.renameTo(file)) throw IOException("Could not save image")
            file.setLastModified(image.addedAt.takeIf { it > 0 } ?: System.currentTimeMillis())
            fileUri(file)
        }.getOrNull().also { pending.delete() }
    }

    companion object {
        const val MIN_IMAGES = 1
        const val MAX_IMAGES = 16
        private const val CLIP_LABEL = "dictation/clipboard-image"
        private const val CACHE_BYTES_PER_IMAGE = 24 * 1024 * 1024

        fun pasteClip(uri: Uri, mimeType: String): ClipData {
            val description = ClipDescription(CLIP_LABEL, arrayOf(mimeType))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
            return ClipData(description, ClipData.Item(uri))
        }
    }
}
