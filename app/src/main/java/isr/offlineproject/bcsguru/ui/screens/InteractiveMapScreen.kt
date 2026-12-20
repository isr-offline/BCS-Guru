package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.graphics.BlurMaskFilter
import android.graphics.MaskFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import isr.offlineproject.bcsguru.data.*
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.io.BufferedReader
import java.io.InputStreamReader
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@Composable
fun InteractiveMapScreen(viewModel: QuestionViewModel) {
    var selectedMapId by remember { mutableStateOf<String?>(null) }
    var detailedRegionId by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        MapDataUpdater.loadAndApplySavedDsl(context)
    }
    
    val selectedMap = remember(selectedMapId, MapStore.library) {
        MapStore.library.maps.find { it.id == selectedMapId }
    }
    val detailedRegion = remember(detailedRegionId, selectedMap) {
        selectedMap?.paths?.find { it.id == detailedRegionId }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    Box(modifier = Modifier.fillMaxSize().background(amoledSurface(Color(0xFFF8FAFC)))) {
        if (detailedRegion != null) {
            DetailedDataScreen(
                region = detailedRegion,
                onBack = { detailedRegionId = null }
            )
        } else if (selectedMap == null) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Back button in the library list
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = amoledSurface(Color(0xFFB9F2E1)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack, 
                                contentDescription = "ফিরে যান", 
                                tint = Color(0xFF1E293B)
                            )
                        }
                        Text(
                            "মানচিত্র এক্সপ্লোরার",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = amoledText(Color(0xFF1E293B))
                        )
                    }
                }
                
                MapLibraryList(onMapSelected = { selectedMapId = it.id })
            }
        } else {
            MapEngineView(
                mapData = selectedMap,
                onBack = { selectedMapId = null },
                onViewDetails = { detailedRegionId = it.id },
                snackbarHostState = snackbarHostState
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        )
    }
}

