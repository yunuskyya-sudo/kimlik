package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Gunluk Plan gorevleri (Gunun 3 Ana Onceligi + ek kontrol listesi).
 */
@Entity(
    tableName = "daily_plan_tasks",
    indices = [Index(value = ["dateEpochDay", "isTopPriority", "sortOrder"])]
)
data class DailyPlanTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val title: String,
    val isTopPriority: Boolean = false,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Profesyonel Cevrimdisi Not Defteri (Sabitlenebilir, kategorize, aranabilir).
 */
@Entity(
    tableName = "personal_notes",
    indices = [Index(value = ["isPinned", "updatedAt"])]
)
data class PersonalNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "Genel",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Haftalik Pazar Degerlendirme Raporu & Gelecek Haftanin 1 Odak Cumlesi.
 */
@Entity(tableName = "weekly_reviews")
data class WeeklyReviewEntity(
    @PrimaryKey val weekStartEpochDay: Long,
    val focusSentence: String = "",
    val winNote: String = "",
    val obstacleNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Kurabiye Kavanozu (Cookie Jar - David Goggins / Kart 3):
 * Zorlandigin anlarda cekip kendine hatirlatacagin gercek zaferler ve astigın zorluklar.
 */
@Entity(tableName = "cookie_jar_entries")
data class CookieJarEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
