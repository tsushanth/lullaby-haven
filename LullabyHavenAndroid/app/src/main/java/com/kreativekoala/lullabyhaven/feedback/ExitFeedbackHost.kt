package com.kreativekoala.lullabyhaven.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.kreativekoala.usersignal.Answer
import com.kreativekoala.usersignal.FieldMode
import com.kreativekoala.usersignal.QuestionType

/**
 * Draws the pending exit / check-in question, if any: one question, an optional note, "Not now" and "Don't ask again".
 * Put it once at the root of the main Activity's content so it survives navigation (for example the sign-out after a
 * deleted account). Draws nothing when no question is pending.
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ExitFeedbackHost() {
    val handle by ExitFeedback.pending.collectAsState()
    val h = handle ?: return
    val config = remember { ExitFeedback.config() }
    // The app's current language (its own setting if it has one, else the phone's): question, answers and buttons follow it.
    val locale = ExitFeedbackText.uiLocale(LocalConfiguration.current.locales[0])
    val question = h.form.questions.firstOrNull { it.type == QuestionType.CHIPS } ?: return
    var chosen by remember(h) { mutableStateOf<String?>(null) }
    var note by remember(h) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { h.dismiss(); ExitFeedback.finished(h) },
        title = { Text(question.prompt.resolve(locale) ?: "") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.options.forEach { o ->
                        FilterChip(selected = chosen == o.id, onClick = { chosen = o.id }, label = { Text(config.optionLabel(o, locale)) })
                    }
                }
                if (h.form.note == FieldMode.OPTIONAL) {
                    OutlinedTextField(
                        value = note, onValueChange = { note = it.take(500) },
                        label = { Text(config.string(ExitFeedbackText.CARD_NOTE, locale).orEmpty()) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = chosen != null, onClick = {
                chosen?.let { h.answer(Answer(chips = listOf(it), note = note.trim().ifBlank { null })) }
                ExitFeedback.finished(h)
            }) { Text(config.string(ExitFeedbackText.CARD_SEND, locale).orEmpty()) }
        },
        dismissButton = {
            Column {
                TextButton(onClick = { h.dismiss(); ExitFeedback.finished(h) }) { Text(config.string(ExitFeedbackText.CARD_DISMISS, locale).orEmpty()) }
                TextButton(onClick = { h.dontAskAgain(); ExitFeedback.finished(h) }) { Text(config.string(ExitFeedbackText.CARD_NEVER, locale).orEmpty()) }
            }
        },
    )
}
