package isr.offlineproject.bcsguru.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.utils.OfflineDictionary
import isr.offlineproject.bcsguru.utils.extractEnglishWords
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

/**
 * A bottom sheet / modal popup that shows Bengali meanings for all
 * English words found in a given text (question + options).
 *
 * Fully offline — uses the embedded OfflineDictionary.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionarySheet(
    text: String,
    onDismiss: () -> Unit
) {
    val entries = remember(text) {
        val englishWords = extractEnglishWords(text)
        val found = mutableListOf<Triple<String, String, Boolean>>() // word, meaning, found
        for (word in englishWords) {
            val meaning = OfflineDictionary.lookup(word)
            found.add(Triple(word, meaning ?: "অর্থ পাওয়া যায়নি", meaning != null))
        }
        found.sortedBy { it.first }
    }

    val foundCount = entries.count { it.third }
    val notFoundCount = entries.count { !it.third }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = amoledSurface(Color.White),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        null,
                        tint = amoledText(Color(0xFF6366F1)),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "📖 ইংরেজি → বাংলা অভিধান",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = amoledText(Color(0xFF1E293B))
                        )
                        Text(
                            "${entries.size} টি শব্দ · ${foundCount} টি পাওয়া গেছে",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, null, tint = Color(0xFF94A3B8))
                }
            }

            Spacer(Modifier.height(16.dp))

            if (entries.isEmpty()) {
                // Empty state
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF8FAFC)))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {                            Icon(
                                Icons.Default.FindInPage,
                                null,
                                tint = amoledText(Color(0xFFCBD5E1)),
                                modifier = Modifier.size(40.dp)
                            )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "কোনো ইংরেজি শব্দ পাওয়া যায়নি",
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            } else {
                // Word list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(entries) { (word, meaning, found) ->
                        DictionaryWordRow(
                            word = word,
                            meaning = meaning,
                            found = found
                        )
                    }
                }
            }

            // Footer
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "অভিধানে ${OfflineDictionary.wordCount()}+ শব্দ · সম্পূর্ণ অফলাইন",
                    fontSize = 10.sp,
                    color = amoledText(Color(0xFFCBD5E1)),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Single-word dictionary sheet — shown when the user long-presses a word in
 * the wiki reader. Looks the word up in the offline English→Bengali dictionary,
 * offers a correction field, and lists similar words when the lookup misses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordLookupSheet(
    initialWord: String,
    onDismiss: () -> Unit
) {
    var query by remember(initialWord) { mutableStateOf(initialWord) }
    var searched by remember(initialWord) { mutableStateOf(initialWord) }

    val result = remember(searched) {
        val trimmed = searched.trim().lowercase()
        if (trimmed.isEmpty()) null else OfflineDictionary.lookup(trimmed)
    }
    val suggestions = remember(searched) {
        val trimmed = searched.trim().lowercase()
        if (result != null || trimmed.isEmpty()) emptyList()
        else OfflineDictionary.searchByPrefix(trimmed, 6)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = amoledSurface(Color.White),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        null,
                        tint = amoledText(Color(0xFF6366F1)),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "📖 অভিধানে খুঁজুন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = amoledText(Color(0xFF1E293B))
                        )
                        Text(
                            "ইংরেজি → বাংলা · ${OfflineDictionary.wordCount()}+ শব্দ · অফলাইন",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, null, tint = Color(0xFF94A3B8))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Search field (prefilled with the long-pressed word)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("ইংরেজি শব্দ লিখুন…", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Search, null, tint = amoledText(Color(0xFF94A3B8)))
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        // Clear both the field and the committed search so the
                        // stale result card disappears too.
                        IconButton(onClick = { query = ""; searched = "" }) {
                            Icon(Icons.Default.Close, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { searched = query }
                ),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = amoledText(Color(0xFF6366F1)),
                    unfocusedBorderColor = amoledText(Color(0xFFE2E8F0))
                )
            )

            Spacer(Modifier.height(16.dp))

            when {
                searched.isBlank() -> {
                    Text(
                        "উপরের বক্সে শব্দ লিখে খুঁজুন",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                result != null -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF8FAFC))),
                        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                searched.trim().lowercase(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledText(Color(0xFF1E293B))
                            )
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider(color = amoledSurface(Color(0xFFE2E8F0)))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                result,
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }

                else -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF5F5))),
                        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "\"${searched.trim()}\" অভিধানে পাওয়া যায়নি",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = amoledText(Color(0xFFDC2626))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "অভিধানটি ইংরেজি → বাংলা; বানান ঠিক করে আবার চেষ্টা করুন।",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                    if (suggestions.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "অনুরূপ শব্দ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(6.dp))
                        suggestions.forEach { (word, meaning) ->
                            DictionaryWordRow(
                                word = word,
                                meaning = meaning,
                                found = true,
                                onClick = {
                                    query = word
                                    searched = word
                                }
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictionaryWordRow(
    word: String,
    meaning: String,
    found: Boolean,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (found) amoledSurface(Color(0xFFF8FAFC)) else amoledSurface(Color(0xFFFFF5F5))
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (found) amoledSurface(Color(0xFFE2E8F0)) else amoledSurface(Color(0xFFFECACA))
        )
    ) {
        Row(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Word
            Text(
                word,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = amoledText(Color(0xFF1E293B)),
                modifier = Modifier.weight(0.4f)
            )
            // Arrow
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                null,
                modifier = Modifier.size(14.dp),
                tint = amoledText(Color(0xFFCBD5E1))
            )
            Spacer(Modifier.width(8.dp))
            // Meaning
            Text(
                meaning,
                fontSize = 13.sp,
                color = if (found) Color(0xFF475569) else amoledText(Color(0xFFDC2626)), modifier =  Modifier.weight(0.6f),
                fontWeight = if (found) FontWeight.Normal else FontWeight.Medium
            )
        }
    }
}
