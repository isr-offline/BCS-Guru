package isr.offlineproject.bcsguru.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import isr.offlineproject.bcsguru.ui.theme.amoledSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    filePath: String,
    startPage: Int = 0,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var fileDescriptor by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val scope = rememberCoroutineScope()

    // Loading State
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(filePath) {
        val uri = Uri.parse(filePath)
        try {
            val fd = if (uri.scheme == "content") {
                context.contentResolver.openFileDescriptor(uri, "r")
            } else {
                val file = File(filePath)
                if (file.exists()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
            }

            if (fd != null) {
                val renderer = PdfRenderer(fd)
                fileDescriptor = fd
                pdfRenderer = renderer
                pageCount = renderer.pageCount
                currentPage = startPage.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                isLoading = false
            } else {
                error = "ফাইলটি ওপেন করা যাচ্ছে না"
                isLoading = false
            }
        } catch (e: Exception) {
            error = "PDF লোড করতে সমস্যা হয়েছে: ${e.localizedMessage}"
            isLoading = false
        }

        onDispose {
            try {
                pdfRenderer?.close()
                fileDescriptor?.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    LaunchedEffect(currentPage, pdfRenderer) {
        val renderer = pdfRenderer
        if (renderer != null && pageCount > 0) {
            scope.launch(Dispatchers.IO) {
                try {
                    val page = renderer.openPage(currentPage)
                    val bitmap = try {
                        Bitmap.createBitmap(
                            page.width * 2,
                            page.height * 2,
                            Bitmap.Config.ARGB_8888
                        )
                    } catch (_: OutOfMemoryError) {
                        Bitmap.createBitmap(
                            page.width.coerceAtLeast(1),
                            page.height.coerceAtLeast(1),
                            Bitmap.Config.RGB_565
                        )
                    }
                    // PDFs often have transparent backgrounds, so we must fill with white first
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    withContext(Dispatchers.Main) {
                        currentBitmap = bitmap
                    }
                } catch (t: Throwable) {
                    t.printStackTrace()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    // Try to get filename from Uri if possible, else show "PDF"
                    val uri = Uri.parse(filePath)
                    val filename = if (uri.scheme == "content") {
                         // We won't resolve name here for simplicity, caller can pass name or we just show "PDF View"
                         "PDF Document" 
                    } else {
                        File(filePath).name 
                    }
                    Text(filename, maxLines = 1) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Text(
                        "${currentPage + 1} / $pageCount",
                        modifier = Modifier.padding(end = 16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            )
        },
        bottomBar = {
            if (pageCount > 0) {
                BottomAppBar {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (currentPage > 0) currentPage-- },
                            enabled = currentPage > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Previous Page")
                        }

                        Slider(
                            value = currentPage.toFloat(),
                            onValueChange = { currentPage = it.toInt() },
                            valueRange = 0f..(pageCount - 1).toFloat(),
                            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
                        )

                        IconButton(
                            onClick = { if (currentPage < pageCount - 1) currentPage++ },
                            enabled = currentPage < pageCount - 1
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next Page")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(amoledSurface(Color.White))
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else if (error != null) {
                Text(error ?: "", color = Color.Red)
            } else {
                val currentBmp = currentBitmap
                if (currentBmp != null) {
                    // Zoomable Image
                    var scale by remember { mutableFloatStateOf(1f) }
                    var offset by remember { mutableStateOf(Offset.Zero) }
                    val state = rememberTransformableState { zoomChange, offsetChange, _ ->
                        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                        scale = newScale
                        
                        if (scale > 1f) {
                            val maxX = (currentBmp.width.toFloat() / 2 * scale) - (currentBmp.width.toFloat() / 2)
                            val maxY = (currentBmp.height.toFloat() / 2 * scale) - (currentBmp.height.toFloat() / 2)
                            // We need a better boundary check, but for now simple physics
                            offset += offsetChange
                        } else {
                            offset = Offset.Zero
                        }
                    }

                    Image(
                        bitmap = currentBmp.asImageBitmap(),
                        contentDescription = "PDF Page",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .transformable(state = state)
                    )
                }
            }
        }
    }
}
