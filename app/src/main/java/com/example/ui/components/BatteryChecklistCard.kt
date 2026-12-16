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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.diagnostics.findActivity
import com.example.notification.NotificationHelper
import com.example.ui.security.AppLockTimeoutPolicy

private const val PERMISSION_PREFS_NAME = "kimlik_iz_permission_prefs"
private const val KEY_NOTIF_PERMISSION_ASKED = "notif_permission_asked_once"

/**
 * Sistem ayarlari Intent olusturuculari.
 * Activity baglamindan StartActivityForResult ile acilacagi icin FLAG_ACTIVITY_NEW_TASK EKLENMEZ;
 * boylece Samsung/Android 14+ cihazlarda geri donuste kullanici ana ekrana dusmez.
 */
object SystemSettingsIntents {

    fun buildNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            buildAppDetailsSettingsIntent(context)
        }
    }

    fun buildExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            buildAppDetailsSettingsIntent(context)
        }
    }

    fun buildBatteryOptimizationIntent(context: Context): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun buildBatteryOptimizationFallbackIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }

    fun buildAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun hasRequestedNotificationPermissionBefore(context: Context): Boolean {
        return context.getSharedPreferences(PERMISSION_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIF_PERMISSION_ASKED, false)
    }

    fun markNotificationPermissionRequested(context: Context) {
        context.getSharedPreferences(PERMISSION_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIF_PERMISSION_ASKED, true)
            .apply()
    }

    /**
     * Kullanici izni daha once iki kez reddettiyse Android sistem diyalogu acilmaz:
     * (izin yok && daha once istendi && shouldShowRequestPermissionRationale == false).
     */
    fun isNotificationPermissionPermanentlyDenied(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (NotificationHelper.hasNotificationPermission(context)) return false
        if (!hasRequestedNotificationPermissionBefore(context)) return false
        val activity = context.findActivity() ?: return false
        return !ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }
}

/**
 * Ekran seviyesinde (LazyColumn disinda) tek bir POST_NOTIFICATIONS ve StartActivityForResult
 * launcher'i yoneten kararli denetleyici. Liste kaydirilsa bile izin sonucu kaybolmaz.
 */
@Stable
class PermissionAndSettingsController(
    val refreshTick: Int,
    private val launchPermissionFlow: (onGranted: (() -> Unit)?) -> Unit,
    private val launchSettingsFlow: (primary: Intent, fallback: Intent?) -> Unit
) {
    fun requestNotificationPermission(onGranted: (() -> Unit)? = null) {
        launchPermissionFlow(onGranted)
    }

    fun openSettings(primary: Intent, fallback: Intent? = null) {
        launchSettingsFlow(primary, fallback)
    }
}

@Composable
fun rememberPermissionAndSettingsController(
    onMessage: (String) -> Unit
): PermissionAndSettingsController {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var pendingGrantedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshTick++
    }

    val launchSettings: (Intent, Intent?) -> Unit = { primary, fallback ->
        AppLockTimeoutPolicy.markExternalFlowLaunching()
        val primaryLaunched = runCatching {
            settingsLauncher.launch(primary)
        }.isSuccess
        if (!primaryLaunched && fallback != null) {
            AppLockTimeoutPolicy.markExternalFlowLaunching()
            val fallbackLaunched = runCatching {
                settingsLauncher.launch(fallback)
            }.isSuccess
            if (!fallbackLaunched) {
                onMessage("Sistem ayar ekranı açılamadı. Telefon Ayarları > Uygulamalar > Kimlik & İz yolunu kullanabilirsin.")
            }
        } else if (!primaryLaunched) {
            onMessage("Sistem ayar ekranı açılamadı. Telefon Ayarları > Uygulamalar > Kimlik & İz yolunu kullanabilirsin.")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshTick++
        val action = pendingGrantedAction
        pendingGrantedAction = null
        if (granted) {
            action?.invoke()
        } else {
            val activity = context.findActivity()
            val canAskAgain = activity != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (!canAskAgain) {
                onMessage("Bildirim izni kapalı. 'Ayarlara Git' ile sistem bildirim ayarından açabilirsin.")
            } else {
                onMessage("Bildirim izni verilmedi. İstediğin zaman tekrar açabilirsin.")
            }
        }
    }

    val requestNotificationPermission: ((() -> Unit)?) -> Unit = { onGranted ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            NotificationHelper.hasNotificationPermission(context)
        ) {
            onGranted?.invoke()
        } else if (SystemSettingsIntents.isNotificationPermissionPermanentlyDenied(context)) {
            onMessage("Bildirim izni sistemde kapalı. Açılan ekrandan Kimlik & İz bildirimlerini açabilirsin.")
            launchSettings(
                SystemSettingsIntents.buildNotificationSettingsIntent(context),
                SystemSettingsIntents.buildAppDetailsSettingsIntent(context)
            )
        } else {
            pendingGrantedAction = onGranted
            SystemSettingsIntents.markNotificationPermissionRequested(context)
            AppLockTimeoutPolicy.markExternalFlowLaunching()
            val launched = runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.isSuccess
            if (!launched) {
                pendingGrantedAction = null
                launchSettings(
                    SystemSettingsIntents.buildNotificationSettingsIntent(context),
                    SystemSettingsIntents.buildAppDetailsSettingsIntent(context)
                )
            }
        }
    }

    return remember(refreshTick) {
        PermissionAndSettingsController(
            refreshTick = refreshTick,
            launchPermissionFlow = requestNotificationPermission,
            launchSettingsFlow = launchSettings
        )
    }
}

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
 *
 * Launcher'lar ekran seviyesinden (PermissionAndSettingsController) geçirilir; boylece LazyColumn
 * kaydirilsa bile izin sonucu kaybolmaz ve ayar ekranlari FLAG_ACTIVITY_NEW_TASK olmadan ayni
 * gorev icinde acilir.
 */
@Composable
fun BatteryChecklistCard(
    controller: PermissionAndSettingsController? = null,
    onFeedbackMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    val activeController = controller ?: rememberPermissionAndSettingsController(onMessage = onFeedbackMessage)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val status = remember(resumeTick, activeController.refreshTick) { inspectSystemStatus(context) }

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
                statusTestTag = "checklist_notification_status",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.notificationsGranted) {
                        activeController.requestNotificationPermission(onGranted = null)
                    } else {
                        activeController.openSettings(
                            primary = SystemSettingsIntents.buildNotificationSettingsIntent(context),
                            fallback = SystemSettingsIntents.buildAppDetailsSettingsIntent(context)
                        )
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
                statusTestTag = "checklist_exact_alarm_status",
                onAction = {
                    activeController.openSettings(
                        primary = SystemSettingsIntents.buildExactAlarmSettingsIntent(context),
                        fallback = SystemSettingsIntents.buildAppDetailsSettingsIntent(context)
                    )
                }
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
                statusTestTag = "checklist_battery_status",
                onAction = {
                    activeController.openSettings(
                        primary = SystemSettingsIntents.buildBatteryOptimizationIntent(context),
                        fallback = SystemSettingsIntents.buildBatteryOptimizationFallbackIntent()
                    )
                }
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
                        onClick = {
                            activeController.openSettings(
                                primary = SystemSettingsIntents.buildAppDetailsSettingsIntent(context),
                                fallback = null
                            )
                        },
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
    statusTestTag: String,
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
                    modifier = Modifier
                        .size(20.dp)
                        .testTag(statusTestTag)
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
