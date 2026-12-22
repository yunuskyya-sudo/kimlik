package com.example.notification

import android.annotation.SuppressLint
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.NowHabitSelector

// Her gosterim oncesi hasNotificationPermission() denetlenir; notify ayrica runCatching icindedir.
@SuppressLint("MissingPermission")
object NotificationHelper {
    // v4 kanallari: yuksek oncelikli, kesin sesli (USAGE_NOTIFICATION), titresimli ve turuncu isikli kanallar
    const val CHANNEL_HABITS = "kimlik_iz_habits_alert_v4"
    // Android 14+ kaydirarak kapatma sonrasi sessiz yeniden gosterim kanali
    const val CHANNEL_HABITS_SILENT = "kimlik_iz_habits_silent_v1"
    const val CHANNEL_AWARENESS = "kimlik_iz_awareness_alert_v4"

    const val GROUP_HABIT_REMINDERS = "com.example.group.HABIT_REMINDERS"
    const val HABIT_GROUP_SUMMARY_ID = 20_000

    const val EXTRA_DEEP_LINK_DEST = "extra_deep_link_dest"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_TITLE = "extra_habit_title"
    const val EXTRA_ACTION_TYPE = "extra_action_type"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_ATTEMPT_COUNT = "extra_attempt_count"
    const val EXTRA_SINCE_MILLIS = "extra_since_millis"
    const val EXTRA_PROMPT_TEXT = "extra_prompt_text"
    const val EXTRA_IS_EVENING_EXIT = "extra_is_evening_exit"

    const val DEST_TODAY = "today"
    const val DEST_AWARENESS = "awareness"
    const val DEST_PROTOCOL = "protocol"
    const val DEST_WEEKLY_SUMMARY = "weekly_summary"
    const val DEST_URGE_BREATH = "urge_breath"
    const val DEST_ROUTINE = "routine"

    const val ACTION_COMPLETE_FULL = "com.example.action.COMPLETE_FULL"
    const val ACTION_COMPLETE_TWO_MIN = "com.example.action.COMPLETE_TWO_MIN"
    const val ACTION_INCREMENT_REDUCE = "com.example.action.INCREMENT_REDUCE"
    const val ACTION_HABIT_NOTIF_DISMISSED = "com.example.action.HABIT_NOTIF_DISMISSED"
    const val ACTION_AWARENESS_NOTIF_DISMISSED = "com.example.action.AWARENESS_NOTIF_DISMISSED"
    const val ACTION_TRANSITION_NOTIF_DISMISSED = "com.example.action.TRANSITION_NOTIF_DISMISSED"

    const val AWARENESS_NOTIFICATION_ID = 10_001
    const val EVENING_SMART_NOTIFICATION_ID = 10_210
    const val WEEKLY_SUMMARY_NOTIFICATION_ID = 10_220
    private const val BRAND_ACCENT_COLOR = 0xFFD9381E.toInt()
    private val VIBRATION_PATTERN = longArrayOf(0L, 380L, 180L, 380L)
    private const val ACTIVE_NOTIFS_PREFS = "kimlik_iz_active_habit_notifs"
    private const val KEY_ACTIVE_HABIT_IDS = "active_habit_ids"

    @Volatile
    private var cachedLargeIcon: Bitmap? = null

    fun habitNotificationId(habitId: Long): Int = (20_000 + habitId).toInt()

