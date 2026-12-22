package com.example.ui.settings

import com.example.domain.backup.BackupUpdateApplier
import androidx.compose.runtime.produceState
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.backup.LocalBackupInfo
import com.example.domain.backup.LocalPhoneBackupManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhoneBackupCard(
    autoBackupEnabled: Boolean,
    lastBackupAtMillis: Long,
    localBackups: List<LocalBackupInfo>,
    isBusy: Boolean,
    onToggleAutoBackup: (Boolean) -> Unit,
    onCreateLocalBackupNow: () -> Unit,
    onExportToUri: (Uri) -> Unit,
    onRestoreFromUri: (Uri) -> Unit,
    onRestoreFromLocal: (LocalBackupInfo) -> Unit,
    onDeleteLocal: (LocalBackupInfo) -> Unit,
    onShareError: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingRestoreLocal by remember { mutableStateOf<LocalBackupInfo?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDeleteLocal by remember { mutableStateOf<LocalBackupInfo?>(null) }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportToUri(uri)
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    val openDocumentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    val openDocumentChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = SafeFilePickerHelper.extractUriFromResult(result.data)
        if (uri != null) pendingRestoreUri = uri
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Telefon Yedekleme & Geri Yükleme",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (lastBackupAtMillis > 0L) {
                            "Son yedek: ${formatBackupDate(lastBackupAtMillis)} • ${localBackups.size} yerel yedek"
                        } else {
                            "Tüm verilerin %100 telefonunda şifresiz/çevrimdışı JSON olarak yedeklenir"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lastBackupAtMillis > 0L) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                }
            }

            // Otomatik Gunluk Telefon Yedegi
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Otomatik Günlük Telefon Yedeği",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Her gece 03:00'te şarjdayken yerel JSON yedeği alır (son 7 yedek tutulur).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = autoBackupEnabled,
                        onCheckedChange = onToggleAutoBackup,
                        modifier = Modifier.testTag("settings_auto_backup_switch")
                    )
                }
            }

            // Manuel Yedekleme Aksiyonlari
            Button(
                onClick = onCreateLocalBackupNow,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_backup_now_btn")
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Şimdi Telefona Yedekle")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val saveErr = runCatching {
                            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
                            saveDocumentLauncher.launch(LocalPhoneBackupManager.suggestedFileName())
                        }.exceptionOrNull()
                        if (saveErr != null) {
                            android.util.Log.e(
                                SafeFilePickerHelper.LOG_TAG,
                                "[BackupAndDataSection] CreateDocument basarisiz: ${saveErr.javaClass.simpleName}: ${saveErr.message}",
                                saveErr
                            )
                            val detail = saveErr.message?.takeIf { it.isNotBlank() }?.let { " - $it" }.orEmpty()
                            onShareError("Dosya kaydetme penceresi açılamadı: ${saveErr.javaClass.simpleName}$detail")
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_backup_save_downloads_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dosyaya Kaydet")
                }

                OutlinedButton(
                    onClick = {
                        val errorMsg = SafeFilePickerHelper.launchThreeStepPicker(
                            openDocumentLauncher = { openDocumentLauncher.launch(arrayOf("*/*")) },
                            getContentLauncher = { openDocumentFallbackLauncher.launch("*/*") },
                            chooserLauncher = {
                                openDocumentChooserLauncher.launch(SafeFilePickerHelper.buildChooserIntent("Dosya seç"))
                            },
                            sourceName = "BackupAndDataSection"
                        )
                        if (errorMsg != null) {
                            onShareError(errorMsg)
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_backup_restore_file_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dosyadan Yükle")
                }
            }

            // Telefondaki Kayitli Yedekler Listesi
            if (localBackups.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Telefondaki Yedeklerim (${localBackups.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    localBackups.take(7).forEach { backup ->
                        LocalBackupRow(
                            info = backup,
                            enabled = !isBusy,
                            onRestore = { pendingRestoreLocal = backup },
                            onShare = {
                                LocalPhoneBackupManager.shareLocalBackupFile(context, backup.absolutePath)
                                    .onFailure { onShareError("Yedek paylaşılamadı.") }
                            },
                            onDelete = { pendingDeleteLocal = backup }
                        )
                    }
                }
            }
        }
    }

    pendingRestoreLocal?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestoreLocal = null },
            title = { Text("Yedekten Geri Yüklensin mi?") },
            text = {
                Text(
                    "${formatBackupDate(backup.createdAtMillis)} tarihli yedek (${backup.habitCount} alışkanlık, " +
                        "${backup.awarenessCount} farkındalık) geri yüklenecek. Mevcut veriler bu yedekteki kayıtlarla değiştirilir."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreFromLocal(backup)
                        pendingRestoreLocal = null
                    },
                    modifier = Modifier.testTag("confirm_restore_local_backup_btn")
                ) {
                    Text("Geri Yükle")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreLocal = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        val context = LocalContext.current
        val isUpdate by produceState<Boolean?>(initialValue = null, uri) {
            value = BackupUpdateApplier.isUpdateFile(context, uri)
        }
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(if (isUpdate == true) "Güncelleme uygulansın mı?" else "Seçilen Dosyadan Geri Yüklensin mi?") },
            text = {
                Text(
                    if (isUpdate == true) {
                        "Yalnızca dosyadaki renk, simge ve kayıt düzeltmeleri uygulanır. Hatırlatmaların, notların ve hedeflerin aynen kalır. Önce otomatik yedek alınır."
                    } else "Seçtiğin telefon yedek dosyasındaki tüm kimlikler, alışkanlıklar, farkındalık kayıtları ve görünüm ayarları geri yüklenecek."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreFromUri(uri)
                        pendingRestoreUri = null
                    },
                    enabled = isUpdate != null,
                    modifier = Modifier.testTag("confirm_restore_uri_backup_btn")
                ) {
                    Text(if (isUpdate == true) "Güncelle" else "Geri Yükle")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    pendingDeleteLocal?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLocal = null },
            title = { Text("Yerel Yedeği Sil") },
            text = {
                Text("${formatBackupDate(backup.createdAtMillis)} tarihli yedek dosyası telefonundan silinsin mi?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLocal(backup)
                        pendingDeleteLocal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLocal = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun LocalBackupRow(
    info: LocalBackupInfo,
    enabled: Boolean,
    onRestore: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${formatBackupDate(info.createdAtMillis)} • ${if (info.isAutomatic) "Otomatik" else "Manuel"}",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "${info.habitCount} alışkanlık • ${info.awarenessCount} farkındalık • ${formatSizeKb(info.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRestore,
                enabled = enabled,
                modifier = Modifier.testTag("restore_backup_${info.fileName}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = "Geri Yükle",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onShare,
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Paylaş",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun SampleDataManagementCard(
    onLoadSampleData: () -> Unit,
    onRemoveSampleData: () -> Unit,
    onClearAllData: () -> Unit
) {
    var showRemoveSampleDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Örnek Veriler & Temiz Başlangıç",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Uygulamayı hızlıca denemek için örnek veri ekleyebilir veya tüm verileri temizleyip sıfırdan başlayabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onLoadSampleData,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_load_sample_data_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Örnekleri Yükle")
                }

                OutlinedButton(
                    onClick = { showRemoveSampleDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_remove_sample_data_btn")
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Örnekleri Kaldır")
                }
            }

            TextButton(
                onClick = { showClearAllDialog = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("settings_clear_all_data_btn")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tüm Verileri Sıfırla (Temiz Sayfa)")
            }
        }
    }

    if (showRemoveSampleDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveSampleDialog = false },
            title = { Text("Örnek Veriler Kaldırılsın mı?") },
            text = {
                Text(
                    "Yalnızca uygulama tarafından eklenen 4 örnek alışkanlık, örnek farkındalık notları ve boşta kalan örnek kimlikler silinecek. Kendi oluşturduğun tüm alışkanlık ve notların güvenle korunur."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveSampleData()
                        showRemoveSampleDialog = false
                    },
                    modifier = Modifier.testTag("confirm_remove_sample_data_btn")
                ) {
                    Text("Örnekleri Kaldır")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveSampleDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Tüm Verileri Sıfırla") },
            text = {
                Text(
                    "Tüm kimliklerin, alışkanlıkların, zincirlerin ve farkındalık kayıtların kalıcı olarak temizlenecek. İstersen önce yukarıdan bir telefon yedeği alabilirsin."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_all_data_btn")
                ) {
                    Text("Evet, Temizle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

private fun formatBackupDate(millis: Long): String {
    return SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(millis))
}

private fun formatSizeKb(bytes: Long): String {
    val kb = (bytes / 1024.0).coerceAtLeast(0.1)
    return String.format(Locale.forLanguageTag("tr-TR"), "%.1f KB", kb)
}
