package isr.offlineproject.bcsguru.omr

import android.graphics.Bitmap
import kotlin.math.max

/**
 * Shared geometry for the BCS-style OMR answer sheet.
 *
 * One A4 portrait page (595 x 842 pt) holds up to [MAX_QUESTIONS_PER_PAGE]
 * questions laid out as [COLUMNS] vertical blocks of [ROWS_PER_COLUMN] rows,
 * each row with [OPTION_LABELS].size option bubbles. Multi-page sheets number
 * questions continuously across pages. Every bubble position is also available
 * normalized (0..1 of page size) so the camera scanner maps a captured photo
 * onto the exact same grid — the generator and scanner can never drift apart
 * because both read this spec.
 */
object OmrSheetSpec {
    const val PAGE_W = 595f
    const val PAGE_H = 842f

    const val MAX_QUESTIONS_PER_PAGE = 200
    const val COLUMNS = 5
    const val ROWS_PER_COLUMN = 40

    // ── Linear (single-column) grid mode ──
    // Questions flow straight down the page, one per row, with the four option
    // bubbles spread across the width (the classic OMR look). One page holds
    // at most [LINEAR_ROWS_PER_PAGE] rows at the shared ROW_H pitch.
    const val LINEAR_ROWS_PER_PAGE = 40
    const val LINEAR_NUM_X = 40f          // question number right-aligned at this x
    val LINEAR_OPTION_OFFSETS = listOf(130f, 250f, 370f, 490f) // absolute bubble x

    /** Batch generation limits: up to 2000 students, up to 3 pages each. */
    const val MAX_STUDENTS = 2000
    const val MAX_PAGES_PER_STUDENT = 3

    val OPTION_LABELS = listOf("ক", "খ", "গ", "ঘ")

    // ── Page layout (absolute pt) ──
    const val FRAME_MARGIN = 12f
    // y of the first bubble row (below header + ID/QR strips + cut line +
    // instruction panel, which also carries the প্রশ্ন/ক/খ/গ/ঘ column headers).
    const val GRID_TOP = 233f
    const val ROW_H = 13.1f        // vertical pitch between rows
    const val COL_LEFT = 40f       // x of the first question column (numbers + bubbles).
    const val COL_HEADER_SHIFT = 19.845f // 0.7 cm (=19.845 pt) right of the grid — moves ONLY
                                   // the প্রশ্ন|ক|খ|গ|ঘ column-header row; the question numbers
                                   // and circles stay at COL_LEFT. (Adjusted from 1 cm by −0.3 cm.)
    const val COL_W = 112f         // pitch between question columns
    const val BUBBLE_R = 4.2f      // big enough to hold the ক/খ/গ/ঘ letter
    // Option bubble x-offsets within a question column (evenly spaced).
    val OPTION_OFFSETS = listOf(16f, 30f, 44f, 58f)

    // ── Registration/roll/set/প্রশ্ন bubble grids ──
    // Four boxed 0-9 grids (digit = row index), ALL side by side in one row:
    // রেজি. নম্বর | রোল নম্বর | সেট কোড | প্রশ্ন কোড. Boxes are laid out left
    // to right (reg fixed at the left margin) and every grid's column x
    // follows from the reg column count — fixed geometry, so the camera
    // scanner can never drift from the generator.
    const val REG_COLUMNS_DEFAULT = 6
    const val MIN_ID_DIGITS = 3
    const val MAX_ID_DIGITS = 12
    const val MAX_ID_ROW_W = 563f
    const val REG_COL_CENTER_X = 42f   // center x of the first reg digit column (legacy default)
    const val REG_COL_PITCH = 24f      // horizontal pitch between digit columns
    const val REG_ROW_PITCH = 4.0f     // vertical pitch between 0-9 rows
    const val REG_BUBBLE_R = 1.7f      // digit-grid bubble radius
    const val REG_COL_LABEL_W = 14f    // width of the ০-৯ label column
    const val DIGIT_BOX_LEFT = 16f     // x of the leftmost (reg) box
    const val DIGIT_BOX_GAP = 10f      // gap between boxes
    const val DIGIT_BOX_PAD_LEFT = 6f  // box padding left of the label column
    const val DIGIT_BOX_PAD_RIGHT = 8f // box padding right of the grid
    const val DIGIT_BOX_TOP = 47.5f    // y of the box top
    const val DIGIT_BOX_H = 68f        // box height (10 bubble rows + handwritten write-in row)
    const val DIGIT_HEADER_H = 14f     // solid header band inside the box top
    // y of the first (digit 0) row — all four grids share it. Leaves a ~10pt
    // band under the header for the handwritten write-in boxes (aligned to the
    // digit columns, so handwritten digits sit directly above their bubbles).
    const val DIGIT_FIRST_ROW_Y = 71.5f
    const val SET_COLUMNS = 2
    const val QCODE_COLUMNS = 3

