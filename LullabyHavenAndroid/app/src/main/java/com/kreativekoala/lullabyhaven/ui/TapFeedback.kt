package com.kreativekoala.lullabyhaven.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow

/**
 * One place for "a tap must always answer": a short message when what the person tapped could not happen,
 * and a safe way to open another app (email) that reports false instead of crashing when there is none.
 */
object TapFeedback {
    fun show(context: Context, @StringRes message: Int, vararg args: Any) {
        Toast.makeText(context, context.getString(message, *args), Toast.LENGTH_LONG).show()
    }

    /** Starts [intent]; false when no app on the phone can open it. */
    fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

/** Shows each message (a string resource id) from [notices] while this screen is on. */
@Composable
fun ShowNotices(notices: Flow<Int>) {
    val context = LocalContext.current
    LaunchedEffect(notices) { notices.collect { TapFeedback.show(context, it) } }
}
