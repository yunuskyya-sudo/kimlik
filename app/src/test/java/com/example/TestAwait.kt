package com.example

import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.robolectric.Shadows

/**
 * ViewModel durumunu beklerken ana is parcacigini calistirmaya devam eder.
 * (runBlocking icinde `uiState.first { }` ana is parcacigini kilitler ve test hic bitmez.)
 */
fun <T> StateFlow<T>.awaitOnMain(timeoutMillis: Long = 10_000L, condition: (T) -> Boolean): T {
    val job = Job()
    var latest = value
    // Akis yalnizca dinleyen varken calisir; bekleme suresince abone kalinir
    CoroutineScope(Dispatchers.Main.immediate + job).launch { collect { latest = it } }
    try {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition(latest)) return latest
            Thread.sleep(20)
        }
        throw AssertionError("Beklenen durum $timeoutMillis ms içinde oluşmadı: $latest")
    } finally {
        job.cancel()
    }
}