    fun idGridGap(regColumns: Int, rollColumns: Int): Float =
        if (regColumns + rollColumns <= 16) DIGIT_BOX_GAP else 6f

    fun idGridPitch(regColumns: Int, rollColumns: Int): Float {
        val reg = regColumns.coerceIn(MIN_ID_DIGITS, MAX_ID_DIGITS)
        val roll = rollColumns.coerceIn(MIN_ID_DIGITS, MAX_ID_DIGITS)
        if (reg + roll <= 16) return REG_COL_PITCH
        val fixedPerBox = DIGIT_BOX_PAD_LEFT + REG_COL_LABEL_W + 2 * REG_BUBBLE_R + DIGIT_BOX_PAD_RIGHT
        val gap = idGridGap(reg, roll)
        val totalPitches = (reg - 1) + (roll - 1) + (SET_COLUMNS - 1) + (QCODE_COLUMNS - 1)
        val available = MAX_ID_ROW_W - 4f * fixedPerBox - 3f * gap
        return (available / totalPitches).coerceIn(14.5f, REG_COL_PITCH)
    }

    /** Width of a digit-grid box holding [columns] digit columns. */
    fun digitBoxW(columns: Int, pitch: Float = REG_COL_PITCH): Float =
        DIGIT_BOX_PAD_LEFT + REG_COL_LABEL_W + (columns - 1) * pitch +
            2 * REG_BUBBLE_R + DIGIT_BOX_PAD_RIGHT

    /** Center x of a grid's first digit column, given its box's left edge. */
    fun firstColX(boxX: Float): Float = boxX + DIGIT_BOX_PAD_LEFT + REG_COL_LABEL_W

    fun rollBoxX(regColumns: Int, rollColumns: Int = regColumns): Float {
        val pitch = idGridPitch(regColumns, rollColumns)
        return DIGIT_BOX_LEFT + digitBoxW(regColumns, pitch) + idGridGap(regColumns, rollColumns)
    }
    fun setBoxX(regColumns: Int, rollColumns: Int = regColumns): Float {
        val pitch = idGridPitch(regColumns, rollColumns)
        return rollBoxX(regColumns, rollColumns) + digitBoxW(rollColumns, pitch) + idGridGap(regColumns, rollColumns)
    }
    fun qcodeBoxX(regColumns: Int, rollColumns: Int = regColumns): Float {
        val pitch = idGridPitch(regColumns, rollColumns)
        return setBoxX(regColumns, rollColumns) + digitBoxW(SET_COLUMNS, pitch) + idGridGap(regColumns, rollColumns)
    }
    fun regFirstColX(): Float = firstColX(DIGIT_BOX_LEFT)
    fun rollFirstColX(regColumns: Int, rollColumns: Int = regColumns): Float = firstColX(rollBoxX(regColumns, rollColumns))
    fun setFirstColX(regColumns: Int, rollColumns: Int = regColumns): Float = firstColX(setBoxX(regColumns, rollColumns))
    fun qcodeFirstColX(regColumns: Int, rollColumns: Int = regColumns): Float = firstColX(qcodeBoxX(regColumns, rollColumns))

