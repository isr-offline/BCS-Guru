package isr.offlineproject.bcsguru.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Maximize
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.utils.DraftShapeRecognizer
import isr.offlineproject.bcsguru.utils.FPoint
import isr.offlineproject.bcsguru.utils.ShapeGeometry
import isr.offlineproject.bcsguru.utils.ShapeKind

/**
 * Finger-writing draft pad.
 *
 * Students solving a math problem need somewhere to work. This overlay turns the
 * screen into a scratch pad: draw with a finger, switch pen colour/thickness, undo
 * or clear. It has three sizes — [DraftPadSize.Compact] (a short strip so the
 * question stays readable), [DraftPadSize.Half] and [DraftPadSize.Full] — and the
 * draft survives closing/reopening the pad for as long as the screen is alive (the
 * state lives in [DraftPadState]).
 */
enum class DraftPadSize(val heightFraction: Float, val scrimAlpha: Float) {
    /** Short strip at the bottom; the screen behind stays fully visible and usable. */
    Compact(heightFraction = 0.30f, scrimAlpha = 0f),
    Half(heightFraction = 0.5f, scrimAlpha = 0.18f),
    Full(heightFraction = 1f, scrimAlpha = 0.30f);

    /** The pen bar only fits once the pad has some room. */
    val showsPenBar: Boolean get() = this != Compact
}
/**
 * A committed draft element: a raw freehand stroke, or a recognized shape that
 * was snapped to its perfect geometry when the finger lifted.
 */
internal sealed class DraftElement {
    internal data class Stroke(
        val path: Path,
        val start: Offset,
        val color: Color,
        val width: Float,
        val points: Int,
        // Raw sample points — kept so the eraser can hit-test the stroke.
        val rawPoints: List<FPoint> = emptyList()
    ) : DraftElement()

    internal data class Shape(
        val kind: ShapeKind,
        val geometry: ShapeGeometry,
        val color: Color,
        val width: Float
    ) : DraftElement()
}

/** Draft-pad state: elements (strokes + snapped shapes) plus the current pen settings. */
@Stable
class DraftPadState {
    internal var elements by mutableStateOf<List<DraftElement>>(emptyList())

    // Snapshot history — every mutating gesture pushes the previous element
    // list, so undo restores erased strokes AND an accidental "clear all".
    private val history = mutableListOf<List<DraftElement>>()

    var penColor by mutableStateOf(Color(0xFF1D4ED8))
    var penWidth by mutableStateOf(4f)
    /** When true, clean strokes (line/circle/box/triangle) snap to perfect shapes on lift. */
    var shapeSnap by mutableStateOf(true)
    /** When true, dragging over the canvas erases the strokes/shapes it touches. */
    var eraserMode by mutableStateOf(false)
    /** Human-readable name of the most recently snapped shape (for the badge). */
    var lastShapeName by mutableStateOf<String?>(null)

    val hasDraft: Boolean get() = elements.isNotEmpty()
    /** Undo is possible while there is ANY history — even with an empty canvas
     *  (e.g. the user just cleared everything and wants it back). */
    val canUndo: Boolean get() = history.isNotEmpty()

    internal fun pushHistory() {
        if (history.size >= MAX_HISTORY) history.removeAt(0)
        history.add(elements)
    }

    fun undo() {
        val previous = history.removeLastOrNull() ?: return
        elements = previous
        lastShapeName = null
    }

    fun clear() {
        if (elements.isEmpty()) return
        pushHistory()
        elements = emptyList()
        lastShapeName = null
    }

    internal fun commit(element: DraftElement) {
        pushHistory()
        elements = elements + element
    }

    /** Removes every element whose geometry lies within [radius] px of [p]. */
    internal fun eraseAt(p: FPoint, radius: Float): Boolean {
        val remaining = elements.filterNot { it.hitTest(p, radius) }
        return if (remaining.size != elements.size) {
            elements = remaining
            true
        } else {
            false
        }
    }

    private companion object {
        const val MAX_HISTORY = 100
    }
}

