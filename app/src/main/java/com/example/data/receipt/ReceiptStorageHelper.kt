package com.example.data.receipt

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.local.ReceiptEntity
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

data class PickedReceiptFile(
    val fileName: String,
    val mimeType: String,
    val fileExtension: String,
    val bytes: ByteArray,
    val inlineContentBase64: String,
    val sizeBytes: Long
) {
    val isPdf: Boolean
        get() = fileExtension.equals("pdf", ignoreCase = true) ||
            mimeType.equals("application/pdf", ignoreCase = true)
}

object ReceiptStorageHelper {
    private const val MAX_INPUT_BYTES = 15 * 1024 * 1024
    private const val MAX_FIRESTORE_INLINE_BYTES = 420 * 1024
    private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "pdf")

    fun readPickedReceipt(context: Context, uri: Uri): Result<PickedReceiptFile> = runCatching {
        val resolver = context.contentResolver
        val rawName = resolveDisplayName(context, uri)
        val rawMime = resolver.getType(uri)?.lowercase().orEmpty()
        val extFromName = rawName.substringAfterLast('.', "").lowercase()

        val resolvedExt = when {
            extFromName in ALLOWED_EXTENSIONS -> extFromName
            rawMime == "application/pdf" -> "pdf"
            rawMime == "image/png" -> "png"
            rawMime == "image/jpeg" || rawMime == "image/jpg" -> "jpg"
            else -> throw IllegalArgumentException("Unsupported receipt format. Please choose JPG, JPEG, PNG, or PDF.")
        }

        val resolvedMime = when (resolvedExt) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            else -> "image/jpeg"
        }

        val safeFileName = rawName.ifBlank {
            "receipt_${System.currentTimeMillis()}.$resolvedExt"
        }.let { name ->
            if (name.contains('.')) name else "$name.$resolvedExt"
        }.take(160)

        val bytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                if (total > MAX_INPUT_BYTES) {
                    throw IllegalArgumentException("Receipt file is larger than 15 MB limit.")
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: throw IllegalStateException("Unable to read selected receipt file.")

        if (bytes.isEmpty()) {
            throw IllegalArgumentException("Selected receipt file is empty.")
        }

        val inlineBase64 = buildCompactInlineBase64(bytes, resolvedExt)

        PickedReceiptFile(
            fileName = safeFileName,
            mimeType = resolvedMime,
            fileExtension = resolvedExt,
            bytes = bytes,
            inlineContentBase64 = inlineBase64,
            sizeBytes = bytes.size.toLong()
        )
    }

    private fun buildCompactInlineBase64(bytes: ByteArray, ext: String): String {
        if (ext == "pdf") {
            return if (bytes.size <= MAX_FIRESTORE_INLINE_BYTES) {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
                ""
            }
        }
        if (bytes.size <= MAX_FIRESTORE_INLINE_BYTES) {
            return Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
        val bitmap = decodeSampledBitmap(bytes, maxDim = 1280) ?: return ""
        var quality = 78
        var encodedBytes = compressBitmapJpeg(bitmap, quality)
        while (encodedBytes.size > MAX_FIRESTORE_INLINE_BYTES && quality > 30) {
            quality -= 15
            encodedBytes = compressBitmapJpeg(bitmap, quality)
        }
        bitmap.recycle()
        return if (encodedBytes.size <= MAX_FIRESTORE_INLINE_BYTES) {
            Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
        } else {
            ""
        }
    }

    private fun compressBitmapJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
    }

    fun saveLocalReceiptCopy(
        context: Context,
        uid: String,
        receiptId: String,
        fileExtension: String,
        bytes: ByteArray
    ): File {
        val dir = receiptUserDir(context, uid).apply { mkdirs() }
        val ext = fileExtension.lowercase().ifBlank { "jpg" }
        val file = File(dir, "$receiptId.$ext")
        file.writeBytes(bytes)
        return file
    }

    fun resolveReceiptBytes(context: Context, uid: String, receipt: ReceiptEntity): ByteArray? {
        val localFile = File(receiptUserDir(context, uid), "${receipt.id}.${receipt.fileExtension}")
        if (localFile.exists() && localFile.length() > 0L) {
            return runCatching { localFile.readBytes() }.getOrNull()
        }
        if (receipt.inlineContentBase64.isNotBlank()) {
            val decoded = runCatching {
                Base64.decode(receipt.inlineContentBase64, Base64.DEFAULT)
            }.getOrNull()
            if (decoded != null && decoded.isNotEmpty()) {
                runCatching {
                    saveLocalReceiptCopy(context, uid, receipt.id, receipt.fileExtension, decoded)
                }
                return decoded
            }
        }
        return null
    }

    fun decodePreviewBitmap(
        context: Context,
        uid: String,
        receipt: ReceiptEntity,
        pageIndex: Int = 0
    ): Pair<Bitmap?, Int> {
        val bytes = resolveReceiptBytes(context, uid, receipt) ?: return null to 0
        return decodePreviewBitmapFromBytes(context, bytes, receipt.isPdf, pageIndex)
    }

    fun decodePreviewBitmapFromBytes(
        context: Context,
        bytes: ByteArray,
        isPdf: Boolean,
        pageIndex: Int = 0
    ): Pair<Bitmap?, Int> {
        if (!isPdf) {
            return decodeSampledBitmap(bytes, maxDim = 1440) to 1
        }
        return runCatching {
            val tempFile = File(context.cacheDir, "preview_${System.nanoTime()}.pdf")
            tempFile.writeBytes(bytes)
            try {
                val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        val pageCount = renderer.pageCount
                        if (pageCount <= 0) return@runCatching null to 0
                        val safePage = pageIndex.coerceIn(0, pageCount - 1)
                        renderer.openPage(safePage).use { page ->
                            val scale = 2
                            val width = (page.width * scale).coerceIn(400, 1800)
                            val height = (page.height * scale).coerceIn(400, 2400)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap to pageCount
                        }
                    }
                }
            } finally {
                tempFile.delete()
            }
        }.getOrDefault(null to 0)
    }

    fun writeReceiptToUri(
        context: Context,
        targetUri: Uri,
        uid: String,
        receipt: ReceiptEntity
    ): Result<Unit> = runCatching {
        val bytes = resolveReceiptBytes(context, uid, receipt)
            ?: throw IllegalStateException("Receipt file is unavailable locally or in cloud cache.")
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Unable to open destination file.")
    }

    fun createShareReceiptIntent(
        context: Context,
        uid: String,
        receipt: ReceiptEntity
    ): Intent {
        val bytes = resolveReceiptBytes(context, uid, receipt)
            ?: throw IllegalStateException("Receipt file is unavailable for sharing.")
        val file = saveLocalReceiptCopy(context, uid, receipt.id, receipt.fileExtension, bytes)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = receipt.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, receipt.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "Receipt: ${receipt.fileName}")
    }

    fun deleteLocalReceiptCopy(context: Context, uid: String, receiptId: String, fileExtension: String) {
        val ext = fileExtension.lowercase().ifBlank { "jpg" }
        val file = File(receiptUserDir(context, uid), "$receiptId.$ext")
        if (file.exists()) {
            file.delete()
        }
    }

    fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val largest = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun receiptUserDir(context: Context, uid: String): File {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        return File(File(context.filesDir, "receipts"), safeUid)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val value = cursor.getString(idx)
                    if (!value.isNullOrBlank()) return value
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "" } ?: ""
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${kb.roundToInt()} KB"
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