    fun questionColumn(q: Int, linear: Boolean = false): Int = if (linear) 0 else q / ROWS_PER_COLUMN
    fun questionRow(q: Int, linear: Boolean = false): Int = if (linear) q else q % ROWS_PER_COLUMN
    fun questionX(q: Int, linear: Boolean = false): Float =
        if (linear) LINEAR_NUM_X else COL_LEFT + questionColumn(q) * COL_W
    fun questionY(q: Int, linear: Boolean = false): Float = GRID_TOP + questionRow(q, linear) * ROW_H
    /** Bubble x for an option: linear mode uses absolute positions spread across
     *  the width; columnar mode offsets from the question column. */
    fun optionX(q: Int, option: Int, linear: Boolean = false): Float =
        if (linear) LINEAR_OPTION_OFFSETS[option] else questionX(q) + OPTION_OFFSETS[option]

    // ── Normalized coordinates (for the scanner) ──
    fun questionXNorm(q: Int, linear: Boolean = false): Float = questionX(q, linear) / PAGE_W
    fun questionYNorm(q: Int, linear: Boolean = false): Float = questionY(q, linear) / PAGE_H
    fun optionXNorm(q: Int, option: Int, linear: Boolean = false): Float = optionX(q, option, linear) / PAGE_W
    /** Bubble diameter as a fraction of page width (uniform scale after A4 crop). */
    fun bubbleSizeNorm(): Float = (BUBBLE_R * 2f) / PAGE_W
    fun regXNorm(col: Int, regColumns: Int = REG_COLUMNS_DEFAULT, rollColumns: Int = regColumns): Float =
        (regFirstColX() + col * idGridPitch(regColumns, rollColumns)) / PAGE_W
    // All four grids share one row of y positions (digit = row index).
    fun regYNorm(row: Int): Float = (DIGIT_FIRST_ROW_Y + row * REG_ROW_PITCH) / PAGE_H
    fun rollXNorm(col: Int, regColumns: Int, rollColumns: Int = regColumns): Float =
        (rollFirstColX(regColumns, rollColumns) + col * idGridPitch(regColumns, rollColumns)) / PAGE_W
    fun rollYNorm(row: Int): Float = (DIGIT_FIRST_ROW_Y + row * REG_ROW_PITCH) / PAGE_H
    fun setXNorm(col: Int, regColumns: Int, rollColumns: Int = regColumns): Float =
        (setFirstColX(regColumns, rollColumns) + col * idGridPitch(regColumns, rollColumns)) / PAGE_W
    fun setYNorm(row: Int): Float = (DIGIT_FIRST_ROW_Y + row * REG_ROW_PITCH) / PAGE_H
    fun qcodeXNorm(col: Int, regColumns: Int, rollColumns: Int = regColumns): Float =
        (qcodeFirstColX(regColumns, rollColumns) + col * idGridPitch(regColumns, rollColumns)) / PAGE_W
    fun qcodeYNorm(row: Int): Float = (DIGIT_FIRST_ROW_Y + row * REG_ROW_PITCH) / PAGE_H
    fun regBubbleSizeNorm(): Float = (REG_BUBBLE_R * 2f) / PAGE_W
}

/** One detected answer: option index (0 = ক) plus how dark the mark was. */
data class OmrAnswer(val option: Int, val confidence: Float)

/**
 * Detects filled bubbles on a captured OMR sheet photo.
 *
 * The input bitmap must already be (a) rotated to upright and (b) cropped to
 * the A4 page aspect ratio, so the normalized spec coordinates map directly
 * onto its pixels. For every question the darkest option bubble wins; a row
 * whose best mark is too light (below [threshold]) is left unanswered. The
 * printed ক/খ/গ/ঘ inside each bubble is light gray, so an empty bubble stays
 * well below the threshold even when the letter is sampled.
 */
object OmrDetector {

