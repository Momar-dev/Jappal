package com.example.data.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class CsvReportExporter(private val context: Context) {

    fun exportCsv(fileNamePrefix: String, headers: List<String>, rows: List<List<String>>): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val safePrefix = fileNamePrefix.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val file = File(dir, "${safePrefix}_${System.currentTimeMillis()}.csv")

        val builder = StringBuilder()
        builder.append(headers.joinToString(";") { escapeCsvCell(it) }).append('\n')
        rows.forEach { row ->
            builder.append(row.joinToString(";") { escapeCsvCell(it) }).append('\n')
        }
        file.writeText("\uFEFF$builder", Charsets.UTF_8)
        return file
    }

    private fun escapeCsvCell(raw: String): String {
        val trimmed = raw.replace("\r", " ").replace("\n", " ")
        val neutralized = if (trimmed.isNotEmpty() && trimmed[0] in listOf('=', '+', '-', '@')) {
            "'$trimmed"
        } else {
            trimmed
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun getShareUri(file: File): Uri {
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, file)
    }

    fun shareFile(file: File, mimeType: String, title: String, targetPackage: String? = null) {
        val uri = getShareUri(file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
        }
        val launchIntent = if (!targetPackage.isNullOrBlank() && intent.resolveActivity(context.packageManager) != null) {
            intent
        } else {
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                title
            )
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
    }

    fun shareReminderText(phone: String, message: String, useWhatsApp: Boolean) {
        val digits = phone.filter { it.isDigit() }
        val intent = if (useWhatsApp && digits.isNotEmpty()) {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
            )
        } else {
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                putExtra("sms_body", message)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                },
                "Envoyer un rappel"
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(fallback)
        }
    }

    fun printPdf(file: File, jobName: String) {
        val printManager = context.getSystemService(PrintManager::class.java) ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                runCatching {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
