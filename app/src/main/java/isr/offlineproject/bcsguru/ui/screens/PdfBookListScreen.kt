package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.LibraryType
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfBookListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val subject = uiState.selectedLibrarySubject
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(subject?.subject ?: "বইয়ের তালিকা", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.PDF_LIBRARY) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (subject == null || subject.books.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("এই বিষয়ের কোনো বই পাওয়া যায়নি", color = Color.Gray)
            }
        } else {
            val isProBook = uiState.currentLibraryType == LibraryType.PRO_BOOK

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(subject.books) { book ->
                    PdfBookItem(book.title, isProBook = isProBook) {
                        if (isProBook) {
                            scope.launch {
                                try {
                                    val markdown = withContext(Dispatchers.IO) {
                                        val inputStream = context.assets.open("probook_content/" + book.id + ".md")
                                        // Force UTF-8 encoding when reading
                                        inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                    }
                                    android.util.Log.d("ProBook", "Loaded markdown length: ${markdown.length}")
                                    android.util.Log.d("ProBook", "First 200 chars: ${markdown.take(200)}")
                                    
                                    // Convert markdown to HTML
                                    val htmlContent = markdownToHtml(markdown)
                                    android.util.Log.d("ProBook", "Converted HTML length: ${htmlContent.length}")
                                    
                                    viewModel.openProBook(htmlContent, book.title, book.id)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    android.util.Log.e("ProBook", "Error loading: ${e.message}", e)
                                    val errorHtml = buildString {
                                        append("<div style='text-align:center;padding:40px 20px;color:#ef4444;'>")
                                        append("<h2>কন্টেন্ট লোড করা যায়নি</h2>")
                                        append("<p>এই বইয়ের জন্য এখনো কোনো কন্টেন্ট তৈরি হয়নি।</p>")
                                        append("<p style='color:#64748b;font-size:14px;'>")
                                        append("Error: ${e.message}")
                                        append("</p></div>")
                                    }
                                    viewModel.openProBook(errorHtml, book.title)
                                }
                            }
                        } else {
                            viewModel.openPdf(book.uri, book.startPage)
                        }
                    }
                }
            }
        }
    }
}

// ---- Markdown to HTML converter ----

