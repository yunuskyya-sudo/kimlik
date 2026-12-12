package com.example.data.local

import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.domain.model.LocalDayHelper

/**
 * Protokol sekmesindeki degerli icerikleri gercek kullanim alanlarina tasir:
 * 1) "15 dk Sirkadiyen Toparlanma" -> Hafta ici (Pzt–Cum) aktif aliskanlik
 * 2) "21 Günlük Rahip Modu Protokolü" -> Notlar icinde sabitli rehber notu
 * 3) "Kriz ve Saha Kontrolü" -> Notlar icinde 5 profesyonel kriz karti
 *
 * Tamamen idempotenttir: ayni basliktaki aliskanlik veya not zaten varsa tekrar eklemez.
 */
object ProtocolMigrationSeeder {

    const val CIRCADIAN_HABIT_TITLE = "15 dk Sirkadiyen Toparlanma"
    const val MONK_MODE_NOTE_TITLE = "21 Günlük Rahip Modu Protokolü"
    const val CATEGORY_CRISIS = "Kriz & Kontrol"
    const val CATEGORY_MONK_MODE = "Rahip Modu"

    suspend fun seedIfNeeded(database: KimlikIzDatabase) {
        seedCircadianWeekdayHabit(database)
        seedProtocolNotes(database)
    }