    fun detect(bitmap: Bitmap, numQuestions: Int, options: Int = 4, threshold: Float = 0.45f, linear: Boolean = false): List<OmrAnswer?> {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return List(numQuestions) { null }
        val count = numQuestions.coerceIn(1, OmrSheetSpec.MAX_QUESTIONS_PER_PAGE)

        val cx = IntArray(count * options)
        val cy = IntArray(count)
        for (q in 0 until count) {
            cy[q] = (OmrSheetSpec.questionYNorm(q, linear) * h).toInt()
            for (k in 0 until options) {
                cx[q * options + k] = (OmrSheetSpec.optionXNorm(q, k, linear) * w).toInt()
            }
        }

        // Sample the bubble CORE (55% of its radius) — the ring outline and the
        // light printed letter must never count as a mark.
        val radius = max(1, (OmrSheetSpec.bubbleSizeNorm() * w / 2f * 0.55f).toInt())
        val stride = max(1, radius / 4)

        val darkness = Array(count) { FloatArray(options) }
        for (q in 0 until count) {
            for (k in 0 until options) {
                var sum = 0L
                var samples = 0
                val baseY = cy[q] - radius
                val baseX = cx[q * options + k] - radius
                var yy = 0
                while (yy < radius * 2) {
                    val py = baseY + yy
                    if (py in 0 until h) {
                        var xx = 0
                        while (xx < radius * 2) {
                            val px = baseX + xx
                            if (px in 0 until w) {
                                val c = bitmap.getPixel(px, py)
                                // Luminance: 0 = black … 255 = white.
                                val lum = (((c shr 16) and 0xFF) * 299 +
                                    ((c shr 8) and 0xFF) * 587 +
                                    (c and 0xFF) * 114) / 1000
                                sum += lum
                                samples++
                            }
                            xx += stride
                        }
                    }
                    yy += stride
                }
                darkness[q][k] = if (samples > 0) 1f - (sum.toFloat() / samples / 255f) else 0f
            }
        }

        return List(count) { q ->
            var best = 0
            var second = 0f
            for (k in 0 until options) {
                val d = darkness[q][k]
                if (d > darkness[q][best]) {
                    second = darkness[q][best]
                    best = k
                } else if (k != best) {
                    second = max(second, d)
                }
            }
            val bestD = darkness[q][best]
            // A mark must be dark enough AND clearly darker than the runner-up
            // (guards against a smudge or two equally-light bubbles).
            if (bestD >= threshold && (bestD - second) >= 0.04f) {
                OmrAnswer(best, bestD)
            } else {
                null
            }
        }
    }

    /**
     * Auto-detects the answer-grid layout of a captured (upright, A4-cropped)
     * sheet. Columnar sheets always print their leftmost option-bubble column
     * at ~0.09 of the page width (x = COL_LEFT ≈ 56pt); linear sheets start
     * ~0.21 in (x = 130pt). Several question rows are sampled and the sheet is
     * classified by the average position of the first dark ink run, so it works
     * for any question count, any fill pattern, and both layouts — the two
     * leftmost ring positions never coincide. Returns true for linear.
     */
    fun detectGridMode(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return false
        var firstXSum = 0f
        var counted = 0
        for (qi in intArrayOf(0, 10, 20, 30)) {
            val y = (OmrSheetSpec.questionYNorm(qi) * h).toInt()
            if (y !in 0 until h) continue
            val x0 = (0.08f * w).toInt()   // skip the question-number column
            val x1 = (0.9f * w).toInt()
            var firstX = -1f
            var inDark = false
            val step = max(1, w / 1600)
            var x = x0
            while (x < x1) {
                val c = bitmap.getPixel(x, y)
                val lum = (((c shr 16) and 0xFF) * 299 +
                    ((c shr 8) and 0xFF) * 587 +
                    (c and 0xFF) * 114) / 1000
                val dark = lum < 150
                if (dark && !inDark) {
                    if (firstX < 0f) firstX = x.toFloat()
                    inDark = true
                } else if (!dark) {
                    inDark = false
                }
                x += step
            }
            if (firstX >= 0f) {
                firstXSum += firstX
                counted++
            }
        }
        // Blank / unreadable rows fall back to columnar (the common case).
        if (counted == 0) return false
        return firstXSum / counted >= 0.16f * w
    }

    /**
     * Reads the registration-number bubble grid: for each of the [columns]
     * digit columns the darkest 0-9 row wins; the row index is the digit.
     * Columns whose best mark is too light (or too close to the runner-up)
     * return null. The digit labels are printed left of the grid, so bubble
     * interiors stay white until the student fills them. Pass the column
     * count the sheet was generated with (4/6/8).
     */
    fun detectRegNumber(
        bitmap: Bitmap,
        regColumns: Int = OmrSheetSpec.REG_COLUMNS_DEFAULT,
        rollColumns: Int = regColumns,
        threshold: Float = 0.45f
    ): List<Int?> =
        detectDigitGrid(bitmap, regColumns, { col, _ -> OmrSheetSpec.regXNorm(col, regColumns, rollColumns) }, { OmrSheetSpec.regYNorm(it) }, threshold)

