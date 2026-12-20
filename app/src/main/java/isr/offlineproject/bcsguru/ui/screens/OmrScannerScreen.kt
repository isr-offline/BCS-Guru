package isr.offlineproject.bcsguru.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import isr.offlineproject.bcsguru.omr.OmrAnswer
import isr.offlineproject.bcsguru.omr.OmrDetector
import isr.offlineproject.bcsguru.omr.OmrSheetSpec
import isr.offlineproject.bcsguru.service.StudyPlanEngine.bn
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmrScannerScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current

    // Hoisted translations — t() is @Composable and can't be called from
    // plain callbacks/coroutines below.
    val strCameraPermission = t("ক্যামেরা অনুমতি প্রয়োজন")
    val strCameraNotReady = t("ক্যামেরা প্রস্তুত নয়")
    val strSheetNotDetected = t("শিট শনাক্ত করা যায়নি, আবার চেষ্টা করুন")
    val strCaptureFailed = t("ছবি তোলা যায়নি")

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            Toast.makeText(context, strCameraPermission, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Captured sheet (A4-cropped, upright) + last detection results.
    var sheetBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var answers by remember { mutableStateOf<List<OmrAnswer?>>(emptyList()) }
    var regNumber by remember { mutableStateOf<List<Int?>>(emptyList()) }
    var rollNumber by remember { mutableStateOf<List<Int?>>(emptyList()) }
    var setCode by remember { mutableStateOf<List<Int?>>(emptyList()) }
    var questionCode by remember { mutableStateOf<List<Int?>>(emptyList()) }
    var regDigits by remember { mutableStateOf(OmrSheetSpec.REG_COLUMNS_DEFAULT) }
    var rollDigits by remember { mutableStateOf(OmrSheetSpec.REG_COLUMNS_DEFAULT) }
    var linearGrid by remember { mutableStateOf(false) }
    var numQuestions by remember { mutableStateOf(200) }
    var threshold by remember { mutableStateOf(0.45f) }

    var isProcessing by remember { mutableStateOf(false) }
    var isFlashOn by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    val imageCaptureHolder = remember { ImageCaptureHolder() }

    fun applyProcessed(processed: ProcessedSheet?) {
        isProcessing = false
        sheetBitmap = processed?.bitmap
        answers = processed?.answers ?: emptyList()
        regNumber = processed?.regNumber ?: emptyList()
        rollNumber = processed?.rollNumber ?: emptyList()
        setCode = processed?.setCode ?: emptyList()
        questionCode = processed?.questionCode ?: emptyList()
        linearGrid = processed?.linear ?: false
        if (processed == null) {
            Toast.makeText(context, strSheetNotDetected, Toast.LENGTH_LONG).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            isProcessing = true
            scope.launch(Dispatchers.Default) {
                val processed = processUri(context, uri, numQuestions, regDigits, rollDigits, threshold)
                withContext(Dispatchers.Main) {
                    applyProcessed(processed)
                }
            }
        }
    }

    if (sheetBitmap == null) {
        // ─────────────────────────── Camera Viewfinder ───────────────────────────
        val accentRose = amoledAccent(Color(0xFFE11D48))
        val infiniteTransition = rememberInfiniteTransition(label = "omr_scan_line")
        val scanProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scan_progress"
        )

        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            val provider = future.get()
                            val preview = Preview.Builder().build()
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            try {
                                provider.unbindAll()
                                val camera = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                                cameraRef = camera
                                preview.setSurfaceProvider(previewView.surfaceProvider)
                                imageCaptureHolder.capture = capture
                            } catch (e: Exception) {
                                android.util.Log.e("OMR", "Camera bind failed", e)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.CameraAlt, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(t("ক্যামেরা অনুমতি প্রয়োজন"), color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text(t("অনুমতি দিন"))
                    }
                }
            }

            // Portrait A4 Viewfinder Mask + Corner Brackets + Scan Laser
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                val targetAspect = OmrSheetSpec.PAGE_W / OmrSheetSpec.PAGE_H
                val maxW = size.width * 0.86f
                val maxH = size.height * 0.62f
                val (frameW, frameH) = if (maxW / targetAspect <= maxH) {
                    maxW to (maxW / targetAspect)
                } else {
                    (maxH * targetAspect) to maxH
                }
                val left = (size.width - frameW) / 2f
                val top = (size.height - frameH) * 0.42f

                // Dimmed scrim outside A4 window
                drawRect(color = Color.Black.copy(alpha = 0.48f))
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    blendMode = BlendMode.Clear
                )

                // Subtle frame outline
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )

                // Crisp corner brackets
                val bracketLen = 24.dp.toPx()
                val strokeW = 3.5.dp.toPx()
                val cornerColor = accentRose
                // Top-left
                drawLine(cornerColor, Offset(left, top + bracketLen), Offset(left, top), strokeW, StrokeCap.Round)
                drawLine(cornerColor, Offset(left, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
                // Top-right
                drawLine(cornerColor, Offset(left + frameW - bracketLen, top), Offset(left + frameW, top), strokeW, StrokeCap.Round)
                drawLine(cornerColor, Offset(left + frameW, top), Offset(left + frameW, top + bracketLen), strokeW, StrokeCap.Round)
                // Bottom-left
                drawLine(cornerColor, Offset(left, top + frameH - bracketLen), Offset(left, top + frameH), strokeW, StrokeCap.Round)
                drawLine(cornerColor, Offset(left, top + frameH), Offset(left + bracketLen, top + frameH), strokeW, StrokeCap.Round)
                // Bottom-right
                drawLine(cornerColor, Offset(left + frameW - bracketLen, top + frameH), Offset(left + frameW, top + frameH), strokeW, StrokeCap.Round)
                drawLine(cornerColor, Offset(left + frameW, top + frameH - bracketLen), Offset(left + frameW, top + frameH), strokeW, StrokeCap.Round)

                // Animated scan beam
                val laserY = top + 12.dp.toPx() + (frameH - 24.dp.toPx()) * scanProgress
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accentRose.copy(alpha = 0.85f), Color.Transparent)
                    ),
                    start = Offset(left + 8.dp.toPx(), laserY),
                    end = Offset(left + frameW - 8.dp.toPx(), laserY),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            // Top Floating Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateTo(MainScreen.HOME) },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.DocumentScanner, null, tint = accentRose, modifier = Modifier.size(16.dp))
                        Text(
                            t("শিটটিকে ফ্রেমের ভেতরে রাখুন"),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val next = !isFlashOn
                        isFlashOn = next
                        cameraRef?.cameraControl?.enableTorch(next)
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isFlashOn) accentRose else Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        "Flash",
                        tint = Color.White
                    )
                }
            }

            // Bottom Control Dock + Shutter Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xD90F172A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(t("প্রশ্ন সংখ্যা"), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(40, 100, 150, 200).forEach { n ->
                                    val selected = numQuestions == n
                                    Surface(
                                        onClick = { numQuestions = n },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) accentRose else Color.White.copy(alpha = 0.1f)
                                    ) {
                                        Text(
                                            text = bn(n),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t("রেজি:"), color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                IconButton(
                                    onClick = { if (regDigits > OmrSheetSpec.MIN_ID_DIGITS) regDigits-- },
                                    modifier = Modifier.size(26.dp)
                                ) { Text("−", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                                Text(bn(regDigits), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                IconButton(
                                    onClick = { if (regDigits < OmrSheetSpec.MAX_ID_DIGITS) regDigits++ },
                                    modifier = Modifier.size(26.dp)
                                ) { Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t("রোল:"), color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                IconButton(
                                    onClick = { if (rollDigits > OmrSheetSpec.MIN_ID_DIGITS) rollDigits-- },
                                    modifier = Modifier.size(26.dp)
                                ) { Text("−", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                                Text(bn(rollDigits), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                IconButton(
                                    onClick = { if (rollDigits < OmrSheetSpec.MAX_ID_DIGITS) rollDigits++ },
                                    modifier = Modifier.size(26.dp)
                                ) { Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                            }
                        }
                    }
                }

                // Action Row: Gallery | Shutter | Spacer
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { if (!isProcessing) galleryLauncher.launch("image/*") },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.PhotoLibrary, "Gallery")
                    }

                    // Ring-in-ring Shutter Button
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(accentRose)
                            .clickable(enabled = !isProcessing) {
                                val capture = imageCaptureHolder.capture
                                if (capture == null) {
                                    Toast.makeText(context, strCameraNotReady, Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isProcessing = true
                                val file = File(context.cacheDir, "omr_capture_${System.currentTimeMillis()}.jpg")
                                val output = ImageCapture.OutputFileOptions.Builder(file).build()
                                capture.takePicture(
                                    output,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                            scope.launch(Dispatchers.Default) {
                                                val processed = processCapture(file, numQuestions, regDigits, rollDigits, threshold)
                                                withContext(Dispatchers.Main) {
                                                    applyProcessed(processed)
                                                }
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            android.util.Log.e("OMR", "Capture failed", exception)
                                            isProcessing = false
                                            Toast.makeText(context, strCaptureFailed, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(Icons.Default.CameraAlt, "Scan", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }

                    Spacer(Modifier.size(48.dp))
                }
            }
        }
    } else {
        // ─────────────────────────── Results View ───────────────────────────
        var answerFilter by remember { mutableStateOf(0) } // 0=All, 1=Answered, 2=Blank
        var showThresholdCard by remember { mutableStateOf(false) }

        val answeredCount = answers.count { it != null }
        val blankCount = answers.size - answeredCount
        val filteredAnswers = remember(answers, answerFilter) {
            answers.mapIndexed { idx, ans -> idx to ans }.filter { (_, ans) ->
                when (answerFilter) {
                    1 -> ans != null
                    2 -> ans == null
                    else -> true
                }
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(t("OMR ফলাফল"), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {
                            sheetBitmap = null
                            answers = emptyList(); regNumber = emptyList(); rollNumber = emptyList()
                            setCode = emptyList(); questionCode = emptyList()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { showThresholdCard = !showThresholdCard }) {
                            Icon(Icons.Default.Tune, "Threshold")
                        }
                        IconButton(onClick = {
                            shareOmrResult(context, answers, regNumber, rollNumber, setCode, questionCode)
                        }) {
                            Icon(Icons.Default.Share, "Share")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sheet Preview + Auto-detected grid chip
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sheetBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        t(if (linearGrid) "গ্রিড: লিনিয়ার (স্বয়ংক্রিয়)" else "গ্রিড: কলাম (স্বয়ংক্রিয়)"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                TextButton(onClick = {
                                    sheetBitmap = null
                                    answers = emptyList(); regNumber = emptyList(); rollNumber = emptyList()
                                    setCode = emptyList(); questionCode = emptyList()
                                }) {
                                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("আবার স্ক্যান"))
                                }
                            }
                        }
                    }
                }

                // KPI Summary Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatCard(
                            label = t("মোট প্রশ্ন"),
                            value = bn(answers.size),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatCard(
                            label = t("উত্তর দেওয়া"),
                            value = bn(answeredCount),
                            color = amoledAccent(Color(0xFF16A34A)),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatCard(
                            label = t("ফাঁকা"),
                            value = bn(blankCount),
                            color = amoledAccent(Color(0xFFF59E0B)),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Collapsible Threshold / Re-analyze Card
                item {
                    AnimatedVisibility(visible = showThresholdCard) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(t("থ্রেশহোল্ড"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${(threshold * 100).toInt()}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = threshold,
                                    onValueChange = { threshold = it },
                                    valueRange = 0.2f..0.8f,
                                    steps = 11
                                )
                                Text(
                                    t("কমালে হালকা দাগও ধরা পড়ে, বেশি করলে কেবল গাঢ় দাগ ধরা পড়ে।"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        val bmp = sheetBitmap
                                        if (bmp != null) {
                                            val lin = OmrDetector.detectGridMode(bmp)
                                            linearGrid = lin
                                            answers = OmrDetector.detect(bmp, numQuestions, 4, threshold, lin)
                                            regNumber = OmrDetector.detectRegNumber(bmp, regDigits, rollDigits, threshold)
                                            rollNumber = OmrDetector.detectRollNumber(bmp, rollDigits, regDigits, threshold)
                                            setCode = OmrDetector.detectSetCode(bmp, regDigits, rollDigits, threshold)
                                            questionCode = OmrDetector.detectQuestionCode(bmp, regDigits, rollDigits, threshold)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Refresh, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(t("পুনঃবিশ্লেষণ"))
                                }
                            }
                        }
                    }
                }

                // ID Grids Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(t("রেজি, রোল, সেট ও প্রশ্ন কোড (শনাক্ত)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            DigitRow(label = t("রেজি. নম্বর:"), digits = regNumber)
                            DigitRow(label = t("রোল নম্বর:"), digits = rollNumber)
                            DigitRow(label = t("সেট কোড:"), digits = setCode)
                            DigitRow(label = t("প্রশ্ন কোড:"), digits = questionCode)
                            if (regNumber.none { it != null } && rollNumber.none { it != null } &&
                                setCode.none { it != null } && questionCode.none { it != null }
                            ) {
                                Text(
                                    t("কোনো ডিজিট শনাক্ত হয়নি — গ্রিড ভরাট থাকলে থ্রেশহোল্ড সামঞ্জস্য করে পুনঃবিশ্লেষণ করুন"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Filter Chips for Answers
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = answerFilter == 0,
                            onClick = { answerFilter = 0 },
                            label = { Text("${t("সব")} (${bn(answers.size)})") }
                        )
                        FilterChip(
                            selected = answerFilter == 1,
                            onClick = { answerFilter = 1 },
                            label = { Text("${t("উত্তর দেওয়া")} (${bn(answeredCount)})") }
                        )
                        FilterChip(
                            selected = answerFilter == 2,
                            onClick = { answerFilter = 2 },
                            label = { Text("${t("ফাঁকা")} (${bn(blankCount)})") }
                        )
                    }
                }

                // Answer Rows
                itemsIndexed(filteredAnswers, key = { _, pair -> pair.first }) { _, (index, answer) ->
                    val labels = OmrSheetSpec.OPTION_LABELS
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (answer != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (answer != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${bn(index + 1)}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (answer != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (answer != null) labels[answer.option] else "—",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (answer != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            if (answer != null) {
                                LinearProgressIndicator(
                                    progress = { answer.confidence.coerceIn(0f, 1f) },
                                    modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                    color = amoledAccent(Color(0xFF16A34A)),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            } else {
                                Text(
                                    t("ফাঁকা"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private class ImageCaptureHolder {
    var capture: ImageCapture? = null
}

/** One labeled row of digit chips (reg or roll number) from a detected grid. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitRow(label: String, digits: List<Int?>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            digits.forEach { digit ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (digit != null) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (digit != null) bn(digit) else "—",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (digit != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun processUri(
    context: Context,
    uri: Uri,
    numQuestions: Int,
    regDigits: Int,
    rollDigits: Int,
    threshold: Float
): ProcessedSheet? {
    val raw = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (_: Exception) {
        null
    } ?: return null
    val cropped = centerCropAspect(raw, OmrSheetSpec.PAGE_W / OmrSheetSpec.PAGE_H)
    if (cropped != raw) raw.recycle()
    return analyzeBitmap(cropped, numQuestions, regDigits, rollDigits, threshold)
}

/** Captured photo → upright bitmap → A4 center-crop → bubble detection. */
private fun processCapture(file: File, numQuestions: Int, regDigits: Int, rollDigits: Int, threshold: Float): ProcessedSheet? {
    val bitmap = decodeRotated(file) ?: return null
    val cropped = centerCropAspect(bitmap, OmrSheetSpec.PAGE_W / OmrSheetSpec.PAGE_H)
    if (cropped != bitmap) bitmap.recycle()
    return analyzeBitmap(cropped, numQuestions, regDigits, rollDigits, threshold)
}

private fun analyzeBitmap(
    cropped: Bitmap,
    numQuestions: Int,
    regDigits: Int,
    rollDigits: Int,
    threshold: Float
): ProcessedSheet {
    val linear = OmrDetector.detectGridMode(cropped)
    val answers = OmrDetector.detect(cropped, numQuestions, 4, threshold, linear)
    val regNumber = OmrDetector.detectRegNumber(cropped, regDigits, rollDigits, threshold)
    val rollNumber = OmrDetector.detectRollNumber(cropped, rollDigits, regDigits, threshold)
    val setCode = OmrDetector.detectSetCode(cropped, regDigits, rollDigits, threshold)
    val questionCode = OmrDetector.detectQuestionCode(cropped, regDigits, rollDigits, threshold)
    return ProcessedSheet(cropped, answers, regNumber, rollNumber, setCode, questionCode, linear)
}

private data class ProcessedSheet(
    val bitmap: Bitmap,
    val answers: List<OmrAnswer?>,
    val regNumber: List<Int?>,
    val rollNumber: List<Int?>,
    val setCode: List<Int?>,
    val questionCode: List<Int?>,
    val linear: Boolean
)

private fun decodeRotated(file: File): Bitmap? {
    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
    val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
    val degrees = try {
        when (ExifInterface(file).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (e: Exception) { 0 }
    return if (degrees != 0) {
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also { if (it != raw) raw.recycle() }
    } else raw
}

/** Crop the largest centered rectangle with the given target aspect (width/height). */
private fun centerCropAspect(bitmap: Bitmap, targetAspect: Float): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    val current = w.toFloat() / h
    val (cw, ch) = if (current > targetAspect) {
        val cw = (h * targetAspect).toInt()
        cw to h
    } else {
        val ch = (w / targetAspect).toInt()
        w to ch
    }
    val x = (w - cw) / 2
    val y = (h - ch) / 2
    return Bitmap.createBitmap(bitmap, x, y, cw, ch)
}

private fun shareOmrResult(
    context: Context,
    answers: List<OmrAnswer?>,
    regNumber: List<Int?>,
    rollNumber: List<Int?>,
    setCode: List<Int?>,
    questionCode: List<Int?>
) {
    val labels = OmrSheetSpec.OPTION_LABELS
    val sb = StringBuilder("BCS Guru OMR ফলাফল\n")
    if (regNumber.any { it != null }) {
        val reg = regNumber.joinToString("") { if (it != null) bn(it) else "?" }
        sb.append("রেজি. নম্বর: $reg\n")
    }
    if (rollNumber.any { it != null }) {
        val roll = rollNumber.joinToString("") { if (it != null) bn(it) else "?" }
        sb.append("রোল নম্বর: $roll\n")
    }
    if (setCode.any { it != null }) {
        val set = setCode.joinToString("") { if (it != null) bn(it) else "?" }
        sb.append("সেট কোড: $set\n")
    }
    if (questionCode.any { it != null }) {
        val qc = questionCode.joinToString("") { if (it != null) bn(it) else "?" }
        sb.append("প্রশ্ন কোড: $qc\n")
    }
    sb.append("উত্তর দেওয়া: ${answers.count { it != null }}/${answers.size}\n\n")
    answers.forEachIndexed { i, a ->
        sb.append("${i + 1}. ").append(if (a != null) labels[a.option] else "—").append('\n')
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(send, "শেয়ার ফলাফল"))
}
