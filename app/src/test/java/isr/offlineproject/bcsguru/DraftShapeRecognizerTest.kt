package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.utils.DraftShapeRecognizer
import isr.offlineproject.bcsguru.utils.FPoint
import isr.offlineproject.bcsguru.utils.ShapeGeometry
import isr.offlineproject.bcsguru.utils.ShapeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * JVM tests for the draft-pad shape recognizer (offline shape identification
 * for the খসড়া প্যাড). Each test synthesizes a noisy freehand stroke and
 * asserts the recognizer snaps it to the right perfect shape.
 */
class DraftShapeRecognizerTest {

    private fun jitter(i: Int, amp: Float): Float {
        // Deterministic pseudo-noise (no kotlin.random dependency variance).
        val s = sin(i * 12.9898f) * 43758.5453f
        return ((s - kotlin.math.floor(s)) - 0.5f) * 2f * amp
    }

    private fun circlePoints(
        cx: Float, cy: Float, r: Float,
        startDeg: Float = -90f, steps: Int = 48, noise: Float = 1.5f
    ): List<FPoint> = (0..steps).map { i ->
        val a = Math.toRadians((startDeg + i * 360f / steps).toDouble())
        FPoint(
            cx + (r + jitter(i, noise)) * cos(a).toFloat(),
            cy + (r + jitter(i + 31, noise)) * sin(a).toFloat()
        )
    }

    @Test
    fun `freehand circle snaps to a circle`() {
        val r = DraftShapeRecognizer.recognize(circlePoints(200f, 200f, 100f))
        assertNotNull(r)
        assertEquals(ShapeKind.CIRCLE, r!!.kind)
        val c = r.geometry as ShapeGeometry.CircleF
        assertEquals(200f, c.cx, 6f)
        assertEquals(200f, c.cy, 6f)
        assertEquals(100f, c.r, 8f)
    }

    @Test
    fun `flat oval becomes an ellipse`() {
        // Manually built wide ellipse (aspect >= 1.45) with mild noise.
        val pts = (0..48).map { i ->
            val a = 2.0 * PI * i / 48
            FPoint(
                200f + (140f + jitter(i, 1.5f)) * cos(a).toFloat(),
                200f + (70f + jitter(i + 7, 1.5f)) * sin(a).toFloat()
            )
        }
        val r = DraftShapeRecognizer.recognize(pts)
        assertNotNull(r)
        assertEquals(ShapeKind.ELLIPSE, r!!.kind)
    }

    @Test
    fun `freehand rectangle snaps to an axis-aligned rect`() {
        val pts = mutableListOf<FPoint>()
        for (i in 0..24) pts.add(FPoint(100f + i * 200f / 24 + jitter(i, 1.2f), 100f + jitter(i + 3, 1.2f)))
        for (i in 0..24) pts.add(FPoint(300f + jitter(i + 5, 1.2f), 100f + i * 150f / 24 + jitter(i + 9, 1.2f)))
        for (i in 0..24) pts.add(FPoint(300f - i * 200f / 24 + jitter(i + 11, 1.2f), 250f + jitter(i + 13, 1.2f)))
        for (i in 0..24) pts.add(FPoint(100f + jitter(i + 17, 1.2f), 250f - i * 150f / 24 + jitter(i + 19, 1.2f)))
        pts.add(FPoint(100f, 100f))

        val r = DraftShapeRecognizer.recognize(pts)
        assertNotNull(r)
        assertTrue("expected RECT/SQUARE but was ${r!!.kind}", r.kind == ShapeKind.RECT || r.kind == ShapeKind.SQUARE)
        val rect = r.geometry as ShapeGeometry.RectF
        assertEquals(100f, rect.left, 6f)
        assertEquals(300f, rect.right, 6f)
        assertEquals(100f, rect.top, 6f)
        assertEquals(250f, rect.bottom, 6f)
    }

