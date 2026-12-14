package com.example.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.notification.NotificationHelper
import com.example.ui.components.HabitIconBadge
import com.example.ui.security.BiometricAuthHelper
import com.example.ui.security.ChangePasswordDialog
import com.example.ui.security.CreateLoginAccountDialog
import com.example.ui.security.DisableLoginVerifyDialog

/**
 * 17:30 Alan Degisimi & 22:30 Dijital Kapanis Akilli Gecis Bildirimleri Karti.
 */
@Composable
fun TransitionRemindersCard(
    enabled1730: Boolean,
    enabled2230: Boolean,
    onToggle1730: (Boolean) -> Unit,
    onToggle2230: (Boolean) -> Unit,
    onPermissionDeniedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingAction?.invoke()
        } else {
            onPermissionDeniedMessage("Bildirim izni verilmedi. Ayarlardan bildirim iznini açabilirsin.")
        }
        pendingAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Akıllı Geçiş Bildirimleri",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Akşam dopamin çakılmasını önlemek ve gece ekran kapanışını kilitlemek için doğrudan Protokol ekranını açan günlük geçiş uyarıları.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 17:30 Alan Degisimi
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text("17:30 • Alan Değişimi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Ekranı bırak, hareket/spor bloğuna geç.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled1730,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            runWithNotificationPermission { onToggle1730(true) }
                        } else {
                            onToggle1730(false)
                        }
                    },
                    modifier = Modifier.testTag("settings_transition_1730_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // 22:30 Dijital Kapanis & Ayna
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text("22:30 • Dijital Kapanış & Ayna", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "23:00 uyku çapası ve akşam hesap verebilirlik aynası.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled2230,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            runWithNotificationPermission { onToggle2230(true) }
                        } else {
                            onToggle2230(false)
                        }
                    },
                    modifier = Modifier.testTag("settings_transition_2230_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        runWithNotificationPermission {
                            NotificationHelper.showTransitionReminder(context, isEveningExit = true)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_1730_btn")
                ) {
                    Text("17:30 Test")
                }
                OutlinedButton(
                    onClick = {
                        runWithNotificationPermission {
                            NotificationHelper.showTransitionReminder(context, isEveningExit = false)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_2230_btn")
                ) {
                    Text("22:30 Test")
                }
            }
        }
    }
}

/**
 * Hesap & Oturum (Kalici Cevrimdisi Giris) + Ekran Gizliligi Karti.
 * Kullanici giris yaptiktan sonra acikca "Cikis Yap" demedikce oturum kapanmaz.
 */
