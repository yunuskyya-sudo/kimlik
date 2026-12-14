package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object HabitWidgetUpdater {
    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        updateProvider(appContext, manager, HabitQuickWidgetProvider::class.java)
        updateProvider(appContext, manager, IdentityStageWidgetProvider::class.java)
    }

    private fun updateProvider(
        appContext: Context,
        manager: AppWidgetManager,
        providerClass: Class<*>
    ) {
        val component = ComponentName(appContext, providerClass)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return
        val intent = Intent(appContext, providerClass).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        appContext.sendBroadcast(intent)
    }
}