    @Test
    fun `square-ish box snaps to a square`() {
        val pts = mutableListOf<FPoint>()
        for (i in 0..24) pts.add(FPoint(100f + i * 160f / 24 + jitter(i, 1.2f), 100f + jitter(i + 3, 1.2f)))
        for (i in 0..24) pts.add(FPoint(260f + jitter(i + 5, 1.2f), 100f + i * 160f / 24 + jitter(i + 9, 1.2f)))
        for (i in 0..24) pts.add(FPoint(260f - i * 160f / 24 + jitter(i + 11, 1.2f), 260f + jitter(i + 13, 1.2f)))
        for (i in 0..24) pts.add(FPoint(100f + jitter(i + 17, 1.2f), 260f - i * 160f / 24 + jitter(i + 19, 1.2f)))
        pts.add(FPoint(100f, 100f))

        val r = DraftShapeRecognizer.recognize(pts)
        assertNotNull(r)
        assertEquals(ShapeKind.SQUARE, r!!.kind)
    }

    @Test
    fun `freehand triangle is detected with three corners`() {
        val pts = mutableListOf<FPoint>()
        // Apex top-center, base bottom — slightly rounded corners come free
        // from the point-by-point construction.
        for (i in 0..24) pts.add(FPoint(200f - i * 120f / 24 + jitter(i, 1.2f), 100f + i * 150f / 24 + jitter(i + 3, 1.2f)))
        for (i in 0..24) pts.add(FPoint(80f + i * 240f / 24 + jitter(i + 5, 1.2f), 250f + jitter(i + 7, 1.2f)))
        for (i in 0..24) pts.add(FPoint(320f - i * 120f / 24 + jitter(i + 9, 1.2f), 250f - i * 150f / 24 + jitter(i + 11, 1.2f)))
        pts.add(FPoint(200f, 100f))

        val r = DraftShapeRecognizer.recognize(pts)
        assertNotNull(r)
        assertEquals(ShapeKind.TRIANGLE, r!!.kind)
        assertEquals(3, (r.geometry as ShapeGeometry.PolyF).points.size)
    }

    @Test
    fun `straight horizontal stroke snaps to a horizontal line`() {
        val pts = (0..30).map { i -> FPoint(50f + i * 10f, 200f + jitter(i, 2.5f)) }
        val r = DraftShapeRecognizer.recognize(pts)
        assertNotNull(r)
        assertEquals(ShapeKind.LINE, r!!.kind)
        val line = r.geometry as ShapeGeometry.Line
        assertEquals(line.y1, line.y2, 1.5f)
        assertEquals(50f, line.x1, 3f)
        assertEquals(350f, line.x2, 3f)
    }

    @Test
    fun `diagonal stroke keeps its slope`() {
        val pts = (0..30).map { i -> FPoint(50f + i * 8f, 100f + i * 8f + jitter(i, 1.5f)) }
        val r = DraftShapeRecognizer.recognize(pts)
        assertNotNull(r)
        assertEquals(ShapeKind.LINE, r!!.kind)
        val line = r.geometry as ShapeGeometry.Line
        // 45°: |dx| ≈ |dy|
        assertEquals(kotlin.math.abs(line.x2 - line.x1), kotlin.math.abs(line.y2 - line.y1), 6f)
    }

    @Test
    fun `wiggly stroke is NOT recognized and stays freehand`() {
        // Zig-zag: neither straight nor closed.
        val pts = mutableListOf<FPoint>()
        var x = 40f
        var up = true
        while (x < 400f) {
            pts.add(FPoint(x, if (up) 100f else 220f))
            x += 30f
            up = !up
        }
        assertNull(DraftShapeRecognizer.recognize(pts))
    }

    @Test
    fun `tiny stroke is ignored (dots stay dots)`() {
        val pts = (0..10).map { i -> FPoint(100f + i, 100f + i * 0.5f) }
        assertNull(DraftShapeRecognizer.recognize(pts))
    }

    @Test
    fun `letter-like stroke (V with tail) stays freehand`() {
        // A "V" is open with huge curvature — must not become a line.
        val pts = mutableListOf<FPoint>()
        for (i in 0..20) pts.add(FPoint(100f + i * 6f, 100f + i * 8f))
        for (i in 0..20) pts.add(FPoint(220f + i * 6f, 260f - i * 8f))
        val r = DraftShapeRecognizer.recognize(pts)
        assertNull(r)
    }

    @Test
    fun `unclosed arc is not a circle`() {
        // 240° arc — the ends are far apart, so it must stay freehand.
        val pts = circlePoints(200f, 200f, 100f, startDeg = -90f, steps = 32).dropLast(11)
        assertNull(DraftShapeRecognizer.recognize(pts))
    }
}
