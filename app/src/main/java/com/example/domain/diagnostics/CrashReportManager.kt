package com.example.domain.diagnostics

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import com.example.ui.security.AppLockTimeoutPolicy
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Uygulama ici cokme (crash) yakalayici ve rapor yoneticisi.
 * Beklenmedik bir hata olustugunda zaman damgasi, aktif ekran adi ve yigin izini
 * filesDir/last_crash.txt dosyasina kaydeder; bir sonraki acilista kullaniciya bildirir.
 */
object CrashReportManager {

    const val CRASH_FILE_NAME = "last_crash.txt"
    const val STARTUP_SNACKBAR_MESSAGE =
        "Uygulama beklenmedik şekilde kapandı. Rapor: Ayarlar > Hakkında"

    @Volatile
    var currentScreen: String = "Başlangıç"

    @Volatile
    private var installed: Boolean = false

    fun install(application: Application) {
        if (installed) return
        installed = true
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                writeCrashReport(
                    context = application,
                    screenName = currentScreen,
                    throwable = throwable,
                    threadName = thread.name
                )
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun crashFile(context: Context): File = File(context.filesDir, CRASH_FILE_NAME)

    fun writeCrashReport(
        context: Context,
        screenName: String = currentScreen,
        throwable: Throwable,
        threadName: String = Thread.currentThread().name,
        timestampMillis: Long = System.currentTimeMillis()
    ): File {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val formattedTime = formatter.format(Date(timestampMillis))
        val stackWriter = StringWriter()
        throwable.printStackTrace(PrintWriter(stackWriter))

        val report = buildString {
            appendLine("=== Kimlik & İz Hata Raporu ===")
            appendLine("Tarih: $formattedTime")
            appendLine("Ekran: $screenName")
            appendLine("İş Parçacığı: $threadName")
            appendLine(
                "Cihaz: ${Build.MANUFACTURER.orEmpty()} ${Build.MODEL.orEmpty()} " +
                    "(Android ${Build.VERSION.RELEASE.orEmpty()}, API ${Build.VERSION.SDK_INT})"
            )
            appendLine("Hata: ${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
            appendLine()
            appendLine("--- Yığın İzi ---")
            append(stackWriter.toString())
        }

        val file = crashFile(context)
        file.parentFile?.mkdirs()
        file.writeText(report, Charsets.UTF_8)
        return file
    }

    fun hasCrashReport(context: Context): Boolean {
        val file = crashFile(context)
        return file.exists() && file.length() > 0L
    }

    fun readCrashReport(context: Context): String? {
        val file = crashFile(context)
        if (!file.exists()) return null
        return runCatching { file.readText(Charsets.UTF_8) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun clearCrashReport(context: Context): Boolean {
        val file = crashFile(context)
        return if (file.exists()) file.delete() else false
    }

    fun buildShareReportIntent(context: Context, reportText: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Kimlik & İz — Son Hata Raporu")
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        val chooser = Intent.createChooser(sendIntent, "Hata raporunu paylaş")
        if (context.findActivity() == null) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return chooser
    }

    fun launchShareReport(context: Context, reportText: String): Result<Unit> = runCatching {
        AppLockTimeoutPolicy.markExternalFlowLaunching()
        context.startActivity(buildShareReportIntent(context, reportText))
    }

    internal fun resetForTesting() {
        installed = false
        currentScreen = "Başlangıç"
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
