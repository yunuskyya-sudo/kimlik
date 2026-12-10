package com.example.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitType
import com.example.domain.model.CreateHabitDraft
import com.example.domain.model.HabitDashboardItem
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIconCatalog
import java.util.Locale

data class RecommendedHabitSpec(
    val id: String,
    val title: String,
    val type: HabitType,
    val iconKey: String,
    val preferredIdentityKeyword: String,
    val whyRecommended: String,
    val sourceTag: String,
    val twoMinuteVersion: String,
    val cueLocation: String,
    val cueTimeMinute: Int?,
    val stage2Text: String,
    val stage3Text: String,
    val avoidanceBenefit: String = "",
    val commitmentNote: String = "",
    val microReward: String = ""
) {
    fun toCreateDraft(identityId: Long?): CreateHabitDraft = CreateHabitDraft(
        identityId = identityId,
        type = type,
        title = title,
        cueTimeMinute = cueTimeMinute,
        cueLocation = cueLocation,
        anchorHabitText = "",
        triggerEnvironmentNote = whyRecommended,
        temptationBundle = "",
        motivationRitual = "",
        avoidanceBenefitLabel = avoidanceBenefit,
        twoMinuteVersion = twoMinuteVersion,
        stage1Text = twoMinuteVersion,
        stage2Text = stage2Text,
        stage3Text = stage3Text,
        commitmentNote = commitmentNote,
        microRewardText = microReward,
        contractPartnerName = "",
        contractConsequence = "",
        enableReminder = false,
        iconKey = iconKey
    )
}

data class SimplifyHabitCandidate(
    val item: HabitDashboardItem,
    val reason: String
)

object PersonalHabitAuditCatalog {
    val newGoodHabits: List<RecommendedHabitSpec> = listOf(
        RecommendedHabitSpec(
            id = "rec_1730_walk",
            title = "17:30 Alan Değişimi & Yürüyüş",
            type = HabitType.GOOD,
            iconKey = "walk",
            preferredIdentityKeyword = "sağlıklı",
            whyRecommended = "12 saat masa başından sonra 17:30'da ekranı bırakıp dışarı adım atmak, akşam çöküşünü ve oyun/PMO dürtüsünü kökten kırar.",
            sourceTag = "Kart 1 & Kart 7 • Kilit Taşı",
            twoMinuteVersion = "17:30'da bilgisayarı kapat, ayakkabını giy ve kapıdan dışarı adım at",
            cueLocation = "17:30 Mesai bitimi • Dış mekan / sahil",
            cueTimeMinute = 17 * 60 + 30,
            stage2Text = "15–20 dk tempolu yürüyüş veya kısa antrenman",
            stage3Text = "Her gün 17:30'da ekransız alan değişimi ve %5 sınır itmesi",
            microReward = "Akşam zihninin açıldığını ve dopamin dengesinin yerine oturduğunu hisset"
        ),
        RecommendedHabitSpec(
            id = "rec_water_25l",
            title = "Günlük Su Tüketimi (2.5 L)",
            type = HabitType.GOOD,
            iconKey = "water",
            preferredIdentityKeyword = "sağlıklı",
            whyRecommended = "Uyku sersemliği, akşam yorgunluğu ve sigara dürtüsünde ilk fizyolojik kalkandır.",
            sourceTag = "Kart 2 • Biyolojik Temel",
            twoMinuteVersion = "Uyanır uyanmaz büyük bir bardak su iç ve masana şişe koy",
            cueLocation = "Çalışma masası & sabah mutfak",
            cueTimeMinute = 8 * 60,
            stage2Text = "Gün boyu en az 2 litre su tüket",
            stage3Text = "Günde 2.5 litre su ile yüksek zihinsel berraklık",
            microReward = "Berrak odak ve dinç enerjiyi hisset"
        ),
        RecommendedHabitSpec(
            id = "rec_accountability_mirror",
            title = "Gece Hesap Verebilirlik Aynası",
            type = HabitType.GOOD,
            iconKey = "mind",
            preferredIdentityKeyword = "sakin",
            whyRecommended = "Yatmadan önce 2 dakika kendine dürüstçe günün hesabını vermek, ertesi günün disiplinini ve öz-saygıyı katlar.",
            sourceTag = "Kart 3 & Kart 7 • %40 Kuralı",
            twoMinuteVersion = "Yatmadan önce aynada 1 dakika günün en dürüst 1 gerçeğini söyle",
            cueLocation = "Ayna karşısı • 22:15",
            cueTimeMinute = 22 * 60 + 15,
            stage2Text = "Günün 1 kazancını ve 1 gelişim alanını netleştir",
            stage3Text = "Her akşam acımasızca dürüst ama şefkatli 2 dk kapanış ritüeli",
            microReward = "Yarına tertemiz ve net bir zihinle hazırlan"
        )
    )