internal fun markdownToHtml(md: String): String {
    var html = md
    
    // Escape HTML special characters in content first (but preserve markdown syntax)
    // We'll do this selectively later

    // Code blocks (```...```) - Process these first to protect code content
    val codeBlocks = mutableListOf<Pair<String, String>>()
    html = html.replace(Regex("```(\\w*)\\n([\\s\\S]*?)```")) { m ->
        val placeholder = "___CODE_BLOCK_${codeBlocks.size}___"
        val lang = m.groupValues[1].ifEmpty { "text" }
        val code = m.groupValues[2]
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        codeBlocks.add(placeholder to "<pre><code class='language-$lang'>$code</code></pre>")
        placeholder
    }

    // Inline code - Protect from further processing
    val inlineCodes = mutableListOf<Pair<String, String>>()
    html = html.replace(Regex("`([^`\n]+)`")) { m ->
        val placeholder = "___INLINE_CODE_${inlineCodes.size}___"
        val code = m.groupValues[1]
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        inlineCodes.add(placeholder to "<code>$code</code>")
        placeholder
    }

    // Headers (most specific first, so #### doesn't get caught by #)
    html = html.replace(Regex("^###### (.+)$", RegexOption.MULTILINE)) { "<h6>" + it.groupValues[1] + "</h6>" }
    html = html.replace(Regex("^##### (.+)$", RegexOption.MULTILINE)) { "<h5>" + it.groupValues[1] + "</h5>" }
    html = html.replace(Regex("^#### (.+)$", RegexOption.MULTILINE)) { "<h4>" + it.groupValues[1] + "</h4>" }
    html = html.replace(Regex("^### (.+)$", RegexOption.MULTILINE)) { "<h3>" + it.groupValues[1] + "</h3>" }
    html = html.replace(Regex("^## (.+)$", RegexOption.MULTILINE)) { "<h2>" + it.groupValues[1] + "</h2>" }
    html = html.replace(Regex("^# (.+)$", RegexOption.MULTILINE)) { "<h1>" + it.groupValues[1] + "</h1>" }

    // Bold & Italic & Strikethrough (non-greedy matching)
    html = html.replace(Regex("\\*\\*(.+?)\\*\\*")) { "<strong>" + it.groupValues[1] + "</strong>" }
    html = html.replace(Regex("\\*(.+?)\\*")) { "<em>" + it.groupValues[1] + "</em>" }
    html = html.replace(Regex("~~(.+?)~~")) { "<del>" + it.groupValues[1] + "</del>" }

    // Links [text](url)
    html = html.replace(Regex("\\[([^\\]]+)]\\(([^)]+)\\)")) { m ->
        "<a href=\"" + m.groupValues[2] + "\" target=\"_blank\">" + m.groupValues[1] + "</a>"
    }

    // Horizontal rules (---)
    html = html.replace(Regex("^---+$", RegexOption.MULTILINE), "<hr/>")

    // Blockquotes > text (support multi-line)
    html = html.replace(Regex("^> (.+)$", RegexOption.MULTILINE)) { "<blockquote>" + it.groupValues[1] + "</blockquote>" }

    // Tables (pipe tables with header separator)
    html = html.replace(Regex("(?m)^\\|.+\\|$(?:\\r?\\n\\|[: \\t\\-|]+\\|)?(?:\\r?\\n\\|.+\\|$)*")) { m ->
        val rows = m.value.trim().split(Regex("\\r?\\n")).filter { it.isNotBlank() }
        if (rows.size < 2) return@replace m.value
        
        val sb = StringBuilder("<table>\n")
        var isHeader = true
        
        for ((idx, row) in rows.withIndex()) {
            // Skip separator row (contains only |, -, :, and whitespace)
            if (idx == 1 && row.matches(Regex("^\\|[: \\t\\-|]+\\|$"))) {
                continue
            }
            
            val cells = row.trim('|').split("|").map { it.trim() }
            val tag = if (isHeader && idx == 0) "th" else "td"
            
            if (idx == 0 || (idx == 2 && rows.getOrNull(1)?.matches(Regex("^\\|[: \\t\\-|]+\\|$")) == true)) {
                isHeader = false
            }
            
            sb.append("  <tr>\n")
            for (cell in cells) {
                sb.append("    <$tag>$cell</$tag>\n")
            }
            sb.append("  </tr>\n")
        }
        sb.append("</table>\n")
        sb.toString()
    }

    // Unordered lists (-, *, +)
    html = html.replace(Regex("^(\\s*)[-*+] (.+)$", RegexOption.MULTILINE)) { m ->
        val indent = m.groupValues[1].length / 2
        "${"  ".repeat(indent)}<li>" + m.groupValues[2] + "</li>"
    }
    
    // Ordered lists (1., 2., etc.)
    html = html.replace(Regex("^(\\s*)\\d+\\. (.+)$", RegexOption.MULTILINE)) { m ->
        val indent = m.groupValues[1].length / 2
        "${"  ".repeat(indent)}<oli>" + m.groupValues[2] + "</oli>"
    }

    // Wrap consecutive <li> items in <ul> tags
    html = html.replace(Regex("(<li>.*?</li>(?:\\n<li>.*?</li>)*)", RegexOption.MULTILINE)) { 
        "<ul>\n" + it.groupValues[1] + "\n</ul>"
    }
    
    // Wrap consecutive <oli> items in <ol> tags and convert <oli> to <li>
    html = html.replace(Regex("(<oli>.*?</oli>(?:\\n<oli>.*?</oli>)*)", RegexOption.MULTILINE)) { m ->
        "<ol>\n" + m.groupValues[1].replace("<oli>", "<li>").replace("</oli>", "</li>") + "\n</ol>"
    }

    // ---- Paragraph wrapping ----
    val lines = html.split("\n")
    val result = StringBuilder()
    var inParagraph = false

    for (line in lines) {
        val trimmed = line.trim()
        
        when {
            trimmed.isEmpty() -> {
                if (inParagraph) {
                    result.append("</p>\n")
                    inParagraph = false
                }
                result.append("\n")
            }
            // Check if line is an HTML tag (don't wrap)
            trimmed.startsWith("<h") || trimmed.startsWith("</h") ||
            trimmed.startsWith("<ul") || trimmed.startsWith("</ul") ||
            trimmed.startsWith("<ol") || trimmed.startsWith("</ol") ||
            trimmed.startsWith("<li") || trimmed.startsWith("</li") ||
            trimmed.startsWith("<pre") || trimmed.startsWith("</pre") ||
            trimmed.startsWith("<code") || trimmed.startsWith("</code") ||
            trimmed.startsWith("<table") || trimmed.startsWith("</table") ||
            trimmed.startsWith("<tr") || trimmed.startsWith("</tr") ||
            trimmed.startsWith("<th") || trimmed.startsWith("</th") ||
            trimmed.startsWith("<td") || trimmed.startsWith("</td") ||
            trimmed.startsWith("<hr") || trimmed.startsWith("<blockquote") ||
            trimmed.startsWith("___CODE_BLOCK_") ||
            trimmed.startsWith("___INLINE_CODE_") -> {
                if (inParagraph) {
                    result.append("</p>\n")
                    inParagraph = false
                }
                result.append(trimmed).append("\n")
            }
            else -> {
                // Regular text line - wrap in paragraph
                if (!inParagraph) {
                    result.append("<p>")
                    inParagraph = true
                } else {
                    result.append(" ")
                }
                result.append(trimmed)
            }
        }
    }
    
    if (inParagraph) {
        result.append("</p>\n")
    }

    // Restore code blocks
    var finalHtml = result.toString()
    for ((placeholder, replacement) in codeBlocks) {
        finalHtml = finalHtml.replace(placeholder, replacement)
    }
    
    // Restore inline code
    for ((placeholder, replacement) in inlineCodes) {
        finalHtml = finalHtml.replace(placeholder, replacement)
    }

    return finalHtml
}

@Composable
fun PdfBookItem(title: String, isProBook: Boolean = false, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = amoledSurface(Color(0xFFFCE7F3)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PictureAsPdf, null, tint = amoledText(Color(0xFFDB2777)))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
                Text(
                    if (isProBook) "প্রো বুক কন্টেন্ট" else "PDF Document",
                    fontSize = 12.sp,
                    color = if (isProBook) amoledText(Color(0xFFDB2777)) else Color.Gray
                )
            }
        }
    }
}
