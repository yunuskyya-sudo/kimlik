package com.example.ui.components

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.notification.NotificationHelper

private data class SystemPermissionStatus(
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val manufacturerName: String
)

private fun inspectSystemStatus(context: Context): SystemPermissionStatus {
    val notifOk = NotificationHelper.hasNotificationPermission(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else {
        true
    }
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryOk = powerManager.isIgnoringBatteryOptimizations(context.packageName)
    return SystemPermissionStatus(
        notificationsGranted = notifOk,
        exactAlarmGranted = exactOk,
        batteryUnrestricted = batteryOk,
        manufacturerName = Build.MANUFACTURER.orEmpty()
    )
}

/**
 * Pil Optimizasyonu ve Bildirim Kontrol Listesi (Onboarding ve Ayarlar'da ortak kullanilir).
 * Her maddede canli ✓ / ✗ durum gostergesi ve "Ayarlara Git" / "Izin Ver" butonu yer alir.
 */
@Composable
fun BatteryChecklistCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val status = remember(refreshTick) { inspectSystemStatus(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        refreshTick++
    }

    val oemTip = remember(status.manufacturerName) {
        val m = status.manufacturerName.lowercase()
        when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                "Xiaomi / MIUI: Uygulama Bilgileri → Otomatik Başlatma'yı açın ve Pil Tasarrufu'nu 'Kısıtlama yok' yapın."
            m.contains("samsung") ->
                "Samsung: Pil → Arka Plan Kullanım Sınırları → 'Hiçbir zaman uyutulmayan uygulamalar' listesine ekleyin."
            m.contains("huawei") || m.contains("honor") ->
                "Huawei / Honor: Uygulama Başlatma → Kimlik & İz için 'Otomatik yönet'i kapatıp arka planda çalışmaya izin verin."
            else ->
                "Üretici Pil Kısıtı (Xiaomi, Samsung, Huawei vb.): Uygulama ayarlarında arka plan kısıtlamasını 'Kısıtlanmamış' olarak seçin."
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ChecklistRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Bildirim İzni (Android 13+)",
                description = "Alışkanlık ve farkındalık hatırlatmalarının görünmesi için gereklidir.",
                isReady = status.notificationsGranted,
                buttonLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.notificationsGranted) {
                    stringResource(R.string.onboarding_request_permission)
                } else {
                    stringResource(R.string.onboarding_go_settings)
                },
                testTag = "checklist_notification_btn",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.notificationsGranted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationSettings(context)
                    }
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            ChecklistRow(
                icon = Icons.Rounded.Schedule,
                title = "Tam Zamanlı Alarm İzni (Android 12+)",
                description = "Hatırlatıcıların seçtiğin dakikada gecikmeden çalmasını sağlar.",
                isReady = status.exactAlarmGranted,
                buttonLabel = stringResource(R.string.onboarding_go_settings),
                testTag = "checklist_exact_alarm_btn",
                onAction = { openExactAlarmSettings(context) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            ChecklistRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Pil Optimizasyonu Muafiyeti",
                description = "Telefon uyku modundayken bildirimlerin sistem tarafından ertelenmesini önler.",
                isReady = status.batteryUnrestricted,
                buttonLabel = stringResource(R.string.onboarding_go_settings),
                testTag = "checklist_battery_btn",
                onAction = { openBatteryOptimizationSettings(context) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = "Üretici rehberi",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Üretici Bazlı Rehber",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = oemTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { openAppDetailsSettings(context) },
                        modifier = Modifier.testTag("checklist_oem_settings_btn")
                    ) {
                        Text(text = "Uygulama Ayarlarını Aç")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    icon: ImageVector,
    title: String,
    description: String,
    isReady: Boolean,
    buttonLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = if (isReady) "Etkin" else "Ayar gerekli",
                    tint = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isReady) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.testTag(testTag)
                ) {
                    Text(text = buttonLabel)
                }
            }
        }
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun openExactAlarmSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val started = runCatching { context.startActivity(directIntent) }.isSuccess
    if (!started) {
        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}

private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
