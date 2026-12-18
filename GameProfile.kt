package com.bexa.pubgbooster

enum class GameProfile(
    val id: String,
    val title: String,
    val description: String,
    val graphicsAdvice: String,
    val fpsAdvice: String
) {
    STABLE(
        "stable",
        "STABLE — tavsiya etiladi",
        "Kamroq qizish va barqaror ishlashga ustuvorlik beradi.",
        "Smooth yoki mavjud eng past grafik sifatini tanlang.",
        "O‘yin ruxsat bergan eng barqaror FPS darajasini tanlang; 30 FPS barqarorligi 60 FPS beqarorligidan afzal."
    ),
    BALANCED(
        "balanced",
        "BALANCED",
        "Tasvir sifati va ishlash o‘rtasida muvozanat.",
        "Smooth grafikdan boshlang; qotish bo‘lmasa, keyin sinab oshiring.",
        "Avval 30 FPS’da sinang. Harorat va qotishlar nazoratda bo‘lsa, o‘yindagi yuqoriroq ruxsat etilgan rejimni tekshiring."
    ),
    COOL(
        "cool",
        "COOL — kamroq qizish",
        "Uzoq o‘yin sessiyalarida termal yukni kamaytirishga qaratilgan.",
        "Smooth grafik, soyalar va qo‘shimcha effektlarni imkon qadar pasaytiring.",
        "30 FPS yoki qurilmada eng barqaror ruxsat etilgan rejim."
    );

    companion object {
        fun fromId(id: String?): GameProfile =
            values().firstOrNull { it.id == id } ?: STABLE
    }
}
