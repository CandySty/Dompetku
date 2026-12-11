package com.dompetku.domain

import com.dompetku.data.preferences.CurrencyFormatOption
import com.dompetku.data.preferences.DateFormatOption
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val indonesiaLocale = Locale("id", "ID")

    fun formatRupiah(
        amount: Long,
        option: CurrencyFormatOption = CurrencyFormatOption.RP_DOT
    ): String {
        val isNegative = amount < 0L
        val absAmount = if (amount == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(amount)
        val numberFormat = NumberFormat.getNumberInstance(indonesiaLocale)
        numberFormat.maximumFractionDigits = 0
        val formattedNumber = numberFormat.format(absAmount)
        val prefix = when (option) {
            CurrencyFormatOption.RP_DOT -> "Rp"
            CurrencyFormatOption.RP_SPACE -> "Rp "
        }
        return if (isNegative) "-$prefix$formattedNumber" else "$prefix$formattedNumber"
    }

    fun formatDate(
        epochMillis: Long,
        option: DateFormatOption = DateFormatOption.DD_MMM_YYYY,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val formatter = DateTimeFormatter.ofPattern(option.pattern, indonesiaLocale)
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(formatter)
    }

    fun formatMonthYear(
        month: Int,
        year: Int
    ): String {
        val monthNames = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val name = monthNames.getOrElse(month - 1) { "Bulan $month" }
        return "$name $year"
    }
}
