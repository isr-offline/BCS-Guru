package isr.offlineproject.bcsguru.utils

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lightweight 2-D point used by the draft-pad shape recognizer. Kept free of
 * Android types so the recognizer runs (and is unit-tested) on the JVM.
 */
data class FPoint(val x: Float, val y: Float)

/** The shape families the recognizer can produce. */
enum class ShapeKind { LINE, CIRCLE, ELLIPSE, RECT, SQUARE, TRIANGLE, POLYGON }

/** Snapped ("perfect") geometry for a recognized shape, in the same pixel space as the input. */
sealed class ShapeGeometry {
    data class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : ShapeGeometry()
    data class CircleF(val cx: Float, val cy: Float, val r: Float) : ShapeGeometry()
    data class EllipseF(val cx: Float, val cy: Float, val rx: Float, val ry: Float) : ShapeGeometry()
    data class RectF(val left: Float, val top: Float, val right: Float, val bottom: Float) : ShapeGeometry()
    data class PolyF(val points: List<FPoint>) : ShapeGeometry()
}

data class ShapeRecognition(val kind: ShapeKind, val geometry: ShapeGeometry)

/**
 * Offline shape identification for the খসড়া প্যাড (draft pad).
 *
 * Given the raw points of ONE finger stroke, decides whether the user meant a
 * straight line, circle, ellipse, rectangle/square, triangle or generic quad —
 * and returns clean, snapped geometry to render instead of the wobbly stroke.
 * Everything else (letters, digits, working marks) returns `null` so the
 * freehand drawing is kept untouched.
 *
 * Pipeline:
 *  1. Resample the stroke to 64 arc-length-uniform points ($1-recognizer style).
 *  2. Reject tiny strokes (dots / punctuation).
 *  3. Open strokes: straight-line test (max perpendicular deviation + total
 *     curvature) with horizontal/vertical/45° angle snapping.
 *  4. Closed strokes: circle test via radial coefficient of variation, then
 *     corner detection (adaptive turning-angle threshold) → triangle / quad.
 *     Quads whose corners sit near the bounding-box corners snap to an
 *     axis-aligned rectangle (square when width ≈ height); otherwise the quad
 *     keeps its detected corners. Corner-less elongated blobs become ellipses.
 */
object DraftShapeRecognizer {

    private const val RESAMPLE_N = 64
    private const val CORNER_WINDOW = 2
    private const val MIN_CORNER_TURN_DEG = 24.0
    private const val CIRCLE_CV_MAX = 0.14
    private const val CIRCLE_MAX_CORNER_SUM_DEG = 120.0
    private const val CLOSED_END_RATIO = 0.30
    private const val CLOSED_MAX_ASPECT = 3.5
    private const val LINE_MAX_DEVIATION = 0.055
    private const val LINE_MAX_CURVE = 1.12
    private const val MIN_BBOX_DIAGONAL = 32f
    private const val ELLIPSE_RATIO = 1.45f
    private const val ELLIPSE_MAX_LEN_RATIO = 1.3f
    // True polygons turn exactly 360° in total; per-corner noise inflation
    // (jitter adds spurious turning to each cluster) can push the measured sum
    // to ~1.5x, so the window is generous. Zig-zags (180°/fold) exceed it.
    private const val POLYGON_SUM_LOW_DEG = 300.0
    private const val POLYGON_SUM_HIGH_DEG = 600.0
    private const val AXIS_SNAP_DEG = 8.0
    private const val DIAGONAL_SNAP_DEG = 4.5
    private const val SQUARE_RATIO_LOW = 0.8f
    private const val SQUARE_RATIO_HIGH = 1.25f

    /** Recognize a shape in one stroke; `null` means "keep the freehand drawing". */
    fun recognize(rawPoints: List<FPoint>): ShapeRecognition? {
        if (rawPoints.size < 3) return null
        val pts = resample(rawPoints, RESAMPLE_N)
        if (pts.size < RESAMPLE_N) return null

        val len = pathLength(pts)
        if (len <= 0f) return null
        val bb = bbox(pts)
        val diag = sqrt(bb.width * bb.width + bb.height * bb.height)
        if (diag < MIN_BBOX_DIAGONAL) return null

        val minSide = min(bb.width, bb.height)
        val aspect = if (minSide <= 0.5f) 10f else bb.width / bb.height

        val endGap = dist(pts.first(), pts.last())
        val closed = endGap < len * CLOSED_END_RATIO && aspect < CLOSED_MAX_ASPECT
        if (!closed) return recognizeLine(pts, len)
        return recognizeClosed(pts, bb, aspect, len)
    }

