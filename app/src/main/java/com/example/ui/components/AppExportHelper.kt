package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.example.data.GeneratedApp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject
import java.io.File
import java.text.Normalizer

object AppExportHelper {
    private const val SLUG_PREFS_NAME = "app_factory_slugs"

    fun sanitizeSlug(raw: String, fallbackId: String = "app"): String {
        val normalized = Normalizer.normalize(raw.lowercase().trim(), Normalizer.Form.NFD)
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .trim()
            .replace(Regex("[\\s-]+"), "-")
            .trim('-')
        return if (normalized.length >= 2) {
            normalized.take(40)
        } else {
            val safeId = fallbackId.lowercase().replace(Regex("[^a-z0-9]"), "").take(10)
            if (safeId.isNotBlank()) "app-$safeId" else "smart-app"
        }
    }

    fun getSavedSlug(context: Context, app: GeneratedApp): String {
        val prefs = context.getSharedPreferences(SLUG_PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString("slug_${app.id}", null)
        return stored ?: sanitizeSlug(app.title, app.id)
    }

    fun saveSlug(context: Context, appId: String, rawSlug: String): String {
        val clean = sanitizeSlug(rawSlug, appId)
        context.getSharedPreferences(SLUG_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("slug_$appId", clean)
            .apply()
        return clean
    }

    fun buildWorldLink(slug: String): String {
        val clean = sanitizeSlug(slug)
        return "https://$clean.appfactory.world"
    }

    fun copyWorldLink(context: Context, slug: String): String {
        val link = buildWorldLink(slug)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("App Live Link", link))
        return link
    }

    fun buildDeepLink(app: GeneratedApp, slug: String): String {
        return "appfactory://open?id=${Uri.encode(app.id)}&slug=${Uri.encode(slug)}"
    }

    /**
     * Runtime privacy & isolation guard injected into every standalone or sandboxed app:
     * 1. Device-only localStorage (no shared database sync).
     * 2. Generates unique visitor userId via crypto.randomUUID() on Viewer load.
     * 3. Owner chat is scoped to ownerId only and blocked while in Viewer mode.
     * 4. Viewers ALWAYS start with an EMPTY chat on load.
     * 5. Hides any [data-admin], .admin-panel, #admin-panel, .admin-btn, #admin-btn elements while locked.
     */
    fun buildPrivacyGuardScript(appId: String): String {
        val appScopeLiteral = JSONObject.quote(sanitizeSlug(appId, "app"))
        return """
            <style id="af-privacy-admin-guard-style">
                body:not([data-af-owner-unlocked="true"]) [data-admin],
                body:not([data-af-owner-unlocked="true"]) .admin-panel,
                body:not([data-af-owner-unlocked="true"]) #admin-panel,
                body:not([data-af-owner-unlocked="true"]) .admin-btn,
                body:not([data-af-owner-unlocked="true"]) #admin-btn,
                body:not([data-af-owner-unlocked="true"]) [data-owner-only="true"] {
                    display: none !important;
                    visibility: hidden !important;
                }
            </style>
            <script>
            (function() {
                var APP_SCOPE = $appScopeLiteral;
                var visitorId = (window.crypto && typeof window.crypto.randomUUID === 'function')
                    ? window.crypto.randomUUID()
                    : ('v-' + Date.now() + '-' + Math.random().toString(16).slice(2));
                var ownerUnlocked = false;
                var ownerId = 'owner_' + APP_SCOPE;
                var HASH_KEY = 'af_' + APP_SCOPE + '_owner_pw_hash';
                var SALT_KEY = 'af_' + APP_SCOPE + '_owner_pw_salt';

                function currentChatKey() {
                    return ownerUnlocked
                        ? ('af_' + APP_SCOPE + '_chat_' + ownerId)
                        : ('af_' + APP_SCOPE + '_chat_' + visitorId);
                }

                // Enforce empty Viewer chat on load: remove prior viewer chat keys if flagged and prevent reading owner/other user keys while Viewer
                try {
                    var origGetItem = Storage.prototype.getItem;
                    var origSetItem = Storage.prototype.setItem;
                    Storage.prototype.getItem = function(key) {
                        var k = String(key || '');
                        if (!ownerUnlocked && (k.indexOf('owner') !== -1 || k.indexOf('admin') !== -1)) {
                            if (k !== HASH_KEY && k !== SALT_KEY) return null;
                        }
                        if (!ownerUnlocked && k.indexOf('af_' + APP_SCOPE + '_chat_') === 0 && k !== currentChatKey()) {
                            return null;
                        }
                        return origGetItem.call(this, key);
                    };
                    Storage.prototype.setItem = function(key, val) {
                        var k = String(key || '');
                        if (!ownerUnlocked && (k.indexOf('owner') !== -1 || k.indexOf('admin') !== -1)) {
                            if (k !== HASH_KEY && k !== SALT_KEY) return;
                        }
                        return origSetItem.call(this, key, val);
                    };
                } catch (e) {}

                async function hashWithSalt(pw, salt) {
                    var text = salt + ':' + pw;
                    if (window.crypto && window.crypto.subtle && typeof TextEncoder !== 'undefined') {
                        var buf = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(text));
                        return Array.from(new Uint8Array(buf)).map(function(b) {
                            return b.toString(16).padStart(2, '0');
                        }).join('');
                    }
                    var h = 2166136261;
                    for (var i = 0; i < text.length; i++) {
                        h ^= text.charCodeAt(i);
                        h += (h << 1) + (h << 4) + (h << 7) + (h << 8) + (h << 24);
                    }
                    return (h >>> 0).toString(16);
                }

                window.AppFactoryPrivacy = {
                    isOwner: function() { return ownerUnlocked; },
                    getUserId: function() { return ownerUnlocked ? ownerId : visitorId; },
                    getChatKey: currentChatKey,
                    loadChat: function() {
                        try {
                            var raw = window.localStorage.getItem(currentChatKey());
                            return raw ? JSON.parse(raw) : [];
                        } catch (e) { return []; }
                    },
                    saveChat: function(messages) {
                        try {
                            window.localStorage.setItem(currentChatKey(), JSON.stringify(messages || []));
                        } catch (e) {}
                    },
                    hasOwnerPassword: function() {
                        try { return !!window.localStorage.getItem(HASH_KEY); } catch (e) { return false; }
                    },
                    setupOwnerPassword: async function(pw) {
                        if (!pw || String(pw).trim().length < 4) return false;
                        var salt = (window.crypto && window.crypto.randomUUID) ? window.crypto.randomUUID() : String(Date.now());
                        var digest = await hashWithSalt(String(pw).trim(), salt);
                        window.localStorage.setItem(SALT_KEY, salt);
                        window.localStorage.setItem(HASH_KEY, digest);
                        ownerUnlocked = true;
                        if (document.body) document.body.setAttribute('data-af-owner-unlocked', 'true');
                        return true;
                    },
                    unlockOwner: async function(pw) {
                        var salt = window.localStorage.getItem(SALT_KEY);
                        var expected = window.localStorage.getItem(HASH_KEY);
                        if (!salt || !expected) return false;
                        var digest = await hashWithSalt(String(pw || '').trim(), salt);
                        if (digest === expected) {
                            ownerUnlocked = true;
                            if (document.body) document.body.setAttribute('data-af-owner-unlocked', 'true');
                            return true;
                        }
                        return false;
                    },
                    lockViewer: function() {
                        ownerUnlocked = false;
                        visitorId = (window.crypto && typeof window.crypto.randomUUID === 'function')
                            ? window.crypto.randomUUID()
                            : ('v-' + Date.now() + '-' + Math.random().toString(16).slice(2));
                        if (document.body) document.body.removeAttribute('data-af-owner-unlocked');
                    }
                };
            })();
            </script>
        """.trimIndent()
    }

    fun buildStandaloneHtml(app: GeneratedApp, slug: String): String {
        val raw = app.htmlCode
        val metaInjection = """
            <meta name="apple-mobile-web-app-capable" content="yes">
            <meta name="mobile-web-app-capable" content="yes">
            <meta name="theme-color" content="#7C3AED">
            <meta name="application-name" content="${app.title.replace("\"", "")}">
            <meta name="app-slug" content="$slug">
        """.trimIndent()
        val privacyGuard = buildPrivacyGuardScript(app.id)
        val combinedHeadAddition = "$metaInjection\n$privacyGuard"

        val headEnd = raw.indexOf("</head>", ignoreCase = true)
        return if (headEnd >= 0) {
            raw.substring(0, headEnd) + "\n" + combinedHeadAddition + "\n" + raw.substring(headEnd)
        } else {
            "<!DOCTYPE html><html><head><meta charset=\"UTF-8\">$combinedHeadAddition</head><body>$raw</body></html>"
        }
    }

    private fun writeCacheHtmlFile(context: Context, app: GeneratedApp, slug: String): File {
        val dir = File(context.cacheDir, "shared_apps").apply { mkdirs() }
        val file = File(dir, "$slug.html")
        file.writeText(buildStandaloneHtml(app, slug), Charsets.UTF_8)
        return file
    }

    private fun contentUriForApp(context: Context, app: GeneratedApp, slug: String): Uri {
        val file = writeCacheHtmlFile(context, app, slug)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun openAppHtmlInExternalViewer(context: Context, app: GeneratedApp, slug: String): Boolean {
        return try {
            val uri = contentUriForApp(context, app, slug)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, app.title))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun downloadStandaloneApp(context: Context, app: GeneratedApp, slug: String): Result<String> {
        val fileName = "$slug.html"
        val htmlBytes = buildStandaloneHtml(app, slug).toByteArray(Charsets.UTF_8)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/html")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create file in Downloads")
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(htmlBytes)
                } ?: throw IllegalStateException("Could not open output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                downloadsDir.mkdirs()
                val outFile = File(downloadsDir, fileName)
                outFile.writeBytes(htmlBytes)
            }
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareAppBundle(
        context: Context,
        app: GeneratedApp,
        slug: String,
        targetPackage: String? = null
    ): Boolean {
        return try {
            val uri = contentUriForApp(context, app, slug)
            val worldUrl = buildWorldLink(slug)
            val shareText = buildString {
                appendLine(app.title)
                if (app.tagline.isNotBlank()) appendLine(app.tagline)
                appendLine("Live Link: $worldUrl")
                appendLine("App Link: ${buildDeepLink(app, slug)}")
            }.trim()

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_SUBJECT, app.title)
                putExtra(Intent.EXTRA_TEXT, shareText)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (!targetPackage.isNullOrBlank()) {
                    setPackage(targetPackage)
                }
            }

            try {
                if (!targetPackage.isNullOrBlank()) {
                    context.startActivity(intent)
                } else {
                    context.startActivity(Intent.createChooser(intent, app.title))
                }
            } catch (_: Exception) {
                val fallbackIntent = Intent(intent).apply { setPackage(null) }
                context.startActivity(Intent.createChooser(fallbackIntent, app.title))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyStoreListingAndOpenPlayConsole(context: Context, app: GeneratedApp, slug: String): Boolean {
        val listing = buildString {
            appendLine("App Name: ${app.title}")
            appendLine("Live Link: ${buildWorldLink(slug)}")
            appendLine("App Slug: $slug")
            appendLine("Category: ${app.category}")
            appendLine("Short Description: ${app.tagline}")
            if (app.features.isNotEmpty()) {
                appendLine("Full Description / Features:")
                app.features.forEach { appendLine("- $it") }
            }
        }.trim()

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Play Store Listing", listing))

        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/console"))
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun generateQrCodeBitmap(content: String, sizePx: Int = 560): ImageBitmap? {
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
