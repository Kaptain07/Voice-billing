package com.voicegst.feature.invoice.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Share a generated invoice PDF to WhatsApp (or any app) and support printing (C4). */
object InvoiceShare {
    fun shareToWhatsApp(context: Context, pdf: File, caption: String) {
        val uri = uriFor(context, pdf)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        val chooser = if (canHandle(context, intent)) intent
        else Intent.createChooser(intent.apply { setPackage(null) }, "Share invoice")
        context.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun canHandle(context: Context, intent: Intent): Boolean =
        intent.resolveActivity(context.packageManager) != null
}
