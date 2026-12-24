package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream

object ApkExporter {

    private const val EXPORT_FILE_NAME = "DMVG_TwinSpace_v1.0.apk"

    data class ExportResult(val success: Boolean, val message: String)

    fun downloadApkToStorage(context: Context): ExportResult {
        return runCatching {
            val sourceApk = File(context.applicationInfo.sourceDir)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, EXPORT_FILE_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return ExportResult(false, "Could not create file in Downloads")

                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceApk).use { input -> input.copyTo(out) }
                }
                ExportResult(true, "APK saved to Downloads/$EXPORT_FILE_NAME")
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                val dest = File(downloadsDir, EXPORT_FILE_NAME)
                sourceApk.copyTo(dest, overwrite = true)
                ExportResult(true, "APK saved to ${dest.absolutePath}")
            }
        }.getOrElse { e ->
            ExportResult(false, "Download failed: ${e.message ?: "Unknown error"}")
        }
    }

    fun shareApkToGoogleDrive(context: Context): ExportResult {
        return runCatching {
            val sourceApk = File(context.applicationInfo.sourceDir)
            val cacheApk = File(context.cacheDir, EXPORT_FILE_NAME)
            sourceApk.copyTo(cacheApk, overwrite = true)

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheApk
            )

            val driveIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, apkUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage("com.google.android.apps.docs")
            }

            if (driveIntent.resolveActivity(context.packageManager) != null) {
                driveIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(driveIntent)
                ExportResult(true, "Opening Google Drive share sheet...")
            } else {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/vnd.android.package-archive"
                        putExtra(Intent.EXTRA_STREAM, apkUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "Save APK to Google Drive"
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                ExportResult(true, "Opened share menu for APK export")
            }
        }.getOrElse { e ->
            ExportResult(false, "Share failed: ${e.message ?: "Unknown error"}")
        }
    }
}
