package com.example.domain.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.KimlikIzApplication
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Kullanicinin telefonunda gunde bir kez otomatik yerel JSON yedegi olusturan WorkManager iscisi.
 * Hicbir bulut veya internet baglantisi gerektirmez; sadece son 10 yedegi telefonda saklar.
 */
class AutoLocalBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? KimlikIzApplication ?: return Result.success()
        val prefs = app.container.preferencesStore.preferencesFlow.first()
        if (!prefs.autoBackupEnabled) return Result.success()

        return LocalPhoneBackupManager.createLocalPhoneBackup(
            context = applicationContext,
            database = app.container.database,
            preferencesStore = app.container.preferencesStore,
            isAutomatic = true
        ).fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "kimlik_iz_auto_local_phone_backup"

        fun ensureDailyPeriodic(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<AutoLocalBackupWorker>(24, TimeUnit.HOURS)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        fun cancelPeriodic(context: Context) {
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }
    }
}
