package isr.offlineproject.bcsguru.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import isr.offlineproject.bcsguru.utils.NetworkGate
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import isr.offlineproject.bcsguru.model.Question
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

/**
 * Small "[বাংলা]" tag shown next to database-sourced content (subject names,
 * topic names, question text) that remains untranslated in English mode.
 *
 * Only renders when the app language is English AND the given content actually
 * contains Bangla characters — pure-English data (e.g. "English Language &\n"
 * "Literature") stays clean, and Bangla mode never shows the tag.
 */
@Composable
fun BanglaTag(content: String, modifier: Modifier = Modifier) {
    if (LocalAppLanguage.current != "English") return
    // NFC-normalize like the t() dictionary so decomposed (NFD) Bangla from the
    // database is still detected.
    val normalized = java.text.Normalizer.normalize(content, java.text.Normalizer.Form.NFC)
    if (!normalized.any { it in '\u0980'..'\u09FF' }) return
    Text(
        "[বাংলা]",
        fontSize = 9.sp,
        color = Color(0xFF94A3B8),
        fontWeight = FontWeight.Medium,
        modifier = modifier
    )
}

@Composable
fun SearchQuestionItem(question: Question) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = if (isSystemInDarkTheme()) amoledAccent(Color(0xFF1E3A8A)) else amoledSurface(Color(0xFFEFF6FF)),
                shape = RoundedCornerShape(4.dp)
            ) {
                Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = question.subject,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSystemInDarkTheme()) amoledAccent(Color(0xFF93C5FD)) else amoledText(Color(0xFF3B82F6))
                    )
                    BanglaTag(question.subject)
                }
            }
            
            val meta = question.topic ?: question.examName
            if (meta != null) {
                Surface(
                    color = if (isSystemInDarkTheme()) amoledSurface(Color(0xFF374151)) else amoledSurface(Color(0xFFF3F4F6)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = meta,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        
        MathTextRenderer(
            text = question.question,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        
        QuestionImage(imageUrl = question.questionImg)

        Spacer(Modifier.height(4.dp))
        
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = "সঠিক উত্তর: ",
                color = if (isSystemInDarkTheme()) amoledAccent(Color(0xFF4ADE80)) else amoledText(Color(0xFF10B981)), fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            MathTextRenderer(
                text = question.options[question.correctAnswer],
                textStyle = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSystemInDarkTheme()) amoledAccent(Color(0xFF4ADE80)) else amoledAccent(Color(0xFF10B981))
            )
        }
    }
}
@Composable
fun DetailRow(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun QuestionImage(imageUrl: String?, modifier: Modifier = Modifier) {
    if (!imageUrl.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        
        OfflineImage(
            imagePath = imageUrl,
            contentDescription = "Question Image",
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(8.dp))
        )
    }
}

/**
 * Fully offline image composable — no networking stack needed.
 * Handles:
 *  - content:// URIs (gallery photos) via ContentResolver
 *  - file:// URIs via BitmapFactory.decodeFile
 *  - absolute/relative file paths via BitmapFactory.decodeFile
 *  - asset paths (files bundled in assets/) via context.assets.open()
 *  - (empty/null renders nothing)
 *
 * Uses BitmapFactory.Options with inSampleSize to avoid OOM on large images.
 */
