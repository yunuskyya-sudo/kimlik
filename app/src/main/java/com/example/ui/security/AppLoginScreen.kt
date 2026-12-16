package com.example.ui.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferencesStore

/**
 * Asama 3: Istege bagli uygulama kilidi ekrani.
 * - Yeni kurulumlarda gosterilmez (yalnizca Ayarlar > Gizlilik'ten acildiginda veya eski kullanicida kilit varsa).
 * - Kullanici adi alani olmadan 4-6 haneli PIN ve/veya Biyometrik kilit destekler.
 * - Eski sifre ile gelen kullanicilar icin yalnizca migration uyumlulugu olarak kullanici adi/sifre modu calisir.
 */
@Composable
fun AppLoginScreen(
    savedUsername: String,
    savedPasswordHash: String,
    lockPinHash: String = "",
    isLegacyPasswordLock: Boolean = false,
    onLoginSuccess: () -> Unit,
    onCreateAccountAndLogin: (username: String, password: String) -> Unit = { _, _ -> },
    biometricUnlockEnabled: Boolean = false,
    biometricAvailable: Boolean = false,
    biometricErrorMessage: String? = null,
    onRequestBiometricUnlock: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPinMode = lockPinHash.isNotBlank()
    val isLegacyMode = !isPinMode && (isLegacyPasswordLock || savedPasswordHash.isNotBlank())
    val isBiometricOnlyMode = !isPinMode && !isLegacyMode
    val canUseBiometric = biometricUnlockEnabled && biometricAvailable && onRequestBiometricUnlock != null

    var username by remember(savedUsername) { mutableStateOf(savedUsername) }
    var secretInput by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var autoPromptedBiometric by remember { mutableStateOf(false) }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric && !autoPromptedBiometric) {
            autoPromptedBiometric = true
            onRequestBiometricUnlock?.invoke()
        }
    }

    LaunchedEffect(biometricErrorMessage) {
        if (!biometricErrorMessage.isNullOrBlank()) {
            errorMessage = biometricErrorMessage
        }
    }

    val primaryGlow = MaterialTheme.colorScheme.primary
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary

    fun attemptUnlock() {
        when {
            isPinMode -> {
                if (secretInput.length !in 4..6) {
                    errorMessage = "4–6 haneli PIN kodunu gir."
                    return
                }
                if (UserPreferencesStore.verifyPin(secretInput, lockPinHash)) {
                    errorMessage = null
                    onLoginSuccess()
                } else {
                    errorMessage = "PIN hatalı."
                }
            }
            isLegacyMode -> {
                val cleanUser = username.trim()
                val expectedUser = savedUsername.trim()
                val userMatches = expectedUser.isBlank() || cleanUser.equals(expectedUser, ignoreCase = true)
                val passMatches = UserPreferencesStore.verifyPassword(expectedUser, secretInput, savedPasswordHash)
                if (userMatches && passMatches) {
                    errorMessage = null
                    onLoginSuccess()
                } else {
                    errorMessage = "Şifre hatalı."
                }
            }
            else -> {
                if (canUseBiometric) {
                    onRequestBiometricUnlock?.invoke()
                } else {
                    onLoginSuccess()
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("app_login_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (size.width <= 1f || size.height <= 1f) return@drawBehind
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryGlow.copy(alpha = 0.16f), primaryGlow.copy(alpha = 0f)),
                            center = Offset(size.width * 0.2f, size.height * 0.12f),
                            radius = (size.width * 0.78f).coerceAtLeast(1f)
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tertiaryGlow.copy(alpha = 0.09f), tertiaryGlow.copy(alpha = 0f)),
                            center = Offset(size.width * 0.85f, size.height * 0.85f),
                            radius = (size.width * 0.65f).coerceAtLeast(1f)
                        )
                    )
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = com.example.ui.theme.GlobalBgDark,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(84.dp)
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.kimlik_seven_stage_logo_1797149788422),
                        contentDescription = "Kimlik & İz logosu",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Kimlik & İz",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isPinMode -> "Devam etmek için 4–6 haneli PIN kodunu gir."
                            isLegacyMode -> "Devam etmek için mevcut şifreni gir."
                            else -> "Devam etmek için biyometrik kilidi aç."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (isLegacyMode && savedUsername.isNotBlank()) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    errorMessage = null
                                },
                                label = { Text("Kullanıcı Adı") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_username_input")
                            )
                        }

                        if (!isBiometricOnlyMode) {
                            OutlinedTextField(
                                value = secretInput,
                                onValueChange = { next ->
                                    if (isPinMode) {
                                        val digits = next.filter { it.isDigit() }.take(6)
                                        secretInput = digits
                                    } else {
                                        secretInput = next
                                    }
                                    errorMessage = null
                                },
                                label = { Text(if (isPinMode) "PIN (4–6 hane)" else "Şifre") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isPinMode) Icons.Rounded.Pin else Icons.Rounded.Lock,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { secretVisible = !secretVisible }) {
                                        Icon(
                                            imageVector = if (secretVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (secretVisible) "Gizle" else "Göster"
                                        )
                                    }
                                },
                                singleLine = true,
                                visualTransformation = if (secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (isPinMode) KeyboardType.NumberPassword else KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { attemptUnlock() }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(if (isPinMode) "login_pin_input" else "login_password_input")
                            )
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        if (!isBiometricOnlyMode) {
                            Button(
                                onClick = ::attemptUnlock,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_submit_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Kilidi Aç",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (canUseBiometric) {
                            FilledTonalButton(
                                onClick = {
                                    errorMessage = null
                                    onRequestBiometricUnlock?.invoke()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("login_biometric_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Parmak İzi / Yüz ile Aç",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "%100 Çevrimdışı • Yerel Uygulama Kilidi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SetupPinLockDialog(
    onDismiss: () -> Unit,
    onSetPin: (pin: String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("4–6 Haneli PIN Belirle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Uygulama 5 dakikadan uzun arka planda kalırsa bu PIN istenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(6)
                        errorText = null
                    },
                    label = { Text("PIN (4–6 hane)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { ch -> ch.isDigit() }.take(6)
                        errorText = null
                    },
                    label = { Text("PIN (Tekrar)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_confirm_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length !in 4..6 -> errorText = "PIN 4 ile 6 rakam arasında olmalı."
                        pin != confirmPin -> errorText = "PIN kodları eşleşmiyor."
                        else -> onSetPin(pin)
                    }
                },
                modifier = Modifier.testTag("setup_pin_confirm_btn")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
fun CreateLoginAccountDialog(
    onDismiss: () -> Unit,
    onCreate: (username: String, password: String) -> Unit
) {
    SetupPinLockDialog(
        onDismiss = onDismiss,
        onSetPin = { pin -> onCreate("", pin) }
    )
}

@Composable
fun ChangePasswordDialog(
    savedUsername: String,
    savedPasswordHash: String,
    onDismiss: () -> Unit,
    onPasswordChanged: (newPassword: String) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Şifre Değiştir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; errorText = null },
                    label = { Text("Mevcut Şifre") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; errorText = null },
                    label = { Text("Yeni Şifre (en az 4 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; errorText = null },
                    label = { Text("Yeni Şifre (Tekrar)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val currentOk = UserPreferencesStore.verifyPassword(savedUsername, currentPassword, savedPasswordHash)
                    when {
                        !currentOk -> errorText = "Mevcut şifre hatalı."
                        newPassword.length < 4 -> errorText = "Yeni şifre en az 4 karakter olmalı."
                        newPassword != confirmPassword -> errorText = "Yeni şifreler eşleşmiyor."
                        else -> onPasswordChanged(newPassword)
                    }
                }
            ) {
                Text("Güncelle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
fun DisableLoginVerifyDialog(
    savedUsername: String,
    savedPasswordHash: String,
    lockPinHash: String = "",
    onDismiss: () -> Unit,
    onConfirmedDisable: () -> Unit
) {
    val isPin = lockPinHash.isNotBlank()
    val hasLegacy = savedPasswordHash.isNotBlank()
    var secret by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Uygulama Kilidini Kapat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    isPin -> {
                        Text(
                            text = "Kilidi kapatmak için mevcut PIN kodunu gir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = secret,
                            onValueChange = {
                                secret = it.filter { ch -> ch.isDigit() }.take(6)
                                errorText = null
                            },
                            label = { Text("Mevcut PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("disable_lock_pin_input")
                        )
                    }
                    hasLegacy -> {
                        Text(
                            text = "Kilidi kapatmak için mevcut şifreni gir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it; errorText = null },
                            label = { Text("Mevcut Şifre") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "Biyometrik uygulama kilidi kapatılsın mı?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = when {
                        isPin -> UserPreferencesStore.verifyPin(secret, lockPinHash)
                        hasLegacy -> UserPreferencesStore.verifyPassword(savedUsername, secret, savedPasswordHash)
                        else -> true
                    }
                    if (ok) {
                        onConfirmedDisable()
                    } else {
                        errorText = if (isPin) "PIN hatalı." else "Şifre hatalı."
                    }
                },
                modifier = Modifier.testTag("disable_lock_confirm_btn")
            ) {
                Text("Kapat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
