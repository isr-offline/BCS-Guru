package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.UserQuestionNoteStore
import isr.offlineproject.bcsguru.ui.components.CopyExplanationButton
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.ui.components.SpeakButton
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledDivider
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

/**
 * Renders the user's own saved note (custom explanation) for a question, if
 * one exists in [UserQuestionNoteStore]. The note is user data — it never
 * replaces the question's database explanation, it is shown in addition to it.
 *
 * [version] is a refresh counter: callers bump it after saving a new note so
 * the card re-reads the store and appears immediately.
 */
@Composable
fun SavedQuestionNote(
    questionId: String?,
    modifier: Modifier = Modifier,
    version: Int = 0
) {
    if (questionId.isNullOrBlank()) return
    val context = LocalContext.current
    var note by remember(questionId, version) {
        mutableStateOf(UserQuestionNoteStore.get(context, questionId))
    }
    val text = note
    if (text.isNullOrBlank()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = amoledSurface(Color(0xFFFDF4FF)),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            amoledAccent(Color(0xFFD8B4FE))
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.StickyNote2,
                    contentDescription = null,
                    tint = amoledAccent(Color(0xFF9333EA)),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "আপনার সংরক্ষিত ব্যাখ্যা",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = amoledText(Color(0xFF6B21A8)),
                    modifier = Modifier.weight(1f)
                )
                // Copy keeps the note's exact formatting — not a plain-text dump.
                CopyExplanationButton(
                    text = text,
                    label = "সংরক্ষিত ব্যাখ্যা",
                    iconSize = 16.dp,
                    tint = Color(0xFF9CA3AF)
                )
                SpeakButton(
                    text = text,
                    label = "সংরক্ষিত ব্যাখ্যা",
                    iconSize = 16.dp,
                    tint = Color(0xFF9CA3AF)
                )
                IconButton(
                    onClick = {
                        UserQuestionNoteStore.remove(context, questionId)
                        note = null
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "সংরক্ষিত ব্যাখ্যা মুছুন",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(
                color = amoledDivider(Color(0xFFE9D5FF)),
                thickness = 0.5.dp
            )
            Spacer(Modifier.height(6.dp))
            MathTextRenderer(
                text = text,
                textStyle = MaterialTheme.typography.bodyMedium,
                color = amoledText(Color(0xFF581C87))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "ওয়েব ব্রাউজার থেকে সংরক্ষিত · শুধু এই প্রশ্নের জন্য",
                fontSize = 10.5.sp,
                color = amoledText(Color(0xFFA78BFA))
            )
        }
    }
}