    /** Same grid, right of the reg grid: the roll number. */
    fun detectRollNumber(
        bitmap: Bitmap,
        rollColumns: Int = OmrSheetSpec.REG_COLUMNS_DEFAULT,
        regColumns: Int = rollColumns,
        threshold: Float = 0.45f
    ): List<Int?> =
        detectDigitGrid(bitmap, rollColumns, { col, _ -> OmrSheetSpec.rollXNorm(col, regColumns, rollColumns) }, { OmrSheetSpec.rollYNorm(it) }, threshold)

    /** সেট কোড grid (third box): [OmrSheetSpec.SET_COLUMNS] digit columns in
     *  the shared row, positioned from the sheet's reg & roll digit counts. */
    fun detectSetCode(
        bitmap: Bitmap,
        regColumns: Int = OmrSheetSpec.REG_COLUMNS_DEFAULT,
        rollColumns: Int = regColumns,
        threshold: Float = 0.45f
    ): List<Int?> =
        detectDigitGrid(bitmap, OmrSheetSpec.SET_COLUMNS, { col, _ -> OmrSheetSpec.setXNorm(col, regColumns, rollColumns) }, { OmrSheetSpec.setYNorm(it) }, threshold)

    /** প্রশ্ন কোড grid (fourth box): [OmrSheetSpec.QCODE_COLUMNS] digit columns
     *  in the shared row, positioned from the sheet's reg & roll digit counts. */
    fun detectQuestionCode(
        bitmap: Bitmap,
        regColumns: Int = OmrSheetSpec.REG_COLUMNS_DEFAULT,
        rollColumns: Int = regColumns,
        threshold: Float = 0.45f
    ): List<Int?> =
        detectDigitGrid(bitmap, OmrSheetSpec.QCODE_COLUMNS, { col, _ -> OmrSheetSpec.qcodeXNorm(col, regColumns, rollColumns) }, { OmrSheetSpec.qcodeYNorm(it) }, threshold)

    private fun detectDigitGrid(bitmap: Bitmap, columns: Int, xNorm: (Int, Int) -> Float, rowYNorm: (Int) -> Float, threshold: Float): List<Int?> {
        val w = bitmap.width
        val h = bitmap.height
        val count = columns.coerceIn(1, OmrSheetSpec.MAX_ID_DIGITS)
        if (w <= 0 || h <= 0) return List(count) { null }
        val radius = max(1, (OmrSheetSpec.regBubbleSizeNorm() * w / 2f * 0.55f).toInt())
        val stride = max(1, radius / 3)

        return List(count) { col ->
            val cx = (xNorm(col, count) * w).toInt()
            var best = -1
            var bestD = 0f
            var second = 0f
            for (row in 0..9) {
                val cy = (rowYNorm(row) * h).toInt()
                var sum = 0L
                var samples = 0
                for (dy in -radius..radius step stride) {
                    val py = cy + dy
                    if (py !in 0 until h) continue
                    for (dx in -radius..radius step stride) {
                        val px = cx + dx
                        if (px !in 0 until w) continue
                        val c = bitmap.getPixel(px, py)
                        // Luminance: 0 = black … 255 = white.
                        val lum = (((c shr 16) and 0xFF) * 299 +
                            ((c shr 8) and 0xFF) * 587 +
                            (c and 0xFF) * 114) / 1000
                        sum += lum
                        samples++
                    }
                }
                val d = if (samples > 0) 1f - (sum.toFloat() / samples / 255f) else 0f
                if (d > bestD) {
                    second = bestD
                    bestD = d
                    best = row
                } else if (row != best) {
                    second = max(second, d)
                }
            }
            if (best >= 0 && bestD >= threshold && (bestD - second) >= 0.04f) best else null
        }
    }
}