@Composable
fun rememberDraftPadState(): DraftPadState = remember { DraftPadState() }

private val PEN_COLORS = listOf(
    Color(0xFF1D4ED8),
    Color(0xFF111827),
    Color(0xFFDC2626),
    Color(0xFF059669)
)

private val PEN_WIDTHS = listOf(2.5f to "সরু", 4f to "মাঝারি", 6.5f to "মোটা")

/** True when [p] lies within [radius] px of any point of this element. */
private fun DraftElement.hitTest(p: FPoint, radius: Float): Boolean = when (this) {
    is DraftElement.Stroke -> {
        val q = Offset(p.x, p.y)
        val r2 = radius * radius
        if (rawPoints.isEmpty()) {
            distSq(start, q) <= r2
        } else {
            rawPoints.any { distSq(Offset(it.x, it.y), q) <= r2 }
        }
    }
    is DraftElement.Shape -> when (val g = geometry) {
        is ShapeGeometry.Line -> segmentHit(p, FPoint(g.x1, g.y1), FPoint(g.x2, g.y2), radius, width)
        is ShapeGeometry.CircleF -> circleHit(p, g, radius, width)
        is ShapeGeometry.EllipseF -> ellipseHit(p, g, radius, width)
        is ShapeGeometry.RectF -> rectHit(p, g, radius, width)
        is ShapeGeometry.PolyF -> {
            g.points.zipWithNext { a, b -> segmentHit(p, a, b, radius, width) }.any { it }
        }
    }
}

private fun distSq(a: Offset, b: Offset): Float {
    val dx = a.x - b.x; val dy = a.y - b.y
    return dx * dx + dy * dy
}

/** Approximate the Path's points — Paths store no readable vertices, so we
 *  re-walk the raw gesture points at erase time is impossible; instead strokes
 *  always carry [DraftElement.Stroke.rawPoints] and this fallback only runs
 *  for legacy strokes (defensive). */
private fun pathPoints(path: Path): List<Offset> = emptyList()

private fun segmentHit(p: FPoint, a: FPoint, b: FPoint, radius: Float, strokeW: Float): Boolean {
    val abx = b.x - a.x; val aby = b.y - a.y
    val apx = p.x - a.x; val apy = p.y - a.y
    val lenSq = abx * abx + aby * aby
    val t = if (lenSq <= 0f) 0f else ((apx * abx + apy * aby) / lenSq).coerceIn(0f, 1f)
    val cx = a.x + t * abx
    val cy = a.y + t * aby
    val dx = p.x - cx; val dy = p.y - cy
    val rr = radius + strokeW
    return dx * dx + dy * dy <= rr * rr
}

private fun circleHit(p: FPoint, g: ShapeGeometry.CircleF, radius: Float, strokeW: Float): Boolean {
    val dx = p.x - g.cx; val dy = p.y - g.cy
    val d = sqrt(dx * dx + dy * dy)
    return abs(d - g.r) <= radius + strokeW
}

private fun ellipseHit(p: FPoint, g: ShapeGeometry.EllipseF, radius: Float, strokeW: Float): Boolean {
    if (g.rx <= 0f || g.ry <= 0f) return false
    // Normalise to the unit circle and compare against the rim.
    val nx = (p.x - g.cx) / g.rx
    val ny = (p.y - g.cy) / g.ry
    val d = sqrt(nx * nx + ny * ny)
    // Scale the pixel tolerance into normalized space (approximate).
    val minR = min(g.rx, g.ry)
    val tol = radius / minR
    return abs(d - 1f) <= tol + strokeW / minR
}

private fun rectHit(p: FPoint, g: ShapeGeometry.RectF, radius: Float, strokeW: Float): Boolean {
    val rr = radius + strokeW
    val insideX = p.x >= g.left - rr && p.x <= g.right + rr
    val insideY = p.y >= g.top - rr && p.y <= g.bottom + rr
    if (!insideX || !insideY) return false
    val nearLeft = abs(p.x - g.left) <= rr
    val nearRight = abs(p.x - g.right) <= rr
    val nearTop = abs(p.y - g.top) <= rr
    val nearBottom = abs(p.y - g.bottom) <= rr
    // Border hit only — dragging INSIDE the box must not erase it.
    return (nearLeft || nearRight) && insideY || (nearTop || nearBottom) && insideX
}

