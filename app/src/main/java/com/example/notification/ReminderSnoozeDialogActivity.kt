package com.example.notification

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.KimlikIzApplication
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.KimlikIzTheme

/**
 * Bildirimdeki "Ertele" eylemine dokunuldugunda uygulamayi tam acmadan acilan kucuk diyalog aktivitesi.
 * 10 dk / 30 dk / 1 saat veya ozel dakika suresi ile aliskanlik bildirimini erteler.
 */
class ReminderSnoozeDialogActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)
        val habitTitle = intent.getStringExtra(NotificationHelper.EXTRA_HABIT_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: "Alışkanlık"

        if (habitId <= 0L) {
            finish()
            return
        }

        val app = application as? KimlikIzApplication
        val prefsFlow = app?.container?.preferencesStore?.preferencesFlow

        setContent {
            val prefs by (prefsFlow?.collectAsStateWithLifecycle(initialValue = UserPreferences())
                ?: remember { mutableStateOf(UserPreferences()) })

            KimlikIzTheme(
                themePreference = prefs.themePreference,
                colorPalette = if (prefs.advancedFeaturesEnabled) prefs.colorPalette else AppColorPalette.GLOBAL_SLATE,
                dynamicColor = prefs.advancedFeaturesEnabled && prefs.dynamicColorEnabled
            ) {
                SnoozeDialogContent(
                    habitTitle = habitTitle,
                    defaultMinutes = prefs.defaultSnoozeMinutes,
                    onSelectMinutes = { minutes ->
                        applySnooze(habitId = habitId, delayMinutes = minutes)
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    private fun applySnooze(habitId: Long, delayMinutes: Int) {
        val safeMinutes = delayMinutes.coerceIn(1, 360)
        NotificationHelper.cancelHabitReminderAndRepeat(this, habitId)
        ReminderScheduler(this).scheduleHabitSnooze(habitId = habitId, delayMinutes = safeMinutes)
        Toast.makeText(this, "$safeMinutes dakika ertelendi", Toast.LENGTH_SHORT).show()
        finish()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SnoozeDialogContent(
    habitTitle: String,
    defaultMinutes: Int,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showCustomInput by remember { mutableStateOf(false) }
    var customMinutesText by remember(defaultMinutes) { mutableStateOf(defaultMinutes.toString()) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("snooze_dialog_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Snooze,
                    contentDescription = "Ertele",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hatırlatmayı ertele",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = habitTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(10 to "10 dk", 30 to "30 dk", 60 to "1 saat").forEach { (mins, label) ->
                    val isDefault = mins == defaultMinutes
                    if (isDefault) {
                        Button(
                            onClick = { onSelectMinutes(mins) },
                            modifier = Modifier.testTag("snooze_option_${mins}m")
                        ) {
                            Text(label)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { onSelectMinutes(mins) },
                            modifier = Modifier.testTag("snooze_option_${mins}m")
                        ) {
                            Text(label)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showCustomInput = !showCustomInput },
                    modifier = Modifier.testTag("snooze_option_custom")
                ) {
                    Text("Özel süre")
                }
            }

            if (showCustomInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { raw ->
                            customMinutesText = raw.filter { it.isDigit() }.take(3)
                        },
                        label = { Text("Dakika") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snooze_custom_minutes_input")
                    )
                    Button(
                        onClick = {
                            val parsed = customMinutesText.toIntOrNull()?.coerceIn(1, 360) ?: defaultMinutes
                            onSelectMinutes(parsed)
                        },
                        enabled = (customMinutesText.toIntOrNull() ?: 0) >= 1,
                        modifier = Modifier.testTag("snooze_custom_confirm_btn")
                    ) {
                        Text("Ertele")
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("snooze_dialog_cancel_btn")
                ) {
                    Text("Vazgeç")
                }
            }
        }
    }
}
