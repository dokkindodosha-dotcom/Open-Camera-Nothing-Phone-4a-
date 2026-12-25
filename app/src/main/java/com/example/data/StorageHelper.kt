package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import com.example.camera.model.CameraSettingsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object StorageHelper {

    fun sanitizeFolderName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[^A-Za-z0-9._ -]"), "")
            .replace("..", "")
            .trim('.', ' ')
        return cleaned.ifEmpty { "OpenCamera" }.take(40)
    }

    fun sanitizeFilePrefix(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[^A-Za-z0-9_-]"), "")
        return cleaned.ifEmpty { "OC4A" }.take(16)
    }

    fun formatTreeUriLabel(uriString: String?): String {
        if (uriString.isNullOrBlank()) return "DCIM"
        return runCatching {
            val uri = Uri.parse(uriString)
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val afterColon = docId.substringAfter(':', docId)
            afterColon.ifBlank { docId }
        }.getOrDefault("Custom Folder")
    }

    fun queryFreeStorageGb(): Float {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
            freeBytes.toFloat() / (1024f * 1024f * 1024f)
        }.getOrDefault(0f)
    }

    fun createSafDocument(
        context: Context,
        treeUriString: String,
        mimeType: String,
        displayName: String,
    ): Uri? {
        return runCatching {
            val treeUri = Uri.parse(treeUriString)
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(context.contentResolver, parentDocUri, mimeType, displayName)
        }.getOrNull()
    }

    fun deleteSafDocumentIfExists(context: Context, uri: Uri?) {
        if (uri == null || uri == Uri.EMPTY) return
        runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        }
    }

    fun needsPhotoPostProcessing(
        settings: CameraSettingsState,
        rollDegrees: Float,
        isFrontCamera: Boolean,
    ): Boolean {
        val shouldLevel = settings.autoLevelPhotos && abs(rollDegrees) >= 0.8f
        val shouldMirror = isFrontCamera && settings.mirrorFrontPhoto
        val shouldStamp = settings.stampDateTime || settings.stampCustomText.isNotBlank()
        val customQuality = settings.jpegQuality != 95
        return shouldLevel || shouldMirror || shouldStamp || customQuality
    }

    fun processPhotoPostCapture(
        context: Context,
        uri: Uri,
        settings: CameraSettingsState,
        rollDegrees: Float,
        isFrontCamera: Boolean,
    ) {
        if (!needsPhotoPostProcessing(settings, rollDegrees, isFrontCamera)) return

        try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val decodeOpts = BitmapFactory.Options().apply {
                inMutable = true
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sourceBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return

            val matrix = Matrix()
            var needsMatrix = false
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> {
                    matrix.postRotate(90f)
                    needsMatrix = true
                }
                ExifInterface.ORIENTATION_ROTATE_180 -> {
                    matrix.postRotate(180f)
                    needsMatrix = true
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> {
                    matrix.postRotate(270f)
                    needsMatrix = true
                }
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                    matrix.postScale(-1f, 1f)
                    needsMatrix = true
                }
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                    matrix.postScale(1f, -1f)
                    needsMatrix = true
                }
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                    needsMatrix = true
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                    needsMatrix = true
                }
            }
            if (isFrontCamera && settings.mirrorFrontPhoto) {
                matrix.postScale(-1f, 1f)
                needsMatrix = true
            }
            if (settings.autoLevelPhotos && abs(rollDegrees) >= 0.8f) {
                matrix.postRotate(-rollDegrees)
                needsMatrix = true
            }

            var transformed = if (needsMatrix) {
                val created = Bitmap.createBitmap(
                    sourceBitmap,
                    0,
                    0,
                    sourceBitmap.width,
                    sourceBitmap.height,
                    matrix,
                    true,
                )
                if (created !== sourceBitmap) {
                    sourceBitmap.recycle()
                }
                created
            } else {
                sourceBitmap
            }

            if (settings.stampDateTime || settings.stampCustomText.isNotBlank()) {
                if (!transformed.isMutable) {
                    val mutable = transformed.copy(Bitmap.Config.ARGB_8888, true)
                    if (mutable !== transformed) transformed.recycle()
                    transformed = mutable
                }
                drawStamp(transformed, settings)
            }

            val quality = settings.jpegQuality.coerceIn(60, 100)
            val stream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: runCatching { context.contentResolver.openOutputStream(uri, "w") }.getOrNull()
            stream?.use { out ->
                transformed.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            transformed.recycle()
        } catch (_: Throwable) {
            // Protect camera process against OOM or provider restrictions on high-MP captures
        }
    }

    private fun drawStamp(bitmap: Bitmap, settings: CameraSettingsState) {
        val lines = mutableListOf<String>()
        if (settings.stampDateTime) {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            lines.add(stamp)
        }
        val custom = settings.stampCustomText.trim()
        if (custom.isNotEmpty()) {
            lines.add(custom)
        }
        if (lines.isEmpty()) return

        val canvas = Canvas(bitmap)
        val textSize = (minOf(bitmap.width, bitmap.height) * 0.032f).coerceIn(22f, 96f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(textSize * 0.16f, 0f, textSize * 0.08f, Color.argb(200, 0, 0, 0))
            textAlign = Paint.Align.RIGHT
        }

        val pad = textSize * 1.1f
        var y = bitmap.height - pad
        for (line in lines.asReversed()) {
            canvas.drawText(line, bitmap.width - pad, y, paint)
            y -= textSize * 1.25f
        }
    }
}
