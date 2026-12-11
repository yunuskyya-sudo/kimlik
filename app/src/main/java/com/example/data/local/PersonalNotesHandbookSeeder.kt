package com.example.data.local

import com.example.data.local.entity.PersonalNoteEntity

/**
 * Kullanicinin 18 profesyonel strateji kartini, gecmis saha teshis notlarini,
 * kutuphane temel anayasasini ve 5 soruluk hizli kriz kontrol listesini
 * ayri ayri, okunakli ve kategorize edilmis notlar halinde Room veritabanina kaydeder.
 */
object PersonalNotesHandbookSeeder {

    suspend fun seedIfNeeded(database: KimlikIzDatabase): Int {
        val dao = database.planAndReviewDao()
        val existingTitles = dao.getAllNotesOnce().map { it.title.trim().lowercase() }.toSet()

        val baseTime = System.currentTimeMillis()
        val templates = buildNotesList()
        var inserted = 0

        templates.forEachIndexed { index, spec ->
            if (spec.title.trim().lowercase() !in existingTitles) {
                // Listede yukaridan asagiya dogal okuma sirasi korumak icin azalan timestamp
                val ts = baseTime - (index * 60_000L)
                dao.upsertNote(
                    PersonalNoteEntity(
                        title = spec.title,
                        content = spec.content.trimIndent(),
                        category = spec.category,
                        isPinned = spec.isPinned,
                        updatedAt = ts,
                        createdAt = ts
                    )
                )
                inserted++
            }
        }
        return inserted
    }

    internal data class NoteSpec(
        val title: String,
        val category: String,
        val isPinned: Boolean = false,
        val content: String
    )

