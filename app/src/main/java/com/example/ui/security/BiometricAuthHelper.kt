package com.example.ui.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Parmak izi, yuz tanima veya cihaz PIN/desen kilidi ile hizli yerel giris yardimcisi.
 * API 24-36 arasi tum cihazlarda guvenli fallback saglar.
 */
object BiometricAuthHelper {

    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticate(context: Context): Boolean {
        return runCatching {
            val manager = BiometricManager.from(context)
            manager.canAuthenticate(ALLOWED_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }

    fun statusDescription(context: Context): String {
        return runCatching {
            when (BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)) {
                BiometricManager.BIOMETRIC_SUCCESS ->
                    "Cihazında parmak izi, yüz tanıma veya ekran kilidi hazır."
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "Cihaz ayarlarından parmak izi, yüz tanıma veya ekran kilidi tanımladığında kullanılabilir."
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                    "Bu cihazda biyometrik donanım şu an kullanılamıyor."
                else ->
                    "Biyometrik doğrulama şu an kullanılamıyor."
            }
        }.getOrDefault("Biyometrik doğrulama kontrol edilemedi.")
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Kimlik & İz Hızlı Giriş",
        subtitle: String = "Parmak izi, yüz tanıma veya cihaz kilidinle devam et",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_CANCELED
                ) {
                    onError(errString.toString().ifBlank { "Biyometrik doğrulama tamamlanamadı." })
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Doğrulama eşleşmedi, tekrar dene veya şifre ile giriş yap.")
            }
        }

        runCatching {
            val prompt = BiometricPrompt(activity, executor, callback)
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
                .build()
            prompt.authenticate(promptInfo)
        }.onFailure {
            onError("Biyometrik pencere açılamadı. Şifrenle giriş yapabilirsin.")
        }
    }
}
