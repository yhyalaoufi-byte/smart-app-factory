package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PublishingAnalytics
import com.example.ui.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

enum class SocialPlatform(
    val displayName: String,
    val packageName: String,
    val webFallbackBase: String
) {
    WHATSAPP("WhatsApp", "com.whatsapp", "https://wa.me/?text="),
    FACEBOOK("Facebook", "com.facebook.katana", "https://www.facebook.com/sharer/sharer.php?u="),
    INSTAGRAM("Instagram", "com.instagram.android", "https://www.instagram.com/"),
    TIKTOK("TikTok", "com.zhiliaoapp.musically", "https://www.tiktok.com/"),
    X_TWITTER("X", "com.twitter.android", "https://twitter.com/intent/tweet?text="),
    TELEGRAM("Telegram", "org.telegram.messenger", "https://t.me/share/url?url=")
}

object PublishingAssetHelper {
    const val FACTORY_LIVE_URL = "https://smart-app-factory.appfactory.world"

    fun buildFactoryShareLink(spaceUuid: String): String {
        val cleanId = spaceUuid.replace(Regex("[^a-zA-Z0-9-]"), "").take(12)
        return if (cleanId.isNotBlank()) "$FACTORY_LIVE_URL/?space=$cleanId" else FACTORY_LIVE_URL
    }