    internal fun buildNotesList(): List<NoteSpec> = listOf(
        // --- SABITLENEN BASUCU KONTROL LISTESI ---
        NoteSpec(
            title = "Hızlı Kriz ve Saha Kontrol Listesi (5 Soru)",
            category = "Kriz & Kontrol",
            isPinned = true,
            content = """
                Zorlandığın, motivasyonunun düştüğü veya bir kadına yazmadan önce tereddüt ettiğin anlarda dur ve kendine şu 5 soruyu sor:

                1. BİYOLOJİK KONTROL
                Şu an hissettiğim çöküş gerçekten duygusal mı, yoksa sadece masa başı hareketsizliği, uyku sersemliği veya dopamin düşüşü mü?
                • Hemen uygula: Yüzüne soğuk su + 1 büyük bardak su + dışarı adım.

                2. %40 KURALI KONTROLÜ
                Şu an bırakmak istiyorum çünkü gerçek kapasitemin sadece %40'ındayım. Sadece %5 daha ileri itebilir miyim?

                3. ÇERÇEVE KONTROLÜ
                Bu mesajı atarken veya tepki verirken kendi çerçevemde miyim, yoksa karşı tarafın onayını mı arıyorum?

                4. SAMR / DEER KONTROLÜ
                Kendimi savunuyor, açıklıyor, mazur gösteriyor veya rasyonelleştiriyor muyum?
                • Öyleyse dur, mesajı sil ve sessizliğin gücünü koru.

                5. ÖDÜL VE ANA YEMEK KONTROLÜ
                Bu kişi hayatımın ana yemeği mi oldu, yoksa tatlısı mı?
                • Hatırlatma: Ana yemek kendi misyonun, sporun ve günün bloklarıdır.
            """
        ),

        // --- KISISEL SAHA TESHISI & GECMIS DERSLER ---
        NoteSpec(
            title = "Kişisel Saha Teşhisi: Tekrarlanmayacak 5 Kritik Hata",
            category = "Kişisel Teşhis",
            isPinned = true,
            content = """
                Gelişim sürecinin temelini oluşturan ve bir daha tekrarlanmaması gereken 5 kırılma noktası:

                1. ESKİ SEVGİLİ BAĞIMLILIĞI (ONEitis) VE MUHTAÇLIK
                • Geçmiş Hata: Mayıs ayrılığı sonrası yaşanan dalgalanmalarda eski sevgiliyi başka bir telefondan arayarak ulaşmaya çalışmak ve öfke/açıklama sarmalına girmek.
                • Kök Sebep: ONEitis (odaktaki kişiyi gerçeklikten kopuk idealize etme) ve kıtlık çerçevesi.
                • Ders: İletişim kesildiğinde veya sınır konulduğunda dolaylı yollardan ulaşmaya çalışmak değeri en hızlı düşüren hamledir.

                2. KADINLARI KAİDEYE OTURTMA (PEDESTAL) VE "AFET" YANILSAMASI
                • Geçmiş Hata: Yeni tanışılan kadınları zihinde aşırı büyütmek ve tepede bir konuma yerleştirmek.
                • Kök Sebep: Gergin çaylaklık hali ve romantik idealleştirme.
                • Ders: Kadını göklere çıkarıp önünde diz çöktüğünde saygını yitirirsin. Önce kendine saygı duyan ve alternatifleri olan ödül duruşunu koru.

                3. MESAJLAŞMADA "MÜLAKAT MODU" VE UZUN SÖYLEŞİLER
                • Geçmiş Hata: Fotoğrafçılık, iş-okul yorgunluğu, Üsküdar gibi ortak noktalarda eğlenceli gerilimle buluşmaya geçmek yerine dert dinleme ve soru-cevap modunda kalmak.
                • Ders: Sohbet ısındığı an 2–3 tur içinde net buluşma teklifine geç. Uzak mesafe veya şehir dışı gibi geçici engellerde gerginlik çıkarmadan kendi hayatına dön.

                4. 12 SAAT MASA BAŞI YALNIZLIĞI VE AKŞAM ÇÖKÜŞÜ
                • Geçmiş Örüntü: Gün boyu bilgisayar başında izole kalıp 17:30 sonrası telefona, oyuna veya anlık hazlara (PMO) sığınmak; ardından gelen düşüşü psikolojik yetersizlik sanmak.
                • Ders: Bu durum duygusal trajedi değil, hareket eksikliği ve ekran yorgunluğudur. 17:30'da alan değişimi yapıp dışarı çık.

                5. KENDİNİ AÇIKLAMA VE ÖFKE REFLEKSİ (SAMR / DEER)
                • Geçmiş Hata: Gerilim olduğunda, geç cevap alındığında veya eleştirildiğinde kendini savunup açıklama yapma ihtiyacı.
                • Ders: Tartışmaya girmek ve SAMR yapmak boyun eğmektir. Sessiz kalmak ve çerçeveni korumak en güçlü yanıttır.
            """
        ),

        // --- BOLUM 1: ZIHINSETI VE DOPAMIN BIYOLOJISI (KART 1 - 4) ---
        NoteSpec(
            title = "Kart 1: Dopamin Çakılması ve \"Akşam Çöküşü\" Yanılsaması",
            category = "Zihin & Dopamin",
            content = """
                KAVRAM
                Biyolojik Dalgalanma vs. Psikolojik Çöküş

                ÇEKİRDEK İLKE
                Gün boyu bilgisayar başında kalıp mesai sonrası telefon, oyun veya PMO gibi anlık hazlara sığınmak dopamini zirveye çıkarıp hemen ardından baz çizgisinin altına düşürür.

                SAHA GERÇEĞİ
                Akşamları veya iş çıkışında hissettiğin değersizlik, eski sevgiliyi (Mayıs ayrılığı) düşünüp bocalama ve melankoli hali ruhsal bir zayıflık değil; hormonal ve dopaminerjik bir çöküştür. Beyin dopaminsiz kaldığında en kolay duygusal acıya tutunur.

                EYLEM ADIMI
                17:30'da bilgisayarı kapattığın an ekranı terk et; o 1 saatlik boşluğu pasif tüketimle değil fiziksel hareketle doldur.
            """
        ),
        NoteSpec(
            title = "Kart 2: Gündüz Uykusu ve Sirkadiyen Toparlanma Protokolü",
            category = "Zihin & Dopamin",
            content = """
                KAVRAM
                Uyku Sersemliği (Sleep Inertia) ve Suçluluk Döngüsü

                SAHA DERSİ
                Soğuk diye sahilden dönüp gündüz uyuduğunda yaşanan "berbat hissetme" durumu, zayıf iç sesin ("yine hiçbir şey yapmadın") biyolojik sersemliği fırsata çevirmesidir.

                15 DAKİKALIK TOPARLANMA PROTOKOLÜ
                1. Yüzüne ve ensene 4–5 kez soğuk su çarp (uyanma sinyali).
                2. Büyük bir bardak su iç (dehidrasyonu kır).
                3. 5 dakika pencere veya balkonda temiz hava ve derin nefes al.

                ALTIN KURAL
                Mükemmel olmaya çalışma; o gün soğukta bile kapıdan dışarı adım atmış olman direnci kırmaktır.
            """
        ),
        NoteSpec(
            title = "Kart 3: %40 Kuralı ve Zihni Nasırlaştırmak (Calloused Mind)",
            category = "Zihin & Dopamin",
            content = """
                KAVRAM
                Kapasiteyi %40'tan %70+ Seviyesine Çıkarma (David Goggins)

                ÇEKİRDEK İLKE
                Zihnin "yoruldum, bırakalım" dediği ilk an gerçek kapasitenin sadece %40'ındasın. Zihindeki koruyucu "vali" seni konforda tutmak için erken alarm verir; oysa depoda hâlâ %60 rezerv vardır.

                GELİŞİM MEKANİĞİ
                İlk durma isteğinde bırakma; sadece %5 ila %10 daha fazla ileri it. Soğukta yürümek, son 2 tekrarı çıkarmak veya odak süresini 10 dakika uzatmak zihni nasırlaştırır ve baz çizgini %70'lere taşır.

                DESTEK ARAÇLARI
                • Kurabiye Kavanozu (Cookie Jar): Zorlandığın anlarda geçmişte aştığın bir zorluğu ve zaferi çekip kendine hatırlat.
                • Hesap Verebilirlik Aynası: Gece fiziksel aynada kendine eksiklerini ve hedeflerini acımasızca dürüst şekilde söyle.
            """
        ),
        NoteSpec(
            title = "Kart 4: Ana Yemek vs. Tatlı Metaforu",
            category = "Zihin & Dopamin",
            content = """
                KAVRAM
                Hayatın Merkezi ve İlişki Konumlandırması (David Deida & Pook)

                ÇEKİRDEK İLKE
                Günün Ana Yemeği işin, sporun, zihinsel gelişimin ve misyonundur. Kadınlar ve flört bu güzel hayatın yanındaki Tatlıdır.

                TEHLİKE
                Tatlıyı ana yemeğin yerine koyarsan (tüm gün mesaj beklemek, tek bir kadına odaklanmak) hayat düzenin ve beslenmen bozulur. İlişkisini amacının önüne koyan erkek kendini güçsüzleştirir.

                EYLEM ADIMI
                Önce kendi krallığını ve günlük bloklarını inşa et; flörtü günün merkezine değil, keyifli bir antrenman ve sosyal renk alanına koy.
            """
        ),

        // --- BOLUM 2: ATOMIK ALISKANLIKLAR VE 21 GUNLUK RAHIP MODU (KART 5 - 9) ---
        NoteSpec(
            title = "Kart 5: Kimlik Temelli Dönüşüm ve %1 Bileşik Etki",
            category = "Alışkanlık & Sistem",
            content = """
                KAVRAM
                Sonuç Odaklılık Yerine Kimlik İnşası (James Clear)

                ÇEKİRDEK İLKE
                "Spor yapmaya çalışıyorum" veya "disiplinli olmaya çalışıyorum" değil; "Ben bu kişiyim" kimliğiyle hareket et. Her küçük eylem yeni kimliğine verilmiş bir oydur.

                SİSTEMLER VS. HEDEFLER
                Hedeflerinin seviyesine çıkmazsın, kurduğun sistemlerin seviyesine inersin.

                MATEMATİK VE GOLDILOCKS KURALI
                • Her gün %1 iyileşmek, 1 yılın sonunda seni 37 kat geliştirir.
                • Motivasyonun zirvesi, mevcut becerilerinin tam sınırında (yaklaşık %4 üzerinde) çalışırken yakalanır.
            """
        ),
        NoteSpec(
            title = "Kart 6: Davranış Değişiminin 4 Yasası ve Çevre Tasarımı",
            category = "Alışkanlık & Sistem",
            content = """
                KAVRAM
                İradeye Güvenmek Yerine Sistemi Tasarlamak

                İYİ ALIŞKANLIK İNŞASI (4 YASA)
                1. Görünür Yap (İşaret): Tetikleyicileri göz önüne koy (spor çantası kapıda, duvar çizelgesi masada).
                2. Çekici Kıl (İstek): Alışkanlığı "Bütünleşmiş Erkek" kimliğinle eşleştir.
                3. Kolaylaştır (Tepki): Başlama sürtünmesini azalt (İki Dakika Kuralı: spora gidemiyorsan sadece kıyafetini giy).
                4. Doyurucu Kıl (Ödül): Çizelgene veya uygulamaya tik atarak beyne anlık ödül ver.

                KÖTÜ ALIŞKANLIĞI BIRAKMA (TERS 4 YASA)
                1. Görünmez kıl (tetikleyicileri ortamdan kaldır).
                2. İtici kıl (gerçek bedelini hatırla).
                3. Zorlaştır (araya sürtünme ve bağlılık aracı koy).
                4. Tatmin edici olmaktan çıkar.
            """
        ),
        NoteSpec(
            title = "Kart 7: 15–30 Dakikalık Mikro Bloklama ve Günlük Mimari",
            category = "Alışkanlık & Sistem",
            content = """
                KAVRAM
                Günlük Saatlik Blok Şablonu (Rahip Modu)

                ÇEKİRDEK İLKE
                Rahip modu mağaraya kapanmak değil, gün içindeki ölü zaman sızıntılarını mühendislik gibi kapatmaktır.

                TEMEL GÜNLÜK BLOKLAR (07:00 – 23:00)
                • 07:00 – 08:00: Sabit kalkış, soğuk su, 10 dk zihin meditasyonu ve gün planı.
                • 08:00 – 17:30: Telefon başka odada; 15–30 dk'lık bölünmez çalışma blokları ve öğle arası ekransız mola.
                • 17:30 – 19:30: Kritik alan değişimi — bilgisayarı kapat, İki Dakika Kuralı ile dışarı çık, ağırlık veya tempolu yürüyüş yap (%5 sınır itmesi).
                • 19:30 – 22:00: Temiz akşam yemeği, kişisel beceri/okuma, ertesi günün blok çizelgesi ve ayna değerlendirmesi.
                • 22:00 – 23:00: Dijital kapanış ve 23:00 sabit uyku.

                KRİTİK KURAL: ASLA İKİ KEZ ATLAMA
                Bir gün tökezlemek kazadır; ertesi gün hemen telafi edersen zincir kopmaz.
            """
        ),
        NoteSpec(
            title = "Kart 8: 21 Günlük Sıkı Periyot Fazları",
            category = "Alışkanlık & Sistem",
            content = """
                KAVRAM
                3 Haftalık Kademeli Şiddet Artışı

                1. HAFTA (GÜN 1–7) | ZAMAN DENETİMİ
                • Saat saat nereye vakit kaybettiğini dakika dakika not et.
                • Uyku ve akşam ekran kapanışını ana çapa olarak kilitle.

                2. HAFTA (GÜN 8–14) | BLOKLAMA VE İZOLASYON
                • Ölü boşlukları 30 dk çalışma/gelişim bloklarıyla kapat.
                • Spor saatiyle çakışan boş davetlere net şekilde hayır de.
                • Antrenmanlarda ve odakta %5–10 sınır itmesi uygula.

                3. HAFTA (GÜN 15–21) | ZİRVE EFOR VE TAM DİNLENME
                • Uykudan ödün vermeden maksimum verime çık.
                • Haftada 1 tam gün ekransız gerçek dinlenme ve şarj uygula.
            """
        ),
        NoteSpec(
            title = "Kart 9: 21 Gün Sonrası Sosyal Medya Stratejisi (Judo Metodu)",
            category = "Alışkanlık & Sistem",
            content = """
                KAVRAM
                Tam Yasak Yerine Kontrollü Sürtünme ve Dozajlama

                ÇEKİRDEK İLKE
                Sosyal medyadan rahatsız olma sebebin aracın kendisi değil, kontrolsüz zaman çalmasıdır. "Artık hiç yok" demek ani yoksunluk yaratabilir; 21 gün bitince eski düzene dönmeden kontrollü sisteme geç.

                UYGULAMA ADIMLARI
                • Dozajla: "Sadece akşamları 20 dakika" veya "yalnızca hafta sonu" kuralı koy.
                • Sürtünme Ekle: Uygulamayı telefondan sil veya çıkış yap, bildirimleri kapat; sadece gerektiğinde tarayıcıdan gir.
                • Üretici Ol: Başkalarının akışında kaybolma; kendi vitrinini güncelle, mesajını at ve çık.
            """
        ),

        // --- BOLUM 3: ONAY ARAYISINI KESME VE KARAKTER INSASI (KART 10 - 12) ---
        NoteSpec(
            title = "Kart 10: Onay Arayışı Bağımlılığı ve Gizli Sözleşmeler",
            category = "Karakter & Çerçeve",
            content = """
                KAVRAM
                Efendi Adam Sendromu Teşhisi (Dr. Robert A. Glover)

                TEMEL İLLÜZYON (GİZLİ SÖZLEŞMELER / COVERT CONTRACTS)
                "Eğer iyi, verici, çatışmadan kaçınan ve kusurlarını gizleyen biri olursam; o da beni sever ve ihtiyaçlarımı karşılar" beklentisi tek taraflıdır. Gerçek hayatta karşılık alınamadığında öfke, kırgınlık ve pasif-agresif tepkiler üretir.

                TEŞHİS EDİLEN TUZAKLAR
                • Değerini dışsal onaya bağlamak.
                • Partneri duygusal merkez yapmak (o mutsuzsa mutlu olamamak).
                • Sınır koyamamak ("hayır" diyememek).
                • Kusurları gizleyerek insanlarla araya "teflon" duvar örmek.

                ÇÖZÜM: BÜTÜNLEŞMİŞ ERKEK (INTEGRATED MALE)
                • Alternatif kaba olmak değil, otantik ve net olmaktır.
                • Kendi ihtiyaçlarını birinci sıraya koy (ihtiyaç duymak ≠ muhtaç olmak).
                • Kendi onayını kendin ver, kusurlarınla barışık ol ve diğer erkeklerle güçlü bağlar kur.
            """
        ),
        NoteSpec(
            title = "Kart 11: SAMR / DEER Tuzağını Sıfırlama",
            category = "Karakter & Çerçeve",
            content = """
                KAVRAM
                İletişimde Çerçeve Kaybı

                AÇILIM
                S — Savunma (Defend)
                A — Açıklama (Explain)
                M — Mazur Gösterme (Excuse)
                R — Rasyonelleştirme (Rationalize)

                TEHLİKE
                Bir kadın eleştirdiğinde, geç yazdığında veya test ettiğinde kendini açıklamaya çalışmak ("yanlış anladın", "şundan dolayı yazdım"), çerçeveni teslim ettiğini ve onay dilendiğini gösterir.

                EYLEM ADIMI
                Yanıt gelmediğinde ikinci mesajla durumu açıklamaya kalkma; suskunluğun, rahatlığın ve sınırların konuşsun.
            """
        ),
        NoteSpec(
            title = "Kart 12: \"Ben Ödülüm\" Zihniyeti (The Great Catch)",
            category = "Karakter & Çerçeve",
            content = """
                KAVRAM
                Avcı Değil, Kazanılması Gereken Ödül Olmak (The Book of Pook)

                ÇEKİRDEK İLKE
                Kadının yörüngesinde dönüp "beni beğensin" moduna girdiğinde kaybedersin. Masaya değer koyan, hayatı dolu, kendine saygı duyan ve seçici olan taraf sensin.

                TEK KIZ TUZAĞI
                Her defasında tek bir kıza odaklanan erkek, henüz ilişki bile başlamadan zihninde evliymiş gibi davranır ve çekiciliğini kaybeder.

                SAHA YANSIMASI
                Kafanda "Acaba ne düşündü, yazsam mı?" mülakatı yapmayı bırak. Topu at, işine dön; ilgilenen zaten senin sahana gelecektir.
            """
        ),

        // --- BOLUM 4: SOSYAL MEDYA, FLORT VE CERCEVE YONETIMI (KART 13 - 18) ---
        NoteSpec(
            title = "Kart 13: Tabak Teorisi (Plate Theory) ve Bolluk Zihniyeti",
            category = "Saha & İletişim",
            content = """
                KAVRAM
                Tek Seçenek (ONEitis) Saplantısını Kırma

                SAHA STRATEJİSİ
                Aynı anda 3–4 farklı seçenekle sosyalleşmek ve iletişimde olmak (örneğin Instagram'da 4 yeni takipleşme), seni tek bir kadının mesajına kilitlenip kaygılanmaktan kurtarır.

                3 BÜYÜK AVANTAJ
                1. Muhtaçlığı sıfırlar (biri yazmazsa veya oyalarsa diğerine geçersin).
                2. Flört, çerçeve ve shit test yönetimi için canlı antrenman sahası sağlar.
                3. Enerjini ve doğal rahatlığını yükseltir.

                DİKKAT
                Yazışmaların gününü ve odak bloklarını tüketmesine izin verme; kısa yaz ve telefonu kenara koy.
            """
        ),
        NoteSpec(
            title = "Kart 14: Doğal Vitrin vs. Zorlama İletişim (Şule Vakası)",
            category = "Saha & İletişim",
            content = """
                KAVRAM
                Düşük Yatırım (Low Investment) ve Oltayı Kendin Atmak

                DOĞRU HAMLE
                Yorum yapılacak malzeme vermeyen düz hikayelere zoraki bir mesaj yazmak yerine sadece beğenip geçmek, özsaygı ve yüksek değer göstergesidir.

                AKTİF HİKAYE YOKSA
                Aylar önceki öne çıkan hikayelere (highlights) DM atmak "profilini didik didik ettim" mesajı verir. Bunun yerine kendi sporundan, sahil yürüyüşünden veya kahvenden kaliteli tek bir hikaye atarak onların senin radarına girmesini sağla.
            """
        ),
        NoteSpec(
            title = "Kart 15: Ailevi ve Duygusal Hikayelere Yaklaşım (Doğum Günü Örneği)",
            category = "Saha & İletişim",
            content = """
                KAVRAM
                Yanlış Malzemede "İyi Çocuk" Olmamak

                KURAL
                Annesinin doğum günü gibi ailevi ve duygusal paylaşımlar flört başlatmak için uygun zemin değildir.

                KAÇINILACAK HATA
                "Ellerinden öperim, çok tatlısınız" gibi uzun ve yapmacık iltifatlar seni sıradanlaştırır ve Efendi Adam çerçevesine sokar.

                DOĞRU HAMLE
                En güçlü seçenek sadece beğenip geçmektir. İlla yazılacaksa sıfır soru ve sıfır yapmacık iltifatla tek net cümle ("Annenize nice sağlıklı yaşlar") bırakıp sohbeti zorlamamaktır.
            """
        ),
        NoteSpec(
            title = "Kart 16: Eğlenen Ustalık (Amused Mastery) ve Yaramaz Kız Kardeş Tonu",
            category = "Saha & İletişim",
            content = """
                KAVRAM
                Ciddiyeti Kırmak (Tanpınar / Edebi Hikaye Örneği)

                SAHA VAKASI
                Loş ışıkta Tanpınar şiiri ve tırnak detayı içeren melankolik bir hikayeye çoğu erkek ciddi/romantik yorum yapar ve sıkıcılaşır.

                DOĞRU TON
                Kadını ve attığı testleri 12 yaşındaki yaramaz kız kardeşin gibi gör; hafifçe takıl, şakalaş ve ağır havayı dağıt:
                • "Gece gece bu kadar derinleşmeye gerek var mıydı, mavi ışıkta boğulmayalım sonra :)"
                • "Tırnaklar şiirden daha çok rol çalmaya çalışıyor gibi ama sen bilirsin :)"

                İLK MESAJ İLKESİ
                "Selam nasılsın" mülakatı yerine merak uyandıran, iddialı veya esprili sataşmalarla buzları kır.
            """
        ),
        NoteSpec(
            title = "Kart 17: Altın Oran (3'e 2 Kuralı) ve Mektup Arkadaşlığı Tuzağı",
            category = "Saha & İletişim",
            content = """
                KAVRAM
                İletişim Yatırımı Dengesi

                ALTIN ORAN (2/3 KURALI)
                Karşı tarafın verdiği ilginin ve kelime sayısının yaklaşık 2/3'ü kadar yatırım yap. Kadın 2 cümle yazıyorsa 4 paragraf yazma; kadın 1 saat sonra dönüyorsa 10 saniyede atlama.

                MEKTUP ARKADAŞI (PENPAL) OLMA
                Günlerce sadece mesajlaşmak seni arkadaş kategorisine (friendzone) hapseder. 2–3 tur eğlenceli akış yakalandığı an net liderlikle kahve buluşmasına yönlendir.

                İLK 3–4 AY KURALI
                Henüz karşılıklı yatırım yapmamış bir kadına yaranmak için büyük iyilikler, hediyeler veya aşırı iltifatlar yapma.
            """
        ),
        NoteSpec(
            title = "Kart 18: Sonuca Bağlanmama ve Yumuşak Bir Sonraki (Soft Next)",
            category = "Saha & İletişim",
            content = """
                KAVRAM
                Reddedilme, Oyalama ve Saygısızlık Yönetimi

                NET SINIR
                İki kez buluşma teklif etmene rağmen net tarih vermeyip savuşturuyorsa ilgilenmiyordur; zorlamayı anında kes.

                SOFT NEXT PROTOKOLÜ
                Görüldü atıldığında, geçiştirildiğinde veya saygısızlık gördüğünde asla tartışma, sitem etme ("neden bakmadın?" deme) ve öfkelenme. Sessizce geri çekil, enerjini kes ve sıradaki seçeneğe veya kendi hedeflerine geç.

                TEST
                Eğer geri dönmeyeceğinden korkuyorsan, o kişiye karşı ONEitis geliştirmişsin demektir.
            """
        ),

        // --- KUTUPHANE ANAYASASI OZET KARTLARI ---
        NoteSpec(
            title = "Çerçeve Kontrolü ve Shit Test Yönetimi (Rollo Tomassi)",
            category = "Karakter & Çerçeve",
            content = """
                1. DEMİRDEN KANUN
                "Çerçeve her şeydir. Her an, bilinç altında kimin çerçevesi içinde olduğunun farkında ol. Çerçeveyi hep kontrol et ama kontrolün sende olduğunu asla fark ettirme."

                SHIT TEST NEDEN GELİR?
                Kadınlar bir erkekteki psikolojik öz-kontrolü ve gücü gözle göremedikleri için sözlü veya davranışsal testler uygularlar.

                ALTIN KURAL
                • Öfkelenen, savunmaya geçen veya mantıkla ikna etmeye çalışan erkek testten kalır.
                • En güçlü yanıt: Sorulan çerçevede doğrudan cevap vermemek, Eğlenen Ustalıkla konuyu hafifletmek veya sakin sessizliği korumaktır.
            """
        ),
        NoteSpec(
            title = "Misyon Merkezi ve Polarite İlkeleri (David Deida)",
            category = "Zihin & Dopamin",
            content = """
                DERS 7: AMACIN İLİŞKİNDEN ÖNCE GELMELİDİR
                En ulvi hayatını ve amacını hiçbir özel ilişkiye indirgeyemezsin. İlişkisini amacının önüne koyan erkek kendini güçsüzleştirir ve kadınına bölünmemiş mevcudiyet sunamaz.

                DERS 43: CAZİBEYİ ATLAMA TAŞI YAPMAK
                İyi bir kadın ilham kaynağı olabilir ancak varlığının amacı değildir. Arzunu bastırmadan hisset ama kadınların ve anlık hazların ötesindeki misyonuna odaklan.

                GÜNLÜK HATIRLATMA
                Önce günün görevlerini, antrenmanını ve odak bloklarını bitir; yönünü bilen erkek doğal polarite üretir.
            """
        )
    )
}
