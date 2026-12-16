package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ReminderMode
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.domain.model.LocalDayHelper
import java.util.Calendar
import kotlin.math.abs
import kotlin.random.Random

/**
 * Birlesik Bildirim Zamanlama Motoru:
 * - Aliskanliga ozel birden fazla sabit saat (FIXED / HABIT) ve haftanin gunleri (activeDaysMask)
 * - Erteleme (Snooze) alarmlari
 * - Gece yarisi 00:00 gun donumu temizlik alarmi (MODE_MIDNIGHT_RESET)
 * - Farkindalik hatirlaticilari (Aralikli, Sabit, Rastgele + Sessiz Saatler)
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun rescheduleAll(schedules: List<ReminderScheduleEntity>) {
        cancelSlotRange(BASE_AWARENESS_REQ_CODE, ROLLING_WINDOW_SLOTS)

        val now = System.currentTimeMillis()
        for (schedule in schedules) {
            if (!schedule.isEnabled) {
                schedule.habitId?.let { cancelHabitSlots(it) }
                continue
            }
            when (schedule.mode) {
                ReminderMode.HABIT, ReminderMode.FIXED -> {
                    val habitId = schedule.habitId ?: continue
                    scheduleHabitFixedTimes(schedule, habitId, now)
                }

                ReminderMode.AWARENESS_INTERVAL -> {
                    val triggers = computeIntervalTriggers(schedule, now).take(ROLLING_WINDOW_SLOTS)
                    scheduleAwarenessTriggers(triggers, schedule.label)
                }

                ReminderMode.AWARENESS_FIXED -> {
                    val triggers = computeFixedTriggers(schedule, now).take(ROLLING_WINDOW_SLOTS)
                    scheduleAwarenessTriggers(triggers, schedule.label)
                }

                ReminderMode.AWARENESS_RANDOM -> {
                    val triggers = computeRandomTriggers(schedule, now).take(ROLLING_WINDOW_SLOTS)
                    scheduleAwarenessTriggers(triggers, schedule.label)
                }
            }
        }
        // Gun donumunde (00:00) eski kalici bildirimleri otomatik temizle
        scheduleMidnightReset(now)
    }

    private fun scheduleHabitFixedTimes(
        schedule: ReminderScheduleEntity,
        habitId: Long,
        nowMillis: Long
    ) {
        cancelHabitSlots(habitId)
        val minutes = parseHabitMinutes(schedule).take(MAX_TIMES_PER_HABIT)
        val activeMask = schedule.activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
            ?: HabitEntity.ALL_DAYS_MASK
        val baseReq = habitBaseRequestCode(habitId)

        minutes.forEachIndexed { idx, minuteOfDay ->
            val nextTrigger = computeNextHabitTrigger(
                minuteOfDay = minuteOfDay,
                activeDaysMask = activeMask,
                quietDaysMask = schedule.quietDaysMask,
                nowMillis = nowMillis
            ) ?: return@forEachIndexed

            scheduleExactOrInexact(
                requestCode = baseReq + idx,
                triggerAtMillis = nextTrigger,
                intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                    putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderMode.FIXED.name)
                    putExtra(ReminderAlarmReceiver.EXTRA_HABIT_ID, habitId)
                    putExtra(ReminderAlarmReceiver.EXTRA_LABEL, schedule.label)
                }
            )
        }
    }

    fun cancelHabitSlots(habitId: Long) {
        cancelSlotRange(habitBaseRequestCode(habitId), MAX_TIMES_PER_HABIT)
    }

    private fun habitBaseRequestCode(habitId: Long): Int =
        BASE_HABIT_REQ_CODE + (habitId % 1000).toInt() * MAX_TIMES_PER_HABIT

    fun parseHabitMinutes(schedule: ReminderScheduleEntity): List<Int> {
        val fromCsv = schedule.fixedMinutesCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..1439 }
            .distinct()
            .sorted()
        return if (fromCsv.isNotEmpty()) {
            fromCsv
        } else {
            listOf(schedule.startMinute.coerceIn(0, 1439))
        }
    }

    /**
     * Ertele (Snooze) secildiginde [delayMinutes] sonra aliskanlik bildirimini yeniden tetikler.
     */
    fun scheduleHabitSnooze(habitId: Long, delayMinutes: Int) {
        val safeMinutes = delayMinutes.coerceIn(1, 360)
        val triggerAt = System.currentTimeMillis() + safeMinutes * 60_000L
        scheduleExactOrInexact(
            requestCode = BASE_HABIT_SNOOZE_REQ_CODE + (habitId % 5000).toInt(),
            triggerAtMillis = triggerAt,
            intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_HABIT_SNOOZE)
                putExtra(ReminderAlarmReceiver.EXTRA_HABIT_ID, habitId)
            }
        )
    }

    fun cancelHabitSnooze(habitId: Long) {
        cancelSlotRange(BASE_HABIT_SNOOZE_REQ_CODE + (habitId % 5000).toInt(), 1)
    }

    /**
     * Gece 00:00'da gun donumu temizlik alarmi planlar (kalan kalici bildirimleri kaldirir).
     */
    fun scheduleMidnightReset(nowMillis: Long = System.currentTimeMillis()) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5)
            set(Calendar.MILLISECOND, 0)
        }
        scheduleExactOrInexact(
            requestCode = MIDNIGHT_RESET_REQ_CODE,
            triggerAtMillis = cal.timeInMillis,
            intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_MIDNIGHT_RESET)
            }
        )
    }

    fun scheduleTransitionReminders(enabled1730: Boolean, enabled2230: Boolean) {
        cancelSlotRange(TRANSITION_1730_REQ_CODE, 1)
        cancelSlotRange(TRANSITION_2230_REQ_CODE, 1)
        val now = System.currentTimeMillis()

        if (enabled1730) {
            val trigger = computeNextDailyTrigger(
                minuteOfDay = 17 * 60 + 30,
                quietStart = 0,
                quietEnd = 0,
                quietDaysMask = 0,
                nowMillis = now
            )
            if (trigger != null) {
                scheduleExactOrInexact(
                    requestCode = TRANSITION_1730_REQ_CODE,
                    triggerAtMillis = trigger,
                    intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                        putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_TRANSITION_1730)
                    }
                )
            }
        }

        if (enabled2230) {
            val trigger = computeNextDailyTrigger(
                minuteOfDay = 22 * 60 + 30,
                quietStart = EthicalNotificationPolicy.QUIET_START_MINUTE,
                quietEnd = EthicalNotificationPolicy.QUIET_END_MINUTE,
                quietDaysMask = 0,
                nowMillis = now
            )
            if (trigger != null) {
                scheduleExactOrInexact(
                    requestCode = TRANSITION_2230_REQ_CODE,
                    triggerAtMillis = trigger,
                    intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                        putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_TRANSITION_2230)
                    }
                )
            }
        }
    }

    /**
     * Aksam akilli hatirlatma (varsayilan 21:00) planlar. 23:00-07:00 sessiz saatlerine takilmaz.
     */
    fun scheduleEveningSmartReminder(
        enabled: Boolean,
        minuteOfDay: Int = EthicalNotificationPolicy.DEFAULT_EVENING_SMART_MINUTE
    ) {
        cancelSlotRange(EVENING_SMART_REQ_CODE, 1)
        if (!enabled) return
        val safeMinute = if (EthicalNotificationPolicy.isInQuietHours(minuteOfDay)) {
            EthicalNotificationPolicy.DEFAULT_EVENING_SMART_MINUTE
        } else {
            minuteOfDay
        }
        val trigger = computeNextDailyTrigger(
            minuteOfDay = safeMinute,
            quietStart = EthicalNotificationPolicy.QUIET_START_MINUTE,
            quietEnd = EthicalNotificationPolicy.QUIET_END_MINUTE,
            quietDaysMask = 0,
            nowMillis = System.currentTimeMillis()
        ) ?: return
        scheduleExactOrInexact(
            requestCode = EVENING_SMART_REQ_CODE,
            triggerAtMillis = trigger,
            intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_EVENING_SMART)
            }
        )
    }

    /**
     * Pazar 20:00 haftalik ozet bildirimini planlar.
     */
    fun scheduleSundayWeeklySummary(enabled: Boolean) {
        cancelSlotRange(WEEKLY_SUMMARY_REQ_CODE, 1)
        if (!enabled) return
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now + 15_000L) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        scheduleExactOrInexact(
            requestCode = WEEKLY_SUMMARY_REQ_CODE,
            triggerAtMillis = cal.timeInMillis,
            intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_WEEKLY_SUMMARY)
            }
        )
    }

    fun estimateDailyAwarenessCount(schedule: ReminderScheduleEntity): Int {
        if (!schedule.isEnabled) return 0
        val start = schedule.startMinute.coerceIn(0, 1439)
        val end = schedule.endMinute.coerceIn(start, 1439)
        return when (schedule.mode) {
            ReminderMode.AWARENESS_INTERVAL -> {
                val step = schedule.intervalMinutes.coerceAtLeast(5)
                var count = 0
                var m = start
                while (m <= end) {
                    if (!isMinuteInQuietHours(m, schedule.quietStartMinute, schedule.quietEndMinute)) {
                        count++
                    }
                    m += step
                }
                count
            }
            ReminderMode.AWARENESS_FIXED -> {
                schedule.fixedMinutesCsv
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 0..1439 && !isMinuteInQuietHours(it, schedule.quietStartMinute, schedule.quietEndMinute) }
                    .distinct()
                    .size
            }
            ReminderMode.AWARENESS_RANDOM -> schedule.randomCountPerDay.coerceIn(1, 100)
            ReminderMode.HABIT, ReminderMode.FIXED -> parseHabitMinutes(schedule).size
        }
    }

    private fun scheduleAwarenessTriggers(triggers: List<Long>, label: String) {
        triggers.forEachIndexed { index, triggerMillis ->
            scheduleExactOrInexact(
                requestCode = BASE_AWARENESS_REQ_CODE + index,
                triggerAtMillis = triggerMillis,
                intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                    putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderMode.AWARENESS_INTERVAL.name)
                    putExtra(ReminderAlarmReceiver.EXTRA_LABEL, label)
                }
            )
        }
    }

    fun scheduleHabitRepeatNag(
        habitId: Long,
        attempt: Int,
        delayMinutes: Int
    ) {
        if (attempt > MAX_REPEAT_ATTEMPTS) return
        val triggerAt = System.currentTimeMillis() + delayMinutes.coerceIn(1, 30) * 60_000L
        scheduleExactOrInexact(
            requestCode = BASE_HABIT_REPEAT_REQ_CODE + (habitId % 5000).toInt(),
            triggerAtMillis = triggerAt,
            intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_HABIT_REPEAT)
                putExtra(ReminderAlarmReceiver.EXTRA_HABIT_ID, habitId)
                putExtra(ReminderAlarmReceiver.EXTRA_ATTEMPT_COUNT, attempt)
            }
        )
    }

    fun cancelHabitRepeatNag(habitId: Long) {
        cancelSlotRange(BASE_HABIT_REPEAT_REQ_CODE + (habitId % 5000).toInt(), 1)
    }

    fun scheduleAwarenessRepeatNag(
        prompt: String,
        attempt: Int,
        sinceMillis: Long,
        delayMinutes: Int
    ) {
        if (attempt > MAX_REPEAT_ATTEMPTS) return
        val triggerAt = System.currentTimeMillis() + delayMinutes.coerceIn(1, 30) * 60_000L
        scheduleExactOrInexact(
            requestCode = AWARENESS_REPEAT_REQ_CODE,
            triggerAtMillis = triggerAt,
            intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_MODE, ReminderAlarmReceiver.MODE_AWARENESS_REPEAT)
                putExtra(ReminderAlarmReceiver.EXTRA_LABEL, prompt)
                putExtra(ReminderAlarmReceiver.EXTRA_ATTEMPT_COUNT, attempt)
                putExtra(ReminderAlarmReceiver.EXTRA_SINCE_MILLIS, sinceMillis)
            }
        )
    }

    fun cancelAwarenessRepeatNag() {
        cancelSlotRange(AWARENESS_REPEAT_REQ_CODE, 1)
    }

    private fun scheduleExactOrInexact(requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelSlotRange(baseCode: Int, count: Int) {
        for (i in 0 until count) {
            val intent = Intent(context, ReminderAlarmReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                baseCode + i,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    internal fun isMinuteInQuietHours(minuteOfDay: Int, quietStart: Int, quietEnd: Int): Boolean {
        if (EthicalNotificationPolicy.isInQuietHours(minuteOfDay)) return true
        if (quietStart == quietEnd) return false
        return if (quietStart < quietEnd) {
            minuteOfDay in quietStart until quietEnd
        } else {
            minuteOfDay >= quietStart || minuteOfDay < quietEnd
        }
    }

    internal fun computeNextHabitTrigger(
        minuteOfDay: Int,
        activeDaysMask: Int,
        quietDaysMask: Int,
        nowMillis: Long
    ): Long? {
        val effectiveMask = activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
            ?: HabitEntity.ALL_DAYS_MASK
        for (dayOffset in 0..7) {
            val cal = calendarForDayOffset(nowMillis, dayOffset, minuteOfDay)
            if (cal.timeInMillis <= nowMillis + 15_000L) continue
            val dayBit = LocalDayHelper.currentDayOfWeekBit(cal.timeInMillis)
            if ((effectiveMask and dayBit) == 0) continue
            if ((quietDaysMask and dayBit) != 0) continue
            return cal.timeInMillis
        }
        return null
    }

    private fun computeNextDailyTrigger(
        minuteOfDay: Int,
        quietStart: Int,
        quietEnd: Int,
        quietDaysMask: Int,
        nowMillis: Long
    ): Long? {
        for (dayOffset in 0..7) {
            val cal = calendarForDayOffset(nowMillis, dayOffset, minuteOfDay)
            if (cal.timeInMillis <= nowMillis + 15_000L) continue
            val dayBit = LocalDayHelper.currentDayOfWeekBit(cal.timeInMillis)
            if ((quietDaysMask and dayBit) != 0) continue
            if (isMinuteInQuietHours(minuteOfDay, quietStart, quietEnd)) continue
            return cal.timeInMillis
        }
        return null
    }

    internal fun computeIntervalTriggers(
        schedule: ReminderScheduleEntity,
        nowMillis: Long
    ): List<Long> {
        val interval = schedule.intervalMinutes.coerceAtLeast(5)
        val start = schedule.startMinute.coerceIn(0, 1439)
        val end = schedule.endMinute.coerceIn(start, 1439)
        val results = mutableListOf<Long>()

        for (dayOffset in 0..1) {
            var minute = start
            while (minute <= end) {
                val cal = calendarForDayOffset(nowMillis, dayOffset, minute)
                if (cal.timeInMillis > nowMillis + 20_000L) {
                    val dayBit = LocalDayHelper.currentDayOfWeekBit(cal.timeInMillis)
                    val isQuietDay = (schedule.quietDaysMask and dayBit) != 0
                    val isQuietHour = isMinuteInQuietHours(minute, schedule.quietStartMinute, schedule.quietEndMinute)
                    if (!isQuietDay && !isQuietHour) {
                        results.add(cal.timeInMillis)
                        if (results.size >= ROLLING_WINDOW_SLOTS) return results
                    }
                }
                minute += interval
            }
        }
        return results
    }

    internal fun computeFixedTriggers(
        schedule: ReminderScheduleEntity,
        nowMillis: Long
    ): List<Long> {
        val minutes = schedule.fixedMinutesCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..1439 }
            .distinct()
            .sorted()

        val results = mutableListOf<Long>()
        for (dayOffset in 0..1) {
            for (minute in minutes) {
                val cal = calendarForDayOffset(nowMillis, dayOffset, minute)
                if (cal.timeInMillis > nowMillis + 20_000L) {
                    val dayBit = LocalDayHelper.currentDayOfWeekBit(cal.timeInMillis)
                    val isQuietDay = (schedule.quietDaysMask and dayBit) != 0
                    val isQuietHour = isMinuteInQuietHours(minute, schedule.quietStartMinute, schedule.quietEndMinute)
                    if (!isQuietDay && !isQuietHour) {
                        results.add(cal.timeInMillis)
                        if (results.size >= ROLLING_WINDOW_SLOTS) return results
                    }
                }
            }
        }
        return results
    }

    internal fun computeRandomTriggers(
        schedule: ReminderScheduleEntity,
        nowMillis: Long
    ): List<Long> {
        val start = schedule.startMinute.coerceIn(0, 1439)
        val end = schedule.endMinute.coerceIn(start + 15, 1439)
        val targetCount = schedule.randomCountPerDay.coerceIn(1, 100)
        val activeMinutes = (start..end).filter {
            !isMinuteInQuietHours(it, schedule.quietStartMinute, schedule.quietEndMinute)
        }
        if (activeMinutes.isEmpty()) return emptyList()

        val adaptiveMaxGap = (activeMinutes.size / (targetCount + 1)).coerceAtLeast(3)
        val effectiveMinGap = minOf(schedule.minGapMinutes.coerceAtLeast(3), adaptiveMaxGap)

        val results = mutableListOf<Long>()
        for (dayOffset in 0..1) {
            val daySeed = LocalDayHelper.todayEpochDay(nowMillis) + dayOffset
            val dayRandom = Random(daySeed * 31L + targetCount)
            val chosenMinutes = mutableListOf<Int>()

            val bucketSize = activeMinutes.size.toFloat() / targetCount.toFloat()
            if (targetCount > 12 || bucketSize < effectiveMinGap * 1.5f) {
                for (i in 0 until targetCount) {
                    val lo = (i * bucketSize).toInt().coerceIn(0, activeMinutes.lastIndex)
                    val hi = (((i + 1) * bucketSize).toInt() - 1).coerceIn(lo, activeMinutes.lastIndex)
                    val pickedIndex = if (hi > lo) dayRandom.nextInt(lo, hi + 1) else lo
                    val candidate = activeMinutes[pickedIndex]
                    if (chosenMinutes.isEmpty() || abs(candidate - chosenMinutes.last()) >= 3) {
                        chosenMinutes.add(candidate)
                    }
                }
            } else {
                var attempts = 0
                while (chosenMinutes.size < targetCount && attempts < 400) {
                    attempts++
                    val candidate = activeMinutes[dayRandom.nextInt(activeMinutes.size)]
                    if (chosenMinutes.all { abs(it - candidate) >= effectiveMinGap }) {
                        chosenMinutes.add(candidate)
                    }
                }
            }

            chosenMinutes.sorted().forEach { minute ->
                val cal = calendarForDayOffset(nowMillis, dayOffset, minute)
                if (cal.timeInMillis > nowMillis + 20_000L) {
                    val dayBit = LocalDayHelper.currentDayOfWeekBit(cal.timeInMillis)
                    if ((schedule.quietDaysMask and dayBit) == 0) {
                        results.add(cal.timeInMillis)
                        if (results.size >= ROLLING_WINDOW_SLOTS) return results
                    }
                }
            }
        }
        return results
    }

    private fun calendarForDayOffset(nowMillis: Long, dayOffset: Int, minuteOfDay: Int): Calendar {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    companion object {
        private const val BASE_AWARENESS_REQ_CODE = 4000
        private const val BASE_HABIT_REQ_CODE = 7000
        private const val BASE_HABIT_REPEAT_REQ_CODE = 14000
        private const val BASE_HABIT_SNOOZE_REQ_CODE = 24000
        private const val AWARENESS_REPEAT_REQ_CODE = 19500
        private const val TRANSITION_1730_REQ_CODE = 9101
        private const val TRANSITION_2230_REQ_CODE = 9102
        private const val EVENING_SMART_REQ_CODE = 9210
        private const val WEEKLY_SUMMARY_REQ_CODE = 9220
        private const val MIDNIGHT_RESET_REQ_CODE = 9299
        private const val ROLLING_WINDOW_SLOTS = 12
        private const val MAX_TIMES_PER_HABIT = 6
        private const val MAX_REPEAT_ATTEMPTS = 24
    }
}