    private suspend fun seedCircadianWeekdayHabit(database: KimlikIzDatabase) {
        val habitDao = database.habitDao()
        if (habitDao.findActiveHabitByTitle(CIRCADIAN_HABIT_TITLE) != null) return

        val identityTitle = "Sakin ve farkında biri"
        val existingIdentity = habitDao.findIdentityByTitle(identityTitle)
        val identityId = existingIdentity?.id ?: run {
            val inserted = habitDao.insertIdentity(
                IdentityEntity(
                    title = identityTitle,
                    subtitle = "Duygularını yargılamadan gözlemleyen ve enerjisini koruyan",
                    iconKey = "spa",
                    totalVotes = 10
                )
            )
            if (inserted > 0L) inserted else habitDao.findIdentityByTitle(identityTitle)?.id
        }

        val habitId = habitDao.insertHabit(
            HabitEntity(
                identityId = identityId,
                type = HabitType.GOOD,
                title = CIRCADIAN_HABIT_TITLE,
                cueTimeMinute = 17 * 60 + 30,
                cueLocation = "Balkon / Pencere önü",
                temptationBundle = "Temiz hava eşliğinde 5 dakika zihni boşaltmak",
                motivationRitual = "17:30'da bilgisayarı kapatıp hemen ayağa kalkmak",
                twoMinuteVersion = "Yüzüne soğuk su çarp ve 1 büyük bardak su iç",
                currentStageIndex = 1,
                microRewardText = "Akşam bloklarına zinde ve berrak bir zihinle geç",
                promptQuestion = "Hafta içi 15 dk sirkadiyen toparlanma yaptın mı?",
                frequencyPerWeek = 5,
                activeDaysMask = HabitEntity.WEEKDAYS_MASK,
                drivingReasons = "Mesai sonrası kortizolü ve ekran yorgunluğunu sıfırlayarak akşamı verimli geçirmek.",
                obstaclePlan = "1) Yüzüne ve ensene 4–5 kez soğuk su çarp.\n2) Büyük bir bardak su iç.\n3) 5 dakika pencere veya balkonda temiz hava + derin nefes al.",
                iconKey = "water_drop"
            )
        )

        habitDao.insertStack(
            HabitStackEntity(
                newHabitId = habitId,
                anchorDescription = "Hafta içi 17:30'da iş bilgisayarını kapattıktan"
            )
        )
        habitDao.insertStages(
            listOf(
                HabitStageEntity(
                    habitId = habitId,
                    stageOrder = 1,
                    label = "1. Safha (Çok Kolay)",
                    actionDescription = "Soğuk su + 1 büyük bardak su ile ekranı bırak"
                ),
                HabitStageEntity(
                    habitId = habitId,
                    stageOrder = 2,
                    label = "2. Safha (Kolay)",
                    actionDescription = "Soğuk su + su + 5 dk balkon/pencere nefes molası"
                ),
                HabitStageEntity(
                    habitId = habitId,
                    stageOrder = 3,
                    label = "3. Safha (Tam Protokol)",
                    actionDescription = "Tam 15 dk ekransız sirkadiyen sıfırlama ve kısa yürüyüş"
                )
            )
        )

        // Son 10 gun icindeki hafta ici gunlere ornek iz ekle (bugun hafta sonuysa bugunu atla)
        val today = LocalDayHelper.todayEpochDay()
        for (offset in 1..10) {
            val epochDay = today - offset
            val dow = LocalDayHelper.dayOfWeekIndexFromEpochDay(epochDay)
            if (dow in 0..4 && offset != 7) {
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = habitId,
                        dateEpochDay = epochDay,
                        status = if (offset == 4) HabitLogStatus.TWO_MINUTE else HabitLogStatus.FULL,
                        votesEarned = 1,
                        perceivedDifficulty = 2
                    )
                )
            }
        }
    }

    private suspend fun seedProtocolNotes(database: KimlikIzDatabase) {
        val dao = database.planAndReviewDao()
        val existingTitles = dao.getAllNotesOnce()
            .map { it.title.trim().lowercase() }
            .toSet()

        val now = System.currentTimeMillis()
        val entries = buildProtocolNoteSpecs()

        entries.forEachIndexed { idx, spec ->
            if (spec.title.trim().lowercase() !in existingTitles) {
                // Kriz kartlari ve Rahip Modu ustte duzenli sirada gorunsun
                val ts = now - (idx * 1_000L)
                dao.upsertNote(
                    PersonalNoteEntity(
                        title = spec.title,
                        content = spec.content,
                        category = spec.category,
                        isPinned = spec.isPinned,
                        updatedAt = ts,
                        createdAt = ts
                    )
                )
            }
        }
    }

    private data class ProtocolNoteSpec(
        val title: String,
        val category: String,
        val isPinned: Boolean,
        val content: String
    )

    private fun buildProtocolNoteSpecs(): List<ProtocolNoteSpec> = listOf(
        ProtocolNoteSpec(
            title = "Kriz Kartı 1 · Biyolojik Kontrol",
            category = CATEGORY_CRISIS,
            isPinned = true,
            content = """
                DURUM TESPİTİ
                Ani bunalma, istek dalgası veya "her şeyi bırakma" dürtüsü geldiğinde karar vermeden önce biyolojiyi kontrol et.

                KRİTİK SORU
                Şu an hissettiğim şey gerçek bir kriz mi, yoksa yorgunluk, susuzluk veya dopamin düşüşü mü?

                HEMEN UYGULA
                • 1 büyük bardak soğuk su iç ve yüzüne soğuk su çarp.
                • 90 saniye ekrandan uzaklaş; 4 sn nefes al – 6 sn ver (3 tur).
                • Fiziksel durumun netleşmeden hiçbir dürtüsel karar alma.

                HATIRLATMA
                Yorgun beyin küçük engelleri felaket gibi abartır. Önce bedeni regüle et, sonra düşün.
            """.trimIndent()
        ),
        ProtocolNoteSpec(
            title = "Kriz Kartı 2 · %40 Kuralı Kontrolü",
            category = CATEGORY_CRISIS,
            isPinned = true,
            content = """
                DURUM TESPİTİ
                Zorlu bir görevde, sporda veya irade sınavında zihin "bitti, daha fazla yapamam" alarmı çalmaya başladığında aç.

                KRİTİK SORU
                Zihnim konfor için erken alarm mı veriyor? Sadece %5–10 daha ileri itebilir miyim?

                HEMEN UYGULA
                • Bırakma kararını 5 dakika ertele ve sadece tek bir küçük adım daha at.
                • Geçmişte aştığın zor bir anı hatırla; kapasitenin henüz %40'ındasın.
                • Kusursuz sonuç değil, sürtünmenin içinden geçmek ödülü getirir.

                HATIRLATMA
                İlk durma isteği fiziksel sınır değil, konfor bölgesinin koruma refleksidir.
            """.trimIndent()
        ),
        ProtocolNoteSpec(
            title = "Kriz Kartı 3 · Çerçeve & Merkez Kontrolü",
            category = CATEGORY_CRISIS,
            isPinned = true,
            content = """
                DURUM TESPİTİ
                Sosyal gerilim, eleştiri, kıyaslama veya onay beklentisi anında duygusal tepki vermeden önce dur.

                KRİTİK SORU
                Bu tepkiyi kendi merkezimden ve sakinliğimden mi veriyorum, yoksa onay arayışıyla mı?

                HEMEN UYGULA
                • Konuşmadan veya mesaj atmadan önce 10 saniye sessiz kal.
                • Omuzlarını gevşet, ses tonunu yavaşlat ve nefesini derinleştir.
                • Başkasının acelesini veya duygusal fırtınasını kendi gündemin yapma.

                HATIRLATMA
                Merkezinde kalan insan tepki vermez; bilinçli karşılık verir.
            """.trimIndent()
        ),
        ProtocolNoteSpec(
            title = "Kriz Kartı 4 · SAMR / DEER Filtresi",
            category = CATEGORY_CRISIS,
            isPinned = true,
            content = """
                DURUM TESPİTİ
                Haklı çıkmaya çalışırken, uzun açıklamalar yaparken veya kendini savunma döngüsüne girerken aç.

                KRİTİK SORU
                Gereksiz açıklama, savunma veya tartışma tuzağına (Defend, Explain, Excuse, Rationalize) düşüyor muyum?

                HEMEN UYGULA
                • Sınırını tek ve net bir cümleyle ifade et; ek savunma paragrafı yazma.
                • Duygusal tartışmayı besleme; gerekirse "Bunu sakin kafayla konuşalım" deyip kapat.
                • Enerjini haklı görünmeye değil, doğru eylemi sürdürmeye ayır.

                HATIRLATMA
                Fazla açıklama gücü azaltır; netlik ve sakin duruş çerçeveyi korur.
            """.trimIndent()
        ),
        ProtocolNoteSpec(
            title = "Kriz Kartı 5 · Ana Yemek vs. Tatlı",
            category = CATEGORY_CRISIS,
            isPinned = true,
            content = """
                DURUM TESPİTİ
                Dikkat dağıtıcılar, pasif eğlence, oyun veya hızlı dopamin kaynakları ana hedeflerinin önüne geçtiğinde aç.

                KRİTİK SORU
                Bugün önce kendi krallığımı ve ana hedeflerimi (iş, spor, gelişim) korudum mu?

                HEMEN UYGULA
                • Bugünün 3 ana önceliğini kontrol et; bitmeden "tatlı"ya geçme.
                • Telefonu görüş alanından çıkar ve 25 dakikalık tek odak bloğu başlat.
                • Eğlence ve dinlenmeyi kaçış olarak değil, hak edilmiş ödül olarak konumlandır.

                HATIRLATMA
                Önce ana yemek, sonra tatlı. Krallığını inşa edenler önce en zor bloğu bitirir.
            """.trimIndent()
        ),
        ProtocolNoteSpec(
            title = MONK_MODE_NOTE_TITLE,
            category = CATEGORY_MONK_MODE,
            isPinned = true,
            content = """
                AMAÇ
                21 günlük yüksek odak dönemi boyunca dikkat dağıtıcıları sadeleştirerek iradeyi, zaman yönetimini ve öz-saygıyı yeniden inşa etmek.

                FAZ 1 · ZAMAN DENETİMİ (GÜN 1–7)
                • Günlük zaman kaçaklarını (pasif kaydırma, gereksiz bildirimler) tespit et.
                • Hafta içi 17:30 ekran çıkışını ve 15 dk sirkadiyen toparlanmayı kilitle.
                • Plan sekmesindeki günlük 5 saatlik blok şablonunu her gün takip et.

                FAZ 2 · BLOKLAMA & İZOLASYON (GÜN 8–14)
                • Dikkat dağıtıcı uygulama ve bildirimleri çalışma saatlerinde tamamen izole et.
                • Derin odak bloklarında (08:00–17:30) tek görev disiplini uygula.
                • Akşam 22:00 dijital kapanışıyla telefonu uyku odasından çıkar.

                FAZ 3 · ZİRVE EFOR & TAM DİNLENME (GÜN 15–21)
                • Zirve üretim ile suçluluksuz kaliteli dinlenme dengesini oturt.
                • Haftada 1 bilinçli dinlenme hakkını kaliteli yürüyüş, kitap ve uykuyla değerlendir.
                • 21. gün sonunda kazandığın yeni kimliği kalıcı standart haline getir.

                HEMEN UYGULA
                • Her sabah günün 3 ana önceliğini Plan sekmesine yaz.
                • Zorlandığın anda Kriz Kartları 1–5'ten ilgili kartı aç ve 2 dakikalık adımı uygula.
            """.trimIndent()
        )
    )
}
