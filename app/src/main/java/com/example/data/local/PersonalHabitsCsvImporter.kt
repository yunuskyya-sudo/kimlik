package com.example.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CsvImportResult(
    val habitsImported: Int,
    val logsImported: Int,
    val identitiesCreated: Int
)

/**
 * Loop Habit Tracker CSV (Habits.csv + Checkmarks.csv) iceri aktaricisi.
 * Kullanicinin kendi 13 aliskanligini ve 90 gunluk tum gecmis verilerini
 * eksiksiz, sayisal olcumlerle (sigara adedi, kitap suresi, dis fircalama) yukler.
 */
object PersonalHabitsCsvImporter {

    internal data class HabitMetaTemplate(
        val identityTitle: String,
        val identitySubtitle: String,
        val identityIcon: String,
        val habitType: HabitType,
        val drivingReasons: String,
        val obstaclePlan: String,
        val twoMinuteVersion: String,
        val cueLocation: String,
        val temptationBundle: String,
        val avoidanceBenefit: String,
        val commitmentNote: String,
        val microReward: String
    )

    internal fun templateForHabit(name: String, colorHex: String): HabitMetaTemplate {
        val lower = name.lowercase()
        return when {
            lower.contains("sigara") -> HabitMetaTemplate(
                identityTitle = "Özgür ve İradeli Biri",
                identitySubtitle = "Dürtülerini yöneten, zamanına ve sağlığına sahip çıkan",
                identityIcon = "shield",
                habitType = HabitType.BAD,
                drivingReasons = "Nefes kapasitemi geri kazanmak, sabahları dinç uyanmak, bütçemi korumak ve nikotinin kontrolünden çıkmak.",
                obstaclePlan = "İçme isteği geldiğinde 10 saniye yavaş nefes al, 1 bardak su iç ve 5 dakika ertele.",
                twoMinuteVersion = "İstek geldiğinde pakete uzanmadan önce 10 derin nefes al",
                cueLocation = "Stresli anlar ve kahve sonrası",
                temptationBundle = "Sigara yerine sıcak bitki çayı veya soğuk suyla mola ver",
                avoidanceBenefit = "Daha temiz nefes, yüksek enerji ve günlük maddi tasarruf",
                commitmentNote = "Bu dürtü 3 dakika içinde zayıflayacak. Her azalan dal özgürlüğüme bir oydur.",
                microReward = "Gün sonunda azalan her dalı gururla işaretle"
            )
            lower.contains("oyun") -> HabitMetaTemplate(
                identityTitle = "Özgür ve İradeli Biri",
                identitySubtitle = "Dürtülerini yöneten, zamanına ve sağlığına sahip çıkan",
                identityIcon = "shield",
                habitType = HabitType.BAD,
                drivingReasons = "Gerçek hayattaki hedeflerime odaklanmak, saatlerimi ekranda tüketmemek ve zihinsel berraklığımı korumak.",
                obstaclePlan = "Can sıkıntısı veya kaçış isteği geldiğinde bilgisayardan kalk, 5 dakika yürüyüş yap veya 1 sayfa kitap aç.",
                twoMinuteVersion = "Oyun kısayollarını gizle, canın sıkılınca masadan kalk",
                cueLocation = "Akşam boş zamanları / bilgisayar başı",
                temptationBundle = "Oyun yerine sevdiğin bir podcast veya kitapla dinlen",
                avoidanceBenefit = "Günde +2 saat geri kazanılan odak ve gerçek hayat başarısı",
                commitmentNote = "Kısa süreli dopamin yerine gerçek hayatımda seviye atlamayı seçiyorum.",
                microReward = "Oyunsuz geçen her akşam ertesi günün enerjisini kutla"
            )
            lower.contains("testosteron") -> HabitMetaTemplate(
                identityTitle = "Özgür ve İradeli Biri",
                identitySubtitle = "Dürtülerini yöneten, zamanına ve sağlığına sahip çıkan",
                identityIcon = "shield",
                habitType = HabitType.BAD,
                drivingReasons = "Enerjimi, özgüvenimi ve odak gücümü anlık dürtülere harcamadan yüksek tutmak.",
                obstaclePlan = "Tetikleyici geldiğinde telefonu bırak, soğuk suyla yüzünü yıka ve odadan çık.",
                twoMinuteVersion = "Dürtü anında 10 şınav çek veya odadan çıkıp su iç",
                cueLocation = "Yalnız kalınan gece saatleri / telefon ekranı",
                temptationBundle = "Yüksek enerjiyi spora ve üretken projelere yönlendir",
                avoidanceBenefit = "Yüksek zihinsel berraklık, disiplin ve özsaygı",
                commitmentNote = "Anlık dürtü geçicidir; özsaygım ve iradem kalıcıdır.",
                microReward = "İradeni koruduğun her gün kendini güçlü hisset"
            )
            lower.contains("anime") -> HabitMetaTemplate(
                identityTitle = "Özgür ve İradeli Biri",
                identitySubtitle = "Dürtülerini yöneten, zamanına ve sağlığına sahip çıkan",
                identityIcon = "shield",
                habitType = HabitType.BAD,
                drivingReasons = "Bölüm üstüne bölüm izleyip uyku ve çalışma düzenimi bozmamak, zamanımı bilinçli kullanmak.",
                obstaclePlan = "İzleme isteği geldiğinde tarayıcı sekmesini kapat ve yarının planına göz at.",
                twoMinuteVersion = "Siteyi açmadan önce 10 saniye dur ve 'Şu an neye ihtiyacım var?' diye sor",
                cueLocation = "Gece saatleri / dinlenme molası",
                temptationBundle = "Pasif ekran yerine kaliteli okuma veya dinlendirici müzik seç",
                avoidanceBenefit = "Düzenli uyku ve bölünmeyen zihinsel odak",
                commitmentNote = "Kendi hikayemin başrolü olmayı, başkasının hikayesini izlemeye tercih ediyorum.",
                microReward = "Ekranı erken kapattığında dingin uykunun tadını çıkar"
            )
            lower.contains("uyku") -> HabitMetaTemplate(
                identityTitle = "Sağlıklı ve Dinç Biri",
                identitySubtitle = "Bedenine, uykusuna ve fiziksel gücüne her gün yatırım yapan",
                identityIcon = "directions_run",
                habitType = HabitType.GOOD,
                drivingReasons = "En geç 01:00'de uyuyarak ertesi güne yüksek irade, berrak zihin ve dinç bedenle başlamak.",
                obstaclePlan = "Saat 00:30'da alarm çaldığında ekranları kapatıp telefonu yatağın uzağına koy.",
                twoMinuteVersion = "00:45'te telefonu şarja takıp ışıkları kapat",
                cueLocation = "Yatak odası • Gece 00:45",
                temptationBundle = "Uyumadan önce 5 dakika sakin kitap veya nefes eşliğinde gevşe",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Sabah alarmdan önce dinç uyanmanın hafifliğini hisset"
            )
            lower.contains("spor") -> HabitMetaTemplate(
                identityTitle = "Sağlıklı ve Dinç Biri",
                identitySubtitle = "Bedenine, uykusuna ve fiziksel gücüne her gün yatırım yapan",
                identityIcon = "directions_run",
                habitType = HabitType.GOOD,
                drivingReasons = "Haftada en az 3 gün spor salonuna giderek fiziksel dayanıklılığımı, duruşumu ve stres toleransımı artırmak.",
                obstaclePlan = "Hiç halin yoksa sadece spor çantanı alıp salona gir ve 10 dakika ısın.",
                twoMinuteVersion = "Spor kıyafetlerini giy ve çantanı kapı önüne koy",
                cueLocation = "Spor salonu • Haftada 3 gün",
                temptationBundle = "Sadece antrenman sırasında en sevdiğin müzik listesini dinle",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Antrenman sonrası duş ve yükselen endorfin hissi"
            )
            lower.contains("plan") -> HabitMetaTemplate(
                identityTitle = "Gelişen ve Planlı Biri",
                identitySubtitle = "Zamanını bilinçli yöneten, okuyan ve kendini her gün geliştiren",
                identityIcon = "menu_book",
                habitType = HabitType.GOOD,
                drivingReasons = "Güne belirsizlikle değil net önceliklerle başlamak ve zihnimdeki dağınıklığı kağıda dökmek.",
                obstaclePlan = "Yorgunsan bile sadece yarının en önemli 3 maddesini 2 dakikada yaz.",
                twoMinuteVersion = "Yarının en kritik 1 görevini not al",
                cueLocation = "Çalışma masası • Akşam",
                temptationBundle = "Sakin bir müzik açıp 5 dakikalık akşam kapanış ritüeli yap",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Zihninin boşaldığını ve yarına hazır olduğunu hisset"
            )
            lower.contains("kitap") -> HabitMetaTemplate(
                identityTitle = "Gelişen ve Planlı Biri",
                identitySubtitle = "Zamanını bilinçli yöneten, okuyan ve kendini her gün geliştiren",
                identityIcon = "menu_book",
                habitType = HabitType.GOOD,
                drivingReasons = "Günde 30 dakika okuyarak bakış açımı genişletmek, dikkat süremi uzatmak ve kelime hazinemi zenginleştirmek.",
                obstaclePlan = "Zamanın daraldığında hedefi küçült: sadece 2 dakika / 1 sayfa oku ama zinciri kırma.",
                twoMinuteVersion = "Kitabı eline al ve sadece 1 sayfa oku",
                cueLocation = "Sessiz okuma köşesi / yatak başı",
                temptationBundle = "Çay veya kahve eşliğinde telefonsuz okuma saati",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Okuduğun en iyi 1 cümlenin altını çiz"
            )
            lower.contains("diksiyon") || lower.contains("di̇ksi̇yon") -> HabitMetaTemplate(
                identityTitle = "Gelişen ve Planlı Biri",
                identitySubtitle = "Zamanını bilinçli yöneten, okuyan ve kendini her gün geliştiren",
                identityIcon = "menu_book",
                habitType = HabitType.GOOD,
                drivingReasons = "Kendimi akıcı, özgüvenli ve net ifade etmek; konuşma kalitemi kalıcı olarak yükseltmek.",
                obstaclePlan = "Uzun egzersize vaktin yoksa sadece 2 dakika sesli tekerleme ve nefes çalışması yap.",
                twoMinuteVersion = "2 dakika yüksek sesle tekerleme ve diyafram nefesi yap",
                cueLocation = "Çalışma odası / ayna karşısı",
                temptationBundle = "Kitap okumanın son 5 dakikasını sesli diksiyon çalışmasına dönüştür",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Ses tonundaki netliği ve özgüveni fark et"
            )
            lower.contains("diş") -> HabitMetaTemplate(
                identityTitle = "Sağlıklı ve Dinç Biri",
                identitySubtitle = "Bedenine, uykusuna ve fiziksel gücüne her gün yatırım yapan",
                identityIcon = "directions_run",
                habitType = HabitType.GOOD,
                drivingReasons = "Günde 2 kez düzenli fırçalayarak uzun vadeli ağız sağlığımı ve kişisel bakım disiplinimi korumak.",
                obstaclePlan = "Gece çok uykun geldiğinde yatağa geçmeden hemen banyoya uğra.",
                twoMinuteVersion = "Fırçaya macunu sür ve 2 dakikalık temizliğe başla",
                cueLocation = "Banyo • Sabah uyanınca ve gece yatmadan",
                temptationBundle = "Fırçalarken zihninde günün şükran anını geçir",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Ferahlık ve kendine özen göstermenin huzuru"
            )
            lower.contains("yüz") -> HabitMetaTemplate(
                identityTitle = "Sağlıklı ve Dinç Biri",
                identitySubtitle = "Bedenine, uykusuna ve fiziksel gücüne her gün yatırım yapan",
                identityIcon = "directions_run",
                habitType = HabitType.GOOD,
                drivingReasons = "Cildime düzenli özen göstermek, kendime saygı duyduğumu günlük küçük ritüellerle pekiştirmek.",
                obstaclePlan = "Diş fırçalamanın hemen arkasına bağla; düşünmeden otomatik yap.",
                twoMinuteVersion = "Yüzünü soğuk su ve temizleyiciyle 1 dakika yıka",
                cueLocation = "Banyo • Diş fırçaladıktan hemen sonra",
                temptationBundle = "Sakinleştirici bir akşam kapanış ritüeline dönüştür",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Temiz ve tazelenmiş hisset"
            )
            lower.contains("meditasyon") -> HabitMetaTemplate(
                identityTitle = "Sakin ve Farkında Biri",
                identitySubtitle = "Şimdiki anda kalabilen, zihnini ve duygularını berraklıkla gözlemleyen",
                identityIcon = "spa",
                habitType = HabitType.GOOD,
                drivingReasons = "Otomatik pilot modundan çıkıp şimdiki anda kalmak, zihnimi değerlendirmek ve dürtülerime mesafe koymak.",
                obstaclePlan = "Zihnin çok yoğunsa 'yapamıyorum' deme; sadece 3 yavaş nefes boyunca düşüncelerini izle.",
                twoMinuteVersion = "Gözlerini kapat ve 2 dakika boyunca yalnızca nefesini izle",
                cueLocation = "Sessiz köşe • Sabah veya akşam",
                temptationBundle = "Meditasyon sonrası 1 satır farkındalık kaydı bırak",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Zihindeki sessizliği ve berraklığı fark et"
            )
            lower.contains("kötü") || lower.contains("kotu") -> HabitMetaTemplate(
                identityTitle = "Sakin ve Farkında Biri",
                identitySubtitle = "Şimdiki anda kalabilen, zihnini ve duygularını berraklıkla gözlemleyen",
                identityIcon = "spa",
                habitType = HabitType.GOOD,
                drivingReasons = "Zorlayıcı duyguları bastırmak yerine gün sonunda fark edip şefkatle gözlemlemek.",
                obstaclePlan = "Kendini kötü hissettiğin anı fark ettiğinde hemen Farkındalık sekmesinde 3 Soru kaydı aç.",
                twoMinuteVersion = "Gün sonunda 'Bugün duygusal olarak nasıldım?' diye 30 saniye yokla",
                cueLocation = "Gün sonu değerlendirmesi",
                temptationBundle = "Farkındalık günlüğüyle eşleştirerek örüntüleri gör",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Kendini yargılamadan dinlemenin verdiği hafiflik"
            )
            else -> HabitMetaTemplate(
                identityTitle = "Gelişen ve Planlı Biri",
                identitySubtitle = "Zamanını bilinçli yöneten, okuyan ve kendini her gün geliştiren",
                identityIcon = "spa",
                habitType = if (colorHex.equals("#D32F2F", ignoreCase = true)) HabitType.BAD else HabitType.GOOD,
                drivingReasons = "Kimliğime her gün küçük ama tutarlı bir oy vermek.",
                obstaclePlan = "Zorlandığında 2 dakikalık en kolay versiyonu yap ve asla iki kez atlama.",
                twoMinuteVersion = "Sadece 2 dakikalık başlangıç adımını at",
                cueLocation = "Günlük rutin",
                temptationBundle = "",
                avoidanceBenefit = "",
                commitmentNote = "",
                microReward = "Tamamladıktan sonra kendine küçük bir tebessüm et"
            )
        }
    }