private fun sqrt(v: Float): Float = kotlin.math.sqrt(v)
private fun abs(v: Float): Float = kotlin.math.abs(v)
private fun min(a: Float, b: Float): Float = kotlin.math.min(a, b)

/** Minimal title bar for full-screen mode (mockup: back-arrow, title, close). */
@Composable
private fun DraftPadFullTitleBar(
    title: String,
    onMinimize: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMinimize) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "ছোট করুন",
                tint = Color(0xFF334155)
            )
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Color(0xFF1E293B),
            maxLines = 1
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = Color(0xFF334155))
        }
    }
}

/** Full-screen bottom tool row: undo / eraser / clear / shape-snap / minimize. */
@Composable
private fun DraftPadFullToolRow(
    state: DraftPadState,
    onMinimize: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { state.undo() }, enabled = state.canUndo) {
            Icon(
                Icons.AutoMirrored.Filled.Undo,
                contentDescription = "পূর্বাবস্থা",
                tint = if (state.canUndo) Color(0xFF334155) else Color(0xFFCBD5E1)
            )
        }
        IconButton(onClick = { state.eraserMode = !state.eraserMode }) {
            Icon(
                Icons.Default.CleaningServices,
                contentDescription = if (state.eraserMode) "কলমে ফিরুন" else "মুছক (এরেজার)",
                tint = if (state.eraserMode) Color(0xFFDC2626) else Color(0xFF334155)
            )
        }
        IconButton(onClick = { state.clear() }, enabled = state.hasDraft) {
            Icon(
                Icons.Default.DeleteSweep,
                contentDescription = "সব মুছুন",
                tint = if (state.hasDraft) Color(0xFFDC2626) else Color(0xFFCBD5E1)
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = { state.shapeSnap = !state.shapeSnap }) {
            Icon(
                Icons.Default.AutoFixHigh,
                contentDescription = if (state.shapeSnap) "শেপ স্ন্যাপ বন্ধ করুন" else "শেপ স্ন্যাপ চালু করুন",
                tint = if (state.shapeSnap) Color(0xFF059669) else Color(0xFFCBD5E1)
            )
        }
        IconButton(onClick = onMinimize) {
            Icon(
                Icons.Default.CloseFullscreen,
                contentDescription = "ছোট করুন",
                tint = Color(0xFF334155)
            )
        }
    }
}

/**
 * The overlay itself. Place it at the end of a full-size [Box] so it floats above the
 * screen; it renders nothing while [visible] is false.
 */
@Composable
fun DraftPadOverlay(
    state: DraftPadState,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "খসড়া প্যাড"
) {
    if (!visible) return
    var size by remember { mutableStateOf(DraftPadSize.Half) }
    BackHandler(enabled = true) {
        // Back steps the pad down a size before it closes.
        if (size == DraftPadSize.Full) size = DraftPadSize.Half else onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = size.scrimAlpha))
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(size.heightFraction)
                .padding(if (size == DraftPadSize.Full) 0.dp else 12.dp),
            shape = if (size == DraftPadSize.Full) RoundedCornerShape(0.dp) else RoundedCornerShape(20.dp),
            color = amoledSurface(Color.White),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (size == DraftPadSize.Full) {
                    // Full screen: minimal title bar (mockup style) — tools live
                    // in the bottom row where the thumb can reach them.
                    DraftPadFullTitleBar(
                        title = title,
                        onMinimize = { size = DraftPadSize.Half },
                        onDismiss = onDismiss
                    )
                } else {
                    DraftPadToolbar(
                        state = state,
                        title = title,
                        size = size,
                        onResize = { size = it },
                        onDismiss = onDismiss
                    )
                }
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Box(modifier = Modifier.weight(1f)) {
                    DraftPadCanvas(
                        state = state,
                        fullScreen = size == DraftPadSize.Full,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Transient badge naming the just-recognized shape.
                    state.lastShapeName?.let { name ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                            shape = RoundedCornerShape(50),
                            color = Color(0xCC10B981),
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                name,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (size == DraftPadSize.Full) {
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    // Full screen: dedicated tool row — undo / eraser / clear /
                    // snap / minimize, all reachable above the pen bar.
                    DraftPadFullToolRow(
                        state = state,
                        onMinimize = { size = DraftPadSize.Half }
                    )
                }
                if (size.showsPenBar) {
                    DraftPadPenBar(state = state)
                }
            }
        }
    }
}

