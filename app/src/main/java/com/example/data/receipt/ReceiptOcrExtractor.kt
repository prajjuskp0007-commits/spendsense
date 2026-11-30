package com.example.data.receipt

import android.content.Context
import com.example.domain.model.DateUtils
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class OcrExtractionResult(
    val rawText: String,
    val amount: Double? = null,
    val merchantName: String? = null,
    val upiTransactionId: String? = null,
    val dateEpochDay: Long? = null,
    val timeMinutes: Int? = null,
    val isUncertain: Boolean = false,
    val confidenceMessage: String = ""
)

object ReceiptTextParser {
    private val AMOUNT_PATTERNS = listOf(
        Regex("""(?:₹|rs\.?|inr)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE),
        Regex("""(?:amount|total|paid|debited)\s*[:\-]?\s*(?:₹|rs\.?|inr)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    )

    private val UTR_PATTERNS = listOf(
        Regex("""(?:upi\s*transaction\s*id|utr(?:\s*no\.?|\s*number)?|txn\s*id|transaction\s*id|ref(?:\s*no\.?|\s*id)?)\s*[:\-#]?\s*([A-Z0-9]{8,30})""", RegexOption.IGNORE_CASE),
        Regex("""\b([0-9]{12})\b""")
    )

    private val MERCHANT_PATTERNS = listOf(
        Regex("""(?:paid\s+to|transfer\s+to|merchant|payee|vendor|sent\s+to)\s*[:\-]?\s*([A-Za-z0-9 &.'\-]{2,50})""", RegexOption.IGNORE_CASE),
        Regex("""^to\s+([A-Za-z0-9 &.'\-]{2,50})$""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
    )

    private val DATE_NUMERIC_PATTERN = Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](\d{2,4})\b""")
    private val DATE_TEXT_PATTERN = Regex("""\b(\d{1,2})\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[\s,]+(\d{2,4})\b""", RegexOption.IGNORE_CASE)
    private val TIME_PATTERN = Regex("""\b(\d{1,2}):(\d{2})\s*(AM|PM)?\b""", RegexOption.IGNORE_CASE)

    private val IGNORED_HEADER_WORDS = setOf(
        "payment successful", "transaction successful", "upi", "google pay", "phonepe",
        "paytm", "bhim", "invoice", "tax invoice", "receipt", "paid", "debited"
    )

    fun parse(
        rawText: String,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): OcrExtractionResult {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) {
            return OcrExtractionResult(
                rawText = "",
                isUncertain = true,
                confidenceMessage = "No readable text found. Enter or adjust the expense details manually."
            )
        }

        val amount = extractAmount(cleaned)
        val utr = extractUtr(cleaned)
        val merchant = extractMerchant(cleaned)
        val dateEpochDay = extractDateEpochDay(cleaned)
        val timeMinutes = extractTimeMinutes(cleaned)

        val missingFields = buildList {
            if (amount == null) add("amount")
            if (merchant.isNullOrBlank()) add("merchant")
            if (dateEpochDay == null) add("date")
        }

        val uncertain = missingFields.isNotEmpty()
        val message = if (uncertain) {
            "OCR extracted partial details (check ${missingFields.joinToString(", ")}). Please review and edit before saving."
        } else {
            "Extracted amount, merchant, and date from receipt. Review fields before saving."
        }

        return OcrExtractionResult(
            rawText = cleaned,
            amount = amount,
            merchantName = merchant,
            upiTransactionId = utr,
            dateEpochDay = dateEpochDay ?: todayEpochDay,
            timeMinutes = timeMinutes,
            isUncertain = uncertain,
            confidenceMessage = message
        )
    }

    private fun extractAmount(text: String): Double? {
        val candidates = mutableListOf<Double>()
        AMOUNT_PATTERNS.forEach { regex ->
            regex.findAll(text).forEach { match ->
                val raw = match.groupValues.getOrNull(1)?.replace(",", "").orEmpty()
                val num = raw.toDoubleOrNull()
                if (num != null && num > 0.0 && num <= 1_000_000.0) {
                    candidates += num
                }
            }
        }
        return candidates.maxOrNull()
    }

    private fun extractUtr(text: String): String? {
        UTR_PATTERNS.forEach { regex ->
            val match = regex.find(text)
            val value = match?.groupValues?.getOrNull(1)?.trim()?.uppercase()
            if (!value.isNullOrBlank() && value.length in 8..30) {
                return value
            }
        }
        return null
    }

    private fun extractMerchant(text: String): String? {
        MERCHANT_PATTERNS.forEach { regex ->
            val match = regex.find(text)
            val candidate = match?.groupValues?.getOrNull(1)
                ?.lineSequence()?.firstOrNull()
                ?.trim()
                ?.take(60)
            if (!candidate.isNullOrBlank() && candidate.lowercase() !in IGNORED_HEADER_WORDS) {
                return candidate
            }
        }
        val lines = text.lineSequence().map { it.trim() }.filter { it.length in 3..45 }.toList()
        return lines.firstOrNull { line ->
            val lower = line.lowercase()
            lower !in IGNORED_HEADER_WORDS &&
                !line.any { it == '₹' } &&
                line.count { it.isLetter() } >= 3
        }
    }

    private fun extractDateEpochDay(text: String): Long? {
        DATE_TEXT_PATTERN.find(text)?.let { match ->
            val day = match.groupValues[1].padStart(2, '0')
            val monthRaw = match.groupValues[2].take(3)
            val yearRaw = match.groupValues[3].let { if (it.length == 2) "20$it" else it }
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US).apply { isLenient = false }
            val parsed = runCatching { sdf.parse("$day $monthRaw $yearRaw") }.getOrNull()
            if (parsed != null) return DateUtils.millisToEpochDay(parsed.time)
        }
        DATE_NUMERIC_PATTERN.find(text)?.let { match ->
            val p1 = match.groupValues[1].toIntOrNull() ?: return null
            val p2 = match.groupValues[2].toIntOrNull() ?: return null
            val yearRaw = match.groupValues[3].toIntOrNull() ?: return null
            val year = if (yearRaw < 100) 2000 + yearRaw else yearRaw
            if (year in 2020..2035 && p1 in 1..31 && p2 in 1..12) {
                val cal = Calendar.getInstance().apply {
                    isLenient = false
                    set(year, p2 - 1, p1, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return runCatching { DateUtils.millisToEpochDay(cal.timeInMillis) }.getOrNull()
            }
        }
        return null
    }

    private fun extractTimeMinutes(text: String): Int? {
        val match = TIME_PATTERN.find(text) ?: return null
        val hourRaw = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val amPm = match.groupValues[3].uppercase()
        if (minute !in 0..59) return null
        val hour24 = when {
            amPm == "PM" && hourRaw in 1..11 -> hourRaw + 12
            amPm == "AM" && hourRaw == 12 -> 0
            amPm.isEmpty() && hourRaw in 0..23 -> hourRaw
            amPm == "AM" && hourRaw in 1..11 -> hourRaw
            amPm == "PM" && hourRaw == 12 -> 12
            else -> return null
        }
        return hour24 * 60 + minute
    }
}

object ReceiptOcrExtractor {
    suspend fun extractFromBytes(
        context: Context,
        bytes: ByteArray,
        isPdf: Boolean
    ): Result<OcrExtractionResult> = runCatching {
        val (bitmap, _) = ReceiptStorageHelper.decodePreviewBitmapFromBytes(
            context = context,
            bytes = bytes,
            isPdf = isPdf,
            pageIndex = 0
        )
        requireNotNull(bitmap) { "Unable to decode receipt for OCR scanning." }
        try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val inputImage = InputImage.fromBitmap(bitmap, 0)
                val visionText = recognizer.process(inputImage).await()
                ReceiptTextParser.parse(visionText.text)
            } finally {
                recognizer.close()
            }
        } finally {
            bitmap.recycle()
        }
    }
}
