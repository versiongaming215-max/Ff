package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.ExportedHeadshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object HeadshotExporter {
    private const val TAG = "HeadshotExporter"
    private const val EXPORTS_DIR = "exports"

    fun exportsDirectory(context: Context): File =
        File(context.filesDir, EXPORTS_DIR).apply { if (!exists()) mkdirs() }

    suspend fun decodeResizedBitmap(
        context: Context,
        resId: Int,
        maxDim: Int = 1024
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode resource bitmap $resId", e)
            null
        }
    }

    suspend fun decodePickedPhoto(
        context: Context,
        uri: Uri,
        maxDim: Int = 1024
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val sample = calculateInSampleSize(w, h, maxDim)
                    if (sample > 1) {
                        decoder.setTargetSize(w / sample, h / sample)
                    }
                    decoder.isMutableRequired = false
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, maxDim)
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode picked photo", e)
            null
        }
    }

    suspend fun saveHeadshotPng(
        context: Context,
        bitmap: Bitmap,
        tagPrefix: String
    ): Result<ExportedHeadshot> = withContext(Dispatchers.IO) {
        runCatching {
            val safeTag = tagPrefix
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "ff" }
                .take(16)
            val timestamp = System.currentTimeMillis()
            val fileName = "ff_headshot_${safeTag}_$timestamp.png"

            // Always persist internal copy for gallery history + FileProvider sharing
            val localFile = File(exportsDirectory(context), fileName)
            FileOutputStream(localFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            // Also publish to Pictures/FFHeadshot via MediaStore on API 29+ (zero permissions)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FFHeadshot")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                )
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                }
            }

            ExportedHeadshot(
                fileName = fileName,
                filePath = localFile.absolutePath,
                timestampMs = timestamp,
                sizeBytes = localFile.length()
            )
        }
    }

    suspend fun loadHistory(context: Context): List<ExportedHeadshot> = withContext(Dispatchers.IO) {
        exportsDirectory(context)
            .listFiles { file -> file.extension.equals("png", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                ExportedHeadshot(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    timestampMs = file.lastModified(),
                    sizeBytes = file.length()
                )
            }
            .orEmpty()
    }

    suspend fun deleteExport(path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { File(path).delete() }.getOrDefault(false)
    }

    fun sharePng(context: Context, filePath: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooserIntent = Intent.createChooser(sendIntent, "Share FF Headshot").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooserIntent)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / sample > maxDim * 2 || height / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }
}