    private fun getLargeBrandIcon(context: Context): Bitmap? {
        cachedLargeIcon?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val decoded = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.kimlik_seven_stage_logo_1797149788422,
                opts
            )
            if (decoded != null) {
                cachedLargeIcon = decoded
            }
            decoded
        }.getOrNull()
    }

    private fun resolveNotificationSoundUri(): Uri {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val soundUri = resolveNotificationSoundUri()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val habitChannel = NotificationChannel(
                CHANNEL_HABITS,
                context.getString(R.string.notif_channel_habits_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_habits_desc)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                enableLights(true)
                lightColor = BRAND_ACCENT_COLOR
                setSound(soundUri, audioAttrs)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val habitSilentChannel = NotificationChannel(
                CHANNEL_HABITS_SILENT,
                "Kalıcı Hatırlatma (Sessiz Yenileme)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Değer girilene kadar kaydırılan hatırlatmaları sessizce geri getirir."
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val awarenessChannel = NotificationChannel(
                CHANNEL_AWARENESS,
                context.getString(R.string.notif_channel_awareness_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_awareness_desc)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                enableLights(true)
                lightColor = BRAND_ACCENT_COLOR
                setSound(soundUri, audioAttrs)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            manager.createNotificationChannel(habitChannel)
            manager.createNotificationChannel(habitSilentChannel)
            manager.createNotificationChannel(awarenessChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Aliskanliga ozel kalici bildirim:
     * - Baslik: aliskanlik adi
     * - Metin: aliskanlik notunun ilk cumlesi (2 dk adimi)
     * - Insa eylemleri: "Yaptım", "2 dk versiyonu", "Ertele"
     * - Azaltma eylemleri: "+1", "Bugün: X adet", "Ertele"
     * - setOngoing(true), setOnlyAlertOnce(true), kategori REMINDER
     * - silentRepost = true ise ses/titresim olmadan sessiz kanala yeniden gosterilir.
     * - 2+ bekleyen bildirimde otomatik olarak grup ozet bildirimi ("N alışkanlık bekliyor") guncellenir.
     */
    fun showHabitReminder(
        context: Context,
        habitId: Long,
        habitTitle: String,
        twoMinuteText: String,
        cueHint: String,
        attemptCount: Int = 1,
        persistent: Boolean = true,
        isReduceHabit: Boolean = false,
        todayMeasuredCount: Int = 0,
        targetUnit: String = "adet",
        silentRepost: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notificationId = habitNotificationId(habitId)
        val soundUri = resolveNotificationSoundUri()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_TODAY)
            putExtra(EXTRA_HABIT_ID, habitId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderSnoozeDialogActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_HABIT_TITLE, habitTitle)
        }
        val snoozePending = PendingIntent.getActivity(
            context,
            notificationId + 4000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val firstSentence = NowHabitSelector.extractFirstSentence(twoMinuteText, cueHint)
        val bodyText = firstSentence.ifBlank {
            if (isReduceHabit) "Bugünkü sayını gir." else "Bugünkü 2 dakikalık adımını at."
        }

        val channelId = if (silentRepost) CHANNEL_HABITS_SILENT else CHANNEL_HABITS
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_kimlik_iz)
            .setLargeIcon(getLargeBrandIcon(context))
            .setColor(BRAND_ACCENT_COLOR)
            .setContentTitle(habitTitle)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(if (silentRepost) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setSilent(silentRepost)
            .setOngoing(persistent)
            .setAutoCancel(!persistent)
            .setGroup(GROUP_HABIT_REMINDERS)
            .setContentIntent(openPending)

        if (!silentRepost) {
            builder
                .setSound(soundUri)
                .setVibrate(VIBRATION_PATTERN)
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
        }

        if (isReduceHabit) {
            val incIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_INCREMENT_REDUCE
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val incPending = PendingIntent.getBroadcast(
                context,
                notificationId + 1500,
                incIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val unitLabel = targetUnit.ifBlank { "adet" }
            builder
                .addAction(0, "+1", incPending)
                .addAction(0, "Bugün: $todayMeasuredCount $unitLabel", openPending)
                .addAction(0, "Ertele", snoozePending)
        } else {
            val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_COMPLETE_FULL
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                notificationId + 1000,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val twoMinIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_COMPLETE_TWO_MIN
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val twoMinPending = PendingIntent.getBroadcast(
                context,
                notificationId + 2000,
                twoMinIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            builder
                .addAction(0, context.getString(R.string.notif_action_done), donePending)
                .addAction(0, context.getString(R.string.notif_action_two_min), twoMinPending)
                .addAction(0, "Ertele", snoozePending)
        }

        if (persistent) {
            val dismissGuardIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_HABIT_NOTIF_DISMISSED
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_ATTEMPT_COUNT, attemptCount)
            }
            val dismissGuardPending = PendingIntent.getBroadcast(
                context,
                notificationId + 3000,
                dismissGuardIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setDeleteIntent(dismissGuardPending)
        }

        val notification = builder.build().apply {
            if (persistent) {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }
        }

        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(notificationId, notification)
            trackActiveHabitNotification(context, habitId, habitTitle)
            updateHabitGroupSummary(context)
        }
    }

    private fun trackActiveHabitNotification(context: Context, habitId: Long, habitTitle: String) {
        val prefs = context.getSharedPreferences(ACTIVE_NOTIFS_PREFS, Context.MODE_PRIVATE)
        val existing = getActiveHabitNotificationMap(context).toMutableMap()
        existing[habitId] = habitTitle
        val encoded = existing.entries.joinToString("\n") { "${it.key}=${it.value.replace("\n", " ")}" }
        prefs.edit().putString(KEY_ACTIVE_HABIT_IDS, encoded).apply()
    }

    private fun untrackActiveHabitNotification(context: Context, habitId: Long) {
        val prefs = context.getSharedPreferences(ACTIVE_NOTIFS_PREFS, Context.MODE_PRIVATE)
        val existing = getActiveHabitNotificationMap(context).toMutableMap()
        if (existing.remove(habitId) != null) {
            val encoded = existing.entries.joinToString("\n") { "${it.key}=${it.value.replace("\n", " ")}" }
            prefs.edit().putString(KEY_ACTIVE_HABIT_IDS, encoded).apply()
        }
    }

    fun getActiveHabitNotificationMap(context: Context): Map<Long, String> {
        val prefs = context.getSharedPreferences(ACTIVE_NOTIFS_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACTIVE_HABIT_IDS, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        val map = LinkedHashMap<Long, String>()
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val id = line.substring(0, idx).toLongOrNull()
                val title = line.substring(idx + 1)
                if (id != null) map[id] = title
            }
        }
        return map
    }

    private fun updateHabitGroupSummary(context: Context) {
        val activeMap = getActiveHabitNotificationMap(context)
        val nm = NotificationManagerCompat.from(context)
        if (activeMap.size < 2) {
            nm.cancel(HABIT_GROUP_SUMMARY_ID)
            return
        }
        val count = activeMap.size
        val summaryTitle = "$count alışkanlık bekliyor"
        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(summaryTitle)
        activeMap.values.take(6).forEach { title ->
            inboxStyle.addLine(title)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_TODAY)
        }
        val openPending = PendingIntent.getActivity(
            context,
            HABIT_GROUP_SUMMARY_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val summaryNotification = NotificationCompat.Builder(context, CHANNEL_HABITS_SILENT)
            .setSmallIcon(R.drawable.ic_notif_kimlik_iz)
            .setColor(BRAND_ACCENT_COLOR)
            .setContentTitle(summaryTitle)
            .setContentText(activeMap.values.joinToString(", "))
            .setStyle(inboxStyle)
            .setGroup(GROUP_HABIT_REMINDERS)
            .setGroupSummary(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openPending)
            .build()
        runCatching { nm.notify(HABIT_GROUP_SUMMARY_ID, summaryNotification) }
    }

    fun showAwarenessReminder(
        context: Context,
        customPrompt: String? = null,
        attemptCount: Int = 1,
        persistent: Boolean = true,
        sinceMillis: Long = System.currentTimeMillis()
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notificationId = AWARENESS_NOTIFICATION_ID
        val soundUri = resolveNotificationSoundUri()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_AWARENESS)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val baseTitle = context.getString(R.string.notif_awareness_title)
        val title = if (attemptCount > 1) "$baseTitle · Tekrar #$attemptCount" else baseTitle
        val baseBody = customPrompt?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notif_awareness_body)
        val body = if (persistent) {
            "$baseBody (Kayıt girene kadar bildirim kapanmaz)"
        } else {
            baseBody
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_AWARENESS)
            .setSmallIcon(R.drawable.ic_notif_kimlik_iz)
            .setLargeIcon(getLargeBrandIcon(context))
            .setColor(BRAND_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setOnlyAlertOnce(true)
            .setOngoing(persistent)
            .setAutoCancel(!persistent)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.notif_action_record), openPending)

        if (persistent) {
            builder.setSubText("Değer girilene kadar kapanmaz")
            val dismissGuardIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_AWARENESS_NOTIF_DISMISSED
                putExtra(EXTRA_ATTEMPT_COUNT, attemptCount)
                putExtra(EXTRA_SINCE_MILLIS, sinceMillis)
                putExtra(EXTRA_PROMPT_TEXT, baseBody)
            }
            val dismissGuardPending = PendingIntent.getBroadcast(
                context,
                notificationId + 3000,
                dismissGuardIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setDeleteIntent(dismissGuardPending)
        }

        val notification = builder.build().apply {
            if (persistent) {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }
        }

        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(notificationId)
            nm.notify(notificationId, notification)
        }
    }

    fun showTransitionReminder(
        context: Context,
        isEveningExit: Boolean,
        persistent: Boolean = true
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notificationId = if (isEveningExit) 30_173 else 30_223
        val soundUri = resolveNotificationSoundUri()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_PROTOCOL)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isEveningExit) {
            "17:30 Alan Değişimi Vakti"
        } else {
            "22:30 Dijital Kapanış & Ayna"
        }
        val body = if (isEveningExit) {
            "Masa başından kalk, ekranı bırak ve 2 dakikalık adımla dışarı çık — akşam çöküşünü kır."
        } else {
            "Telefonu yatağın uzağına koy, 2 dakika Hesap Verebilirlik Aynası yap ve dingin uykuya geç."
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_HABITS)
            .setSmallIcon(R.drawable.ic_notif_kimlik_iz)
            .setLargeIcon(getLargeBrandIcon(context))
            .setColor(BRAND_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setOnlyAlertOnce(true)
            .setOngoing(persistent)
            .setAutoCancel(!persistent)
            .setContentIntent(openPending)
            .addAction(0, "Protokolü Aç", openPending)

        if (persistent) {
            builder.setSubText("Değer girilene kadar kapanmaz")
            val dismissGuardIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_TRANSITION_NOTIF_DISMISSED
                putExtra(EXTRA_IS_EVENING_EXIT, isEveningExit)
            }
            val dismissGuardPending = PendingIntent.getBroadcast(
                context,
                notificationId + 3000,
                dismissGuardIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setDeleteIntent(dismissGuardPending)
        }

        val notification = builder.build().apply {
            if (persistent) {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }
        }

        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(notificationId)
            nm.notify(notificationId, notification)
        }
    }

    fun showEveningSmartReminder(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        if (EthicalNotificationPolicy.containsForbiddenText(title) ||
            EthicalNotificationPolicy.containsForbiddenText(body)
        ) return
        createChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_TODAY)
        }
        val openPending = PendingIntent.getActivity(
            context,
            EVENING_SMART_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_HABITS)
            .setSmallIcon(R.drawable.ic_notif_kimlik_iz)
            .setLargeIcon(getLargeBrandIcon(context))
            .setColor(BRAND_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(EVENING_SMART_NOTIFICATION_ID, notification)
        }
    }

    fun showWeeklySummaryReminder(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        if (EthicalNotificationPolicy.containsForbiddenText(title) ||
            EthicalNotificationPolicy.containsForbiddenText(body)
        ) return
        createChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_WEEKLY_SUMMARY)
        }
        val openPending = PendingIntent.getActivity(
            context,
            WEEKLY_SUMMARY_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_AWARENESS)
            .setSmallIcon(R.drawable.ic_notif_kimlik_iz)
            .setLargeIcon(getLargeBrandIcon(context))
            .setColor(BRAND_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(openPending)
            .addAction(0, "Özeti Aç", openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(WEEKLY_SUMMARY_NOTIFICATION_ID, notification)
        }
    }

    /**
     * Kullanici ilgili aliskanlik icin deger/kayit girdiginde kalici bildirimi ve tekrari aninda kapatir.
     */
    fun cancelHabitReminderAndRepeat(context: Context, habitId: Long) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(habitNotificationId(habitId))
            ReminderScheduler(context).cancelHabitRepeatNag(habitId)
            ReminderScheduler(context).cancelHabitSnooze(habitId)
            untrackActiveHabitNotification(context, habitId)
            updateHabitGroupSummary(context)
        }
    }

    /**
     * Gece yarisi 00:00 gun donumunde onceki gunden kalan tum aliskanlik bildirimlerini temizler.
     */
    fun cancelAllHabitReminders(context: Context) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            val activeIds = getActiveHabitNotificationMap(context).keys.toList()
            val scheduler = ReminderScheduler(context)
            activeIds.forEach { habitId ->
                nm.cancel(habitNotificationId(habitId))
                scheduler.cancelHabitRepeatNag(habitId)
                scheduler.cancelHabitSnooze(habitId)
            }
            nm.cancel(HABIT_GROUP_SUMMARY_ID)
            context.getSharedPreferences(ACTIVE_NOTIFS_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ACTIVE_HABIT_IDS)
                .apply()
        }
    }

    /**
     * Kullanici yeni bir farkindalik kaydi girdiginde kalici farkindalik bildirimini ve arda arda tekrari aninda kapatir.
     */
    fun cancelAwarenessReminderAndRepeat(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(AWARENESS_NOTIFICATION_ID)
            ReminderScheduler(context).cancelAwarenessRepeatNag()
        }
    }
}
