package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

object Formatters {
    private val enLocale = Locale("en", "BD")

    fun formatTaka(amount: Double, decimals: Int = 2): String {
        val formatter = NumberFormat.getNumberInstance(enLocale).apply {
            minimumFractionDigits = if (abs(amount - amount.toLong()) < 0.005 && decimals == 2) 0 else decimals
            maximumFractionDigits = decimals
        }
        return "৳${formatter.format(amount)}"
    }

    fun formatQty(qty: Double): String {
        return if (abs(qty - qty.toLong()) < 0.001) {
            qty.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", qty)
        }
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfWeekMillis(): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfMonthMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun generateEan13Barcode(): String {
        val digits = IntArray(12) { idx ->
            when (idx) {
                0 -> 8
                1 -> 9
                2 -> 4
                else -> Random.nextInt(0, 10)
            }
        }
        var sum = 0
        for (i in 0 until 12) {
            sum += if (i % 2 == 0) digits[i] else digits[i] * 3
        }
        val checkDigit = (10 - (sum % 10)) % 10
        return digits.joinToString("") + checkDigit.toString()
    }

    fun generateBarcodeBitmap(content: String, width: Int = 640, height: Int = 180): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val format = if (content.length == 13 && content.all { it.isDigit() }) {
                BarcodeFormat.EAN_13
            } else {
                BarcodeFormat.CODE_128
            }
            val bitMatrix: BitMatrix = try {
                MultiFormatWriter().encode(content, format, width, height)
            } catch (_: Exception) {
                MultiFormatWriter().encode(content, BarcodeFormat.CODE_128, width, height)
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}
