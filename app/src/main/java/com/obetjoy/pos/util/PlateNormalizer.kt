package com.obetjoy.pos.util

/**
 * Rule normalisasi plat (plan Section 7 tambahan):
 * uppercase, spasi dan strip("-") dihapus.
 * Contoh: "b 1234 xyz" -> "B1234XYZ"
 */
object PlateNormalizer {
    fun normalize(plateNumber: String?): String? {
        if (plateNumber.isNullOrBlank()) return null
        return plateNumber
            .uppercase()
            .replace(" ", "")
            .replace("-", "")
            .trim()
            .ifBlank { null }
    }
}