    fun copyText(context: Context, label: String, text: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        } catch (_: Throwable) {
        }
    }

    fun shareToSocial(
        context: Context,
        platform: SocialPlatform,
        appTitle: String,
        url: String,
        caption: String
    ): Boolean {
        PublishingAnalytics.recordShare(context)
        val fullMessage = "$caption\n$url".trim()
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, appTitle)
                putExtra(Intent.EXTRA_TEXT, fullMessage)
                setPackage(platform.packageName)
            }
            try {
                context.startActivity(sendIntent)
                true
            } catch (_: Throwable) {
                val chooserIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, appTitle)
                    putExtra(Intent.EXTRA_TEXT, fullMessage)
                }
                context.startActivity(Intent.createChooser(chooserIntent, platform.displayName))
                true
            }
        } catch (_: Throwable) {
            try {
                val targetUri = Uri.parse(platform.webFallbackBase + Uri.encode(fullMessage))
                context.startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun installAppToHomeScreen(
        context: Context,
        appTitle: String,
        deepLinkAppId: String? = null
    ): Boolean {
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                return false
            }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                if (!deepLinkAppId.isNullOrBlank()) {
                    data = Uri.parse("appfactory://open?id=${Uri.encode(deepLinkAppId)}")
                }
            }
            val iconBitmap = generateAppIcon512(appTitle)
            val shortcut = ShortcutInfoCompat.Builder(
                context,
                "saf_pin_${deepLinkAppId ?: "home"}"
            )
                .setShortLabel(appTitle.take(24).ifBlank { context.getString(R.string.app_name) })
                .setLongLabel(appTitle.take(48).ifBlank { "Smart App Factory" })
                .setIcon(IconCompat.createWithBitmap(iconBitmap))
                .setIntent(launchIntent)
                .build()

            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (ok) {
                PublishingAnalytics.recordExportOrInstall(context)
            }
            ok
        } catch (_: Throwable) {
            false
        }
    }

    fun buildPwaManifestJson(appTitle: String, startUrl: String): String {
        val icons = JSONArray().apply {
            put(JSONObject().apply {
                put("src", "./icon-192.png")
                put("sizes", "192x192")
                put("type", "image/png")
                put("purpose", "any maskable")
            })
            put(JSONObject().apply {
                put("src", "./icon-512.png")
                put("sizes", "512x512")
                put("type", "image/png")
                put("purpose", "any maskable")
            })
        }
        return JSONObject().apply {
            put("name", appTitle)
            put("short_name", appTitle.take(12))
            put("description", "$appTitle - Offline-ready PWA powered by Smart App Factory")
            put("start_url", startUrl)
            put("scope", "./")
            put("display", "standalone")
            put("orientation", "portrait")
            put("background_color", "#FAF8FF")
            put("theme_color", "#7C3AED")
            put("icons", icons)
        }.toString(2)
    }

    fun buildPwaServiceWorkerJs(cacheSlug: String): String {
        return """
            const CACHE_NAME = 'saf-pwa-$cacheSlug-v1';
            const CORE_ASSETS = ['./', './index.html', './manifest.webmanifest', './icon-192.png', './icon-512.png'];

            self.addEventListener('install', (event) => {
              event.waitUntil(
                caches.open(CACHE_NAME).then((cache) => cache.addAll(CORE_ASSETS)).then(() => self.skipWaiting())
              );
            });

            self.addEventListener('activate', (event) => {
              event.waitUntil(
                caches.keys().then((keys) => Promise.all(
                  keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))
                )).then(() => self.clients.claim())
              );
            });

            self.addEventListener('fetch', (event) => {
              event.respondWith(
                caches.match(event.request).then((cached) => cached || fetch(event.request))
              );
            });
        """.trimIndent()
    }

    fun exportPwaBundleToDownloads(
        context: Context,
        appTitle: String,
        slug: String,
        worldUrl: String
    ): Result<List<String>> {
        return try {
            val saved = mutableListOf<String>()
            val manifestBytes = buildPwaManifestJson(appTitle, "./index.html").toByteArray(Charsets.UTF_8)
            val swBytes = buildPwaServiceWorkerJs(slug).toByteArray(Charsets.UTF_8)
            val icon512 = generateAppIcon512(appTitle)
            val icon192 = Bitmap.createScaledBitmap(icon512, 192, 192, true)

            val pwaShellHtml = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <meta name="theme-color" content="#7C3AED" />
                  <link rel="manifest" href="./manifest.webmanifest" />
                  <link rel="icon" type="image/png" sizes="192x192" href="./icon-192.png" />
                  <title>${appTitle.replace("<", "")}</title>
                  <style>
                    body{margin:0;font-family:system-ui,sans-serif;background:#FAF8FF;color:#1A1033;display:grid;place-items:center;min-height:100vh;padding:20px}
                    .card{max-width:460px;background:#fff;border:1px solid #E4D9FF;border-radius:20px;padding:24px;text-align:center;box-shadow:0 8px 24px rgba(124,58,237,.12)}
                    .btn{display:inline-block;margin-top:14px;background:linear-gradient(135deg,#7C3AED,#F97316);color:#fff;padding:12px 22px;border-radius:12px;text-decoration:none;font-weight:700}
                  </style>
                </head>
                <body>
                  <div class="card">
                    <h1>${appTitle.replace("<", "")}</h1>
                    <p>Offline-ready Progressive Web App</p>
                    <a class="btn" href="$worldUrl">Open Live App</a>
                  </div>
                  <script>if('serviceWorker' in navigator){navigator.serviceWorker.register('./sw.js').catch(function(){});}</script>
                </body>
                </html>
            """.trimIndent().toByteArray(Charsets.UTF_8)

            saveBytesToDownloads(context, "${slug}-manifest.webmanifest", "application/manifest+json", manifestBytes)
            saved += "${slug}-manifest.webmanifest"
            saveBytesToDownloads(context, "${slug}-sw.js", "application/javascript", swBytes)
            saved += "${slug}-sw.js"
            saveBytesToDownloads(context, "${slug}-pwa.html", "text/html", pwaShellHtml)
            saved += "${slug}-pwa.html"
            saveBytesToDownloads(context, "${slug}-icon-192.png", "image/png", bitmapToPngBytes(icon192))
            saved += "${slug}-icon-192.png"
            saveBytesToDownloads(context, "${slug}-icon-512.png", "image/png", bitmapToPngBytes(icon512))
            saved += "${slug}-icon-512.png"

            PublishingAnalytics.recordExportOrInstall(context)
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateAppIcon512(appTitle: String): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(
                    AndroidColor.parseColor("#4C1D95"),
                    AndroidColor.parseColor("#7C3AED"),
                    AndroidColor.parseColor("#F97316")
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 112f, 112f, bgPaint)

        // Inner badge glow
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(44, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        canvas.drawCircle(256f, 256f, 174f, ringPaint)

        // Orange accent pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F97316")
        }
        canvas.drawRoundRect(RectF(176f, 368f, 336f, 412f), 22f, 22f, pillPaint)

        // Monogram / Spark emblem
        val initials = appTitle.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "SF" }

        val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 176f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(initials, 256f, 296f, letterPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("100% FREE", 256f, 399f, tagPaint)

        return bmp
    }

    fun generateFeatureGraphic1024x500(appTitle: String, subtitle: String): Bitmap {
        val w = 1024
        val h = 500
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    AndroidColor.parseColor("#280E5C"),
                    AndroidColor.parseColor("#7C3AED"),
                    AndroidColor.parseColor("#F97316")
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Decorative circles
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(32, 255, 255, 255)
        }
        canvas.drawCircle(900f, 90f, 180f, glowPaint)
        canvas.drawCircle(860f, 440f, 130f, glowPaint)

        // Left app icon preview
        val miniIcon = Bitmap.createScaledBitmap(generateAppIcon512(appTitle), 220, 220, true)
        canvas.drawBitmap(miniIcon, 72f, 140f, null)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(appTitle.take(26), 336f, 215f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#EDE9FE")
            textSize = 30f
        }
        canvas.drawText(subtitle.take(46), 336f, 274f, subPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F97316")
        }
        canvas.drawRoundRect(RectF(336f, 314f, 676f, 376f), 31f, 31f, badgePaint)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("AI APP BUILDER • 100% FREE", 506f, 355f, badgeTextPaint)

        return bmp
    }

    fun exportPlayStoreGraphics(context: Context, appTitle: String, subtitle: String, slug: String): Result<List<String>> {
        return try {
            val icon512 = generateAppIcon512(appTitle)
            val graphic = generateFeatureGraphic1024x500(appTitle, subtitle)
            val iconName = "${slug}-play-icon-512x512.png"
            val graphicName = "${slug}-feature-graphic-1024x500.png"
            saveBytesToDownloads(context, iconName, "image/png", bitmapToPngBytes(icon512))
            saveBytesToDownloads(context, graphicName, "image/png", bitmapToPngBytes(graphic))
            PublishingAnalytics.recordExportOrInstall(context)
            Result.success(listOf(iconName, graphicName))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildLegalHtmlPages(appTitle: String, language: AppLanguage): Pair<String, String> {
        val dir = if (language.isRtl) "rtl" else "ltr"
        val cleanTitle = appTitle.replace("<", "").replace(">", "")
        val privacyHtml = """
            <!DOCTYPE html><html lang="${language.code}" dir="$dir"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>$cleanTitle - Privacy Policy</title>
            <style>body{font-family:system-ui,sans-serif;max-width:740px;margin:32px auto;padding:0 18px;background:#FAF8FF;color:#1A1033;line-height:1.6}h1{color:#4C1D95}section{background:#fff;border:1px solid #E4D9FF;border-radius:14px;padding:16px;margin-bottom:14px}</style></head>
            <body><h1>$cleanTitle — Privacy Policy</h1>
            <section><h2>1. Device-Only Storage</h2><p>User chats and app states remain strictly on each device via localStorage and isolated per-user spaces. No shared cross-user chat history is ever fetched.</p></section>
            <section><h2>2. Visitor Isolation</h2><p>Each visitor uses a unique UUID generated with crypto.randomUUID(). Viewer chats always start empty and Owner Admin tools remain hidden behind an encrypted password.</p></section>
            <section><h2>3. Contact & Deletion</h2><p>Users may clear local history or delete saved app data inside Settings at any time. Contact: support@appfactory.world</p></section></body></html>
        """.trimIndent()

        val termsHtml = """
            <!DOCTYPE html><html lang="${language.code}" dir="$dir"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>$cleanTitle - Terms of Service</title>
            <style>body{font-family:system-ui,sans-serif;max-width:740px;margin:32px auto;padding:0 18px;background:#FAF8FF;color:#1A1033;line-height:1.6}h1{color:#4C1D95}section{background:#fff;border:1px solid #E4D9FF;border-radius:14px;padding:16px;margin-bottom:14px}</style></head>
            <body><h1>$cleanTitle — Terms of Service</h1>
            <section><h2>1. Free Usage</h2><p>$cleanTitle is provided 100% free with no recurring subscription fees. You own all apps, links, and HTML packages you create.</p></section>
            <section><h2>2. Publishing Responsibility</h2><p>You are responsible for ensuring exported apps comply with Google Play, Apple App Store, and applicable local laws.</p></section>
            <section><h2>3. Support</h2><p>Questions or legal notices: support@appfactory.world</p></section></body></html>
        """.trimIndent()
        return privacyHtml to termsHtml
    }

    fun exportPrivacyAndTerms(context: Context, appTitle: String, slug: String, language: AppLanguage): Result<List<String>> {
        return try {
            val (privacyHtml, termsHtml) = buildLegalHtmlPages(appTitle, language)
            val pName = "${slug}-privacy-policy.html"
            val tName = "${slug}-terms-of-service.html"
            saveBytesToDownloads(context, pName, "text/html", privacyHtml.toByteArray(Charsets.UTF_8))
            saveBytesToDownloads(context, tName, "text/html", termsHtml.toByteArray(Charsets.UTF_8))
            PublishingAnalytics.recordExportOrInstall(context)
            Result.success(listOf(pName, tName))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun bitmapToPngBytes(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return stream.toByteArray()
    }

    private fun saveBytesToDownloads(context: Context, fileName: String, mimeType: String, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create $fileName in Downloads")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: throw IllegalStateException("Could not open stream for $fileName")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            downloadsDir.mkdirs()
            File(downloadsDir, fileName).writeBytes(bytes)
        }
    }
}