@Composable
fun MapLibraryList(onMapSelected: (MapData) -> Unit) {
    var listVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { listVisible = true }
    
    if (MapStore.library.maps.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Icon(
                    Icons.Outlined.Map, 
                    contentDescription = null, 
                    modifier = Modifier.size(80.dp),
                    tint = amoledText(Color(0xFFCBD5E1))
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    "লাইব্রেরিতে কোনো মানচিত্র নেই", 
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "ফ্লাস্ক এডিটর ব্যবহার করে মানচিত্র যোগ করুন", 
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)
        ) {
            items(MapStore.library.maps) { map ->
                val entranceOffset by animateDpAsState(
                    targetValue = if (listVisible) 0.dp else 40.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                )
                val entranceAlpha by animateFloatAsState(
                    targetValue = if (listVisible) 1f else 0f,
                    animationSpec = tween(600)
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = entranceOffset)
                        .clickable { onMapSelected(map) },
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp).graphicsLayer(alpha = entranceAlpha),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = amoledAccent(Color(0xFF38BDF8)).copy(alpha = 0.1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Explore, 
                                    contentDescription = null, 
                                    tint = amoledText(Color(0xFF38BDF8)),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                map.name, 
                                fontWeight = FontWeight.Bold, 
                                color = amoledText(Color(0xFF1E293B)), 
                                fontSize = 18.sp
                            )
                            Text(
                                "${map.paths.size} টি অঞ্চল আবিষ্কৃত", 
                                fontSize = 13.sp, 
                                color = Color(0xFF64748B)
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight, 
                            contentDescription = null, 
                            tint = amoledText(Color(0xFF38BDF8)), modifier =  Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MapEngineView(
    mapData: MapData, 
    onBack: () -> Unit, 
    onViewDetails: (MapPathData) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var selectedPathId by remember { mutableStateOf<String?>(null) }
    val region = remember(selectedPathId, mapData) { mapData.paths.find { it.id == selectedPathId } }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().background(amoledSurface(Color.White))) {
        // 1. Mint Green Top Bar (Bengali)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = amoledSurface(Color(0xFFB9F2E1))
        ) {
            Row(
                modifier = Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E293B))
                }
                Text(
                    "ইন্টারঅ্যাক্টিভ ম্যাপ - অঞ্চল ভিত্তিক", 
                    style = MaterialTheme.typography.titleMedium, 
                    color = amoledText(Color(0xFF1E293B)),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                var showUploadDialog by remember { mutableStateOf(false) }
                if (showUploadDialog) {
                    val context = LocalContext.current
                    DslUploadDialog(
                        onDismiss = { showUploadDialog = false },
                        onUpdate = { rawDsl ->
                            MapDataUpdater.parseAndUpdate(rawDsl)
                            MapDataUpdater.saveLatestDsl(context, rawDsl)
                            showUploadDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "ম্যাপ ডাটা সফলভাবে আপডেট করা হয়েছে!",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    )
                }

                IconButton(onClick = { showUploadDialog = true }) {
                    Icon(
                        Icons.Default.CloudUpload, 
                        contentDescription = "Upload Data", 
                        tint = Color(0xFF1E293B)
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f).padding(top = 16.dp)) {
            // 2. Elevated Map Card
            var showOnlySelected by remember { mutableStateOf(false) }
            var isFullScreenMap by remember { mutableStateOf(false) }

            if (!isFullScreenMap) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(450.dp)
                        .padding(horizontal = 24.dp)
                        .graphicsLayer {
                            rotationX = 5f // Subtle isometric tilt
                            cameraDistance = 8 * density
                        },
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Title and Reset Button (Centered)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "নির্বাচিত অঞ্চল: ${region?.name ?: "কোনোটিই নয়"}",
                                fontWeight = FontWeight.Bold,
                                color = amoledText(Color(0xFF1E293B)),
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "সিলেকশন মুছুন",
                                color = Color(0xFF386641),
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { selectedPathId = null }
                            )
                        }

                        MapCanvas(
                            mapData = mapData,
                            selectedPathId = selectedPathId,
                            isIsolated = showOnlySelected,
                            onPathClick = { selectedPathId = if (selectedPathId == it) null else it },
                            modifier = Modifier.padding(16.dp).fillMaxSize()
                        )

                        // Floating Action Buttons (Right Side)
                        Column(
                            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FloatingActionButton(
                                onClick = { isFullScreenMap = true },
                                containerColor = amoledSurface(Color(0xFFB9F2E1)).copy(alpha = 0.9f),
                                contentColor = Color(0xFF1E293B),
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                elevation = FloatingActionButtonDefaults.elevation(4.dp)
                            ) {
                                Icon(Icons.Default.CropFree, contentDescription = "Full Screen", modifier = Modifier.size(24.dp))
                            }
                            FloatingActionButton(
                                onClick = { showOnlySelected = !showOnlySelected },
                                containerColor = amoledSurface(Color(0xFFF1F5F9)).copy(alpha = 0.9f),
                                contentColor = Color(0xFF1E293B),
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                elevation = FloatingActionButtonDefaults.elevation(4.dp)
                            ) {
                                Icon(Icons.Default.FilterList, contentDescription = "Isolate", modifier = Modifier.size(24.dp), tint = if (showOnlySelected) Color(0xFF386641) else Color(0xFF1E293B))
                            }
                        }
                    }
                }
            } else {
                // Full Screen Map View
                Box(modifier = Modifier.fillMaxSize().background(amoledSurface(Color.White))) {
                    MapCanvas(
                        mapData = mapData,
                        selectedPathId = selectedPathId,
                        isIsolated = showOnlySelected,
                        onPathClick = { selectedPathId = if (selectedPathId == it) null else it },
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { isFullScreenMap = false },
                        modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp).background(amoledSurface(Color.White).copy(alpha = 0.7f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Full Screen")
                    }
                }
            }

            if (!isFullScreenMap) {
                Spacer(modifier = Modifier.height(24.dp))

                // 3. Region Title and Tag Row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = Color(0xFF1E293B), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("অঞ্চল তালিকা", fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF1E293B)), fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(mapData.paths) { path ->
                        val isSelected = path.id == selectedPathId
                        Surface(
                            modifier = Modifier.clickable { 
                                selectedPathId = if (selectedPathId == path.id) null else path.id 
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) amoledSurface(Color(0xFFB9F2E1)) else Color.Transparent,
                            border = BorderStroke(1.dp, if (isSelected) Color.Transparent else Color.Gray.copy(alpha = 0.5f))
                        ) {
                            Text(
                                path.name,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                color = amoledText(Color(0xFF1E293B)),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }

            // 4. Bottom Info Card
            if (selectedPathId != null && !isFullScreenMap) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(horizontal = 16.dp)
                        .offset(y = 20.dp), // Partially off-screen like the image
                    shape = RoundedCornerShape(40.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFDDE6E0)).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(80.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = amoledSurface(Color(0xFFE9C5C5)) // Light red as in image
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    region?.name?.take(1) ?: "ত", 
                                    fontSize = 28.sp, 
                                    fontWeight = FontWeight.Bold, 
                                    color = amoledText(Color(0xFFAA4B4B)),
                            )
                            }
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                region?.name ?: "", 
                                style = MaterialTheme.typography.headlineSmall, 
                                color = amoledText(Color(0xFF1E293B)), 
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "বিস্তারিত তথ্য দেখতে এখানে ক্লিক করুন", 
                                color = Color(0xFF386641), 
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { region?.let { onViewDetails(it) } }
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight, 
                            contentDescription = null, 
                            tint = Color(0xFF386641),
                            modifier = Modifier.size(24.dp).clickable { region?.let { onViewDetails(it) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailedDataScreen(region: MapPathData, onBack: () -> Unit) {
    var animateContent by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { 
        delay(100)
        animateContent = true 
    }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E293B))
                    }
                    Column {
                        Text(
                            region.name, 
                            style = MaterialTheme.typography.titleLarge, 
                            color = amoledText(Color(0xFF1E293B)),
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("অঞ্চল ভিত্তিক গাণিতিক বিশ্লেষণ", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }
            }
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // Hero Section: Mesh Gradient & Description
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(amoledSurface(Color(0xFFB9F2E1)).copy(alpha = 0.6f), amoledSurface(Color(0xFFF8FAFC)))
                            )
                        )
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .align(Alignment.BottomCenter),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, null, tint = amoledAccent(Color(0xFF0D9488)), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("অঞ্চলের পরিচিতি", fontWeight = FontWeight.Black, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                region.description.ifBlank { "এই অঞ্চল সম্পর্কে কোনো বিস্তারিত তথ্য এখনো যুক্ত করা হয়নি। প্রশাসনিক ও ভৌগোলিক তথ্যাবলি শীঘ্রই আপডেট করা হবে।" },
                                color = Color(0xFF475569),
                                lineHeight = 22.sp,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            if (region.metadata.isNotEmpty()) {
                item {
                    Text(
                        "প্রাসঙ্গিক বিসিএস ইনসাইটস", 
                        style = MaterialTheme.typography.titleMedium, 
                        color = amoledText(Color(0xFF1E293B)),
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }

                region.metadata.forEachIndexed { index, data ->
                    item {
                        val entranceDelay = index * 100
                        val alpha by animateFloatAsState(
                            targetValue = if (animateContent) 1f else 0f,
                            animationSpec = tween(600, delayMillis = entranceDelay)
                        )
                        val slideY by animateDpAsState(
                            targetValue = if (animateContent) 0.dp else 24.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                        )

                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .graphicsLayer(alpha = alpha, translationY = slideY.value)
                        ) {
                            MetadataModuleCard(data, animateContent)
                        }
                    }
                }
            } else {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.HourglassEmpty, null, modifier = Modifier.size(48.dp), tint = Color.LightGray)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("তথ্য সংগৃহীত হচ্ছে...", color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun MapCanvas(
    mapData: MapData,
    selectedPathId: String?,
    isIsolated: Boolean,
    onPathClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val paths = remember(mapData) {
        mapData.paths.map { pathData ->
            pathData.id to PathParser().parsePathString(pathData.pathData).toPath()
        }
    }

    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    val animatedScale by animateFloatAsState(targetValue = scale, animationSpec = spring(stiffness = Spring.StiffnessLow))
    val animatedOffset by animateOffsetAsState(targetValue = offset, animationSpec = spring(stiffness = Spring.StiffnessLow))
    
    // Interactive Glow Follow
    var touchPosition by remember { mutableStateOf<Offset?>(null) }
    val glowAlpha by animateFloatAsState(targetValue = if (touchPosition != null) 0.15f else 0f)

    // Pulse animation for selected region
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Entrance animation
    var mapVisible by remember { mutableStateOf(false) }
    val entranceScale by animateFloatAsState(
        targetValue = if (mapVisible) 1f else 0.8f,
        animationSpec = tween(1000, easing = EaseOutBack)
    )
    val entranceAlpha by animateFloatAsState(
        targetValue = if (mapVisible) 1f else 0f,
        animationSpec = tween(800)
    )
    // AMOLED-aware accent resolutions (hoisted so Canvas draw lambdas can use them)
    val amoledSkyAccent = amoledAccent(Color(0xFF38BDF8))
    val amoledMapSurface = amoledSurface(Color(0xFFE2E8F0))
    val amoledMapText = amoledText(Color(0xFF1E293B))

    LaunchedEffect(mapData) { mapVisible = true }


    BoxWithConstraints(modifier = modifier) {
        val canvasWidth = constraints.maxWidth.toFloat()
        val canvasHeight = constraints.maxHeight.toFloat()
        
        val mapWidth = mapData.viewBox.width
        val mapHeight = mapData.viewBox.height
        
        val baseScale = minOf(canvasWidth / mapWidth, canvasHeight / mapHeight)
        
        // Smart Zoom Logic (FIXED: Moved inside BoxWithConstraints scope)
        LaunchedEffect(isIsolated, selectedPathId) {
            if (isIsolated && selectedPathId != null) {
                val hit = paths.find { it.first == selectedPathId }
                hit?.second?.let { path ->
                    val bounds = path.getBounds()
                    val targetScale = 2.5f 
                    scale = targetScale
                    offset = Offset(
                        x = -(bounds.center.x - mapData.viewBox.center.x) * (baseScale * targetScale),
                        y = -(bounds.center.y - mapData.viewBox.center.y) * (baseScale * targetScale)
                    )
                }
            } else {
                scale = 1f
                offset = Offset.Zero
            }
        }

        // SUBTLE Dynamic Starry/Particles Background (Lighter for Light Theme)
        val starAlpha by infiniteTransition.animateFloat(
            initialValue = 0.05f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
            label = "starAlpha"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            repeat(30) {
                val parallaxX = (animatedOffset.x * 0.03f * (it % 3 + 1))
                val parallaxY = (animatedOffset.y * 0.03f * (it % 3 + 1))
                drawCircle(
                    color = amoledSkyAccent,
                    radius = 1.dp.toPx(),
                    center = Offset(
                        x = (size.width * (it * 0.13f % 1f) + parallaxX) % size.width,
                        y = (size.height * (it * 0.17f % 1f) + parallaxY) % size.height
                    ),
                    alpha = starAlpha
                )
            }
        }

        // Futuristic Scanline (Visible only when isolated)
        if (isIsolated) {
            val scanlineY by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
                label = "scanline"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, amoledSkyAccent.copy(alpha = 0.3f), Color.Transparent)
                    ),
                    start = Offset(0f, size.height * scanlineY),
                    end = Offset(size.width, size.height * scanlineY),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
        
        // Interactive Glow Follow (Background effect)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pos = touchPosition
            if (pos != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(amoledSkyAccent.copy(alpha = glowAlpha), Color.Transparent),
                        center = pos,
                        radius = 200.dp.toPx()
                    ),
                    radius = 200.dp.toPx(),
                    center = pos
                )
            }
        }

        val paint = remember { 
            Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                style = android.graphics.Paint.Style.FILL
                maskFilter = BlurMaskFilter(20f, BlurMaskFilter.Blur.OUTER)
            }
        }

        Canvas(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        touchPosition = event.changes.firstOrNull()?.position
                        if (event.changes.all { it.changedToUp() }) touchPosition = null
                    }
                }
            }.pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale *= zoom
                    offset += pan
                }
            }.pointerInput(mapData, selectedPathId, isIsolated) { // Added isIsolated here
                detectTapGestures { tapOffset ->
                    // Hit detection in map space
                    val mapX = (tapOffset.x - canvasWidth / 2 - animatedOffset.x) / (baseScale * animatedScale) + mapData.viewBox.center.x
                    val mapY = (tapOffset.y - canvasHeight / 2 - animatedOffset.y) / (baseScale * animatedScale) + mapData.viewBox.center.y
                    
                    val hit = paths.find { (id, path) ->
                        (!isIsolated || id == selectedPathId) && path.getBounds().contains(Offset(mapX, mapY))
                    }
                    if (hit != null) onPathClick(hit.first)
                }
            }
        ) {
            withTransform({
                translate(canvasWidth / 2 + animatedOffset.x, canvasHeight / 2 + animatedOffset.y)
                scale(baseScale * animatedScale * entranceScale, baseScale * animatedScale * entranceScale, Offset.Zero)
                translate(-mapData.viewBox.center.x, -mapData.viewBox.center.y)
            }) {
                paths.forEach { (id, path) ->
                    val isSelected = id == selectedPathId
                    val isVisible = !isIsolated || isSelected
                    
                    if (isVisible) {
                        // Use color from MapPathData if available
                        val pathData = mapData.paths.find { it.id == id }
                        val baseColor = try {
                            if (!pathData?.color.isNullOrBlank() && pathData?.color != "null") {
                                Color(android.graphics.Color.parseColor(pathData?.color))
                            } else {
                                if (isSelected) amoledSkyAccent else amoledMapSurface
                            }
                        } catch (e: Exception) {
                            if (isSelected) amoledSkyAccent else amoledMapSurface
                        }

                        val regionColor = if (isSelected && pathData?.color.isNullOrBlank()) amoledSkyAccent else baseColor

                        // 3D Extrusion Effect (Shadow/Side Layer)
                        val extrusionOffset = 6f / (baseScale * animatedScale)
                        withTransform({
                            translate(extrusionOffset, extrusionOffset)
                        }) {
                            drawPath(
                                path = path,
                                color = amoledMapText.copy(alpha = 0.3f), // Shadowy color
                                style = Fill,
                                alpha = entranceAlpha
                            )
                        }
                        
                        // Draw outer glow for selected path
                        if (isSelected) {
                            val paintColor = Color.White.copy(alpha = pulseAlpha).toArgb() // White glow
                            drawIntoCanvas { canvas ->
                                paint.color = paintColor
                                canvas.drawPath(path, paint.asComposePaint())
                            }
                        }

                        // Draw Path with Radial Gradient for depth
                        drawPath(
                            path = path,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    regionColor.copy(alpha = if (isSelected) 1f else 0.9f),
                                    regionColor.copy(alpha = if (isSelected) 0.8f else 0.7f)
                                ),
                                center = path.getBounds().center,
                                radius = path.getBounds().maxDimension
                            ),
                            alpha = entranceAlpha
                        )

                        // Stroke
                        if (isSelected) {
                            // Primary White Thick Outline
                            drawPath(
                                path = path,
                                color = Color.White,
                                style = Stroke(width = 3f / (baseScale * animatedScale * entranceScale)),
                                alpha = entranceAlpha
                            )
                            // Outer Black Thin Border
                            drawPath(
                                path = path,
                                color = Color.Black,
                                style = Stroke(width = 1f / (baseScale * animatedScale * entranceScale)),
                                alpha = entranceAlpha
                            )
                        } else {
                            drawPath(
                                path = path,
                                color = amoledMapText.copy(alpha = 0.1f),
                                style = Stroke(width = 1f / (baseScale * animatedScale * entranceScale)),
                                alpha = entranceAlpha
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DslUploadDialog(onDismiss: () -> Unit, onUpdate: (String) -> Unit) {
    var rawText by remember { mutableStateOf("") }
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.8f)
                .clip(RoundedCornerShape(24.dp)),
            color = Color.White
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "ম্যাপ ডাটা আপডেট করুন", 
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null)
                    }
                }
                
                Text(
                    "নিচে আপনার কাস্টম ম্যাপ DSL পেস্ট করুন বা ফাইল থেকে লোড করুন", 
                    color = Color.Gray, 
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                val context = LocalContext.current
                val filePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    uri?.let {
                        try {
                            val inputStream = context.contentResolver.openInputStream(it)
                            val reader = BufferedReader(InputStreamReader(inputStream))
                            val content = reader.use { r -> r.readText() }
                            rawText = content
                        } catch (e: Exception) {
                            // Handle error (silent for now or add toast)
                        }
                    }
                }
                
                Button(
                    onClick = { filePickerLauncher.launch("text/plain") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amoledSurface(Color(0xFFF1F5F9)), contentColor = Color(0xFF1E293B))
                ) {
                    Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ফাইল থেকে লোড করুন", fontSize = 13.sp)
                }
                
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    placeholder = { Text("<map{\n  <path=dhaka>//\n  ...\n</path=dhaka>//\n}") },
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = amoledSurface(Color(0xFFB9F2E1)),
                        unfocusedBorderColor = Color.LightGray
                    )
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = { if (rawText.isNotBlank()) onUpdate(rawText) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = rawText.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                ) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ডাটা রিফ্রেশ করুন")
                }
            }
        }
    }
}

