package com.carlink.app.data

/** Sık görülen arıza kodlarının Türkçe açıklamaları. */
object DtcInfo {
    private val known = mapOf(
        "P0100" to "Hava akış (MAF) sensörü devresi arızası",
        "P0101" to "Hava akış (MAF) sensörü ölçüm aralığı dışında",
        "P0102" to "Hava akış (MAF) sensörü sinyali düşük",
        "P0105" to "Emme manifoldu basınç (MAP) sensörü devresi",
        "P0106" to "Emme manifoldu basınç (MAP) sensörü ölçüm aralığı dışında",
        "P0110" to "Emme havası sıcaklık sensörü devresi",
        "P0115" to "Motor soğutma suyu sıcaklık sensörü devresi",
        "P0116" to "Soğutma suyu sıcaklık sensörü ölçüm aralığı dışında",
        "P0117" to "Soğutma suyu sıcaklık sensörü sinyali düşük",
        "P0118" to "Soğutma suyu sıcaklık sensörü sinyali yüksek",
        "P0120" to "Gaz kelebeği konum sensörü devresi",
        "P0121" to "Gaz kelebeği konum sensörü ölçüm aralığı dışında",
        "P0125" to "Motor yeterince ısınmıyor (termostat olabilir)",
        "P0128" to "Termostat açık kalıyor, motor çalışma sıcaklığına ulaşmıyor",
        "P0130" to "Oksijen (lambda) sensörü devresi – 1. sensör",
        "P0133" to "Oksijen (lambda) sensörü yavaş tepki veriyor – 1. sensör",
        "P0135" to "Oksijen (lambda) sensörü ısıtıcı devresi – 1. sensör",
        "P0136" to "Oksijen (lambda) sensörü devresi – 2. sensör",
        "P0141" to "Oksijen (lambda) sensörü ısıtıcı devresi – 2. sensör",
        "P0171" to "Karışım çok fakir (hava kaçağı, yakıt basıncı düşük olabilir)",
        "P0172" to "Karışım çok zengin",
        "P0300" to "Rastgele / birden fazla silindirde tekleme",
        "P0301" to "1. silindirde tekleme",
        "P0302" to "2. silindirde tekleme",
        "P0303" to "3. silindirde tekleme",
        "P0304" to "4. silindirde tekleme",
        "P0320" to "Krank devir sensörü sinyali",
        "P0322" to "Krank devir sensörü sinyali yok",
        "P0335" to "Krank mili konum sensörü devresi",
        "P0340" to "Eksantrik mili konum sensörü devresi",
        "P0351" to "Ateşleme bobini A devresi",
        "P0352" to "Ateşleme bobini B devresi",
        "P0400" to "Egzoz gazı geri dönüşüm (EGR) akışı",
        "P0420" to "Katalizör verimi düşük",
        "P0440" to "Yakıt buharı (EVAP) sistemi arızası",
        "P0441" to "Yakıt buharı (EVAP) temizleme akışı hatalı",
        "P0442" to "Yakıt buharı sisteminde küçük kaçak (depo kapağı olabilir)",
        "P0455" to "Yakıt buharı sisteminde büyük kaçak (depo kapağı olabilir)",
        "P0500" to "Araç hız sensörü arızası",
        "P0505" to "Rölanti kontrol sistemi arızası",
        "P0506" to "Rölanti devri beklenenden düşük",
        "P0507" to "Rölanti devri beklenenden yüksek",
        "P0560" to "Sistem (akü) voltajı hatalı",
        "P0562" to "Sistem (akü) voltajı düşük",
        "P0563" to "Sistem (akü) voltajı yüksek",
        "P0601" to "Motor beyni (ECU) hafıza hatası",
        "P0700" to "Şanzıman kontrol sisteminde arıza var",
        "P1136" to "Uzun süreli yakıt ayarı: karışım fakir (VAG)",
        "P1137" to "Uzun süreli yakıt ayarı: karışım zengin (VAG)"
    )

    fun describe(code: String): String = known[code] ?: when (code.firstOrNull()) {
        'P' -> "Motor / şanzıman arızası"
        'C' -> "Şasi (fren, ABS, süspansiyon) arızası"
        'B' -> "Gövde (klima, hava yastığı, kapılar) arızası"
        'U' -> "Araç içi iletişim ağı arızası"
        else -> "Bilinmeyen arıza"
    }

    /** Hemen ilgilenilmesi gerekenler (tekleme, sıcaklık, voltaj). */
    fun isSerious(code: String): Boolean =
        code.startsWith("P030") || code in setOf("P0116", "P0117", "P0118", "P0125", "P0562", "P0563", "P0601")
}