@Composable
fun OfflineImage(
    imagePath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(imagePath) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                when {
                    imagePath.startsWith("content://") -> {
                        // content:// URI from gallery picker
                        val uri = Uri.parse(imagePath)
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                    }
                    // file:///android_asset/... — special Android asset URI
                    imagePath.startsWith("file:///android_asset/") -> {
                        val assetPath = imagePath.removePrefix("file:///android_asset/")
                        try {
                            context.assets.open(assetPath).use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        } catch (_: java.io.IOException) { null }
                    }
                    // file:// — regular file system path
                    imagePath.startsWith("file://") -> {
                        val filePath = Uri.parse(imagePath).path
                        if (filePath != null) decodeFileSampled(filePath) else null
                    }
                    else -> {
                        // Try as file path first
                        decodeFileSampled(imagePath) ?: run {
                            // Fallback: try as asset path (relative path like "images/...")
                            try {
                                context.assets.open(imagePath).use { stream ->
                                    BitmapFactory.decodeStream(stream)
                                }
                            } catch (_: java.io.IOException) { null }
                        }
                    }
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    val bitmapValue = bitmap
    if (bitmapValue != null) {
        Image(
            painter = BitmapPainter(bitmapValue.asImageBitmap()),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

/**
 * Small in-memory LRU cache for remote article images so re-opening the same
 * wiki article (or jumping between related ones) renders instantly without a
 * second network fetch. Bitmaps are small thumbnails (≤1200px), so 20 entries
 * stay well within a few MB.
 */
object RemoteImageCache {
    private const val MAX_ENTRIES = 20

    private val cache = object : LinkedHashMap<String, android.graphics.Bitmap>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, android.graphics.Bitmap>?
        ): Boolean = size > MAX_ENTRIES
    }

    /** In-flight downloads: concurrent fetchBitmap calls for one URL fetch once. */
    private val inflight = ConcurrentHashMap<String, Deferred<android.graphics.Bitmap?>>()

    fun get(url: String): android.graphics.Bitmap? = synchronized(this) { cache[url] }
    fun put(url: String, bitmap: android.graphics.Bitmap) = synchronized(this) { cache[url] = bitmap }

    /**
     * Runs [block] exactly once per [url]; concurrent callers share the single
     * in-flight download (the wiki prefetcher and RemoteImage can race on the
     * same image right after a jump) instead of downloading it twice.
     */
    suspend fun fetchOnce(
        url: String,
        block: suspend () -> android.graphics.Bitmap?
    ): android.graphics.Bitmap? {
        inflight[url]?.let { return it.await() }
        val job = CoroutineScope(SupervisorJob()).async(Dispatchers.IO) { block() }
        val prev = inflight.putIfAbsent(url, job)
        if (prev != null) {
            job.cancel()
            return prev.await()
        }
        return try {
            job.await()
        } finally {
            inflight.remove(url)
        }
    }
}

/**
 * Fetches and displays a remote image (https://) with a loading placeholder and
 * a small memory cache. No image library in this project — downloads the bytes
 * on Dispatchers.IO and decodes with down-sampling, mirroring [OfflineImage].
 */
@Composable
fun RemoteImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth
) {
    var bitmap by remember(url) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failed by remember(url) { mutableStateOf(false) }

    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        // fetchBitmap checks the cache first and stores the decoded result, so
        // a prefetched image (see prefetchImages) renders with zero network and
        // no placeholder frame.
        val result = fetchBitmap(url)
        if (result != null) bitmap = result else failed = true
    }

    val bitmapValue = bitmap
    when {
        bitmapValue != null -> {
            Image(
                painter = BitmapPainter(bitmapValue.asImageBitmap()),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        failed -> {
            // Broken image placeholder — same height as the loading placeholder
            // so the layout doesn't jump when a fetch fails.
            Box(
                modifier = modifier
                    .height(140.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(amoledSurface(Color(0xFF1F2937))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "ছবি লোড করা যায়নি",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        else -> {
            // Loading placeholder with a soft shimmer-ish tint.
            Box(
                modifier = modifier
                    .height(140.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = amoledAccent(Color(0xFF6366F1))
                )
            }
        }
    }
}

/**
 * Downloads, decodes and caches one remote image on Dispatchers.IO. Shared by
 * [RemoteImage] and the reader's prefetcher so both use the same User-Agent,
 * timeouts and down-sampling. Checks [RemoteImageCache] first and stores the
 * decoded bitmap on success; returns null on failure (the caller shows the
 * broken state). Never throws.
 */
suspend fun fetchBitmap(url: String): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
    // Developer network kill switch: no remote images.
    if (url.isBlank() || NetworkGate.isBlocked()) return@withContext null
    RemoteImageCache.get(url)?.let { return@withContext it }
    // In-flight dedup: when the prefetcher and RemoteImage race on the same URL,
    // they share one download instead of each opening its own connection.
    RemoteImageCache.fetchOnce(url) {
        // Another caller may have completed while we awaited the shared job.
        RemoteImageCache.get(url)?.let { return@fetchOnce it }
        var connection: java.net.HttpURLConnection? = null
        try {
            connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", "BCSGuru/1.0 (offline study app; education only)")
            if (connection.responseCode != java.net.HttpURLConnection.HTTP_OK) return@fetchOnce null
            val bytes = connection.inputStream.use { it.readBytes() }
            val sampled = decodeBytesSampled(bytes) ?: return@fetchOnce null
            RemoteImageCache.put(url, sampled)
            sampled
        } catch (e: Exception) {
            null
        } finally {
            try { connection?.disconnect() } catch (_: Exception) {}
        }
    }
}

/**
 * Prefetches up to [limit] image URLs into [RemoteImageCache] in the
 * background — used by the wiki reader when a related/link article is tapped so
 * the jump renders its lead + first inline images instantly instead of showing
 * loading placeholders. Skips blank and already-cached URLs. Never throws.
 */
suspend fun prefetchImages(urls: List<String>, limit: Int = 3) = withContext(Dispatchers.IO) {
    if (NetworkGate.isBlocked()) return@withContext
    var fetched = 0
    for (url in urls) {
        if (fetched >= limit) break
        if (url.isBlank() || RemoteImageCache.get(url) != null) continue
        fetchBitmap(url)
        fetched++
    }
}

/** Decode bytes with down-sampling so neither dimension exceeds 1200px. */
private fun decodeBytesSampled(bytes: ByteArray): android.graphics.Bitmap? {
    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
    var sample = 1
    while (opts.outWidth / sample > 1200 || opts.outHeight / sample > 1200) {
        sample *= 2
    }
    opts.inJustDecodeBounds = false
    opts.inSampleSize = sample
    return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

/** Decode a file with down-sampling so neither dimension exceeds 2048px. */
private fun decodeFileSampled(path: String): android.graphics.Bitmap? {
    // First pass: read dimensions only
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
    // Compute sample size to keep both dimensions ≤ 2048
    var sample = 1
    while (opts.outWidth / sample > 2048 || opts.outHeight / sample > 2048) {
        sample *= 2
    }
    // Second pass: decode with sampling
    opts.inJustDecodeBounds = false
    opts.inSampleSize = sample
    return BitmapFactory.decodeFile(path, opts)
}