    // ── Open strokes ─────────────────────────────────────────────────────────

    private fun recognizeLine(pts: List<FPoint>, len: Float): ShapeRecognition? {
        val a = pts.first()
        val b = pts.last()
        val seg = dist(a, b)
        if (seg < 20f) return null
        if (len / seg > LINE_MAX_CURVE) return null
        var maxDev = 0f
        for (p in pts) maxDev = max(maxDev, pointSegmentDistance(p, a, b))
        if (maxDev / seg > LINE_MAX_DEVIATION) return null

        var x1 = a.x; var y1 = a.y
        var x2 = b.x; var y2 = b.y
        val dx = x2 - x1
        val dy = y2 - y1
        val angleDeg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble()))
        val norm = ((angleDeg % 360) + 360) % 360
        val distToHoriz = minOf(norm, 360 - norm, abs(norm - 180))
        val distToVert = abs(norm - 90)
        when {
            distToHoriz <= AXIS_SNAP_DEG -> {
                val meanY = (y1 + y2) / 2f
                y1 = meanY; y2 = meanY
            }
            distToVert <= AXIS_SNAP_DEG -> {
                val meanX = (x1 + x2) / 2f
                x1 = meanX; x2 = meanX
            }
            else -> {
                val distToDiag = minOf(abs(norm - 45), abs(norm - 135), abs(norm - 225), abs(norm - 315))
                if (distToDiag <= DIAGONAL_SNAP_DEG) {
                    val m = (abs(dx) + abs(dy)) / 2f
                    x2 = x1 + kotlin.math.sign(dx) * m
                    y2 = y1 + kotlin.math.sign(dy) * m
                }
            }
        }
        return ShapeRecognition(ShapeKind.LINE, ShapeGeometry.Line(x1, y1, x2, y2))
    }

    // ── Closed strokes ───────────────────────────────────────────────────────

    private fun recognizeClosed(pts: List<FPoint>, bb: BBox, aspect: Float, len: Float): ShapeRecognition? {
        val c = centroid(pts)
        val n = pts.size
        var mean = 0f
        for (p in pts) mean += dist(p, c)
        mean /= n
        if (mean <= 0f) return null
        var variance = 0f
        for (p in pts) {
            val d = dist(p, c) - mean
            variance += d * d
        }
        val cv = sqrt(variance / n) / mean

        // Corners first: a square's/rect's radius-from-centre varies little
        // enough to fool the circle test, but its corners never fool this.
        val corners = detectCorners(pts)
        val cornerSumDeg = corners.sumOf { it.turnDeg }
        val isPolygon = corners.size in 3..6 &&
            cornerSumDeg in POLYGON_SUM_LOW_DEG..POLYGON_SUM_HIGH_DEG
        if (isPolygon) {
            return when (corners.size) {
                3 -> ShapeRecognition(ShapeKind.TRIANGLE, ShapeGeometry.PolyF(corners.map { it.point }))
                4 -> classifyQuad(corners.map { it.point }, bb)
                else -> ShapeRecognition(ShapeKind.POLYGON, ShapeGeometry.PolyF(corners.map { it.point }))
            }
        }

        // Circle: radius nearly constant AND no polygon-like corner clusters.
        if (cornerSumDeg < CIRCLE_MAX_CORNER_SUM_DEG && cv < CIRCLE_CV_MAX && aspect < 1.35f) {
            return ShapeRecognition(ShapeKind.CIRCLE, ShapeGeometry.CircleF(c.x, c.y, mean))
        }

        // Ellipse fallback: elongated closed blob whose stroke length matches
        // the bbox ellipse's perimeter (rejects folded scribbles like zig-zags,
        // whose folded path is far longer than any smooth oval through them).
        if (aspect >= ELLIPSE_RATIO || aspect <= 1f / ELLIPSE_RATIO) {
            val expected = ellipsePerimeter(bb.width / 2f, bb.height / 2f)
            if (len <= expected * ELLIPSE_MAX_LEN_RATIO) {
                return ShapeRecognition(
                    ShapeKind.ELLIPSE,
                    ShapeGeometry.EllipseF(bb.centerX, bb.centerY, bb.width / 2f, bb.height / 2f)
                )
            }
        }
        return null
    }

    /** Ramanujan's approximation of an ellipse perimeter with axes 2a / 2b. */
    private fun ellipsePerimeter(a: Float, b: Float): Float {
        val h = ((a - b) * (a - b)) / ((a + b) * (a + b) + 1e-6f)
        return kotlin.math.PI.toFloat() * (a + b) * (1f + 3f * h / (10f + sqrt(4f - 3f * h)))
    }

    private fun classifyQuad(quadrilateral: List<FPoint>, bb: BBox): ShapeRecognition? {
        val minSide = min(bb.width, bb.height)
        val tol = 0.35f * minSide
        val bbCorners = listOf(
            FPoint(bb.left, bb.top), FPoint(bb.right, bb.top),
            FPoint(bb.right, bb.bottom), FPoint(bb.left, bb.bottom)
        )
        val used = BooleanArray(4)
        var matched = 0
        for (c in quadrilateral) {
            var best = -1
            var bestD = Float.MAX_VALUE
            for (i in bbCorners.indices) {
                if (used[i]) continue
                val d = dist(c, bbCorners[i])
                if (d < bestD) { bestD = d; best = i }
            }
            if (best >= 0 && bestD <= tol) { used[best] = true; matched++ }
        }
        return if (matched == 4) {
            val ratio = bb.width / bb.height
            val kind = if (ratio in SQUARE_RATIO_LOW..SQUARE_RATIO_HIGH) ShapeKind.SQUARE else ShapeKind.RECT
            ShapeRecognition(kind, ShapeGeometry.RectF(bb.left, bb.top, bb.right, bb.bottom))
        } else {
            ShapeRecognition(ShapeKind.POLYGON, ShapeGeometry.PolyF(quadrilateral))
        }
    }

    // ── Corner detection ─────────────────────────────────────────────────────

    /** A detected corner: its position and the TOTAL turning concentrated there. */
    private data class Corner(val point: FPoint, val turnDeg: Double)

    /**
     * Turning angle at every resampled point (angle between the incoming and
     * outgoing directions over a ±[CORNER_WINDOW] window, circular). Corners are
     * groups of high-turning samples whose TOTAL turning exceeds a threshold —
     * so a rounded corner spread over several samples is still caught, while a
     * circle's evenly spread turning never accumulates enough.
     */
    private fun detectCorners(pts: List<FPoint>): List<Corner> {
        val n = pts.size
        if (n < 8) return emptyList()
        val k = CORNER_WINDOW
        val turn = DoubleArray(n)
        for (i in 0 until n) {
            val prev = pts[(i - k + n) % n]
            val cur = pts[i]
            val next = pts[(i + k) % n]
            turn[i] = angleBetweenDeg(cur.x - prev.x, cur.y - prev.y, next.x - cur.x, next.y - cur.y)
        }
        val median = median(turn)
        val mad = median(DoubleArray(n) { abs(turn[it] - median) })
        val threshold = max(MIN_CORNER_TURN_DEG, median + 5.0 * mad)

        val marks = (0 until n).filter { turn[it] > threshold }
        if (marks.isEmpty()) return emptyList()

        // Group consecutive marks (circularly, small gaps allowed).
        val groups = ArrayList<MutableList<Int>>()
        var current = mutableListOf(marks.first())
        for (j in 1 until marks.size) {
            if (marks[j] - marks[j - 1] <= 2) {
                current.add(marks[j])
            } else {
                groups.add(current)
                current = mutableListOf(marks[j])
            }
        }
        groups.add(current)
        // Merge a group that wraps around the loop's ends.
        if (groups.size > 1 && groups.first().first() == 0 && groups.last().last() == n - 1) {
            val last = groups.removeAt(groups.size - 1)
            last.addAll(groups.removeAt(0))
            groups.add(last)
        }

        val corners = ArrayList<Corner>()
        for (group in groups) {
            val peak = group.maxByOrNull { turn[it] } ?: continue
            // The PEAK turning represents the corner — neighbours inside the
            // ±window see the same corner and would double-count it if summed.
            if (turn[peak] < MIN_CORNER_TURN_DEG) continue
            corners.add(Corner(pts[peak % n], turn[peak]))
        }
        return corners
    }

    // ── Geometry helpers ─────────────────────────────────────────────────────

    private data class BBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
    }

    private fun bbox(points: List<FPoint>): BBox {
        var left = Float.MAX_VALUE; var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE; var bottom = -Float.MAX_VALUE
        for (p in points) {
            if (p.x < left) left = p.x
            if (p.x > right) right = p.x
            if (p.y < top) top = p.y
            if (p.y > bottom) bottom = p.y
        }
        return BBox(left, top, right, bottom)
    }

    private fun centroid(points: List<FPoint>): FPoint {
        var sx = 0f; var sy = 0f
        for (p in points) { sx += p.x; sy += p.y }
        return FPoint(sx / points.size, sy / points.size)
    }

    private fun dist(a: FPoint, b: FPoint): Float {
        val dx = a.x - b.x; val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun pathLength(points: List<FPoint>): Float {
        var len = 0f
        for (i in 1 until points.size) len += dist(points[i - 1], points[i])
        return len
    }

    /** Uniformly resample the polyline to exactly [n] points by arc length. */
    private fun resample(points: List<FPoint>, n: Int): List<FPoint> {
        if (points.size < 2) return points
        val total = pathLength(points)
        if (total <= 0f) return List(n) { points.first() }
        val interval = total / (n - 1)
        val out = ArrayList<FPoint>(n)
        out.add(points[0])
        var prev = points[0]
        var acc = 0f // distance emitted since the last output point
        var i = 1
        while (i < points.size && out.size < n) {
            val cur = points[i]
            var dx = cur.x - prev.x
            var dy = cur.y - prev.y
            var d = sqrt(dx * dx + dy * dy)
            if (d <= 0f) { i++; continue }
            var remaining = interval - acc
            // Emit every interval-length step along prev→cur.
            while (d >= remaining && out.size < n) {
                val t = remaining / d
                val q = FPoint(prev.x + t * dx, prev.y + t * dy)
                out.add(q)
                prev = q
                dx = cur.x - prev.x
                dy = cur.y - prev.y
                d = sqrt(dx * dx + dy * dy)
                acc = 0f
                remaining = interval
            }
            acc += d
            prev = cur
            i++
        }
        while (out.size < n) out.add(points.last())
        return out
    }

    private fun pointSegmentDistance(p: FPoint, a: FPoint, b: FPoint): Float {
        val abx = b.x - a.x; val aby = b.y - a.y
        val apx = p.x - a.x; val apy = p.y - a.y
        val abLenSq = abx * abx + aby * aby
        if (abLenSq <= 0f) return dist(p, a)
        var t = (apx * abx + apy * aby) / abLenSq
        t = t.coerceIn(0f, 1f)
        val cx = a.x + t * abx
        val cy = a.y + t * aby
        return dist(p, FPoint(cx, cy))
    }

    private fun angleBetweenDeg(v1x: Float, v1y: Float, v2x: Float, v2y: Float): Double {
        val l1 = sqrt(v1x * v1x + v1y * v1y)
        val l2 = sqrt(v2x * v2x + v2y * v2y)
        if (l1 <= 1e-6f || l2 <= 1e-6f) return 0.0
        var cos = ((v1x * v2x + v1y * v2y) / (l1 * l2)).toDouble()
        cos = cos.coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cos))
    }

    private fun median(values: DoubleArray): Double {
        val sorted = values.sorted()
        return if (sorted.isEmpty()) 0.0 else sorted[sorted.size / 2]
    }
}