@Composable
fun MetadataModuleCard(data: RegionMetadata, active: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            when (data) {
                is RegionMetadata.Stat -> StatModule(data, active)
                is RegionMetadata.Quantity -> QuantityModule(data)
                is RegionMetadata.TextList -> TextListModule(data)
                is RegionMetadata.Timeline -> TimelineModule(data)
                is RegionMetadata.RankPosition -> RankModule(data)
                is RegionMetadata.Weather -> WeatherModule(data)
                is RegionMetadata.Tourism -> TourismModule(data)
                is RegionMetadata.Economy -> EconomyModule(data)
                is RegionMetadata.Culture -> CultureModule(data)
                is RegionMetadata.Geography -> GeographyModule(data, active)
                is RegionMetadata.EducationStats -> EducationModule(data)
                is RegionMetadata.Infrastructure -> InfraModule(data)
                is RegionMetadata.ContactPortal -> ContactModule(data)
                is RegionMetadata.AgriData -> AgriModule(data)
                is RegionMetadata.PopulationInfo -> PopModule(data, active)
                is RegionMetadata.NatureResources -> NatureModule(data)
                is RegionMetadata.AdminPolitics -> AdminModule(data)
                is RegionMetadata.DangerZone -> DangerModule(data)
            }
        }
    }
}

