package com.example.data.service

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MediaStorageHelper(private val context: Context) {

    fun copyPickerUriToInternal(uri: Uri, prefix: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(dir, "${safePrefix}_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            file.absolutePath
        }.getOrNull()
    }
}