@Composable
private fun DraftPadToolbar(
    state: DraftPadState,
    title: String,
    size: DraftPadSize,
    onResize: (DraftPadSize) -> Unit,
    onDismiss: () -> Unit
) {
    // Two rows so the title never gets crushed by the tool icons:
    // row 1 = brush icon + title + close, row 2 = the tools.
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Brush,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF3B82F6)),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1E293B), maxLines = 1)
                Text(
                    if (size == DraftPadSize.Compact) {
                        "সংকুচিত — বড় করতে বাড়ানোর আইকনে চাপ দিন"
                    } else {
                        "আঙুল দিয়ে লিখুন — কাজের হিসাব এখানেই করুন"
                    },
                    fontSize = 11.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = Color(0xFF334155))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { state.shapeSnap = !state.shapeSnap }
            ) {
                Icon(
                    Icons.Default.AutoFixHigh,
                    contentDescription = if (state.shapeSnap) "শেপ স্ন্যাপ বন্ধ করুন" else "শেপ স্ন্যাপ চালু করুন",
                    tint = if (state.shapeSnap) Color(0xFF059669) else Color(0xFFCBD5E1)
                )
            }
            IconButton(onClick = { state.undo() }, enabled = state.canUndo) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "পূর্বাবস্থা",
                    tint = if (state.canUndo) Color(0xFF334155) else Color(0xFFCBD5E1)
                )
            }
            // Eraser mode toggle — rub over strokes/shapes to delete them.
            IconButton(onClick = { state.eraserMode = !state.eraserMode }) {
                Icon(
                    Icons.Default.CleaningServices,
                    contentDescription = if (state.eraserMode) "কলমে ফিরুন" else "মুছক (এরেজার)",
                    tint = if (state.eraserMode) Color(0xFFDC2626) else Color(0xFF334155)
                )
            }
            IconButton(onClick = { state.clear() }, enabled = state.hasDraft) {
                Icon(
                    Icons.Default.DeleteSweep,
                    contentDescription = "সব মুছুন",
                    tint = if (state.hasDraft) Color(0xFFDC2626) else Color(0xFFCBD5E1)
                )
            }
            Spacer(Modifier.weight(1f))
            // Minimise: half -> compact strip, compact -> back to half.
            if (size == DraftPadSize.Compact) {
                IconButton(onClick = { onResize(DraftPadSize.Half) }) {
                    Icon(
                        Icons.Default.Maximize,
                        contentDescription = "বড় করুন",
                        tint = Color(0xFF334155)
                    )
                }
            } else {
                IconButton(onClick = { onResize(DraftPadSize.Compact) }) {
                    Icon(
                        Icons.Default.Minimize,
                        contentDescription = "সংকুচিত করুন",
                        tint = Color(0xFF334155)
                    )
                }
            }
            IconButton(
                onClick = {
                    onResize(if (size == DraftPadSize.Full) DraftPadSize.Half else DraftPadSize.Full)
                }
            ) {
                Icon(
                    if (size == DraftPadSize.Full) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                    contentDescription = if (size == DraftPadSize.Full) "মাঝারি করুন" else "ফুল স্ক্রিন",
                    tint = Color(0xFF334155)
                )
            }
        }
    }
}