@Composable
fun StatModule(data: RegionMetadata.Stat, active: Boolean) {
    val progress by animateFloatAsState(
        targetValue = if (active) data.percentage else 0f,
        animationSpec = tween(1500, easing = FastOutSlowInEasing)
    )
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(data.name, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF334155)))
            Text("${(data.percentage * 100).toInt()}%", color = amoledAccent(Color(0xFF0891B2)), fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = amoledAccent(Color(0xFF0891B2)),
            trackColor = amoledSurface(Color(0xFFF1F5F9))
        )
    }
}

@Composable
fun QuantityModule(data: RegionMetadata.Quantity) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(40.dp).background(amoledSurface(Color(0xFFFEE2E2)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Assessment, null, tint = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(data.name, color = Color.Gray, fontSize = 12.sp)
            Text("${data.value} ${data.unit}", fontWeight = FontWeight.Black, fontSize = 20.sp, color = amoledText(Color(0xFF1E293B)))
        }
    }
}

@Composable
fun TextListModule(data: RegionMetadata.TextList) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.List, null, tint = amoledAccent(Color(0xFF6366F1)))
            Spacer(modifier = Modifier.width(8.dp))
            Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        }
        Spacer(modifier = Modifier.height(16.dp))
        data.items.forEach { item ->
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Text(item.title, fontWeight = FontWeight.Bold, color = amoledAccent(Color(0xFF4338CA)))
                if (item.intro.isNotBlank()) Text(item.intro, fontSize = 13.sp, color = Color.Gray)
                if (item.description.isNotBlank()) {
                    Text(
                        item.description, 
                        fontSize = 13.sp, 
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(top = 4.dp).background(amoledSurface(Color(0xFFF1F5F9)), RoundedCornerShape(4.dp)).padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineModule(data: RegionMetadata.Timeline) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(16.dp))
        data.events.forEachIndexed { idx, event ->
            Row(modifier = Modifier.padding(bottom = 12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(10.dp).background(amoledAccent(Color(0xFF22C55E)), CircleShape))
                    if (idx < data.events.size - 1) {
                        Box(modifier = Modifier.width(2.dp).height(40.dp).background(amoledSurface(Color(0xFFE2E8F0))))
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(event.time, fontWeight = FontWeight.Black, color = amoledAccent(Color(0xFF15803D)), fontSize = 12.sp)
                    Text(event.info, fontSize = 14.sp, color = amoledText(Color(0xFF334155)))
                }
            }
        }
    }
}

