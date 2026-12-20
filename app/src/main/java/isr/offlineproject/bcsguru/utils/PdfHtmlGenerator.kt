package isr.offlineproject.bcsguru.utils

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import isr.offlineproject.bcsguru.R
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.ui.theme.AppFonts
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object PdfHtmlGenerator {

    /**
     * Base64 data-URI of the app icon, computed lazily once per process.
     * The icon never changes, so re-encoding it on every generate call is
     * pure waste (CPU + a 20-30KB string churn).
     */
    @Volatile private var cachedIconDataUri: String? = null

    private fun iconDataUri(context: Context): String? {
        cachedIconDataUri?.let { return it }
        synchronized(this) {
            cachedIconDataUri?.let { return it }
            val uri = try {
                val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.ic_app_logo)
                val stream = ByteArrayOutputStream()
                if (bmp != null && bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)) {
                    "data:image/png;base64," + Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                } else null
            } catch (e: Exception) { null }
            cachedIconDataUri = uri
            return uri
        }
    }

    /** True when any question or option carries TeX math delimiters ($...$ or \(...\)). */
    private fun containsMath(questions: List<Question>): Boolean {
        return questions.any { q ->
            q.question.contains("$") || q.question.contains("\\(") ||
                q.options.any { it.contains("$") || it.contains("\\(") }
        }
    }

    fun generateHtml(
        questions: List<Question>,
        isTwoColumn: Boolean,
        showWatermark: Boolean,
        context: Context,
        fontFamilyKey: String = "default",
        fontScale: Float = 1f,
        watermarkMode: String = "text",
        customWatermarkText: String = "",
        watermarkAngle: Float = -45f,
        watermarkOpacity: Float = 0.04f,
        watermarkSize: Float = 100f,
        isEnglish: Boolean = false,
        examName: String? = null,
        authority: String? = null,
        centerName: String? = null,
        setLabel: String? = null
    ): String {
        // Embed the user-selected Unicode font (base64 @font-face) so the PDF
        // preview and printed output match the app font — fully offline.
        val fontFaceCss = AppFonts.cssFontStyle(context, fontFamilyKey)
        val fontStack = AppFonts.optionByKey(fontFamilyKey).cssStack
        val css = """
            $fontFaceCss
            <style>
                body {
                    font-family: $fontStack;
                    font-size: ${(11f * fontScale.coerceIn(0.5f, 2f)).toInt()}px;
                    line-height: 1.4;
                    color: #000;
                    margin: 0;
                    padding: 10px;
                }
                .header {
                    text-align: center;
                    margin-bottom: 25px;
                    border-bottom: 2px double #000;
                    padding-bottom: 15px;
                }
                .header h1 { 
                    margin: 0; 
                    font-size: 28px; 
                    color: #1a1a1a;
                    letter-spacing: 1px;
                }
                .header .exam-title {
                    font-size: 18px;
                    font-weight: bold;
                    margin: 5px 0;
                }
                .header .authority {
                    font-size: 12px;
                    color: #444;
                    margin: 3px 0 0;
                }
                .set-badge {
                    display: inline-block;
                    border: 2px solid #d32f2f;
                    color: #d32f2f;
                    border-radius: 20px;
                    padding: 2px 20px;
                    font-weight: bold;
                    font-size: 14px;
                    margin: 8px 0 0;
                }
                .header-info-grid {
                    display: grid;
                    grid-template-columns: 1fr 1fr 1fr;
                    margin-top: 10px;
                    font-weight: bold;
                    font-size: 12px;
                }
                .header-info-grid.cols-4 {
                    grid-template-columns: 1fr 1fr 1fr 1fr;
                }
                .instructions {
                    text-align: left;
                    font-size: 10px;
                    margin-bottom: 15px;
                    font-style: italic;
                    border-left: 3px solid #ccc;
                    padding-left: 10px;
                }
                
                .container {
                    column-count: ${if (isTwoColumn) 2 else 1};
                    column-gap: 30px;
                    column-rule: 1px solid #eee;
                }
                
                .question-block {
                    break-inside: avoid;
                    margin-bottom: 15px;
                    padding-bottom: 5px;
                }
                
                .question-text {
                    font-weight: bold;
                    margin-bottom: 6px;
                    display: flex;
                }
                .q-num { margin-right: 8px; min-width: 20px; }
                
                .options-grid {
                    display: grid;
                    grid-template-columns: 1fr 1fr;
                    gap: 4px 15px;
                    margin-left: 28px;
                }
                .option {
                    display: flex;
                    align-items: flex-start;
                }
                .label {
                    font-weight: bold;
                    margin-right: 6px;
                }
                
                .watermark {
                    position: fixed;
                    top: 50%;
                    left: 50%;
                    transform: translate(-50%, -50%) rotate(${watermarkAngle}deg);
                    font-size: ${watermarkSize.roundToInt()}px;
                    color: #000;
                    opacity: ${watermarkOpacity};
                    /* Positive z-index: Android WebView paints fixed elements with a
                       negative z-index behind the opaque page canvas, making the
                       watermark invisible. Above-content + low opacity + pointer-events:
                       none gives the classic watermark look on every renderer. */
                    z-index: 1;
                    pointer-events: none;
                    white-space: nowrap;
                    font-weight: 900;
                    text-align: center;
                    display: ${if (showWatermark) "block" else "none"};
                }
                .watermark img {
                    width: ${(watermarkSize * 2.4f).roundToInt()}px;
                    height: auto;
                    /* Icons historically render ~2.5x stronger than text (10% vs 4%).
                       Keep that proportionality so the default look is unchanged. */
                    opacity: ${(watermarkOpacity * 2.5f).coerceIn(0f, 1f)};
                }

                /* Answer Sheet Page */
                .page-break {
                    page-break-before: always;
                }
                .answer-title {
                    text-align: center;
                    font-size: 24px;
                    margin-top: 40px;
                    margin-bottom: 30px;
                    border-bottom: 2px solid #000;
                    padding-bottom: 10px;
                }
                .answer-grid {
                    display: grid;
                    grid-template-columns: repeat(5, 1fr);
                    gap: 15px;
                    font-size: 14px;
                }
                .answer-item {
                    border: 1px solid #ddd;
                    padding: 8px;
                    text-align: center;
                    border-radius: 4px;
                }
                .answer-item b { color: #d32f2f; }

                /* LaTeX-lite fallback for math that mixes Bengali text (MathJax's
                   TeX fonts have no Bengali glyphs, so \frac becomes a CSS
                   fraction and \sqrt an overlined √ — see textifyLatex). */
                .pdf-frac {
                    display: inline-flex;
                    flex-direction: column;
                    vertical-align: middle;
                    text-align: center;
                    margin: 0 3px;
                    line-height: 1.1;
                }
                .pdf-frac-num {
                    border-bottom: 1px solid #000;
                    padding: 0 4px 1px;
                }
                .pdf-frac-den {
                    padding: 1px 4px 0;
                }
                .pdf-sqrt {
                    text-decoration: overline;
                }

                @media print {
                    body { -webkit-print-color-adjust: exact; }
                }
            </style>
        """.trimIndent()

        // Only pull in the MathJax CDN when the paper actually contains math
        // ($...$ / \(...\) delimiters). Most papers have none, so we skip a
        // ~1MB JS download + render pass entirely — faster and offline-friendly.
        val needsMath = containsMath(questions)
        val mathJaxScript = if (needsMath) """
            <script>
            window.MathJax = {
              tex: {
                inlineMath: [['$', '$'], ['\\(', '\\)']]
              },
              svg: {
                fontCache: 'global'
              }
            };
            </script>
            <script type="text/javascript" id="MathJax-script" async
              src="https://cdn.jsdelivr.net/npm/mathjax@3/es5/tex-svg.js">
            </script>
        """.trimIndent() else ""

        val stringBuilder = StringBuilder()
        stringBuilder.append("<!DOCTYPE html><html><head><meta charset='utf-8'>")
        stringBuilder.append(css)
        stringBuilder.append(mathJaxScript)
        stringBuilder.append("</head><body>")
        
        stringBuilder.append(buildWatermarkHtml(showWatermark, watermarkMode, customWatermarkText, iconDataUri(context)))

        // Header — content follows the app language (Bangla or English)
        val effectiveExamTitle = examName?.takeIf { it.isNotBlank() }
            ?: if (isEnglish) "Sample Question Paper & Model Test (BCS Model Test)" else "নমুনা প্রশ্নপত্র ও মডেল টেস্ট (BCS Model Test)"
        val subjectLabel = if (isEnglish) "Subject: Mixed/General" else "বিষয়: বিবিধ/মিশ্র"
        val timeLabel = if (isEnglish) "Time: ${questions.size} minutes" else "সময়: ${questions.size} মিনিট"
        val marksLabel = if (isEnglish) "Full Marks: ${questions.size}" else "পূর্ণমান: ${questions.size}"
        val instructionsText = if (isEnglish) {
            "<b>Instructions:</b> Each correct answer earns 1 mark; wrong answers may lose marks. Try to answer all the questions."
        } else {
            "<b>নির্দেশনা:</b> প্রতিটি সঠিক উত্তরের জন্য ১ নম্বর যোগ হবে এবং ভুল উত্তরের জন্য নির্ধারিত নম্বর কাটা হতে পারে। সবগুলো প্রশ্নের উত্তর দেওয়ার চেষ্টা করুন।"
        }
        stringBuilder.append(
            buildHeaderHtml(
                examName = effectiveExamTitle,
                authority = authority,
                centerName = centerName,
                setLabel = setLabel,
                isEnglish = isEnglish,
                subjectLabel = subjectLabel,
                timeLabel = timeLabel,
                marksLabel = marksLabel
            )
        )
        stringBuilder.append("""
            <div class="instructions">
                $instructionsText
            </div>
            
            <div class="container">
        """)

        stringBuilder.append(buildQuestionsHtml(questions, isTwoColumn, isEnglish))

        stringBuilder.append("</div>") // Close container

        // Answer Sheet
        stringBuilder.append(buildAnswerKeyHtml(questions, isEnglish, setLabel))
        stringBuilder.append("</body></html>")
        
        return stringBuilder.toString()
    }

    // ── Shared document pieces (single papers + multi-set papers) ──

    /** Header block with optional authority line, custom exam title, center cell and সেট badge. */
    private fun buildHeaderHtml(
        examName: String?,
        authority: String?,
        centerName: String?,
        setLabel: String?,
        isEnglish: Boolean,
        subjectLabel: String,
        timeLabel: String,
        marksLabel: String
    ): String {
        val title = examName?.takeIf { it.isNotBlank() }
            ?: if (isEnglish) "Sample Question Paper & Model Test (BCS Model Test)" else "নমুনা প্রশ্নপত্র ও মডেল টেস্ট (BCS Model Test)"
        val authorityHtml = authority?.takeIf { it.isNotBlank() }
            ?.let { "<div class=\"authority\">${escapeHtml(it)}</div>" } ?: ""
        val setHtml = setLabel?.takeIf { it.isNotBlank() }
            ?.let { "<div class=\"set-badge\">${escapeHtml(it)}</div>" } ?: ""
        val centerCell = centerName?.takeIf { it.isNotBlank() }
            ?.let { "<div>${if (isEnglish) "Center: " else "কেন্দ্র: "}${escapeHtml(it)}</div>" } ?: ""
        val gridClass = if (centerCell.isNotEmpty()) "header-info-grid cols-4" else "header-info-grid"
        return """
            <div class="header">
                <h1>BCS GURU</h1>
                $authorityHtml
                <div class="exam-title">${escapeHtml(title)}</div>
                $setHtml
                <div class="$gridClass">
                    <div>$subjectLabel</div>
                    <div>$timeLabel</div>
                    <div>$marksLabel</div>
                    $centerCell
                </div>
            </div>
        """.trimIndent()
    }

    /** One question block per question (shared by single papers and multi-set papers). */
    private fun buildQuestionsHtml(questions: List<Question>, isTwoColumn: Boolean, isEnglish: Boolean): String {
        val sb = StringBuilder()
        questions.forEachIndexed { index, question ->
            sb.append("""
                <div class="question-block">
                    <div class="question-text">
                        <span class="q-num">${index + 1}.</span>
                        <span>${formatText(question.question)}</span>
                    </div>
                    <div class="options-grid">
            """)
            question.options.forEachIndexed { opIndex, option ->
                sb.append("""
                    <div class="option">
                        <span class="label">(${getOptionLabel(opIndex, isEnglish)})</span>
                        <span>${formatText(option)}</span>
                    </div>
                """)
            }
            sb.append("""
                    </div>
                </div>
            """)
        }
        return sb.toString()
    }

    /** Answer key page — one numbered item per question (optional সেট label in the title). */
    private fun buildAnswerKeyHtml(questions: List<Question>, isEnglish: Boolean, setLabel: String? = null): String {
        val suffix = setLabel?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""
        val answerTitle = if (isEnglish) "Answer Key$suffix" else "উত্তরমালা (Answer Key)$suffix"
        val sb = StringBuilder()
        sb.append("""
            <div class="page-break"></div>
            <div class="answer-title">$answerTitle</div>
            <div class="answer-grid">
        """)
        questions.forEachIndexed { index, question ->
            val correctLabel = if (question.correctAnswer in 0 until question.options.size) {
                 getOptionLabel(question.correctAnswer, isEnglish)
            } else "?"
            sb.append("""
                <div class="answer-item">
                    ${index + 1}. <b>$correctLabel</b>
                </div>
            """)
        }
        sb.append("</div>") // Close answer grid
        return sb.toString()
    }

    /** Watermark layer — text / app icon / custom text. */
    private fun buildWatermarkHtml(
        showWatermark: Boolean,
        watermarkMode: String,
        customWatermarkText: String,
        dataUri: String?
    ): String = when {
        !showWatermark -> ""
        watermarkMode == "icon" -> {
            val iconTag = if (dataUri != null) "<img src=\"$dataUri\" />" else "BCS GURU"
            "<div class=\"watermark\">$iconTag</div>"
        }
        watermarkMode == "custom" && customWatermarkText.isNotBlank() ->
            "<div class=\"watermark\">${escapeHtml(customWatermarkText)}</div>"
        else -> "<div class=\"watermark\">BCS GURU</div>"
    }

    /** MathJax loader — only included when the paper actually contains math. */
    private fun buildMathJax(needsMath: Boolean): String = if (needsMath) """
        <script>
        window.MathJax = {
          tex: {
            inlineMath: [['$', '$'], ['\\(', '\\)']]
          },
          svg: {
            fontCache: 'global'
          }
        };
        </script>
        <script type="text/javascript" id="MathJax-script" async
          src="https://cdn.jsdelivr.net/npm/mathjax@3/es5/tex-svg.js">
        </script>
    """.trimIndent() else ""

    /**
     * Page CSS for the multi-set path. Mirrors the inline CSS in generateHtml
     * (keep both in sync) plus the authority / set-badge / cols-4 header rules.
     */
    private fun buildCss(
        fontFaceCss: String,
        fontStack: String,
        fontScale: Float,
        isTwoColumn: Boolean,
        watermarkAngle: Float,
        watermarkOpacity: Float,
        watermarkSize: Float,
        showWatermark: Boolean
    ): String = """
        $fontFaceCss
        <style>
            body {
                font-family: $fontStack;
                font-size: ${(11f * fontScale.coerceIn(0.5f, 2f)).toInt()}px;
                line-height: 1.4;
                color: #000;
                margin: 0;
                padding: 10px;
            }
            .header {
                text-align: center;
                margin-bottom: 25px;
                border-bottom: 2px double #000;
                padding-bottom: 15px;
            }
            .header h1 {
                margin: 0;
                font-size: 28px;
                color: #1a1a1a;
                letter-spacing: 1px;
            }
            .header .exam-title {
                font-size: 18px;
                font-weight: bold;
                margin: 5px 0;
            }
            .header .authority {
                font-size: 12px;
                color: #444;
                margin: 3px 0 0;
            }
            .set-badge {
                display: inline-block;
                border: 2px solid #d32f2f;
                color: #d32f2f;
                border-radius: 20px;
                padding: 2px 20px;
                font-weight: bold;
                font-size: 14px;
                margin: 8px 0 0;
            }
            .header-info-grid {
                display: grid;
                grid-template-columns: 1fr 1fr 1fr;
                margin-top: 10px;
                font-weight: bold;
                font-size: 12px;
            }
            .header-info-grid.cols-4 {
                grid-template-columns: 1fr 1fr 1fr 1fr;
            }
            .instructions {
                text-align: left;
                font-size: 10px;
                margin-bottom: 15px;
                font-style: italic;
                border-left: 3px solid #ccc;
                padding-left: 10px;
            }

            .container {
                column-count: ${if (isTwoColumn) 2 else 1};
                column-gap: 30px;
                column-rule: 1px solid #eee;
            }

            .question-block {
                break-inside: avoid;
                margin-bottom: 15px;
                padding-bottom: 5px;
            }

            .question-text {
                font-weight: bold;
                margin-bottom: 6px;
                display: flex;
            }
            .q-num { margin-right: 8px; min-width: 20px; }

            .options-grid {
                display: grid;
                grid-template-columns: 1fr 1fr;
                gap: 4px 15px;
                margin-left: 28px;
            }
            .option {
                display: flex;
                align-items: flex-start;
            }
            .label {
                font-weight: bold;
                margin-right: 6px;
            }

            .watermark {
                position: fixed;
                top: 50%;
                left: 50%;
                transform: translate(-50%, -50%) rotate(${watermarkAngle}deg);
                font-size: ${watermarkSize.roundToInt()}px;
                color: #000;
                opacity: ${watermarkOpacity};
                z-index: 1;
                pointer-events: none;
                white-space: nowrap;
                font-weight: 900;
                text-align: center;
                display: ${if (showWatermark) "block" else "none"};
            }
            .watermark img {
                width: ${(watermarkSize * 2.4f).roundToInt()}px;
                height: auto;
                opacity: ${(watermarkOpacity * 2.5f).coerceIn(0f, 1f)};
            }

            /* Answer Sheet Page */
            .page-break {
                page-break-before: always;
            }
            .answer-title {
                text-align: center;
                font-size: 24px;
                margin-top: 40px;
                margin-bottom: 30px;
                border-bottom: 2px solid #000;
                padding-bottom: 10px;
            }
            .answer-grid {
                display: grid;
                grid-template-columns: repeat(5, 1fr);
                gap: 15px;
                font-size: 14px;
            }
            .answer-item {
                border: 1px solid #ddd;
                padding: 8px;
                text-align: center;
                border-radius: 4px;
            }
            .answer-item b { color: #d32f2f; }

            .pdf-frac {
                display: inline-flex;
                flex-direction: column;
                vertical-align: middle;
                text-align: center;
                margin: 0 3px;
                line-height: 1.1;
            }
            .pdf-frac-num {
                border-bottom: 1px solid #000;
                padding: 0 4px 1px;
            }
            .pdf-frac-den {
                padding: 1px 4px 0;
            }
            .pdf-sqrt {
                text-decoration: overline;
            }

            @media print {
                body { -webkit-print-color-adjust: exact; }
            }
        </style>
    """.trimIndent()

    /**
     * Multi-set paper: one question section per set (own header with সেট badge),
     * each followed by its own answer key. All sets share one document, CSS,
     * watermark and math setup — page-breaks separate the sets.
     */
    fun generateHtmlForSets(
        sets: List<Pair<String, List<Question>>>,
        isTwoColumn: Boolean,
        showWatermark: Boolean,
        context: Context,
        fontFamilyKey: String = "default",
        fontScale: Float = 1f,
        watermarkMode: String = "text",
        customWatermarkText: String = "",
        watermarkAngle: Float = -45f,
        watermarkOpacity: Float = 0.04f,
        watermarkSize: Float = 100f,
        isEnglish: Boolean = false,
        examName: String? = null,
        authority: String? = null,
        centerName: String? = null
    ): String {
        val fontFaceCss = AppFonts.cssFontStyle(context, fontFamilyKey)
        val fontStack = AppFonts.optionByKey(fontFamilyKey).cssStack
        val css = buildCss(fontFaceCss, fontStack, fontScale, isTwoColumn, watermarkAngle, watermarkOpacity, watermarkSize, showWatermark)
        val mathJaxScript = buildMathJax(containsMath(sets.flatMap { it.second }))

        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset='utf-8'>")
        sb.append(css)
        sb.append(mathJaxScript)
        sb.append("</head><body>")
        sb.append(buildWatermarkHtml(showWatermark, watermarkMode, customWatermarkText, iconDataUri(context)))

        val subjectLabel = if (isEnglish) "Subject: Mixed/General" else "বিষয়: বিবিধ/মিশ্র"
        sets.forEachIndexed { index, (label, questions) ->
            val timeLabel = if (isEnglish) "Time: ${questions.size} minutes" else "সময়: ${questions.size} মিনিট"
            val marksLabel = if (isEnglish) "Full Marks: ${questions.size}" else "পূর্ণমান: ${questions.size}"
            sb.append(buildHeaderHtml(examName, authority, centerName, label, isEnglish, subjectLabel, timeLabel, marksLabel))
            sb.append("<div class=\"container\">")
            sb.append(buildQuestionsHtml(questions, isTwoColumn, isEnglish))
            sb.append("</div>")
            sb.append(buildAnswerKeyHtml(questions, isEnglish, label))
        }
        sb.append("</body></html>")
        return sb.toString()
    }

    private fun getOptionLabel(index: Int, isEnglish: Boolean): String {
        if (isEnglish) return ('a' + index).toString()
        return when (index) {
            0 -> "ক"
            1 -> "খ"
            2 -> "গ"
            3 -> "ঘ"
            4 -> "ঙ"
            else -> (index + 1).toString()
        }
    }

    /**
     * Prepares a question/option string for the HTML paper:
     *  1. Undoes the historical over-escaping in stored math content (double
     *     backslashes, escaped braces/underscores) — the same cleanup the Compose
     *     MathTextRenderer applies — so MathJax receives real LaTeX like
     *     \\frac{V_p}{V_s} instead of \\frac{V\\_p}{V\\_s}.
     *  2. HTML-escapes < > & ONLY inside $...$ / $$...$$ math segments, so the
     *     browser doesn't parse math comparisons like $-2 < x < 2$ as tags.
     *     Plain-text HTML tags (e.g. <u></u> used for blanks) are preserved.
     */
    private fun formatText(text: String): String {
        val stripped = text.replace(CITATION_MARKER, "")
        val cleaned = unescapeOverEscapes(stripped)
        return mathSafeHtml(cleaned).replace("\n", "<br>")
    }

    /** Legacy "$$citation:N$$" source-markers from old English explanations (stripped at source for new data). */
    private val CITATION_MARKER = Regex("\\\$\\\$citation:\\d+\\\$\\\$")

    /**
     * Stored math content was over-escaped at varying depths (1, 2, or 4 leading
     * backslashes — see question/options_json). Collapse doubled backslashes to a
     * fixed point FIRST so depth-2/4 content becomes real LaTeX (\\frac -> \frac,
     * \\_p -> \_p -> _p), then strip single-level _ and ^ escapes (subscript /
     * superscript literals like C\_6H\_{12}).
     *
     * Note: \{ and \} are deliberately LEFT ESCAPED here. In TeX they render as
     * literal { } (set-builder notation), and the math-safe extractor needs them
     * escaped to (a) stay balanced when a \text group is pulled out and (b) let
     * MathJax print the brace instead of treating it as a group delimiter.
     */
    private fun unescapeOverEscapes(text: String): String {
        var cleaned = text
        var prev: String
        do {
            prev = cleaned
            cleaned = cleaned.replace("\\\\", "\\")
        } while (cleaned != prev)
        return cleaned
            .replace("\\_", "_")
            .replace("\\^", "^")
    }

    // ── Math-safe HTML ────────────────────────────────────────────────────────
    //
    // MathJax's TeX fonts contain no Bengali glyphs: feeding it a $...$ block
    // that mixes Bengali text (e.g. "$n = ১.৫$" or "$\text{হল 6 এর গুণনীয়ক}$")
    // blanks or garbles the whole expression. So before a math block reaches
    // MathJax we:
    //   1. convert Bengali numerals (০-৯) to ASCII digits inside math,
    //   2. pull Bengali runs out of \text{...} groups, rendering them as plain
    //      HTML between $...$ chunks, and
    //   3. for any remaining Bengali inside math (e.g. \frac{কাজ}{তাপ}) fall
    //      back to a small LaTeX-lite HTML renderer instead of MathJax.

    private data class Piece(val content: String, val isMath: Boolean)

    /** True when [s] contains any Bengali (U+0980–U+09FF) character. */
    private fun hasBengali(s: String): Boolean = s.any { it in '\u0980'..'\u09FF' }

    private val BENGALI_DIGITS = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    /** Bengali numerals → ASCII digits (safe inside math; MathJax renders digits). */
    private fun bengaliDigitsToAscii(s: String): String = buildString(s.length) {
        for (ch in s) append(BENGALI_DIGITS[ch] ?: ch)
    }

    /**
     * Rewrites [text] so Bengali never reaches MathJax, keeping every other
     * char/entity intact. Plain text passes through untouched; $...$ / $$...$$
     * spans go through [renderMathSegmentInner]. Exposed `internal` so the
     * pure-string logic is unit-testable without an Android context.
     */
    internal fun mathSafeHtml(text: String): String {
        val out = StringBuilder(text.length + 64)
        var i = 0
        val n = text.length
        while (i < n) {
            val ch = text[i]
            if (ch == '$') {
                val isBlock = i + 1 < n && text[i + 1] == '$'
                val openLen = if (isBlock) 2 else 1
                var close = -1
                var j = i + openLen
                while (j < n) {
                    if (text[j] == '$') {
                        if (isBlock) {
                            if (j + 1 < n && text[j + 1] == '$') { close = j; break }
                        } else {
                            close = j; break
                        }
                    }
                    j++
                }
                if (close > i) {
                    val inner = text.substring(i + openLen, close)
                    // A stray $ inside (e.g. "$5 to $10") is not real math — keep literal.
                    if (!inner.contains('$')) {
                        out.append(renderMathSegmentInner(inner, isBlock))
                        i = close + (if (isBlock) 2 else 1)
                        continue
                    }
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }

    /**
     * Macros the paper's MathJax bundle (`tex-svg.js`) has no definition for: its
     * `noundefined` package prints them as red placeholder text in the exported
     * PDF. Each is rewritten onto a macro MathJax does define before the span
     * reaches it.
     *
     * The list is verified against the live bundle (the question bank only uses
     * one such macro today). Rewrites are word-bounded so a longer command that
     * merely starts with the same letters is never touched, and they apply only to
     * spans handed to MathJax — [textifyLatex], the Bengali-carrying fallback,
     * already prints unknown commands as their letters and must keep seeing the
     * original spelling.
     */
    private val MATHJAX_MACRO_REWRITES: List<Pair<Regex, String>> = listOf(
        // MathJax defines \csc, not the Bengali-textbook spelling \cosec.
        // \operatorname keeps that spelling, upright and with operator spacing,
        // and behaves under scripts (\operatorname{cosec}^2\theta).
        Regex("""\\cosec(?![A-Za-z])""") to "\\operatorname{cosec}",
    )

    /** Folds [MATHJAX_MACRO_REWRITES] over one MathJax-bound math chunk. */
    private fun mathJaxSafe(latex: String): String {
        var out = latex
        for ((pattern, replacement) in MATHJAX_MACRO_REWRITES) {
            // Lambda replacement: a replacement string would treat `\` as an
            // escape and silently drop it (Java regex semantics).
            out = pattern.replace(out) { replacement }
        }
        return out
    }

    /** Builds the HTML for one $...$ / $$...$$ span (delimiters already stripped). */
    private fun renderMathSegmentInner(inner: String, block: Boolean): String {
        val digitized = bengaliDigitsToAscii(inner)
        val delim = if (block) "$$" else "$"

        // No Bengali at all → hand to MathJax unchanged (minus digit conversion).
        if (!hasBengali(digitized)) {
            return delim + escapeMathInside(mathJaxSafe(digitized)) + delim
        }

        // Bengali present → try pulling \text{Bengali} groups out of the math.
        // This only works when the leftover math pieces stay balanced; otherwise
        // (e.g. \frac{\text{…}}{\text{…}}) the whole span falls back to textify.
        val pieces = extractBengaliTextGroups(inner)
        val allMathClean = pieces.filter { it.isMath }
            .all { !hasBengali(bengaliDigitsToAscii(it.content)) && isBalancedMath(it.content) }
        if (allMathClean) {
            val out = StringBuilder()
            for (piece in pieces) {
                if (piece.isMath) {
                    out.append(delim)
                        .append(escapeMathInside(mathJaxSafe(bengaliDigitsToAscii(piece.content))))
                        .append(delim)
                } else {
                    out.append("<span>").append(escapeHtmlInline(piece.content)).append("</span>")
                }
            }
            return out.toString()
        }

        // Leftover Bengali inside LaTeX structure → LaTeX-lite HTML fallback.
        return textifyLatex(digitized)
    }

    /** \text / \textrm / … group commands whose content may need pulling out of math. */
    private val TEXT_COMMANDS = listOf(
        "text", "textrm", "mathrm", "mathbf", "mathit", "mbox", "operatorname", "textup",
        "texttt", "textit", "textbf"
    )

    /**
     * Finds the next "\<command>{" group at/after [from]. A manual scan instead
     * of a regex: the escaped-backslash + (?:…) form trips the JVM Pattern
     * parser. Returns (commandStart, braceIndex) or null.
     */
    private fun nextTextGroup(content: String, from: Int): Pair<Int, Int>? {
        var best = -1
        var bestCmd: String? = null
        for (cmd in TEXT_COMMANDS) {
            val idx = content.indexOf("\\$cmd", from)
            if (idx >= 0 && (best < 0 || idx < best)) { best = idx; bestCmd = cmd }
        }
        val cmd = bestCmd ?: return null
        var open = best + 1 + cmd.length
        while (open < content.length && content[open].isWhitespace()) open++
        if (open >= content.length || content[open] != '{') return null
        return best to open
    }

    /**
     * Splits [content] into alternating math / HTML pieces, replacing every
     * \text{…} group whose content contains Bengali with a plain-HTML piece.
     * ASCII-only groups stay in math (MathJax renders them fine).
     */
    private fun extractBengaliTextGroups(content: String): List<Piece> {
        val pieces = mutableListOf<Piece>()
        var idx = 0
        var m = nextTextGroup(content, idx)
        while (m != null) {
            val cmdStart = m.first
            val open = m.second
            val close = matchingBrace(content, open)
            if (close <= open) break
            var groupInner = content.substring(open + 1, close)
            // The group's closing "}" was an escaped \} (its preceding character is
            // a backslash): that brace belongs to the OUTER construct — e.g. the
            // set-builder "\{x: x \text{ … }\}" where \text's group swallows the
            // \} because it is the only "}" left. Detach it: drop the escape char
            // from the group content and re-emit "\}" as its own math piece.
            var detachedEscapedBrace = false
            if (groupInner.endsWith("\\")) {
                groupInner = groupInner.dropLast(1)
                detachedEscapedBrace = true
            }
            if (idx < cmdStart) pieces.add(Piece(content.substring(idx, cmdStart), true))
            val cmdText = content.substring(cmdStart, open) // e.g. "\text"
            if (hasBengali(groupInner)) {
                pieces.add(Piece(groupInner, false))
            } else {
                pieces.add(Piece(cmdText + "{" + groupInner + "}", true))
            }
            if (detachedEscapedBrace) pieces.add(Piece("\\}", true))
            idx = close + 1
            m = nextTextGroup(content, idx)
        }
        if (idx < content.length) pieces.add(Piece(content.substring(idx), true))
        if (pieces.isEmpty()) pieces.add(Piece(content, true))
        return pieces
    }

    /**
     * Index of the '}' matching the '{' at [open], or -1 when unbalanced.
     *
     * Deliberately counts ESCAPED \{ / \} as real braces too: for the stored
     * set-builder pattern "\{x: x \text{ … }\}" the \text group's matching
     * brace IS the set-builder's closing \} — extractBengaliTextGroups then
     * detaches it (see there). Skipping escaped braces here would make the
     * group appear unclosed and degrade to the textify fallback.
     */
    private fun matchingBrace(s: String, open: Int): Int {
        var depth = 0
        for (i in open until s.length) {
            when (s[i]) {
                '{' -> depth++
                '}' -> { depth--; if (depth == 0) return i }
            }
        }
        return -1
    }

    /** True when [s] has balanced { } braces, ignoring escaped \{ / \}. */
    private fun isBalancedMath(s: String): Boolean {
        var depth = 0
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) { i += 2; continue }
            when (ch) {
                '{' -> depth++
                '}' -> depth--
            }
            i++
        }
        return depth == 0
    }

    /**
     * Renders a math string that still contains Bengali (MathJax can't handle
     * it) as plain HTML: \frac → CSS fraction, \sqrt → overlined √, ^{}/_{} →
     * <sup>/<sub>, common \commands → Unicode symbols, everything else literal.
     */
    private fun textifyLatex(latex: String): String {
        val sb = StringBuilder(latex.length + 32)
        var i = 0
        val n = latex.length
        while (i < n) {
            val ch = latex[i]
            when {
                ch == '\\' -> {
                    if (i + 1 < n && latex[i + 1] == '\\') { sb.append(' '); i += 2; continue }
                    var j = i + 1
                    while (j < n && latex[j].isLetter()) j++
                    val cmd = latex.substring(i + 1, j)
                    when (cmd) {
                        "frac", "dfrac", "tfrac", "cfrac" -> {
                            val num = nextBraceGroup(latex, j)
                            val den = num?.let { nextBraceGroup(latex, it.first + 1) }
                            if (num != null && den != null) {
                                sb.append("<span class=\"pdf-frac\"><span class=\"pdf-frac-num\">")
                                    .append(textifyLatex(num.second))
                                    .append("</span><span class=\"pdf-frac-den\">")
                                    .append(textifyLatex(den.second))
                                    .append("</span></span>")
                                i = den.first + 1
                            } else { sb.append("frac"); i = j }
                        }
                        "sqrt" -> {
                            val g = nextBraceGroup(latex, j)
                            if (g != null) {
                                sb.append("√<span class=\"pdf-sqrt\">")
                                    .append(textifyLatex(g.second))
                                    .append("</span>")
                                i = g.first + 1
                            } else { sb.append("√"); i = j }
                        }
                        "text", "textrm", "mathrm", "mathbf", "mathit", "mbox",
                        "textup", "operatorname", "texttt", "textit", "textbf", "bf", "it" -> {
                            val g = nextBraceGroup(latex, j)
                            if (g != null) { sb.append(textifyLatex(g.second)); i = g.first + 1 } else i = j
                        }
                        "times" -> { sb.append('×'); i = j }
                        "rightarrow", "to" -> { sb.append('→'); i = j }
                        "leftarrow" -> { sb.append('←'); i = j }
                        "cdot" -> { sb.append('·'); i = j }
                        "cap" -> { sb.append('∩'); i = j }
                        "cup" -> { sb.append('∪'); i = j }
                        "in" -> { sb.append('∈'); i = j }
                        "ni" -> { sb.append('∋'); i = j }
                        "notin" -> { sb.append('∉'); i = j }
                        "subset" -> { sb.append('⊂'); i = j }
                        "supset" -> { sb.append('⊃'); i = j }
                        "subseteq" -> { sb.append('⊆'); i = j }
                        "supseteq" -> { sb.append('⊇'); i = j }
                        "sim" -> { sb.append('∼'); i = j }
                        "cong" -> { sb.append('≅'); i = j }
                        "equiv" -> { sb.append('≡'); i = j }
                        "simeq" -> { sb.append('≃'); i = j }
                        "implies", "Rightarrow" -> { sb.append('⇒'); i = j }
                        "iff", "Leftrightarrow" -> { sb.append('⇔'); i = j }
                        "therefore" -> { sb.append('∴'); i = j }
                        "because" -> { sb.append('∵'); i = j }
                        "angle" -> { sb.append('∠'); i = j }
                        "perp" -> { sb.append('⊥'); i = j }
                        "parallel" -> { sb.append('∥'); i = j }
                        "bullet" -> { sb.append('•'); i = j }
                        "dots", "ldots", "cdots" -> { sb.append('…'); i = j }
                        "prime" -> { sb.append('′'); i = j }
                        "pm" -> { sb.append('±'); i = j }
                        "mp" -> { sb.append('∓'); i = j }
                        "div" -> { sb.append('÷'); i = j }
                        "ast" -> { sb.append('*'); i = j }
                        "le", "leq" -> { sb.append('≤'); i = j }
                        "ge", "geq" -> { sb.append('≥'); i = j }
                        "ne", "neq" -> { sb.append('≠'); i = j }
                        "approx" -> { sb.append('≈'); i = j }
                        "infty" -> { sb.append('∞'); i = j }
                        "alpha" -> { sb.append('α'); i = j }
                        "beta" -> { sb.append('β'); i = j }
                        "gamma" -> { sb.append('γ'); i = j }
                        "delta" -> { sb.append('δ'); i = j }
                        "theta" -> { sb.append('θ'); i = j }
                        "lambda" -> { sb.append('λ'); i = j }
                        "mu" -> { sb.append('μ'); i = j }
                        "eta" -> { sb.append('η'); i = j }
                        "pi" -> { sb.append('π'); i = j }
                        "rho" -> { sb.append('ρ'); i = j }
                        "sigma" -> { sb.append('σ'); i = j }
                        "phi" -> { sb.append('φ'); i = j }
                        "omega" -> { sb.append('ω'); i = j }
                        "epsilon" -> { sb.append('ε'); i = j }
                        "tau" -> { sb.append('τ'); i = j }
                        "nu" -> { sb.append('ν'); i = j }
                        "xi" -> { sb.append('ξ'); i = j }
                        "zeta" -> { sb.append('ζ'); i = j }
                        "sum" -> { sb.append('Σ'); i = j }
                        "prod" -> { sb.append('∏'); i = j }
                        "int" -> { sb.append('∫'); i = j }
                        "partial" -> { sb.append('∂'); i = j }
                        "nabla" -> { sb.append('∇'); i = j }
                        "degree", "circ" -> { sb.append('°'); i = j }
                        "Gamma" -> { sb.append('Γ'); i = j }
                        "Delta" -> { sb.append('Δ'); i = j }
                        "Theta" -> { sb.append('Θ'); i = j }
                        "Lambda" -> { sb.append('Λ'); i = j }
                        "Pi" -> { sb.append('Π'); i = j }
                        "Sigma" -> { sb.append('Σ'); i = j }
                        "Phi" -> { sb.append('Φ'); i = j }
                        "Psi" -> { sb.append('Ψ'); i = j }
                        "Omega" -> { sb.append('Ω'); i = j }
                        "left", "right" -> i = j
                        "quad" -> { sb.append("  "); i = j }
                        "qquad" -> { sb.append("    "); i = j }
                        "enspace", "thinspace" -> { sb.append(' '); i = j }
                        else -> {
                            if (cmd.isEmpty()) {
                                // Escaped literal like \% \_ \{ \} \( \) \, \; — keep the char.
                                i++
                                if (i < n) {
                                    val lit = latex[i]
                                    if (lit in ",;:!") sb.append(' ') else appendEscaped(sb, lit)
                                    i++
                                }
                            } else {
                                // Unknown letter command (\sin, \log, …) — keep its letters.
                                sb.append(cmd)
                                i = j
                            }
                        }
                    }
                }
                ch == '^' || ch == '_' -> {
                    val tag = if (ch == '^') "sup" else "sub"
                    if (i + 1 < n && latex[i + 1] == '{') {
                        val g = nextBraceGroup(latex, i + 1)
                        if (g != null) {
                            sb.append('<').append(tag).append('>').append(textifyLatex(g.second))
                                .append("</").append(tag).append('>')
                            i = g.first + 1
                        } else i++
                    } else if (i + 1 < n && !latex[i + 1].isWhitespace()) {
                        sb.append('<').append(tag).append('>')
                        appendEscaped(sb, latex[i + 1])
                        sb.append("</").append(tag).append('>')
                        i += 2
                    } else i++
                }
                // Top-level { } not consumed by a command (e.g. the \{ … \} of a
                // set-builder expression whose \text group was pulled out) are
                // meaningful literal characters — keep them.
                ch == '{' || ch == '}' -> { sb.append(ch); i++ }
                else -> { appendEscaped(sb, ch); i++ }
            }
        }
        return sb.toString()
    }

    /** Returns (closeBraceIndex, innerContent) for the next {…} group at/after [from]. */
    private fun nextBraceGroup(s: String, from: Int): Pair<Int, String>? {
        val open = s.indexOf('{', from)
        if (open < 0) return null
        val close = matchingBrace(s, open)
        if (close < 0) return null
        return close to s.substring(open + 1, close)
    }

    private fun appendEscaped(sb: StringBuilder, ch: Char) {
        when (ch) {
            '&' -> sb.append("&amp;")
            '<' -> sb.append("&lt;")
            '>' -> sb.append("&gt;")
            '"' -> sb.append("&quot;")
            else -> sb.append(ch)
        }
    }

    private fun escapeHtmlInline(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** Escapes <, >, & inside one math chunk (browser decodes entities before MathJax parses). */
    private fun escapeMathInside(segment: String): String {
        val sb = StringBuilder(segment.length)
        for (ch in segment) {
            when (ch) {
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '&' -> sb.append("&amp;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("\n", "<br>")
    }
}