    suspend fun importBundledPersonalHabits(
        context: Context,
        database: KimlikIzDatabase,
        removeGenericSamplesFirst: Boolean = true
    ): Result<CsvImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val habitsCsv = context.assets.open("personal_habits.csv").bufferedReader(Charsets.UTF_8).readText()
            val checkmarksCsv = context.assets.open("personal_checkmarks.csv").bufferedReader(Charsets.UTF_8).readText()
            importFromCsvText(
                database = database,
                habitsCsvText = habitsCsv,
                checkmarksCsvText = checkmarksCsv,
                removeGenericSamplesFirst = removeGenericSamplesFirst
            )
        }
    }

    suspend fun importFromCsvText(
        database: KimlikIzDatabase,
        habitsCsvText: String,
        checkmarksCsvText: String?,
        removeGenericSamplesFirst: Boolean = false
    ): CsvImportResult = withContext(Dispatchers.IO) {
        DefaultCatalogSeeder.seedIfNeeded(database)
        if (removeGenericSamplesFirst) {
            SampleDataSeeder.removeOnlySampleData(database)
        }

        val habitDao = database.habitDao()
        var habitsImported = 0
        var logsImported = 0
        var identitiesCreated = 0

        val habitIdByName = LinkedHashMap<String, Long>()
        val habitEntityByName = LinkedHashMap<String, HabitEntity>()

        database.withTransaction {
            suspend fun ensureIdentity(title: String, subtitle: String, iconKey: String): Long {
                val existing = habitDao.findIdentityByTitle(title)
                if (existing != null) return existing.id
                val newId = habitDao.insertIdentity(
                    IdentityEntity(title = title, subtitle = subtitle, iconKey = iconKey, totalVotes = 0)
                )
                identitiesCreated++
                return if (newId > 0L) newId else habitDao.findIdentityByTitle(title)?.id ?: 1L
            }

            // 1. Habits.csv parse et
            val habitLines = habitsCsvText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()

            if (habitLines.size > 1) {
                for (line in habitLines.drop(1)) {
                    val cols = splitCsvLine(line)
                    if (cols.size < 3) continue
                    val name = cols.getOrNull(1)?.trim().orEmpty()
                    if (name.isBlank()) continue
                    val typeCol = cols.getOrNull(2)?.trim().orEmpty()
                    val question = cols.getOrNull(3)?.trim().orEmpty()
                    val description = cols.getOrNull(4)?.trim().orEmpty()
                    val freqNum = cols.getOrNull(5)?.trim()?.toIntOrNull() ?: 1
                    val freqDen = cols.getOrNull(6)?.trim()?.toIntOrNull() ?: 1
                    val colorHex = cols.getOrNull(7)?.trim().orEmpty()
                    val unit = cols.getOrNull(8)?.trim().orEmpty()
                    val targetVal = cols.getOrNull(10)?.trim()?.toDoubleOrNull()
                    val archived = cols.getOrNull(11)?.trim().equals("true", ignoreCase = true)

                    val frequencyPerWeek = if (freqDen == 7) freqNum.coerceIn(1, 7)
                    else if (freqDen > 0) ((freqNum * 7.0) / freqDen).toInt().coerceIn(1, 7)
                    else 7

                    val tpl = templateForHabit(name, colorHex)
                    val identityId = ensureIdentity(tpl.identityTitle, tpl.identitySubtitle, tpl.identityIcon)

                    val existing = habitDao.findActiveHabitByTitle(name)
                    val entity = if (existing != null) {
                        val updated = existing.copy(
                            identityId = identityId,
                            type = tpl.habitType,
                            promptQuestion = question.ifBlank { existing.promptQuestion },
                            targetValue = targetVal ?: existing.targetValue,
                            targetUnit = unit.ifBlank { existing.targetUnit },
                            frequencyPerWeek = frequencyPerWeek,
                            drivingReasons = existing.drivingReasons.ifBlank {
                                description.ifBlank { tpl.drivingReasons }
                            },
                            obstaclePlan = existing.obstaclePlan.ifBlank { tpl.obstaclePlan },
                            twoMinuteVersion = existing.twoMinuteVersion.ifBlank { tpl.twoMinuteVersion },
                            cueLocation = existing.cueLocation.ifBlank { tpl.cueLocation },
                            temptationBundle = existing.temptationBundle.ifBlank { tpl.temptationBundle },
                            avoidanceBenefitLabel = existing.avoidanceBenefitLabel.ifBlank { tpl.avoidanceBenefit },
                            commitmentNote = existing.commitmentNote.ifBlank { tpl.commitmentNote },
                            microRewardText = existing.microRewardText.ifBlank { tpl.microReward },
                            isArchived = archived
                        )
                        habitDao.updateHabit(updated)
                        updated
                    } else {
                        val toInsert = HabitEntity(
                            identityId = identityId,
                            type = tpl.habitType,
                            title = name,
                            cueLocation = tpl.cueLocation,
                            temptationBundle = tpl.temptationBundle,
                            avoidanceBenefitLabel = tpl.avoidanceBenefit,
                            twoMinuteVersion = tpl.twoMinuteVersion,
                            currentStageIndex = 1,
                            commitmentNote = tpl.commitmentNote,
                            microRewardText = tpl.microReward,
                            promptQuestion = question,
                            targetValue = targetVal,
                            targetUnit = unit,
                            frequencyPerWeek = frequencyPerWeek,
                            drivingReasons = description.ifBlank { tpl.drivingReasons },
                            obstaclePlan = tpl.obstaclePlan,
                            isArchived = archived
                        )
                        val insertedId = habitDao.insertHabit(toInsert)
                        habitDao.insertStages(
                            listOf(
                                HabitStageEntity(
                                    habitId = insertedId,
                                    stageOrder = 1,
                                    label = "1. Safha (Çok Kolay)",
                                    actionDescription = tpl.twoMinuteVersion
                                ),
                                HabitStageEntity(
                                    habitId = insertedId,
                                    stageOrder = 2,
                                    label = "2. Safha (Dengeli)",
                                    actionDescription = if (targetVal != null && unit.isNotBlank()) {
                                        "Hedef: ${formatNum(targetVal)} $unit"
                                    } else {
                                        "$name rutinini düzenli uygula"
                                    }
                                ),
                                HabitStageEntity(
                                    habitId = insertedId,
                                    stageOrder = 3,
                                    label = "3. Safha (Ustalık)",
                                    actionDescription = "$name alışkanlığını kimliğinin doğal parçası olarak sürdür"
                                )
                            )
                        )
                        habitsImported++
                        toInsert.copy(id = insertedId)
                    }

                    habitIdByName[name] = entity.id
                    habitEntityByName[name] = entity
                }
            }

            // 2. Checkmarks.csv parse et (tum gecmis gunler + sayisal degerler)
            if (!checkmarksCsvText.isNullOrBlank()) {
                val cmLines = checkmarksCsvText.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toList()

                if (cmLines.size > 1) {
                    val headers = splitCsvLine(cmLines.first()).map { it.trim() }
                    // Her kimlik icin kazanilan oylari sifirdan dogru hesapla
                    val votesDeltaByIdentity = HashMap<Long, Int>()

                    for (line in cmLines.drop(1)) {
                        val cols = splitCsvLine(line)
                        val dateStr = cols.firstOrNull()?.trim().orEmpty()
                        val epochDay = LocalDayHelper.parseIsoDateToEpochDay(dateStr) ?: continue

                        for (colIdx in 1 until headers.size) {
                            val habitName = headers[colIdx]
                            if (habitName.isBlank()) continue
                            val habit = habitEntityByName[habitName] ?: continue
                            val rawVal = cols.getOrNull(colIdx)?.trim().orEmpty()
                            if (rawVal.isEmpty() || rawVal.equals("UNKNOWN", ignoreCase = true)) continue

                            val parsedLog = parseLoopCheckmarkCell(
                                habit = habit,
                                rawCell = rawVal,
                                epochDay = epochDay
                            ) ?: continue

                            habitDao.upsertLog(parsedLog)
                            logsImported++
                            if (parsedLog.votesEarned > 0 && habit.identityId != null) {
                                votesDeltaByIdentity[habit.identityId] =
                                    (votesDeltaByIdentity[habit.identityId] ?: 0) + parsedLog.votesEarned
                            }
                        }
                    }

                    // Kimlik oylarini gercek gecmis toplamlarina senkronize et
                    votesDeltaByIdentity.forEach { (identityId, totalEarned) ->
                        val identity = habitDao.getIdentityById(identityId)
                        if (identity != null && identity.totalVotes < totalEarned) {
                            habitDao.adjustIdentityVotes(identityId, totalEarned - identity.totalVotes)
                        }
                    }
                }
            }
        }

        CsvImportResult(
            habitsImported = habitsImported.coerceAtLeast(habitEntityByName.size),
            logsImported = logsImported,
            identitiesCreated = identitiesCreated
        )
    }

    private fun parseLoopCheckmarkCell(
        habit: HabitEntity,
        rawCell: String,
        epochDay: Long
    ): HabitLogEntity? {
        val isBad = habit.type == HabitType.BAD
        val millis = LocalDayHelper.epochDayToNoonMillis(epochDay)

        return when {
            rawCell.equals("YES_MANUAL", ignoreCase = true) || rawCell.equals("YES_AUTO", ignoreCase = true) -> {
                HabitLogEntity(
                    habitId = habit.id,
                    dateEpochDay = epochDay,
                    status = if (isBad) HabitLogStatus.AVOIDED else HabitLogStatus.FULL,
                    votesEarned = 1,
                    perceivedDifficulty = 2,
                    completedAt = millis
                )
            }
            rawCell.equals("NO", ignoreCase = true) -> {
                HabitLogEntity(
                    habitId = habit.id,
                    dateEpochDay = epochDay,
                    status = HabitLogStatus.SKIPPED,
                    votesEarned = 0,
                    perceivedDifficulty = 3,
                    completedAt = millis
                )
            }
            else -> {
                // Loop Habit Tracker numerical format: actualValue * 1000 (orn. 50000 -> 50.0 dk, 22000 -> 22.0 adet)
                val rawNum = rawCell.toDoubleOrNull() ?: return null
                val actual = rawNum / 1000.0
                val target = habit.targetValue
                val status = when {
                    isBad -> {
                        // Sigarayi azaltiyorum gibi azaltma aliskanliklarinda: kayit girilmis ve hedef<=ise AVOIDED, ustundeyse TWO_MINUTE (farkindalikla olculdu)
                        if (target != null && actual <= target) HabitLogStatus.AVOIDED else HabitLogStatus.TWO_MINUTE
                    }
                    target != null && actual >= target -> HabitLogStatus.FULL
                    actual > 0.0 -> HabitLogStatus.TWO_MINUTE
                    else -> HabitLogStatus.SKIPPED
                }
                val votes = if (status == HabitLogStatus.SKIPPED) 0 else 1
                HabitLogEntity(
                    habitId = habit.id,
                    dateEpochDay = epochDay,
                    status = status,
                    votesEarned = votes,
                    perceivedDifficulty = if (status == HabitLogStatus.FULL) 2 else 3,
                    measuredValue = actual,
                    completedAt = millis
                )
            }
        }
    }

    internal fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        result.add(sb.toString())
        return result
    }

    private fun formatNum(value: Double): String {
        return if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
    }
}
