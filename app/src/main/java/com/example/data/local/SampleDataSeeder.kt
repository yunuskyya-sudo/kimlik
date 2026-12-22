package com.example.data.local

import com.example.data.local.entity.ContractEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.domain.model.LocalDayHelper

/**
 * Uygulamanin tum modullerini (Kimlik Oylari, 28 gunluk Zincir Takvimi, Toparlanma Modu,
 * Goldilocks +%4 onerisi, Kacinma Sayaci, Durtu Geciktirici ve 3 Soru Farkindalik kayitlari)
 * canli olarak deneyimlemek icin gercekci Turkce ornek veriler olusturur.
 */
object SampleDataSeeder {

    suspend fun seedSampleData(
        database: KimlikIzDatabase,
        onlyIfEmpty: Boolean
    ): Boolean {
        DefaultCatalogSeeder.seedIfNeeded(database)

        val habitDao = database.habitDao()
        val awarenessDao = database.awarenessDao()

        if (onlyIfEmpty && habitDao.countActiveHabits() > 0 && awarenessDao.countEntries() > 0) {
            SampleGoalsSeeder.seedIfNeeded(database)
            ProtocolMigrationSeeder.seedIfNeeded(database)
            return false
        }

        val today = LocalDayHelper.todayEpochDay()
        val now = System.currentTimeMillis()
        val hourMs = 3_600_000L

        // 1. Kimlik Profilleri
        suspend fun ensureIdentity(title: String, subtitle: String, iconKey: String, initialVotes: Int): Long {
            val existing = habitDao.findIdentityByTitle(title)
            if (existing != null) return existing.id
            val inserted = habitDao.insertIdentity(
                IdentityEntity(
                    title = title,
                    subtitle = subtitle,
                    iconKey = iconKey,
                    totalVotes = initialVotes
                )
            )
            return if (inserted > 0L) inserted else habitDao.findIdentityByTitle(title)?.id ?: 1L
        }

        val readerId = ensureIdentity(
            title = "Düzenli okuyan biri",
            subtitle = "Her gün zihnini küçük sayfalarla besleyen",
            iconKey = "menu_book",
            initialVotes = 18
        )
        val mindfulId = ensureIdentity(
            title = "Sakin ve farkında biri",
            subtitle = "Duygularını yargılamadan gözlemleyen",
            iconKey = "spa",
            initialVotes = 15
        )
        val athleteId = ensureIdentity(
            title = "Sağlıklı yaşayan bir sporcu",
            subtitle = "Bedenine her gün küçük hareketlerle oy veren",
            iconKey = "directions_run",
            initialVotes = 9
        )

        // 2. Ornek Aliskanliklar (Her biri farkli bir Atomik Aliskanliklar ozelligini sergiler)
        // A) Goldilocks +%4 Artış Önerisi + Sayısal Hedef (20 sayfa/gün)
        val readingHabitId = habitDao.findActiveHabitByTitle("Her gün kitap oku")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = readerId,
                    type = HabitType.GOOD,
                    title = "Her gün kitap oku",
                    iconKey = "menu_book",
                    targetValue = 20.0,
                    targetUnit = "sayfa",
                    cueTimeMinute = 21 * 60 + 30,
                    cueLocation = "Başucu lambasının yanında",
                    temptationBundle = "Sıcak papatya çayı eşliğinde okumak",
                    motivationRitual = "Telefonu sessize alıp başka odaya bırakmak",
                    twoMinuteVersion = "Kitabı aç ve sadece 1 sayfa oku",
                    currentStageIndex = 1,
                    microRewardText = "Günün sakin kapanışında kendine küçük bir tebessüm et"
                )
            )
            habitDao.insertStack(
                HabitStackEntity(newHabitId = id, anchorDescription = "Akşam bitki çayımı koyduktan")
            )
            habitDao.insertStages(
                listOf(
                    HabitStageEntity(habitId = id, stageOrder = 1, label = "1. Safha (Çok Kolay)", actionDescription = "Günde 1 sayfa kitap oku"),
                    HabitStageEntity(habitId = id, stageOrder = 2, label = "2. Safha (Kolay)", actionDescription = "Günde 10 sayfa oku"),
                    HabitStageEntity(habitId = id, stageOrder = 3, label = "3. Safha (Orta)", actionDescription = "Günde 20 sayfa odaklanarak oku")
                )
            )
            // Son 21 gunde zengin zincir + bugun 25 sayfa
            listOf(20, 19, 18, 16, 15, 14, 13, 11, 10, 9, 8, 6, 4, 3, 2, 1, 0).forEach { offset ->
                val status = if (offset in 0..4 || offset % 3 != 0) HabitLogStatus.FULL else HabitLogStatus.TWO_MINUTE
                val pages = when {
                    offset == 0 -> 25.0
                    status == HabitLogStatus.FULL -> (20 + (offset % 4) * 5).toDouble()
                    else -> 8.0
                }
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = status,
                        measuredValue = pages,
                        votesEarned = 1,
                        perceivedDifficulty = 1
                    )
                )
            }
            id
        }

        // A2) Sayısal Kötü Alışkanlık — Sigara (günlük limit ≤ 10 adet)
        habitDao.findActiveHabitByTitle("Sigara")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = athleteId,
                    type = HabitType.BAD,
                    title = "Sigara",
                    iconKey = "smoke_free",
                    targetValue = 10.0,
                    targetUnit = "adet",
                    triggerEnvironmentNote = "Paketi çalışma masamdan uzak bir dolaba koy",
                    avoidanceBenefitLabel = "Daha rahat nefes ve aylık ciddi tasarruf",
                    commitmentNote = "Şu anki istek 3 dakika içinde sönecek. Bir bardak soğuk su iç ve nefes al."
                )
            )
            val dailyCounts = listOf(
                13 to 15.0, 12 to 14.0, 11 to 13.0, 10 to 12.0, 9 to 11.0,
                8 to 10.0, 7 to 9.0, 6 to 10.0, 5 to 8.0, 4 to 9.0,
                3 to 8.0, 2 to 7.0, 1 to 7.0, 0 to 6.0
            )
            dailyCounts.forEach { (offset, count) ->
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = if (count <= 10.0) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED,
                        measuredValue = count,
                        votesEarned = if (count <= 10.0) 1 else 0
                    )
                )
            }
            id
        }

        // A3) Sayısal İyi Alışkanlık — Günlük su tüketimi (hedef 8 bardak)
        habitDao.findActiveHabitByTitle("Günlük su tüketimi")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = athleteId,
                    type = HabitType.GOOD,
                    title = "Günlük su tüketimi",
                    iconKey = "water_drop",
                    targetValue = 8.0,
                    targetUnit = "bardak",
                    cueTimeMinute = 9 * 60,
                    cueLocation = "Çalışma masamda cam sürahi",
                    twoMinuteVersion = "Sadece 1 büyük bardak su iç"
                )
            )
            listOf(
                10 to 7.0, 9 to 8.0, 8 to 8.0, 7 to 6.0, 6 to 9.0,
                5 to 8.0, 4 to 8.0, 3 to 7.0, 2 to 8.0, 1 to 9.0, 0 to 5.0
            ).forEach { (offset, glasses) ->
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = if (glasses >= 8.0) HabitLogStatus.FULL else HabitLogStatus.TWO_MINUTE,
                        measuredValue = glasses,
                        votesEarned = 1
                    )
                )
            }
            id
        }

        // A4) Kötü Alışkanlık — Oyun oynamamak (Bırakma / Temiz Gün + Dürtü desteği)
        habitDao.findActiveHabitByTitle("Oyun oynamamak")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = mindfulId,
                    type = HabitType.BAD,
                    title = "Oyun oynamamak",
                    iconKey = "sports_esports",
                    triggerEnvironmentNote = "Akşam 19:00 sonrası bilgisayar yerine kitap veya yürüyüş seç",
                    avoidanceBenefitLabel = "Haftada +12 saat gerçek odak ve huzurlu zihin",
                    commitmentNote = "Kısa dopamin yerine uzun vadeli özgürlüğümü seçiyorum."
                )
            )
            listOf(10, 9, 8, 6, 5, 4, 3, 2, 1).forEach { offset ->
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = HabitLogStatus.AVOIDED,
                        votesEarned = 1
                    )
                )
            }
            id
        }

        // B) Asla İki Kez Atlama (Toparlanma Modu) aktif! (Dün kaçırıldı ama 2 gün önce yapıldı)
        habitDao.findActiveHabitByTitle("Sabah yürüyüşü ve esneme")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = athleteId,
                    type = HabitType.GOOD,
                    title = "Sabah yürüyüşü ve esneme",
                    cueTimeMinute = 7 * 60 + 30,
                    cueLocation = "Kapı önünde",
                    temptationBundle = "Sadece yürürken sevdiğim podcast'i dinlemek",
                    motivationRitual = "Pencereyi açıp 1 dakika temiz hava almak",
                    twoMinuteVersion = "Spor ayakkabılarını giy ve kapıdan dışarı çık",
                    currentStageIndex = 2,
                    microRewardText = "Dönüşte taze kahveni keyifle demle"
                )
            )
            habitDao.insertStack(
                HabitStackEntity(newHabitId = id, anchorDescription = "Sabah bir bardak su içtikten")
            )
            habitDao.insertStages(
                listOf(
                    HabitStageEntity(habitId = id, stageOrder = 1, label = "1. Safha (Çok Kolay)", actionDescription = "Ayakkabıları giyip 2 dk kapı önünde yürü"),
                    HabitStageEntity(habitId = id, stageOrder = 2, label = "2. Safha (Kolay)", actionDescription = "10 dakika tempolu yürüyüş yap"),
                    HabitStageEntity(habitId = id, stageOrder = 3, label = "3. Safha (Orta)", actionDescription = "25 dakika yürüyüş ve esneme")
                )
            )
            // Dun (offset=1) ve bugun (offset=0) bos, 2 gun once (offset=2) tamamlanmis -> Toparlanma Modu!
            listOf(15, 14, 12, 11, 10, 8, 7, 5, 4, 3, 2).forEach { offset ->
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = if (offset == 5) HabitLogStatus.TWO_MINUTE else HabitLogStatus.FULL,
                        votesEarned = 1
                    )
                )
            }
            id
        }

        // C) 2 Dakika versiyonuyla düzenli korunan farkındalık alışkanlığı
        val breathHabitId = habitDao.findActiveHabitByTitle("3 derin nefes molası")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = mindfulId,
                    type = HabitType.GOOD,
                    title = "3 derin nefes molası",
                    cueTimeMinute = 13 * 60,
                    cueLocation = "Çalışma masamda",
                    temptationBundle = "Omuzlarını gevşetip pencereden dışarı bakmak",
                    twoMinuteVersion = "Gözlerini kapat ve 3 yavaş nefes al",
                    currentStageIndex = 1,
                    microRewardText = "Zihindeki ferahlığı 5 saniye boyunca fark et"
                )
            )
            habitDao.insertStack(
                HabitStackEntity(newHabitId = id, anchorDescription = "Öğle yemeğinden")
            )
            listOf(14, 13, 12, 10, 9, 8, 6, 5, 4, 2, 1, 0).forEach { offset ->
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = if (offset == 0) HabitLogStatus.TWO_MINUTE else HabitLogStatus.FULL,
                        votesEarned = 1
                    )
                )
            }
            id
        }

        // D) Kötü Alışkanlık Bırakma Modülü (Kaçınma Sayacı + 10 sn Dürtü Geciktirici + Sözleşme)
        val badHabitId = habitDao.findActiveHabitByTitle("Yatakta telefon kaydırmamak")?.id ?: run {
            val id = habitDao.insertHabit(
                HabitEntity(
                    identityId = mindfulId,
                    type = HabitType.BAD,
                    title = "Yatakta telefon kaydırmamak",
                    cueTimeMinute = 22 * 60 + 30,
                    triggerEnvironmentNote = "Telefonu yatak odası dışındaki masada şarja bırak",
                    avoidanceBenefitLabel = "Günde +45 dk derin uyku ve berrak sabahlar",
                    commitmentNote = "Bu dürtü 10 saniye içinde hafifleyecek. Yarın sabah dinç ve huzurlu uyanmayı seçiyorum."
                )
            )
            habitDao.insertContract(
                ContractEntity(
                    habitId = id,
                    partnerName = "Deniz",
                    commitmentStatement = "Saat 22:30 sonrası telefonu yatak odasına almayacağım.",
                    consequenceNote = "2 gün üst üste aksatırsam bir sonraki buluşmada kahveler benden."
                )
            )
            // Bugun henuz isaretlenmemis -> kullanici "Durtu geldi" veya "Bugun kacindim" akislarini deneyebilir!
            listOf(12, 11, 9, 8, 6, 4, 3, 2, 1).forEach { offset ->
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = id,
                        dateEpochDay = today - offset,
                        status = HabitLogStatus.AVOIDED,
                        votesEarned = 1
                    )
                )
            }
            id
        }

        // 3. Skor Karti Ornekleri
        if (habitDao.countIdentities() <= 3) {
            listOf(
                "Sabah uyanınca 1 bardak su içmek" to ScorecardRating.POSITIVE,
                "Kahvaltıdan önce sosyal medyaya bakmak" to ScorecardRating.NEGATIVE,
                "Öğleden sonra filtre kahve içmek" to ScorecardRating.NEUTRAL,
                "22:00'de bildirimleri sessize almak" to ScorecardRating.POSITIVE
            ).forEach { (behavior, rating) ->
                habitDao.insertScorecardItem(ScorecardItemEntity(behavior = behavior, rating = rating))
            }
        }

        // 4. 3 Soru Anlik Farkindalik Kayitlari (Sadece henuz hic kayit yoksa ekle)
        if (awarenessDao.countEntries() == 0) {
            val actWork = awarenessDao.findActivityIdByName("Çalışıyorum")
            val actPhone = awarenessDao.findActivityIdByName("Telefondayım")
            val actRest = awarenessDao.findActivityIdByName("Dinleniyorum")
            val actRead = awarenessDao.findActivityIdByName("Okuma / Öğrenme")

            val emoAnxiety = awarenessDao.findEmotionIdByName("Kaygı")
            val emoImpatience = awarenessDao.findEmotionIdByName("Sabırsızlık")
            val emoTired = awarenessDao.findEmotionIdByName("Yorgunluk")
            val emoOverwhelmed = awarenessDao.findEmotionIdByName("Bunalmışlık")
            val emoCalm = awarenessDao.findEmotionIdByName("Huzur")
            val emoGratitude = awarenessDao.findEmotionIdByName("Şükran")
            val emoCuriosity = awarenessDao.findEmotionIdByName("Merak")

            val thoughtNotEnoughTime = awarenessDao.findThoughtIdByText("Yetişemeyeceğim")
            val thoughtRuined = awarenessDao.findThoughtIdByText("Bugün aksattım, her şey boşa gitti")
            val thoughtSmallStep = awarenessDao.findThoughtIdByText("Şu an küçük bir adım da yeterli")
            val thoughtDiscipline = awarenessDao.findThoughtIdByText("Yeterince disiplinli değilim")

            // Kayit 1: 2 saat once — Calisirken kaygi & felaketlestirme
            val emotions1 = buildMap {
                emoAnxiety?.let { put(it, 7) }
                emoImpatience?.let { put(it, 6) }
            }
            awarenessDao.saveFullAwarenessEntry(
                entry = AwarenessEntryEntity(
                    createdAt = now - 2 * hourMs,
                    activityId = actWork,
                    activityCustomText = "Haftalık raporu hazırlıyorum",
                    emotionNote = "Göğsümde hafif sıkışma ve acele hissi",
                    overallIntensity = 7,
                    thoughtId = thoughtNotEnoughTime,
                    thoughtCategoryId = 1L,
                    thoughtNote = "Hepsini aynı anda düşünmek yerine sadece ilk 10 dakikalık bölüme odaklandım.",
                    linkedIdentityId = mindfulId,
                    isUrgeTriggered = false
                ),
                selectedEmotions = emotions1,
                nowMillis = now - 2 * hourMs
            )

            // Kayit 2: Dun gece — Durtu ani kaydi (Yatakta telefon kaydirmamak ile bagli)
            val emotions2 = buildMap {
                emoTired?.let { put(it, 8) }
                emoOverwhelmed?.let { put(it, 6) }
            }
            awarenessDao.saveFullAwarenessEntry(
                entry = AwarenessEntryEntity(
                    createdAt = now - 16 * hourMs,
                    activityId = actPhone,
                    activityCustomText = "Uyumadan önce ekrana uzandım",
                    emotionNote = "Zihnim yorgun ama uyarılma arıyor",
                    overallIntensity = 7,
                    thoughtId = thoughtRuined,
                    thoughtCategoryId = 3L,
                    thoughtNote = "10 saniye nefes alıp telefonu salona bıraktım; dürtü dalga gibi çekildi.",
                    linkedHabitId = badHabitId,
                    linkedIdentityId = mindfulId,
                    isUrgeTriggered = true
                ),
                selectedEmotions = emotions2,
                nowMillis = now - 16 * hourMs
            )

            // Kayit 3: Dun ogle — Besleyici farkindalik ani
            val emotions3 = buildMap {
                emoCalm?.let { put(it, 8) }
                emoGratitude?.let { put(it, 7) }
            }
            awarenessDao.saveFullAwarenessEntry(
                entry = AwarenessEntryEntity(
                    createdAt = now - 25 * hourMs,
                    activityId = actRest,
                    activityCustomText = "Pencereden dışarı bakarak 3 nefes",
                    emotionNote = "Omuzlarım gevşedi, nefesim yavaşladı",
                    overallIntensity = 8,
                    thoughtId = thoughtSmallStep,
                    thoughtNote = "Kısa molalar günün temposunu yumuşatıyor.",
                    linkedHabitId = breathHabitId,
                    linkedIdentityId = mindfulId,
                    isUrgeTriggered = false
                ),
                selectedEmotions = emotions3,
                nowMillis = now - 25 * hourMs
            )

            // Kayit 4: 2 gun once — Okuma aliskanligi + 2 dk kuralinin etkisi
            val emotions4 = buildMap {
                emoCuriosity?.let { put(it, 7) }
                emoCalm?.let { put(it, 6) }
            }
            awarenessDao.saveFullAwarenessEntry(
                entry = AwarenessEntryEntity(
                    createdAt = now - 44 * hourMs,
                    activityId = actRead,
                    activityCustomText = "Başucu kitabından 1 sayfa niyeti",
                    emotionNote = "Başlamadan önce isteksizdim, 2. sayfada merak uyandı",
                    overallIntensity = 6,
                    thoughtId = thoughtDiscipline,
                    thoughtCategoryId = 4L,
                    thoughtNote = "Sadece 1 sayfa diye açtım ama kendiliğinden 8 sayfa okudum.",
                    linkedHabitId = readingHabitId,
                    linkedIdentityId = readerId,
                    isUrgeTriggered = false
                ),
                selectedEmotions = emotions4,
                nowMillis = now - 44 * hourMs
            )
        }

        // 5. "Gunde Bir Satir" Yansima Gunlugu
        awarenessDao.upsertReflectionNote(
            ReflectionNoteEntity(
                dateEpochDay = today,
                content = SAMPLE_REFLECTION_CONTENT
            )
        )

        // 6. Ornek Hedefler (4 zaman dilimi + aliskanliga bagli & serbest)
        SampleGoalsSeeder.seedIfNeeded(database)

        // 7. Hafta ici Sirkadiyen Toparlanma aliskanligi + Rahip Modu notu + 5 Kriz Karti
        ProtocolMigrationSeeder.seedIfNeeded(database)

        return true
    }

    data class SampleRemovalResult(
        val removedHabits: Int,
        val removedAwarenessEntries: Int,
        val removedIdentities: Int,
        val removedScorecardItems: Int
    ) {
        val totalRemoved: Int
            get() = removedHabits + removedAwarenessEntries + removedIdentities + removedScorecardItems
    }

    private val SAMPLE_HABIT_TITLES = listOf(
        "Her gün kitap oku",
        "Sigara",
        "Günlük su tüketimi",
        "Oyun oynamamak",
        "Sabah yürüyüşü ve esneme",
        "3 derin nefes molası",
        "Yatakta telefon kaydırmamak"
    )

    private val SAMPLE_IDENTITY_TITLES = listOf(
        "Düzenli okuyan biri",
        "Sakin ve farkında biri",
        "Sağlıklı yaşayan bir sporcu"
    )

    private val SAMPLE_SCORECARD_BEHAVIORS = listOf(
        "Sabah uyanınca 1 bardak su içmek",
        "Kahvaltıdan önce sosyal medyaya bakmak",
        "Öğleden sonra filtre kahve içmek",
        "22:00'de bildirimleri sessize almak"
    )

    private val SAMPLE_AWARENESS_SIGNATURES = listOf(
        "Haftalık raporu hazırlıyorum" to "Göğsümde hafif sıkışma ve acele hissi",
        "Uyumadan önce ekrana uzandım" to "Zihnim yorgun ama uyarılma arıyor",
        "Pencereden dışarı bakarak 3 nefes" to "Omuzlarım gevşedi, nefesim yavaşladı",
        "Başucu kitabından 1 sayfa niyeti" to "Başlamadan önce isteksizdim, 2. sayfada merak uyandı"
    )

    private const val SAMPLE_REFLECTION_CONTENT =
        "Mükemmel olmaya çalışmak yerine 2 dakikalık küçük adımı seçmek günümü hafifletti."

    /**
     * Sadece uygulama tarafindan yuklenen ornek verileri temizler; kullanicinin kendi
     * olusturdugu aliskanliklara, kimliklere ve farkindalik kayitlarina dokunmaz.
     */
    suspend fun removeOnlySampleData(database: KimlikIzDatabase): SampleRemovalResult {
        val habitDao = database.habitDao()
        val awarenessDao = database.awarenessDao()

        var removedHabits = 0
        var removedAwareness = 0
        var removedIdentities = 0
        var removedScorecard = 0

        SAMPLE_AWARENESS_SIGNATURES.forEach { (activityText, emotionNote) ->
            removedAwareness += awarenessDao.deleteEntriesMatchingSample(activityText, emotionNote)
        }
        awarenessDao.deleteReflectionsMatchingContent(SAMPLE_REFLECTION_CONTENT)

        SAMPLE_HABIT_TITLES.forEach { title ->
            removedHabits += habitDao.deleteHabitsByTitle(title)
        }

        SAMPLE_SCORECARD_BEHAVIORS.forEach { behavior ->
            removedScorecard += habitDao.deleteScorecardItemsByBehavior(behavior)
        }

        // Kullanicinin kendi ekledigi bir aliskanlik bu kimlige bagli degilse ornek kimligi de kaldir
        SAMPLE_IDENTITY_TITLES.forEach { title ->
            val identity = habitDao.findIdentityByTitle(title)
            if (identity != null && habitDao.countHabitsForIdentity(identity.id) == 0) {
                removedIdentities += habitDao.deleteIdentityById(identity.id)
            }
        }

        return SampleRemovalResult(
            removedHabits = removedHabits,
            removedAwarenessEntries = removedAwareness,
            removedIdentities = removedIdentities,
            removedScorecardItems = removedScorecard
        )
    }

    /**
     * Tum kullanici verilerini sifirlar ve sadece varsayilan Turkce duygu/aktivite katalogunu korur.
     */
    suspend fun clearAllUserData(database: KimlikIzDatabase) {
        val habitDao = database.habitDao()
        val awarenessDao = database.awarenessDao()

        awarenessDao.clearAllEntryEmotions()
        awarenessDao.clearAllAwarenessEntries()
        awarenessDao.clearAllReflections()
        habitDao.clearAllContracts()
        habitDao.clearAllHabitLogs()
        habitDao.clearAllHabitStages()
        habitDao.clearAllHabitStacks()
        habitDao.clearAllHabits()
        habitDao.clearAllIdentities()
        habitDao.clearAllScorecardItems()
        database.planAndReviewDao().run {
            clearAllNotes()
            clearAllDailyTasks()
            clearAllWeeklyReviews()
            clearAllCookieJarEntries()
            clearAllGoals()
            clearAllRoutines()
            clearAllRewardVaultEntries()
        }
        DefaultCatalogSeeder.seedIfNeeded(database)
    }
}