    val breakBadHabits: List<RecommendedHabitSpec> = listOf(
        RecommendedHabitSpec(
            id = "rec_social_media_judo",
            title = "Pasif Sosyal Medya (Max 20 Dk)",
            type = HabitType.BAD,
            iconKey = "phone_off",
            preferredIdentityKeyword = "özgür",
            whyRecommended = "Notlarındaki en büyük zaman/dopamin sızıntısı: akışta kaybolmayı ve mesaj bekleme döngüsünü Judo Metodu ile 20 dk'ya sınırla.",
            sourceTag = "Kart 9 & Kart 13 • Judo Metodu",
            twoMinuteVersion = "Bildirimleri kapat, uygulamayı ana ekrandan kaldır ve sadece akşam 20 dk aç",
            cueLocation = "Telefon ekranı • Boş anlar",
            cueTimeMinute = null,
            stage2Text = "Günde en fazla 20 dakika kontrollü kullanım",
            stage3Text = "Tüketici değil üretici konumda bilinçli dijital disiplin",
            avoidanceBenefit = "Günde +1.5 saat geri kazanılan odak ve sıfır mesaj kaygısı",
            commitmentNote = "Başkalarının akışında kaybolmak yerine kendi krallığımı inşa ediyorum.",
            microReward = "Gün sonunda berrak zihinle telefonu kenara bırak"
        ),
        RecommendedHabitSpec(
            id = "rec_night_screen_off",
            title = "22:30 Sonrası Ekranı Kapat",
            type = HabitType.BAD,
            iconKey = "sleep",
            preferredIdentityKeyword = "özgür",
            whyRecommended = "Mevcut uyku hedefini bozan kök neden gece ekranıdır. 22:30 dijital kapanışı uykuyu ve ertesi günün iradesini otomatik kurtarır.",
            sourceTag = "Kart 7 & Kart 8 • Dijital Kapanış",
            twoMinuteVersion = "22:30'da telefonu yatağın uzağında şarja tak ve ışığı kıs",
            cueLocation = "Yatak odası • 22:30",
            cueTimeMinute = 22 * 60 + 30,
            stage2Text = "22:30 sonrası telefonsuz 30 dk kitap/dinlenme",
            stage3Text = "Her gece sabit 23:00 derin uyku ritmi",
            avoidanceBenefit = "Derin uyku, yüksek sabah iradesi ve sıfır gece dürtüsü",
            commitmentNote = "Gece 22:30'dan sonra ekranda beni büyütecek hiçbir şey yok.",
            microReward = "Sabah alarmdan önce dinç uyan"
        )
    )

