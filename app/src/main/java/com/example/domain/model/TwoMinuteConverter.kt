package com.example.domain.model

import java.util.Locale

data class HabitShapingProposal(
    val twoMinuteAction: String,
    val stage1VeryEasy: String,
    val stage2Easy: String,
    val stage3Medium: String
)

/**
 * 3. Yasa (Kolaylastirin): Buyuk bir hedef girildiginde Iki Dakika Kurali donusturucusu
 * ve 3 safhali Aliskanlik Sekillendirme onerileri uretir.
 */
object TwoMinuteConverter {
    fun suggestForGoal(rawGoal: String): HabitShapingProposal {
        val goal = rawGoal.trim()
        if (goal.isBlank()) {
            return HabitShapingProposal(
                twoMinuteAction = "Sadece başlangıç materyalini masaya koy ve 2 dakika başla",
                stage1VeryEasy = "2 dakika sadece başla",
                stage2Easy = "5 dakika ritmi koru",
                stage3Medium = "15 dakika odaklanarak tamamla"
            )
        }
        val lower = goal.lowercase(Locale("tr", "TR"))
        return when {
            lower.contains("koş") || lower.contains("yürü") || lower.contains("spor") -> HabitShapingProposal(
                twoMinuteAction = "Koşu/spor ayakkabılarını giy ve kapıdan dışarı çık",
                stage1VeryEasy = "Ayakkabıları giyip 2 dakika dışarıda yürü",
                stage2Easy = "10 dakika tempolu yürüyüş veya hafif koşu yap",
                stage3Medium = "Hedef mesafenin yarısını rahat tempoda tamamla"
            )
            lower.contains("kitap") || lower.contains("oku") -> HabitShapingProposal(
                twoMinuteAction = "Kitabı eline al ve sadece 1 sayfa oku",
                stage1VeryEasy = "Günde 1 sayfa kitap oku",
                stage2Easy = "Günde 5 sayfa veya 10 dakika oku",
                stage3Medium = "Günde 15-20 sayfa odaklanarak oku"
            )
            lower.contains("yaz") || lower.contains("günlük") -> HabitShapingProposal(
                twoMinuteAction = "Defteri aç ve sadece 1 cümle yaz",
                stage1VeryEasy = "Her gün 1 cümle yaz",
                stage2Easy = "5 dakika boyunca serbest akışla yaz",
                stage3Medium = "Yarım sayfa derin yansıma yaz"
            )
            lower.contains("meditasyon") || lower.contains("nefes") || lower.contains("farkındalık") -> HabitShapingProposal(
                twoMinuteAction = "Gözlerini kapat ve sadece 3 derin nefes al",
                stage1VeryEasy = "3 derin nefeslik duraksama yap",
                stage2Easy = "3 dakika sessizce nefesini izle",
                stage3Medium = "10 dakika farkındalık pratiği yap"
            )
            lower.contains("su") || lower.contains("iç") -> HabitShapingProposal(
                twoMinuteAction = "Bir bardak su doldur ve ilk yudumu al",
                stage1VeryEasy = "Sabah uyanınca 1 bardak su iç",
                stage2Easy = "Her öğün öncesi 1 bardak su iç",
                stage3Medium = "Günlük su şişeni masada tutup düzenli bitir"
            )
            lower.contains("ders") || lower.contains("çalış") || lower.contains("kod") || lower.contains("dil") -> HabitShapingProposal(
                twoMinuteAction = "Çalışma notunu veya uygulamayı aç ve sadece 1 soru/satır yap",
                stage1VeryEasy = "2 dakika sadece 1 küçük parça çalış",
                stage2Easy = "10 dakika dikkatsiz tek blok çalış",
                stage3Medium = "25 dakika (1 Pomodoro) derin odaklan"
            )
            else -> HabitShapingProposal(
                twoMinuteAction = "\"$goal\" için sadece ilk 2 dakikalık hazırlığı yap",
                stage1VeryEasy = "2 dakika başlat ve bırakmaya izin ver",
                stage2Easy = "5-10 dakika boyunca sürdür",
                stage3Medium = "\"$goal\" rutininin tam sürümüne yaklaş"
            )
        }
    }

    /**
     * Aliskanlik Sozlesmesi metnini Android Share Intent ile paylasima hazirlar.
     */
    fun formatContractForShare(
        habitTitle: String,
        partnerName: String,
        commitmentNote: String,
        consequenceNote: String,
        identityTitle: String?
    ): String {
        val identityLine = if (!identityTitle.isNullOrBlank()) "Hedef Kimlik: $identityTitle\n" else ""
        val consequenceLine = if (consequenceNote.isNotBlank()) "Aksatma Durumunda Taahhüt: $consequenceNote\n" else ""
        return buildString {
            appendLine("ALIŞKANLIK SÖZLEŞMESİ (Kimlik & İz)")
            appendLine("────────────────────────")
            append(identityLine)
            appendLine("Alışkanlık: $habitTitle")
            if (partnerName.isNotBlank()) appendLine("Sorumluluk Ortağım: $partnerName")
            if (commitmentNote.isNotBlank()) appendLine("Taahhüdüm: \"$commitmentNote\"")
            append(consequenceLine)
            appendLine("Her küçük adım, olmak istediğim kişiye bir oydur.")
        }.trim()
    }
}