@Composable
fun RankModule(data: RegionMetadata.RankPosition) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(56.dp).background(amoledSurface(Color(0xFFFEF3C7)), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("#${data.position}", fontWeight = FontWeight.Black, color = amoledAccent(Color(0xFFD97706)), fontSize = 22.sp)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(data.name, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF1E293B)))
            Text("গড় অবস্থান: ${data.total} এর মধ্যে", fontSize = 12.sp, color = Color.Gray)
            Text(data.remark, fontSize = 13.sp, color = amoledAccent(Color(0xFFD97706)), fontStyle = FontStyle.Italic)
        }
    }
}

@Composable
fun WeatherModule(data: RegionMetadata.Weather) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${data.maxC}°", fontSize = 32.sp, fontWeight = FontWeight.Black, color = amoledAccent(Color(0xFFEF4444)))
                Text(" / ${data.minC}°C", fontSize = 16.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Icon(Icons.Default.WbSunny, null, tint = amoledAccent(Color(0xFFF59E0B)), modifier = Modifier.size(32.dp))
            Text("বৃষ্টিপাত: ${data.rainMM}", fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
fun TourismModule(data: RegionMetadata.Tourism) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(data.spots) { spot ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = amoledSurface(Color(0xFFF1F5F9)),
                    border = BorderStroke(1.dp, amoledSurface(Color(0xFFCBD5E1)))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(spot.name, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF1E293B)))
                        Text(spot.category, fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }
    }
}

