package com.example.data.model

enum class TransactionType(val labelTr: String) {
    INITIAL("Başlangıç Bakiyesi"),
    INCOME("Gelir"),
    EXPENSE("Harcama"),
    ADJUSTMENT("Bakiye Düzeltme"),
    PURCHASE("Ürün Satın Alma"),
}

enum class PriorityLevel(
    val levelNumber: Int,
    val titleTr: String,
    val shortTitleTr: String,
    val descriptionTr: String,
) {
    URGENT(
        levelNumber = 1,
        titleTr = "1. Seviye – Acil İhtiyaç",
        shortTitleTr = "Acil",
        descriptionTr = "Hemen alınması gereken temel günlük ihtiyaçlar.",
    ),
    IMPORTANT(
        levelNumber = 2,
        titleTr = "2. Seviye – Önemli İhtiyaç",
        shortTitleTr = "Önemli",
        descriptionTr = "Yakın zamanda alınması gereken ancak acil olmayan ürünler.",
    ),
    DEFERRABLE(
        levelNumber = 3,
        titleTr = "3. Seviye – Bekleyebilir",
        shortTitleTr = "Bekleyebilir",
        descriptionTr = "Şu anda zorunlu olmayan, ileride alınabilecek istekler.",
    ),
}

enum class NeedStatus(val labelTr: String) {
    ACTIVE("Aktif"),
    DEFERRED("Ertelendi"),
    PURCHASED("Satın Alındı"),
}

enum class ThemeMode(val labelTr: String) {
    SYSTEM("Sistem Teması"),
    LIGHT("Açık Tema"),
    DARK("Koyu Tema"),
}

enum class CurrencyDisplay(val labelTr: String, val suffix: String) {
    SYMBOL_AFTER("₺ (12.500,00 ₺)", "₺"),
    CODE_AFTER("TL (12.500,00 TL)", "TL"),
}

enum class NeedSortOption(val labelTr: String) {
    PRIORITY("Öncelik Sırası"),
    NEWEST("En Yeni"),
    TARGET_DATE("Hedef Tarih"),
    PRICE_ASC("Fiyat (Artan)"),
    PRICE_DESC("Fiyat (Azalan)"),
}

object DengeCategories {
    val incomeCategories = listOf(
        "Maaş",
        "Harçlık",
        "Hediye",
        "Ek gelir",
        "Satış geliri",
        "Diğer",
    )

    val expenseCategories = listOf(
        "Yiyecek",
        "Ulaşım",
        "Giyim",
        "Kişisel bakım",
        "Eğitim",
        "Eğlence",
        "Alışveriş",
        "Diğer",
    )

    val productCategories = listOf(
        "Giyim",
        "Ayakkabı",
        "Elektronik",
        "Kişisel bakım",
        "Eğitim",
        "Sağlık ve günlük ihtiyaçlar",
        "Ev ve yaşam",
        "Hobi",
        "Diğer",
    )
}
