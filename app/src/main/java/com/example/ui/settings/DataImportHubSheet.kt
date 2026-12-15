package com.example.ui.settings

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.export.LocalImportableFile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 3 kademeli guvenli Android dosya secici baslaticisi:
 * 1. OpenDocument (tum dosya turleri)
 * 2. GetContent (tum dosya turleri)
 * 3. StartActivityForResult -> Intent.createChooser(ACTION_GET_CONTENT + CATEGORY_OPENABLE, "Dosya seç")
 * Her adimdaki istisna Log.e("KimlikImport", ...) ile loglanir ve uc yol da basarisiz olursa
 * gercek istisna sinifi + mesaji dondurulur.
 */
object SafeFilePickerHelper {
    const val LOG_TAG = "KimlikImport"

    fun buildChooserIntent(title: String = "Dosya seç"): Intent {
        val getContent = Intent(Intent.ACTION_GET_CONTENT).apply {
            setType("*/*")
            addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(getContent, title)
    }

    fun launchThreeStepPicker(
        openDocumentLauncher: () -> Unit,
        getContentLauncher: () -> Unit,
        chooserLauncher: () -> Unit,
        sourceName: String
    ): String? {
        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        val err1 = runCatching { openDocumentLauncher() }.exceptionOrNull()
        if (err1 == null) return null
        Log.e(LOG_TAG, "[$sourceName] OpenDocument basarisiz: ${err1.javaClass.simpleName}: ${err1.message}", err1)

        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        val err2 = runCatching { getContentLauncher() }.exceptionOrNull()
        if (err2 == null) return null
        Log.e(LOG_TAG, "[$sourceName] GetContent basarisiz: ${err2.javaClass.simpleName}: ${err2.message}", err2)

        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        val err3 = runCatching { chooserLauncher() }.exceptionOrNull()
        if (err3 == null) return null
        Log.e(LOG_TAG, "[$sourceName] Chooser basarisiz: ${err3.javaClass.simpleName}: ${err3.message}", err3)

        val detail = err3.message?.takeIf { it.isNotBlank() }?.let { " - $it" }.orEmpty()
        return "Dosya seçici açılamadı: ${err3.javaClass.simpleName}$detail"
    }

    fun extractUriFromResult(data: Intent?): Uri? {
        if (data == null) return null
        return data.data ?: data.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataImportHubSheet(
    isBusy: Boolean,
    localFiles: List<LocalImportableFile>,
    pickerUnavailableReason: String?,
    mergeMode: com.example.domain.export.ImportMergeMode = com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING,
    onSelectMergeMode: (com.example.domain.export.ImportMergeMode) -> Unit = {},
    onPickSystemFile: () -> Unit,
    onImportRawText: (String) -> Unit,
    onImportLocalFile: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var pastedText by remember { mutableStateOf("") }
    var pasteHint by remember { mutableStateOf<String?>(null) }
    var pendingReplaceAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun runWithReplaceConfirmation(action: () -> Unit) {
        if (mergeMode == com.example.domain.export.ImportMergeMode.REPLACE_WITH_BACKUP) {
            pendingReplaceAction = action
        } else {
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arşiv / Cihaz Taşıma · Veri Yükle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "CSV, Excel veya JSON yedeğini dosyadan ya da metinden aktar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!pickerUnavailableReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = pickerUnavailableReason,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Aşağıdan CSV/JSON içeriğini yapıştırabilir veya Dosyalarım / WhatsApp içinden dosyaya dokunup \"Paylaş → Kimlik & İz\" diyerek doğrudan aktarabilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Islem Modu: Ekle vs Degistir (Asama 1: cogaltmasiz iceri aktarma)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "İçe Aktarma Modu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = mergeMode == com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING,
                            onClick = { onSelectMergeMode(com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("import_mode_add_btn")
                        ) {
                            Text("Ekle (Atla)", maxLines = 1)
                        }
                        SegmentedButton(
                            selected = mergeMode == com.example.domain.export.ImportMergeMode.REPLACE_WITH_BACKUP,
                            onClick = { onSelectMergeMode(com.example.domain.export.ImportMergeMode.REPLACE_WITH_BACKUP) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("import_mode_replace_btn")
                        ) {
                            Text("Değiştir (Yedekle)", maxLines = 1)
                        }
                    }
                    Text(
                        text = if (mergeMode == com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING) {
                            "Var olan (alışkanlık, tarih) kayıtları atlanır; yalnızca yeni kayıtlar eklenir."
                        } else {
                            "Önce otomatik telefon yedeği alınır, mevcut veriler sıfırlanır ve dosya yüklenir."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Cihazdan Dosya Sec
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "1. Telefon Dosyalarından Seç",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = ".csv, .xlsx (Excel) veya .json yedek dosyasını seç. Dosya seçici açılmazsa Dosyalarım/WhatsApp içinden \"Paylaş → Kimlik & İz\" seçeneğini de kullanabilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { runWithReplaceConfirmation(onPickSystemFile) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_hub_pick_device_file_btn")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Cihazdan Dosya Seç (.csv / .xlsx / .json)")
                    }
                }
            }

            // 2. Panodan / Metin Yapistirip Yukle (Dosya secicisiz 100% calisir)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. Panodan / Metin Yapıştır",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clipText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                                    ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (clipText.isNotBlank()) {
                                    pastedText = clipText
                                    pasteHint = "${clipText.length} karakter panodan yapıştırıldı."
                                } else {
                                    pasteHint = "Panoda yapıştırılacak metin bulunamadı."
                                }
                            },
                            modifier = Modifier.testTag("import_hub_paste_clipboard_btn")
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Panodan Yapıştır")
                        }
                    }

                    OutlinedTextField(
                        value = pastedText,
                        onValueChange = {
                            pastedText = it
                            pasteHint = null
                        },
                        placeholder = {
                            Text("CSV satırlarını veya JSON yedeğini buraya yapıştır...")
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_hub_paste_input")
                    )

                    pasteHint?.let { hint ->
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runWithReplaceConfirmation {
                                onImportRawText(pastedText)
                                onDismiss()
                            }
                        },
                        enabled = !isBusy && pastedText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_hub_submit_text_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Yapıştırılan Veriyi İçe Aktar")
                    }
                }
            }

            // 3. Uygulama Ici Kayitli Dosyalar
            if (localFiles.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "3. Uygulama İçi Kayıtlı Dosyalar (${localFiles.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val fmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR")) }
                        localFiles.take(8).forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isBusy) {
                                        runWithReplaceConfirmation {
                                            onImportLocalFile(item.file)
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.sourceLabel} · ${formatCompactSize(item.sizeBytes)} · ${fmt.format(Date(item.lastModified))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Yükle",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    pendingReplaceAction?.let { action ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingReplaceAction = null },
            title = { Text("Mevcut Veriler Değiştirilsin mi?") },
            text = {
                Text(
                    "Değiştir modunda önce otomatik yedek alınır, mevcut alışkanlık ve kayıtların temizlenir, ardından seçilen dosya yüklenir."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingReplaceAction = null
                        action()
                    },
                    modifier = Modifier.testTag("confirm_replace_import_btn")
                ) {
                    Text("Yedekle & Değiştir")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReplaceAction = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

private fun formatCompactSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes / 1024.0).toInt().coerceAtLeast(1)} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
