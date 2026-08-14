package com.obetjoy.pos.util

/**
 * Pure formatter untuk invoice_number: OJ-YYYYMMDD-XXXX (Section 9).
 *
 * Query DB (hitung transaksi hari ini) dan retry-on-conflict dilakukan oleh
 * PosRepository di dalam satu Room @Transaction — lihat Section 9 tambahan
 * "Mekanisme" di plan. Class ini sengaja tanpa dependency DB supaya gampang
 * ditest (unit test murni).
 */
object InvoiceGenerator {

    fun format(dateEpochMillis: Long, sequence: Int): String {
        require(sequence in 1..9999) { "sequence out of range: $sequence" }
        val datePart = DateFormatter.formatYyyyMmDd(dateEpochMillis)
        val seqPart = sequence.toString().padStart(4, '0')
        return "${Constants.INVOICE_PREFIX}-$datePart-$seqPart"
    }
}