@Composable
fun EconomyModule(data: RegionMetadata.Economy) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(16.dp))
        data.sectors.forEach { sector ->
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(sector.name, color = Color(0xFF475569))
                Text(sector.contribution, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF0F172A)))
            }
        }
    }
}

@Composable
fun CultureModule(data: RegionMetadata.Culture) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        Text("🥗 ঐতিহ্যবাহী খাবার:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledAccent(Color(0xFFE11D48)))
        Text(data.foods.joinToString(", "), color = Color(0xFF475569), fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text("🎨 লোকজ ঐতিহ্য:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledAccent(Color(0xFF7C3AED)))
        Text(data.traditions.joinToString(", "), color = Color(0xFF475569), fontSize = 13.sp)
    }
}

@Composable
fun GeographyModule(data: RegionMetadata.Geography, active: Boolean) {
    val progress by animateFloatAsState(
        targetValue = if (active) data.forestPercent else 0f,
        animationSpec = tween(1500)
    )
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(8.dp))
        Text("🌊 প্রধান নদ-নদী: ${data.rivers.joinToString(", ")}", fontSize = 13.sp, color = amoledAccent(Color(0xFF0369A1)))
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Landscape, null, tint = amoledAccent(Color(0xFF166534)), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("বনভূমি: ${(data.forestPercent * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(CircleShape),
            color = amoledAccent(Color(0xFF22C55E))
        )
    }
}

