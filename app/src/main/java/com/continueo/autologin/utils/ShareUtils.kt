package com.continueo.autologin.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.continueo.autologin.R
import java.io.File
import java.io.FileOutputStream

object ShareUtils {

    private const val TAG = "ShareUtils"

    const val APP_WEBSITE_URL = "https://bmsit-cp-web.vercel.app"
    const val DOWNLOAD_PAGE_URL = "https://bmsit-cp-web.vercel.app/download"
    const val GITHUB_RELEASES_URL = "https://github.com/adityasing9/BMSIT-CP/releases/latest"
    const val EXTENSION_URL = "https://bmsit-cp-web.vercel.app/extension"
    const val FEEDBACK_URL = "https://bmsit-cp-web.vercel.app/feedback"

    fun openWebsite(context: Context) {
        UpdateManager.openInBrowser(context, APP_WEBSITE_URL)
    }

    fun openExtensionPage(context: Context) {
        UpdateManager.openInBrowser(context, EXTENSION_URL)
    }

    fun openFeedbackPage(context: Context) {
        UpdateManager.openInBrowser(context, FEEDBACK_URL)
    }

    fun getShareMessage(): String {
        return """
            🚀 Tired of logging into the BMSIT student portal again and again?

            Meet BMSIT CP — your smarter, faster way to access the BMSIT student portal! 🎓

            No repetitive logins. No hassle downloading files. Just everything you need, in one place. ⚡

            ✨ What makes BMSIT CP special?
            🔑 1-Tap Login & Verification
            📥 Download notes, syllabus, marks & files directly in the app
            🔐 AES-256 encrypted local storage for your accounts
            👥 Secure multi-account support
            🌙 Dark, Light & AMOLED themes
            📱 Simple, smooth & student-friendly experience

            📲 Get started now:
            👉 $DOWNLOAD_PAGE_URL

            🌐 Website: $APP_WEBSITE_URL
            📦 Latest Release: $GITHUB_RELEASES_URL
            🧩 Browser Extension: $EXTENSION_URL

            💻 Prefer open-source projects? Check out the code on GitHub!

            ⭐ If you find it useful, drop a star on the repository and follow for more cool projects!

            🔗 https://github.com/adityasing9/BMSIT-CP

            Less hassle. Faster access. A better student portal experience. 💙
        """.trimIndent()
    }

    /**
     * Extracts the branded QR Share Card to cacheDir and returns its FileProvider content URI.
     */
    fun getQrImageUri(context: Context): Uri? {
        return try {
            val sharesDir = File(context.cacheDir, "shares").apply { mkdirs() }
            val shareFile = File(sharesDir, "continueo_qr_download.png")

            // Method 1: Decode resource as Bitmap and compress to PNG (100% reliable for drawables)
            var written = false
            try {
                val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.continueo_share_card)
                    ?: BitmapFactory.decodeResource(context.resources, R.drawable.qr_download)
                if (bitmap != null) {
                    FileOutputStream(shareFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.flush()
                    }
                    written = shareFile.exists() && shareFile.length() > 0
                }
            } catch (e: Exception) {
                Log.w(TAG, "BitmapFactory decoding failed: ${e.message}")
            }

            // Method 2: Raw resource stream fallback
            if (!written) {
                try {
                    context.resources.openRawResource(R.raw.continueo_share_card).use { input ->
                        FileOutputStream(shareFile).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    written = shareFile.exists() && shareFile.length() > 0
                } catch (e: Exception) {
                    Log.w(TAG, "Raw resource copy failed: ${e.message}")
                }
            }

            if (!written || !shareFile.exists() || shareFile.length() == 0L) {
                Log.e(TAG, "Failed to write QR image file to cache")
                return null
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error generating QR image URI: ${e.message}", e)
            null
        }
    }

    /**
     * Shares directly to WhatsApp (com.whatsapp or com.whatsapp.w4b) with QR code image attached.
     * Automatically falls back to standard system share chooser if WhatsApp is not installed.
     */
    fun shareViaWhatsApp(context: Context) {
        val shareMessage = getShareMessage()
        val qrUri = getQrImageUri(context)

        // Try standard WhatsApp
        if (launchWhatsAppIntent(context, "com.whatsapp", qrUri, shareMessage)) return

        // Try WhatsApp Business
        if (launchWhatsAppIntent(context, "com.whatsapp.w4b", qrUri, shareMessage)) return

        // Fall back to system share chooser
        Toast.makeText(context, "Opening share options...", Toast.LENGTH_SHORT).show()
        shareAppChooser(context)
    }

    private fun launchWhatsAppIntent(
        context: Context,
        packageName: String,
        qrUri: Uri?,
        shareMessage: String
    ): Boolean {
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                if (qrUri != null) {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, qrUri)
                    // CRITICAL: clipData and explicit permission grant required for WhatsApp on Android 10+
                    clipData = ClipData.newRawUri("BMSIT CP Download QR", qrUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_TEXT, shareMessage)
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (qrUri != null) {
                try {
                    context.grantUriPermission(packageName, qrUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) {}
            }

            context.startActivity(sendIntent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch WhatsApp ($packageName): ${e.message}")
            false
        }
    }

    /**
     * Standard Android system share sheet for sharing to any app (with QR image attached).
     */
    fun shareAppChooser(context: Context) {
        val shareMessage = getShareMessage()
        val qrUri = getQrImageUri(context)
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                if (qrUri != null) {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, qrUri)
                    clipData = ClipData.newRawUri("BMSIT CP Download QR", qrUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_SUBJECT, "BMSIT CP — BMSIT Student Portal Helper")
                putExtra(Intent.EXTRA_TEXT, shareMessage)
            }

            val chooser = Intent.createChooser(sendIntent, "Share BMSIT CP with Friends").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (qrUri != null) {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open share sheet: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
