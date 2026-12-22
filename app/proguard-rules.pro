# Room, WorkManager, DataStore, Compose ve Coroutines kendi R8 kurallarini kutuphaneyle birlikte getirir.
# Burada yalnizca uygulamanin kendi ihtiyaclari durur.

# Ayarlar > Hakkinda'daki hata raporunda satir numaralari okunabilsin.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room, uretilen veritabani sinifini adindan bulur (KimlikIzDatabase_Impl).
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Enum adlari veritabaninda, ayarlarda ve JSON yedekte metin olarak saklanir (valueOf ile okunur).
-keepclassmembers enum com.example.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
