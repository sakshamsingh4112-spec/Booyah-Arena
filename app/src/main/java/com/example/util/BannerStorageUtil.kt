package com.example.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object BannerStorageUtil {
    private const val MAX_BYTES = 8 * 1024 * 1024L // 8 MB safety limit

    fun copyPickedBannerToInternalStorage(context: Context, uri: Uri): Result<String> {
        return try {
            val bannersDir = File(context.filesDir, "banners").apply { mkdirs() }
            val dest = File(bannersDir, "dashboard_banner_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_BYTES) {
                            dest.delete()
                            return Result.failure(IllegalArgumentException("Image is too large (max 8 MB)."))
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return Result.failure(IllegalStateException("Could not read selected image."))

            // Clean older custom banner files
            bannersDir.listFiles()?.forEach { file ->
                if (file.absolutePath != dest.absolutePath) file.delete()
            }
            Result.success(dest.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