@Composable
fun EducationModule(data: RegionMetadata.EducationStats) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            EduItem("বিশ্ববিদ্যালয়", data.universities, amoledAccent(Color(0xFF6366F1)))
            EduItem("কলেজ", data.colleges, amoledAccent(Color(0xFFEC4899)))
            EduItem("স্কুল", data.schools, amoledAccent(Color(0xFFF59E0B)))
        }
    }
}

@Composable
private fun EduItem(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count.toString(), fontWeight = FontWeight.Black, fontSize = 20.sp, color = color)
        Text(label, fontSize = 10.sp, color = Color.Gray)
    }
}

@Composable
fun InfraModule(data: RegionMetadata.Infrastructure) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            InfraIcon(Icons.Default.AirplanemodeActive, data.hasAirport)
            InfraIcon(Icons.Default.DirectionsBus, true) 
            InfraIcon(Icons.Default.Train, data.railways)
        }
        Text("রাস্তাঘাটের মান: ${data.roadQuality}", modifier = Modifier.padding(top = 8.dp), fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
private fun InfraIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean) {
    Icon(
        icon, 
        null, 
        tint = if (active) amoledAccent(Color(0xFF0EA5E9)) else amoledSurface(Color(0xFFCBD5E1)),
        modifier = Modifier.size(24.dp)
    )
}

