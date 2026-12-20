package com.personal.windroid11.util

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.personal.windroid11.model.FileItem
import java.io.File
import java.text.DecimalFormat

object FileManagerHelper {

    fun getRootDirectory(): File = Environment.getExternalStorageDirectory()

    fun getQuickAccessDir(type: String): File {
        val candidate = when (type) {
            "downloads" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            "documents" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            "pictures" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            "music" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            else -> getRootDirectory()
        }
        return if (candidate.exists()) candidate else getRootDirectory()
    }

    fun listFiles(directory: File): List<FileItem> {
        val children = directory.listFiles() ?: return emptyList()
        return children
            .map { file ->
                FileItem(
                    file = file,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModified = file.lastModified()
                )
            }
            .sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun openFile(context: Context, file: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val extension = file.extension.lowercase()
            val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Dosyayı Aç"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun deleteFileOrFolder(file: File): Boolean {
        return try {
            if (file.isDirectory) file.deleteRecursively() else file.delete()
        } catch (_: Exception) {
            false
        }
    }

    fun copyFileOrFolder(source: File, targetDir: File): Boolean {
        return try {
            if (!targetDir.exists() || !targetDir.isDirectory) return false
            val targetName = generateUniqueName(targetDir, source.name)
            val destination = File(targetDir, targetName)
            if (source.isDirectory) {
                source.copyRecursively(destination, overwrite = false)
            } else {
                source.copyTo(destination, overwrite = false)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createFolder(parentDir: File, name: String): Boolean {
        if (name.isBlank()) return false
        return try {
            File(parentDir, name.trim()).mkdirs()
        } catch (_: Exception) {
            false
        }
    }

    private fun generateUniqueName(targetDir: File, originalName: String): String {
        var candidate = File(targetDir, originalName)
        if (!candidate.exists()) return originalName

        val dotIndex = originalName.lastIndexOf('.')
        val base = if (dotIndex > 0) originalName.substring(0, dotIndex) else originalName
        val ext = if (dotIndex > 0) originalName.substring(dotIndex) else ""

        var index = 1
        while (candidate.exists()) {
            val nextName = "$base ($index)$ext"
            candidate = File(targetDir, nextName)
            index++
        }
        return candidate.name
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val df = DecimalFormat("#,##0.#")
        return "${df.format(bytes / Math.pow(1024.0, digitGroups.toDouble()))} ${units[digitGroups]}"
    }
}
