package com.kreativekoala.lullabyhaven.bedtime

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kreativekoala.lullabyhaven.R
import java.util.Calendar

fun formatMinuteOfDay(c: Context, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minute / 60); set(Calendar.MINUTE, minute % 60)
    }
    return android.text.format.DateFormat.getTimeFormat(c).format(cal.time)
}

/** Turned on, but the app's notifications are blocked in phone settings: the reminder would never show, so say so. */
private fun warnIfBlocked(c: Context) {
    if (!BedtimeReminder.canPost(c)) com.kreativekoala.lullabyhaven.ui.TapFeedback.show(c, R.string.bedtime_notif_denied)
}

/** Shared state for the offer card and the settings card on Tonight, so turning it on in one shows in the other. */
class BedtimeUiState(c: Context) {
    private val prefs = BedtimePrefs(c)
    var enabled by mutableStateOf(prefs.enabled)
    var bedtime by mutableIntStateOf(prefs.bedtime)
    var offerVisible by mutableStateOf(BedtimeRules.shouldOffer(prefs.timerFinishedOnce, prefs.offerDone, prefs.enabled))

    fun refresh(c: Context) {
        val p = BedtimePrefs(c)
        enabled = p.enabled; bedtime = p.bedtime
        offerVisible = BedtimeRules.shouldOffer(p.timerFinishedOnce, p.offerDone, p.enabled)
    }
}

@Composable
fun rememberBedtimeUiState(): BedtimeUiState {
    val c = LocalContext.current
    return remember { BedtimeUiState(c) }
}

/** Offer shown once on Tonight after the first sleep timer that ran out: "Remind me" asks for the permission (Android 13+). */
@Composable
fun BedtimeOfferCard(state: BedtimeUiState, modifier: Modifier = Modifier) {
    val c = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        NotifEvents.permission(granted, "offer")
        if (granted) BedtimeReminder.setEnabled(c, true) else BedtimePrefs(c).offerDone = true
        if (!granted) com.kreativekoala.lullabyhaven.ui.TapFeedback.show(c, R.string.bedtime_notif_denied)
        state.refresh(c)
    }
    if (!state.offerVisible) return
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.notif_bedtime_offer_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.notif_bedtime_offer_body, formatMinuteOfDay(c, state.bedtime)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    if (BedtimeReminder.needsRuntimePermission(c)) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else { BedtimeReminder.setEnabled(c, true); warnIfBlocked(c); state.refresh(c) }
                }) { Text(stringResource(R.string.notif_offer_remind_me)) }
                TextButton(onClick = { BedtimePrefs(c).offerDone = true; state.refresh(c) }) {
                    Text(stringResource(R.string.notif_offer_not_now))
                }
            }
        }
    }
}

/** Tonight > Bedtime reminder: the switch and the bedtime (the app has no separate Settings screen). */
@Composable
fun BedtimeSettingsCard(state: BedtimeUiState, modifier: Modifier = Modifier) {
    val c = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        NotifEvents.permission(granted, "settings")
        if (granted) BedtimeReminder.setEnabled(c, true)
        // Denied (or denied for good, when the system no longer even asks): the switch stays off, so say why.
        else com.kreativekoala.lullabyhaven.ui.TapFeedback.show(c, R.string.bedtime_notif_denied)
        state.refresh(c)
    }
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = state.enabled, role = Role.Switch) { on ->
                        if (on && BedtimeReminder.needsRuntimePermission(c)) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else { BedtimeReminder.setEnabled(c, on); if (on) warnIfBlocked(c); state.refresh(c) }
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.notif_bedtime_setting), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Switch(checked = state.enabled, onCheckedChange = null)
            }
            if (state.enabled) {
                HorizontalDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) {
                            TimePickerDialog(c, { _, h, m ->
                                BedtimeReminder.setBedtime(c, h * 60 + m); state.refresh(c)
                            }, state.bedtime / 60, state.bedtime % 60, android.text.format.DateFormat.is24HourFormat(c)).show()
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.notif_bedtime_time), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(formatMinuteOfDay(c, state.bedtime), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