@Composable
fun AccountAndPrivacySection(
    loginEnabled: Boolean,
    loginUsername: String,
    loginPasswordHash: String,
    screenPrivacyEnabled: Boolean,
    onCreateLoginAccount: (username: String, password: String) -> Unit,
    onLogout: () -> Unit,
    onChangePassword: (newPassword: String) -> Unit,
    onDisableLoginAccount: () -> Unit,
    onToggleScreenPrivacy: (Boolean) -> Unit,
    biometricUnlockEnabled: Boolean = false,
    onToggleBiometricUnlock: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricAuthHelper.canAuthenticate(context) }
    val biometricStatusDesc = remember(context) { BiometricAuthHelper.statusDescription(context) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDisableVerifyDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Kalici Yerel Giris / Oturum Karti
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hesap & Oturum Girişi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "APK için %100 çevrimdışı, ekstra kontrolsüz kalıcı oturum",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!loginEnabled) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Giriş hesabı henüz oluşturulmadı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Kullanıcı adı ve şifre oluşturduğunda oturumun otomatik açılır. Sen Ayarlar'dan \"Çıkış Yap\" demediğin sürece uygulama bir daha şifre veya ek doğrulama sormaz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_create_login_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Giriş Hesabı Oluştur")
                    }
                } else {
                    // Aktif Oturum Karti
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = loginUsername.trim().firstOrNull()?.uppercase() ?: "K",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${loginUsername.trim()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Oturum Açık • Çıkış yapmadıkça açık kalır",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showLogoutConfirmDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_logout_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Çıkış Yap")
                        }

                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_change_password_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Şifre Değiştir")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = if (biometricAvailable) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Parmak İzi / Yüz ile Hızlı Giriş",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = biometricStatusDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = biometricUnlockEnabled && biometricAvailable,
                            enabled = biometricAvailable,
                            onCheckedChange = onToggleBiometricUnlock,
                            modifier = Modifier.testTag("settings_biometric_switch")
                        )
                    }

                    TextButton(
                        onClick = { showDisableVerifyDialog = true },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("settings_disable_login_btn")
                    ) {
                        Text(
                            text = "Giriş Korumasını Kaldır",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Ekran Gizliligi Karti (FLAG_SECURE)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Ekran Gizliliği",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ekran Görüntüsünü Engelle", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Hassas düşünce kayıtlarını ekran görüntüsü ve son uygulamalar önizlemesinden gizler.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = screenPrivacyEnabled,
                        onCheckedChange = onToggleScreenPrivacy,
                        modifier = Modifier.testTag("settings_flag_secure_switch")
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateLoginAccountDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { user, pass ->
                showCreateDialog = false
                onCreateLoginAccount(user, pass)
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            savedUsername = loginUsername,
            savedPasswordHash = loginPasswordHash,
            onDismiss = { showChangePasswordDialog = false },
            onPasswordChanged = { newPass ->
                showChangePasswordDialog = false
                onChangePassword(newPass)
            }
        )
    }

    if (showDisableVerifyDialog) {
        DisableLoginVerifyDialog(
            savedUsername = loginUsername,
            savedPasswordHash = loginPasswordHash,
            onDismiss = { showDisableVerifyDialog = false },
            onConfirmedDisable = {
                showDisableVerifyDialog = false
                onDisableLoginAccount()
            }
        )
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            title = { Text("Oturumdan Çıkılsın mı?") },
            text = {
                Text(
                    "Çıkış yaptığında uygulama giriş ekranına döner. Tekrar kullanıcı adı ve şifrenle giriş yapabilirsin."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        onLogout()
                    },
                    modifier = Modifier.testTag("confirm_logout_btn")
                ) {
                    Text("Çıkış Yap")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

/**
 * Kisisel Manifesto ("Neden Basladim?") Karti:
 * Kullanicinin kendi kimlik sozunu yazip duzenleyebildigi, durtu ve zor anlarda one cikan kisisel pusula.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalManifestoCard(
    manifestoText: String,
    onSaveManifesto: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember(manifestoText) { mutableStateOf(manifestoText) }
    val hasChanges = draft.trim() != manifestoText.trim()
    val inspirations = remember {
        listOf(
            "Ben sözünü tutan, zihni berrak ve özgür biriyim.",
            "Kısa vadeli dürtülere değil, inşa ettiğim kimliğe oy veriyorum.",
            "Her temiz gün, gelecekteki kendime bıraktığım en güçlü iz."
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_manifesto_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kişisel Manifesto · Neden Başladım?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Dürtü ve zorlanma anlarında nefes ekranında karşına çıkacak kişisel sözün.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 400) draft = it },
                placeholder = {
                    Text("Örn: Sigarasız, enerjik ve kendi hayatının kontrolünde olan biriyim...")
                },
                minLines = 3,
                maxLines = 5,
                supportingText = {
                    Text("${draft.length} / 400")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_manifesto_input")
            )

            if (draft.isBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    inspirations.forEachIndexed { idx, sample ->
                        AssistChip(
                            onClick = { draft = sample },
                            label = {
                                Text(
                                    text = sample,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("settings_manifesto_sample_$idx")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (manifestoText.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            draft = ""
                            onSaveManifesto("")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("settings_manifesto_clear_btn")
                    ) {
                        Text("Temizle")
                    }
                }
                Button(
                    onClick = { onSaveManifesto(draft.trim()) },
                    enabled = hasChanges,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_manifesto_save_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (manifestoText.isBlank()) "Manifestomu Kaydet" else "Güncelle")
                }
            }
        }
    }
}

/**
 * Arsivlenen Aliskanliklar & Tek Dokunusla Geri Alma Karti.
 */
@Composable
fun ArchivedHabitsCard(
    archivedHabits: List<HabitEntity>,
    onRestoreHabit: (HabitEntity) -> Unit,
    onDeleteHabitPermanently: (HabitEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingDeleteHabit by remember { mutableStateOf<HabitEntity?>(null) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Arşivlenen Alışkanlıklar (${archivedHabits.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (archivedHabits.isEmpty()) {
                Text(
                    text = "Arşivlenmiş alışkanlığın yok. Bir alışkanlığı kaldırdığında geçmiş kimlik oyların silinmez ve buradan tek dokunuşla geri alabilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Geri aktif ettiğinde geçmiş tüm tiklerin ve kimlik oyların eksiksiz korunur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                archivedHabits.forEach { habit ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HabitIconBadge(
                                iconKey = habit.iconKey,
                                habitTitle = habit.title,
                                habitType = habit.type,
                                isCompleted = false,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (habit.type == HabitType.BAD) {
                                        "Bırakma / Koruma Alışkanlığı"
                                    } else {
                                        "İnşa Alışkanlığı"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { onRestoreHabit(habit) },
                                modifier = Modifier.testTag("restore_archived_habit_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Geri Aktif Et",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Geri Al")
                            }
                            androidx.compose.material3.IconButton(
                                onClick = { pendingDeleteHabit = habit },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("settings_delete_archived_habit_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Kalıcı olarak sil",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteHabit?.let { target ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDeleteHabit = null },
            title = { Text("Kalıcı Olarak Silinsin mi?") },
            text = {
                Text("\"${target.title}\" ve tüm geçmiş kayıtları kalıcı olarak silinir. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteHabit = null
                        onDeleteHabitPermanently(target)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("settings_confirm_delete_archived_habit")
                ) {
                    Text("Kalıcı Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteHabit = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}