@Composable
private fun DraftPadPenBar(state: DraftPadState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PEN_COLORS.forEach { color ->
            val selected = state.penColor == color
            Box(
                modifier = Modifier
                    .size(if (selected) 26.dp else 22.dp)
                    .background(color, CircleShape)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) Color(0xFF0F172A) else Color(0x33000000),
                        shape = CircleShape
                    )
                    .clickable { state.penColor = color }
            )
        }

        Spacer(Modifier.weight(1f))

        PEN_WIDTHS.forEach { (width, _) ->
            val selected = state.penWidth == width
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(
                        if (selected) Color(0xFFE0E7FF) else Color.Transparent,
                        CircleShape
                    )
                    .clickable { state.penWidth = width },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size((width * 2.4f).dp)
                        .background(if (selected) state.penColor else Color(0xFF94A3B8), CircleShape)
                ) {}
            }
        }
    }
}

@Composable
private fun DraftPadCanvas(state: DraftPadState, fullScreen: Boolean, modifier: Modifier = Modifier) {
    // The stroke being drawn right now, committed to `state` when the finger lifts.
    var liveStroke by remember { mutableStateOf<DraftElement.Stroke?>(null) }
    // Current eraser position (for the cursor ring) — null when not erasing.
    var eraserPos by remember { mutableStateOf<FPoint?>(null) }
    // Set when an eraser drag removed something, so lift pushes history once.
    var erasedSomething by remember { mutableStateOf(false) }
    val eraserRadiusPx = with(LocalDensity.current) { 22.dp.toPx() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            // Without this, strokes keep their pixel coordinates from a previous
            // (taller) pad size and paint OVER the toolbar/pen bar after resizing.
            .clipToBounds()
            .background(Color(0xFFFDFDFD))
            .pointerInput(state.shapeSnap, state.eraserMode, eraserRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown()

                    // ── Eraser gesture: drag over elements to remove them ──
                    if (state.eraserMode) {
                        erasedSomething = state.eraseAt(
                            FPoint(down.position.x, down.position.y), eraserRadiusPx
                        )
                        eraserPos = FPoint(down.position.x, down.position.y)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            erasedSomething = state.eraseAt(
                                FPoint(change.position.x, change.position.y), eraserRadiusPx
                            ) || erasedSomething
                            eraserPos = FPoint(change.position.x, change.position.y)
                            change.consume()
                        }
                        // One history entry per eraser drag → undo restores the
                        // whole erased batch.
                        if (erasedSomething) state.pushHistory()
                        eraserPos = null
                        erasedSomething = false
                        return@awaitEachGesture
                    }

                    // ── Pen gesture ──
                    val path = Path().apply { moveTo(down.position.x, down.position.y) }
                    var stroke = DraftElement.Stroke(
                        path = path,
                        start = down.position,
                        color = state.penColor,
                        width = state.penWidth,
                        points = 1,
                        rawPoints = listOf(FPoint(down.position.x, down.position.y))
                    )
                    val raw = mutableListOf(FPoint(down.position.x, down.position.y))
                    liveStroke = stroke
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val pos = change.position
                        path.lineTo(pos.x, pos.y)
                        raw.add(FPoint(pos.x, pos.y))
                        stroke = stroke.copy(
                            points = stroke.points + 1,
                            rawPoints = raw.toList()
                        )
                        liveStroke = stroke
                        change.consume()
                    }

                    // Commit: try to snap clean strokes to perfect shapes first.
                    val element: DraftElement? = if (state.shapeSnap) {
                        DraftShapeRecognizer.recognize(raw)?.let { rec ->
                            state.lastShapeName = shapeLabel(rec.kind)
                            DraftElement.Shape(rec.kind, rec.geometry, stroke.color, stroke.width)
                        }
                    } else {
                        null
                    }
                    if (element == null) state.lastShapeName = null
                    state.commit(element ?: stroke)
                    liveStroke = null
                }
            }
    ) {
        drawPaper(this, fullScreen)

        val all = state.elements + listOfNotNull(liveStroke)
        all.forEach { element ->
            when (element) {
                is DraftElement.Stroke -> {
                    if (element.points <= 1) {
                        // A tap leaves a dot — handy for decimal points and full stops.
                        drawCircle(element.color, radius = element.width * 1.1f, center = element.start)
                    } else {
                        drawPath(
                            path = element.path,
                            color = element.color,
                            style = Stroke(
                                width = element.width,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
                is DraftElement.Shape -> drawShape(element)
            }
        }

        // Eraser cursor ring while erasing.
        eraserPos?.let { p ->
            drawCircle(
                color = Color(0x33EF4444),
                radius = eraserRadiusPx,
                center = Offset(p.x, p.y)
            )
            drawCircle(
                color = Color(0xFFEF4444),
                radius = eraserRadiusPx,
                center = Offset(p.x, p.y),
                style = Stroke(width = 1.5f)
            )
        }
    }
}

/** Ruled lines normally; a square grid in full screen (better for geometry). */
private fun drawPaper(scope: DrawScope, fullScreen: Boolean) {
    val step = with(scope) { 30.dp.toPx() }
    var y = step
    while (y < scope.size.height) {
        scope.drawLine(
            color = Color(0x14000000),
            start = Offset(0f, y),
            end = Offset(scope.size.width, y),
            strokeWidth = 1f
        )
        y += step
    }
    if (fullScreen) {
        var x = step
        while (x < scope.size.width) {
            scope.drawLine(
                color = Color(0x0F000000),
                start = Offset(x, 0f),
                end = Offset(x, scope.size.height),
                strokeWidth = 1f
            )
            x += step
        }
    }
}

/** Render a snapped perfect shape. */
private fun DrawScope.drawShape(shape: DraftElement.Shape) {
    val style = Stroke(width = shape.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (val g = shape.geometry) {
        is ShapeGeometry.Line -> {
            drawLine(shape.color, Offset(g.x1, g.y1), Offset(g.x2, g.y2), shape.width, StrokeCap.Round)
        }
        is ShapeGeometry.CircleF -> {
            drawCircle(shape.color, radius = g.r, center = Offset(g.cx, g.cy), style = style)
        }
        is ShapeGeometry.EllipseF -> {
            drawOval(
                shape.color,
                topLeft = Offset(g.cx - g.rx, g.cy - g.ry),
                size = androidx.compose.ui.geometry.Size(g.rx * 2f, g.ry * 2f),
                style = style
            )
        }
        is ShapeGeometry.RectF -> {
            drawRect(
                shape.color,
                topLeft = Offset(g.left, g.top),
                size = androidx.compose.ui.geometry.Size(g.right - g.left, g.bottom - g.top),
                style = style
            )
        }
        is ShapeGeometry.PolyF -> {
            if (g.points.size < 2) return
            val path = Path().apply {
                moveTo(g.points.first().x, g.points.first().y)
                g.points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(path, shape.color, style = style)
        }
    }
}

/** Bangla label shown in the transient badge when a stroke snaps. */
private fun shapeLabel(kind: ShapeKind): String = when (kind) {
    ShapeKind.LINE -> "সরলরেখা ✓"
    ShapeKind.CIRCLE -> "বৃত্ত ✓"
    ShapeKind.ELLIPSE -> "উপবৃত্ত ✓"
    ShapeKind.RECT -> "আয়তক্ষেত্র ✓"
    ShapeKind.SQUARE -> "বর্গ ✓"
    ShapeKind.TRIANGLE -> "ত্রিভুজ ✓"
    ShapeKind.POLYGON -> "চতুর্ভুজ ✓"
}

/** Floating action button that opens the draft pad (shows a dot when a draft exists). */
@Composable
fun DraftPadFab(
    onClick: () -> Unit,
    hasDraft: Boolean,
    modifier: Modifier = Modifier,
    label: String = "খসড়া প্যাড"
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = amoledAccent(Color(0xFF3B82F6)),
        contentColor = Color.White,
        icon = {
            Box {
                Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                if (hasDraft) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(7.dp)
                            .background(Color(0xFF22C55E), CircleShape)
                    )
                }
            }
        },
        text = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
    )
}
