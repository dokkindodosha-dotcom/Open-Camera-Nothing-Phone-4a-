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

        runCatching {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val sourceBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }
            if (isFrontCamera && settings.mirrorFrontPhoto) {
                matrix.postScale(-1f, 1f)
            }
            if (settings.autoLevelPhotos && abs(rollDegrees) >= 0.8f) {
                matrix.postRotate(-rollDegrees)
            }

            var transformed = Bitmap.createBitmap(
                sourceBitmap,
                0,
                0,
                sourceBitmap.width,
                sourceBitmap.height,
                matrix,
                true,
            )
            if (transformed !== sourceBitmap) {
                sourceBitmap.recycle()
            }

            if (settings.stampDateTime || settings.stampCustomText.isNotBlank()) {
                val mutable = transformed.copy(Bitmap.Config.ARGB_8888, true)
                if (mutable !== transformed) transformed.recycle()
                transformed = mutable
                drawStamp(transformed, settings)
            }

            val quality = settings.jpegQuality.coerceIn(60, 100)
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                transformed.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            transformed.recycle()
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
