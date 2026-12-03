package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {

    fun formatDurationHms(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDistanceKm(distanceMeters: Double): String {
        val km = (distanceMeters.coerceAtLeast(0.0)) / 1000.0
        return String.format(Locale.US, "%.2f km", km)
    }

    fun formatDistanceValue(distanceMeters: Double): String {
        val km = (distanceMeters.coerceAtLeast(0.0)) / 1000.0
        return String.format(Locale.US, "%.2f", km)
    }

    fun formatSpeedKmh(speedKmh: Double?, unavailableLabel: String = "--"): String {
        if (speedKmh == null || speedKmh.isNaN() || speedKmh < 0.0) return unavailableLabel
        return String.format(Locale.US, "%.1f", speedKmh)
    }

    fun formatElevationMeters(elevationMeters: Double?, unavailableLabel: String): String {
        if (elevationMeters == null || elevationMeters.isNaN()) return unavailableLabel
        return String.format(Locale.US, "%.0f m", elevationMeters)
    }

    fun formatDateTime(timestampMs: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", locale)
        return formatter.format(Date(timestampMs))
    }

    fun formatTimeOnly(timestampMs: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = SimpleDateFormat("HH:mm:ss", locale)
        return formatter.format(Date(timestampMs))
    }

    fun formatCoordinates(lat: Double?, lon: Double?, unavailableLabel: String): String {
        if (lat == null || lon == null) return unavailableLabel
        return String.format(Locale.US, "%.5f, %.5f", lat, lon)
    }

    fun formatSpokenDuration(durationMs: Long, isIndonesian: Boolean): String {
        val totalMinutes = ((durationMs.coerceAtLeast(0L)) / 60_000L).toInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        return if (isIndonesian) {
            buildString {
                if (hours > 0) {
                    append(numberToIndonesianWords(hours))
                    append(" jam")
                    if (minutes > 0) append(" ")
                }
                if (minutes > 0 || hours == 0) {
                    append(numberToIndonesianWords(minutes))
                    append(" menit")
                }
            }
        } else {
            buildString {
                if (hours > 0) {
                    append(numberToEnglishWords(hours))
                    append(if (hours == 1) " hour" else " hours")
                    if (minutes > 0) append(" and ")
                }
                if (minutes > 0 || hours == 0) {
                    append(numberToEnglishWords(minutes))
                    append(if (minutes == 1) " minute" else " minutes")
                }
            }
        }
    }

    fun formatSpokenDecimal(value: Double, isIndonesian: Boolean): String {
        val roundedTenths = ((value.coerceAtLeast(0.0)) * 10.0).roundToInt()
        val whole = roundedTenths / 10
        val tenth = roundedTenths % 10
        return if (isIndonesian) {
            if (tenth == 0) numberToIndonesianWords(whole)
            else "${numberToIndonesianWords(whole)} koma ${numberToIndonesianWords(tenth)}"
        } else {
            if (tenth == 0) numberToEnglishWords(whole)
            else "${numberToEnglishWords(whole)} point ${numberToEnglishWords(tenth)}"
        }
    }

    fun numberToIndonesianWords(n: Int): String {
        if (n == 0) return "nol"
        if (n >= 1000) return n.toString()
        val units = arrayOf(
            "", "satu", "dua", "tiga", "empat", "lima",
            "enam", "tujuh", "delapan", "sembilan"
        )
        return when {
            n < 10 -> units[n]
            n == 10 -> "sepuluh"
            n == 11 -> "sebelas"
            n < 20 -> "${units[n - 10]} belas"
            n < 100 -> {
                val tens = n / 10
                val rem = n % 10
                if (rem == 0) "${units[tens]} puluh" else "${units[tens]} puluh ${units[rem]}"
            }
            n < 200 -> {
                val rem = n - 100
                if (rem == 0) "seratus" else "seratus ${numberToIndonesianWords(rem)}"
            }
            else -> {
                val hundreds = n / 100
                val rem = n % 100
                if (rem == 0) "${units[hundreds]} ratus" else "${units[hundreds]} ratus ${numberToIndonesianWords(rem)}"
            }
        }
    }

    fun numberToEnglishWords(n: Int): String {
        if (n == 0) return "zero"
        if (n >= 1000) return n.toString()
        val below20 = arrayOf(
            "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
            "seventeen", "eighteen", "nineteen"
        )
        val tens = arrayOf(
            "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
        )
        return when {
            n < 20 -> below20[n]
            n < 100 -> {
                val t = n / 10
                val rem = n % 10
                if (rem == 0) tens[t] else "${tens[t]}-${below20[rem]}"
            }
            else -> {
                val h = n / 100
                val rem = n % 100
                if (rem == 0) "${below20[h]} hundred" else "${below20[h]} hundred ${numberToEnglishWords(rem)}"
            }
        }
    }
}