    fun detectSimplifyCandidates(allActiveHabits: List<HabitDashboardItem>): List<SimplifyHabitCandidate> {
        val result = mutableListOf<SimplifyHabitCandidate>()
        val tr = Locale("tr", "TR")
        allActiveHabits.forEach { item ->
            val lower = item.habit.title.lowercase(tr)
            when {
                lower.contains("kötü") || lower.contains("kotu") -> {
                    result.add(
                        SimplifyHabitCandidate(
                            item = item,
                            reason = "Bu bir alışkanlık değil duygu kaydı; uygulamadaki Farkındalık (3 Soru) sekmesi bunu zaten çok daha derin analiz ediyor. Arşivleyerek listedeki negatif odağı kaldırabilirsin."
                        )
                    )
                }
                lower.contains("diş") || lower.contains("dis firca") -> {
                    result.add(
                        SimplifyHabitCandidate(
                            item = item,
                            reason = "Zaten oturmuş temel öz-bakım rutiniyse günlük takip listesinden çıkarıp (arşivleyip) enerjini yüksek getirili çekirdek 5 alışkanlığa odaklayabilirsin."
                        )
                    )
                }
                lower.contains("yüz") || lower.contains("yuz bak") -> {
                    result.add(
                        SimplifyHabitCandidate(
                            item = item,
                            reason = "Diş fırçalamanın arkasına otomatik bağlandıysa ayrı bir madde olarak takip etmek bilişsel yükü artırır; arşivleyerek listeni sadeleştirebilirsin."
                        )
                    )
                }
            }
        }
        return result
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitAuditSheet(
    allActiveHabits: List<HabitDashboardItem>,
    onAddRecommended: (RecommendedHabitSpec) -> Unit,
    onArchiveHabit: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tr = remember { Locale("tr", "TR") }
    val activeTitleSet = remember(allActiveHabits) {
        allActiveHabits.map { it.habit.title.trim().lowercase(tr) }.toSet()
    }
    val simplifyCandidates = remember(allActiveHabits) {
        PersonalHabitAuditCatalog.detectSimplifyCandidates(allActiveHabits)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Baslik
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Kişisel Alışkanlık Denetimi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Mevcut ${allActiveHabits.size} alışkanlığın ve 22 strateji notun analiz edilerek hazırlandı. Tek dokunuşla ekleyebilir veya geçmişini silmeden arşivleyebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // BOLUM 1: YENI KAZANILACAK YUKSEK GETIRILI ALISKANLIKLAR
            AuditSectionHeader(
                icon = Icons.Rounded.TrendingUp,
                title = "Yeni Eklemen Gerekenler (3 Kilit Taşı)",
                subtitle = "Akşam çöküşünü ve irade düşüşünü kökten çözen yüksek getirili rutinler"
            )

            PersonalHabitAuditCatalog.newGoodHabits.forEach { spec ->
                val alreadyExists = spec.title.lowercase(tr) in activeTitleSet
                RecommendedHabitCard(
                    spec = spec,
                    alreadyAdded = alreadyExists,
                    onAdd = { onAddRecommended(spec) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // BOLUM 2: HAYATINDAN CIKARMAN GEREKEN EKSIK KACAKLAR
            AuditSectionHeader(
                icon = Icons.Rounded.Block,
                title = "Hayatından Çıkarman Gerekenler (2 Eksik Kaçak)",
                subtitle = "Mevcut Sigara / Oyun / PMO / Anime takibine ek olarak notlarındaki 2 kritik sızıntı"
            )

            PersonalHabitAuditCatalog.breakBadHabits.forEach { spec ->
                val alreadyExists = spec.title.lowercase(tr) in activeTitleSet
                RecommendedHabitCard(
                    spec = spec,
                    alreadyAdded = alreadyExists,
                    onAdd = { onAddRecommended(spec) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // BOLUM 3: LISTEDEN SADELESTIR / ARSIVLE (ANTI-TAKINTI)
            AuditSectionHeader(
                icon = Icons.Rounded.CleaningServices,
                title = "Listenden Sadeleştirebileceklerin (Anti-Takıntı)",
                subtitle = "Geçmiş kayıtların silinmez; sadece günlük bilişsel yükü azaltmak için arşivlenir"
            )

            if (simplifyCandidates.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Harika! Listen şu an sade ve yüksek getirili alışkanlıklara odaklı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                simplifyCandidates.forEach { candidate ->
                    SimplifyCandidateCard(
                        candidate = candidate,
                        onArchive = { onArchiveHabit(candidate.item.habit.id) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuditSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecommendedHabitCard(
    spec: RecommendedHabitSpec,
    alreadyAdded: Boolean,
    onAdd: () -> Unit
) {
    val isBad = spec.type == HabitType.BAD
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            1.dp,
            if (isBad) MaterialTheme.colorScheme.error.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HabitIconBadge(
                    iconKey = spec.iconKey,
                    habitTitle = spec.title,
                    habitType = spec.type,
                    isCompleted = alreadyAdded,
                    size = 38.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = spec.sourceTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = spec.whyRecommended,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "2 Dk Başlangıç: ${spec.twoMinuteVersion}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (alreadyAdded) {
                    FilledTonalButton(
                        onClick = {},
                        enabled = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Listende ✓", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("audit_add_${spec.id}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isBad) "Bırakma Takibine Ekle" else "Alışkanlığa Ekle",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimplifyCandidateCard(
    candidate: SimplifyHabitCandidate,
    onArchive: () -> Unit
) {
    val habit = candidate.item.habit
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HabitIconBadge(
                    iconKey = habit.iconKey,
                    habitTitle = habit.title,
                    habitType = habit.type,
                    isCompleted = false,
                    size = 36.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sadeleştirme Önerisi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = candidate.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onArchive,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("audit_archive_${habit.id}")
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Listeden Çıkar (Arşivle)", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