@Composable
fun ContactModule(data: RegionMetadata.ContactPortal) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {}, 
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = amoledSurface(Color(0xFFF1F5F9)), contentColor = Color(0xFF0F172A)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Public, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(data.website, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Phone, null, tint = Color.Red, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("জরুরি সেবা: ${data.emergency}", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun AgriModule(data: RegionMetadata.AgriData) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(modifier = Modifier.fillMaxWidth(), mainAxisSpacing = 8.dp) {
            data.crops.forEach { crop ->
                Box(modifier = Modifier.padding(bottom = 8.dp).background(amoledSurface(Color(0xFFDCFCE7)), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(crop, color = amoledAccent(Color(0xFF166534)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("🐄 গবাদি পশু: ${data.livestock}", fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
fun PopModule(data: RegionMetadata.PopulationInfo, active: Boolean) {
    val femaleRatio = 1f - data.maleRatio
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape)) {
            Box(modifier = Modifier.weight(data.maleRatio).fillMaxHeight().background(amoledAccent(Color(0xFF3B82F6))))
            Box(modifier = Modifier.weight(femaleRatio).fillMaxHeight().background(amoledAccent(Color(0xFFEC4899))))
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("পুরুষ: ${(data.maleRatio * 100).toInt()}%", fontSize = 10.sp, color = amoledAccent(Color(0xFF3B82F6)))
            Text("মহিলা: ${(femaleRatio * 100).toInt()}%", fontSize = 10.sp, color = amoledAccent(Color(0xFFEC4899)))
        }
    }
}

@Composable
fun NatureModule(data: RegionMetadata.NatureResources) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        Text("⛏️ খনিজ সম্পদ:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledAccent(Color(0xFF92400E)))
        Text(data.minerals.joinToString(", "), fontSize = 13.sp, color = Color(0xFF475569))
    }
}

@Composable
fun AdminModule(data: RegionMetadata.AdminPolitics) {
    Column {
        Text(data.name, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Spacer(modifier = Modifier.height(12.dp))
        InfoRow("সংসদীয় আসন", data.constituency)
        InfoRow("রাজনৈতিক দুর্গ", data.stronghold)
        InfoRow("বর্তমান মেয়র", data.mayor)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF0F172A)))
    }
}

@Composable
fun DangerModule(data: RegionMetadata.DangerZone) {
    val infiniteTransition = rememberInfiniteTransition()
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse)
    )

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(10.dp).background(Color.Red.copy(alpha = pulseAlpha), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(data.name, fontWeight = FontWeight.Black, color = Color.Red)
        }
        Spacer(modifier = Modifier.height(12.dp))
        DangerItem("বন্যা ঝুঁকি", data.floodRisk)
        DangerItem("ঘূর্ণিঝড় ঝুঁকি", data.cycloneRisk)
        DangerItem("খরা ঝুঁকি", data.droughtRisk)
    }
}

@Composable
private fun DangerItem(label: String, risk: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Text("$label: ", fontSize = 12.sp, color = Color.Gray)
        Text(risk, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (risk.contains("উচ্চ")) Color.Red else Color.Black)
    }
}

@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    mainAxisSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    crossAxisSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        var layoutWidth = 0
        var layoutHeight = 0
        var currentLineWidth = 0
        var currentLineHeight = 0
        val rows = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        var currentLine = mutableListOf<androidx.compose.ui.layout.Placeable>()

        placeables.forEach { placeable ->
            if (currentLineWidth + placeable.width > constraints.maxWidth && currentLine.isNotEmpty()) {
                rows.add(currentLine)
                layoutWidth = maxOf(layoutWidth, currentLineWidth - mainAxisSpacing.roundToPx())
                layoutHeight += currentLineHeight + crossAxisSpacing.roundToPx()
                currentLine = mutableListOf()
                currentLineWidth = 0
                currentLineHeight = 0
            }
            currentLine.add(placeable)
            currentLineWidth += placeable.width + mainAxisSpacing.roundToPx()
            currentLineHeight = maxOf(currentLineHeight, placeable.height)
        }
        rows.add(currentLine)
        layoutWidth = maxOf(layoutWidth, currentLineWidth - mainAxisSpacing.roundToPx())
        layoutHeight += currentLineHeight

        layout(layoutWidth, layoutHeight) {
            var y = 0
            rows.forEach { row ->
                var x = 0
                var maxHeight = 0
                row.forEach { placeable ->
                    placeable.placeRelative(x, y)
                    x += placeable.width + mainAxisSpacing.roundToPx()
                    maxHeight = maxOf(maxHeight, placeable.height)
                }
                y += maxHeight + crossAxisSpacing.roundToPx()
            }
        }
    }
}
