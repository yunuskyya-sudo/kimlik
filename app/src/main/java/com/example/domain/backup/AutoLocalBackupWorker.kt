package com.example.domain.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.KimlikIzApplication
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Kullanicinin telefonunda her gece 03:00'te sarjdayken otomatik yerel JSON yedegi olusturan WorkManager iscisi.
 * Hicbir bulut veya internet baglantisi gerektirmez; sadece son 7 yedegi telefonda saklar.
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
        const val UNIQUE_WORK_NAME = "kimlik_iz_auto_local_phone_backup"

        fun calculateInitialDelayToNext3AmMillis(nowMillis: Long = System.currentTimeMillis()): Long {
            val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val next3Am = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 3)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(nowCal)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            return (next3Am.timeInMillis - nowMillis).coerceAtLeast(1_000L)
        }

        fun ensureDailyPeriodic(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiresCharging(true)
                    .build()
                val initialDelayMs = calculateInitialDelayToNext3AmMillis()
                val request = PeriodicWorkRequestBuilder<AutoLocalBackupWorker>(24, TimeUnit.HOURS)
                    .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                    .setConstraints(constraints)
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
