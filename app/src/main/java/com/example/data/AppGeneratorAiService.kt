package com.example.data

import android.util.Log
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.GlobalCurrency
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AppGeneratorAi"
private const val MAX_FAST_OUTPUT_TOKENS = 500
private const val MAX_AUTO_CONTINUES = 3
private const val MAX_SILENT_RETRIES = 3
private const val AUTO_CONTINUE_DELAY_MS = 2_000L
private const val SILENT_RETRY_DELAY_MS = 1_500L
private const val FAST_PRIMARY_TIMEOUT_MS = 22_000L
private const val FAST_FALLBACK_TIMEOUT_MS = 30_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AppStyleTheme(
    val labelAr: String,
    val labelEn: String,
    val labelFr: String,
    val labelEs: String,
    val labelDe: String,
    val labelTr: String,
    val labelHi: String,
    val accentHex: String,
    val themeCss: String
) {
    PURPLE_ORANGE(
        labelAr = "بنفسجي وبرتقالي",
        labelEn = "Purple & Orange",
        labelFr = "Violet & Orange",
        labelEs = "Morado y Naranja",
        labelDe = "Lila & Orange",
        labelTr = "Mor & Turuncu",
        labelHi = "बैंगनी और नारंगी",
        accentHex = "#7C3AED",
        themeCss = """
            :root { --bg:#FAF8FF; --card:#FFFFFF; --text:#1A1033; --muted:#5B4E7A; --accent:#7C3AED; --cta:#F97316; --border:#E4D9FF; }
            body { background: var(--bg); color: var(--text); }
            .card, section { background: var(--card); border: 1px solid var(--border); box-shadow: 0 4px 14px rgba(124,58,237,.08); }
            button, .btn { background: var(--cta); color: #fff; }
            button.secondary, .btn-sec { background: #EFE8FF; color: #4C1D95; }
            header, .hero { background: linear-gradient(135deg, #4C1D95, #7C3AED); color: #fff; border-radius: 16px; padding: 14px; }
        """.trimIndent()
    ),
    MIDNIGHT_NEON(
        labelAr = "ليلي نيون",
        labelEn = "Midnight Neon",
        labelFr = "Nuit Néon",
        labelEs = "Noche Neón",
        labelDe = "Mitternacht Neon",
        labelTr = "Gece Neon",
        labelHi = "मिडनाइट नियॉन",
        accentHex = "#A78BFA",
        themeCss = """
            :root { --bg:#0E091A; --card:#19112E; --text:#F5F3FF; --muted:#C4B5FD; --accent:#A78BFA; --cta:#FB923C; --border:#312257; }
            body { background: var(--bg); color: var(--text); }
            .card, section { background: var(--card); border: 1px solid var(--border); }
            input, select, textarea { background: #120B24; color: #F5F3FF; border-color: #3E2B6B; }
            button, .btn { background: var(--cta); color: #160A24; }
            button.secondary, .btn-sec { background: #2A1D4A; color: #E9D5FF; }
            header, .hero { background: linear-gradient(135deg, #281557, #5B21B6); color: #fff; border-radius: 16px; padding: 14px; }
        """.trimIndent()
    ),
    CLEAN_OCEAN(
        labelAr = "أزرق سماوي هادئ",
        labelEn = "Clean Ocean",
        labelFr = "Océan Doux",
        labelEs = "Océano Claro",
        labelDe = "Klarer Ozean",
        labelTr = "Okyanus Mavisi",
        labelHi = "ओशन ब्लू",
        accentHex = "#0EA5E9",
        themeCss = """
            :root { --bg:#F8FAFC; --card:#FFFFFF; --text:#0F172A; --muted:#475569; --accent:#0EA5E9; --cta:#F97316; --border:#E2E8F0; }
            body { background: var(--bg); color: var(--text); }
            .card, section { background: var(--card); border: 1px solid var(--border); }
            button, .btn { background: var(--cta); color: #fff; }
            button.secondary, .btn-sec { background: #E0F2FE; color: #0369A1; }
            header, .hero { background: linear-gradient(135deg, #0369A1, #0EA5E9); color: #fff; border-radius: 16px; padding: 14px; }
        """.trimIndent()
    );

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
        AppLanguage.FR -> labelFr
        AppLanguage.ES -> labelEs
        AppLanguage.DE -> labelDe
        AppLanguage.TR -> labelTr
        AppLanguage.HI -> labelHi
    }
}

class AppGeneratorAiService {

    private val sharedSystemInstruction = content {
        text(
            """
            You are an ultra-fast mobile HTML5 mini-app generator.
            Output ONLY essential working code under 450 tokens. Zero explanations, zero markdown fences.
            Privacy rules: store chat only in window.localStorage under crypto.randomUUID(), keep Viewer chat empty, never show Admin controls without Owner password, and never use alert()/confirm()/prompt().
            """.trimIndent()
        )
    }

    private fun buildFastConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = MAX_FAST_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Minimal thinking on flash-lite leaves nearly all 500 tokens for actual code and answers in ~1-2s
    private val fastPrimaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildFastConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fastFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildFastConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private sealed interface FastStreamResult {
        data class Done(val text: String) : FastStreamResult
        data class Stopped(val partialText: String) : FastStreamResult
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamOnce(
        model: GenerativeModel,
        timeoutMs: Long,
        prompt: String,
        onChars: (Int) -> Unit
    ): FastStreamResult {
        return withTimeout(timeoutMs) {
            val buffer = StringBuilder()
            try {
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChars(buffer.length)
                    }
                }
                FastStreamResult.Done(buffer.toString())
            } catch (stopped: ResponseStoppedException) {
                val extra = stopped.response.text
                if (!extra.isNullOrEmpty() && !buffer.endsWith(extra)) {
                    buffer.append(extra)
                    onChars(buffer.length)
                }
                FastStreamResult.Stopped(buffer.toString())
            }
        }
    }

    private suspend fun runWithSilentRetryAndContinue(
        initialPrompt: String,
        buildContinuePrompt: (String) -> String,
        onProgress: (percent: Int) -> Unit
    ): String {
        var lastError: Exception? = null

        for (retryAttempt in 1..MAX_SILENT_RETRIES) {
            currentCoroutineContext().ensureActive()
            val accumulated = StringBuilder()
            val startPercent = when (retryAttempt) {
                1 -> 20
                2 -> 25
                else -> 30
            }
            onProgress(startPercent)

            try {
                var finished = false
                for (segment in 1..MAX_AUTO_CONTINUES) {
                    currentCoroutineContext().ensureActive()
                    val promptToSend = if (accumulated.isBlank()) {
                        initialPrompt
                    } else {
                        buildContinuePrompt(accumulated.toString())
                    }

                    val useFallbackFirst = retryAttempt == 2 && segment == 1
                    val firstModel = if (useFallbackFirst) fastFallbackModel else fastPrimaryModel
                    val secondModel = if (useFallbackFirst) fastPrimaryModel else fastFallbackModel

                    val result = try {
                        streamOnce(firstModel, FAST_PRIMARY_TIMEOUT_MS, promptToSend) { chars ->
                            val base = when (segment) {
                                1 -> 25
                                2 -> 60
                                else -> 80
                            }
                            val boost = (chars / 70).coerceIn(0, 22)
                            onProgress((base + boost).coerceIn(25, 95))
                        }
                    } catch (e: TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        Log.w(TAG, "Fast primary timed out; switching model silently", e)
                        streamOnce(secondModel, FAST_FALLBACK_TIMEOUT_MS, promptToSend) { chars ->
                            val base = if (segment == 1) 35 else 65
                            onProgress((base + (chars / 70).coerceIn(0, 20)).coerceIn(35, 95))
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (!isTransientAiFailure(e)) throw e
                        Log.w(TAG, "Transient error on fast model; switching silently", e)
                        streamOnce(secondModel, FAST_FALLBACK_TIMEOUT_MS, promptToSend) { chars ->
                            val base = if (segment == 1) 35 else 65
                            onProgress((base + (chars / 70).coerceIn(0, 20)).coerceIn(35, 95))
                        }
                    }

                    when (result) {
                        is FastStreamResult.Done -> {
                            val clean = stripCodeFences(result.text)
                            val merged = mergeOverlap(accumulated.toString(), clean)
                            accumulated.clear()
                            accumulated.append(merged)
                            if (accumulated.length >= 20) {
                                finished = true
                                break
                            }
                            if (segment < MAX_AUTO_CONTINUES) {
                                onProgress((55 + segment * 12).coerceAtMost(90))
                                delay(AUTO_CONTINUE_DELAY_MS)
                            }
                        }

                        is FastStreamResult.Stopped -> {
                            val clean = stripCodeFences(result.partialText)
                            val merged = mergeOverlap(accumulated.toString(), clean)
                            accumulated.clear()
                            accumulated.append(merged)

                            if (segment < MAX_AUTO_CONTINUES) {
                                val nextPct = when (segment) {
                                    1 -> 60
                                    2 -> 80
                                    else -> 90
                                }
                                onProgress(nextPct)
                                Log.d(TAG, "Auto-continuing generation in 2s (segment $segment)")
                                delay(AUTO_CONTINUE_DELAY_MS)
                            } else if (accumulated.length >= 25) {
                                finished = true
                            }
                        }
                    }
                }

                val finalOutput = accumulated.toString().trim()
                if ((finished || finalOutput.length >= 25) && finalOutput.isNotBlank()) {
                    onProgress(100)
                    return finalOutput
                }
                lastError = IllegalStateException("Empty generation result")
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                lastError = e
                Log.w(TAG, "Silent retry $retryAttempt/$MAX_SILENT_RETRIES after timeout", e)
            } catch (e: Exception) {
                if (!isTransientAiFailure(e) && retryAttempt >= MAX_SILENT_RETRIES) {
                    throw e
                }
                lastError = e
                Log.w(TAG, "Silent retry $retryAttempt/$MAX_SILENT_RETRIES after error", e)
            }

            if (retryAttempt < MAX_SILENT_RETRIES) {
                onProgress(30 + retryAttempt * 15)
                delay(SILENT_RETRY_DELAY_MS)
            }
        }

        throw (lastError ?: IllegalStateException("Generation failed after silent retries"))
    }

    suspend fun generateAppFast(
        ideaPrompt: String,
        styleTheme: AppStyleTheme,
        language: AppLanguage,
        currency: GlobalCurrency,
        includePayments: Boolean,
        includeChatbot: Boolean,
        onProgress: (percent: Int) -> Unit
    ): GeneratedAppBlueprint {
        val langInstr = languageNameInstruction(language)
        val payRule = if (includePayments) {
            "Include 1-click Stripe & PayPal buttons (${currency.symbol})."
        } else {
            "Use ${currency.symbol} for any prices."
        }
        val chatRule = if (includeChatbot) {
            "Include compact localStorage-only chat box."
        } else {
            ""
        }

        val initialPrompt = """
            Build a working mini web app in ONE short fast output (max 420 tokens). No explanations.
            Idea: "$ideaPrompt"
            Language: $langInstr
            $payRule
            $chatRule

            Format:
            TITLE: <2-4 short words>
            <main class="app">...essential UI + buttons + cards...</main>
            <script>...essential working JS...</script>

            Rules: NO <!DOCTYPE>, NO <html>, NO <head>, NO <style>, NO markdown fences.
        """.trimIndent()

        onProgress(15)
        val rawBody = runWithSilentRetryAndContinue(
            initialPrompt = initialPrompt,
            buildContinuePrompt = { soFar ->
                """
                Continue ONLY the remaining HTML/script from this exact end. No repeats, no markdown fences:
                ${soFar.takeLast(280)}
                """.trimIndent()
            },
            onProgress = onProgress
        )

        val (extractedTitle, cleanBody) = extractTitleAndBody(rawBody, ideaPrompt)
        val category = inferCategory(ideaPrompt, extractedTitle)
        val iconKey = inferIconKey(ideaPrompt, extractedTitle)
        val features = buildFeatureList(includePayments, includeChatbot, language)
        val assembledHtml = assembleCompleteHtml(
            title = extractedTitle,
            bodyHtml = cleanBody,
            styleTheme = styleTheme,
            language = language
        )

        return GeneratedAppBlueprint(
            title = extractedTitle,
            tagline = ideaPrompt.trim().take(90),
            category = category,
            iconKey = iconKey,
            accentHex = styleTheme.accentHex,
            features = features,
            htmlCode = assembledHtml
        )
    }

    suspend fun refineAppFast(
        existingApp: GeneratedApp,
        modificationRequest: String,
        language: AppLanguage,
        onProgress: (percent: Int) -> Unit
    ): GeneratedAppBlueprint {
        val langHint = languageNameInstruction(language)
        val initialPrompt = """
            Update "${existingApp.title}" with: "$modificationRequest"
            Language: $langHint
            Current snippet:
            ${existingApp.htmlCode.take(1200)}

            Output ONLY an ultra-short HTML/JS patch (<section class="card ai-update">...</section><script>...</script>) under 380 tokens. No explanations, no markdown fences.
        """.trimIndent()

        onProgress(20)
        val patch = runWithSilentRetryAndContinue(
            initialPrompt = initialPrompt,
            buildContinuePrompt = { soFar ->
                """
                Continue ONLY the remaining HTML/JS patch from exact end. No markdown fences:
                ${soFar.takeLast(260)}
                """.trimIndent()
            },
            onProgress = onProgress
        )

        val mergedHtml = injectPatchIntoHtml(existingApp.htmlCode, patch)
        return GeneratedAppBlueprint(
            title = existingApp.title,
            tagline = existingApp.tagline,
            category = existingApp.category,
            iconKey = existingApp.iconKey,
            accentHex = existingApp.accentHex,
            features = (existingApp.features + modificationRequest.take(48)).distinct().take(6),
            htmlCode = mergedHtml
        )
    }

    private fun extractTitleAndBody(raw: String, fallbackIdea: String): Pair<String, String> {
        val lines = raw.trim().lines()
        val firstLine = lines.firstOrNull()?.trim().orEmpty()
        var title = ""
        var body = raw.trim()

        if (firstLine.startsWith("TITLE:", ignoreCase = true)) {
            title = firstLine.substringAfter(":").trim().take(50)
            body = lines.drop(1).joinToString("\n").trim()
        }
        if (title.isBlank()) {
            val hMatch = Regex("<h[12][^>]*>(.*?)</h[12]>", RegexOption.IGNORE_CASE).find(body)
            title = hMatch?.groupValues?.getOrNull(1)
                ?.replace(Regex("<[^>]+>"), "")
                ?.trim()
                ?.take(50)
                .orEmpty()
        }
        if (title.isBlank()) {
            title = fallbackIdea.trim()
                .split(Regex("\\s+"))
                .take(4)
                .joinToString(" ")
                .take(45)
                .ifBlank { "Smart App" }
        }
        return title to body
    }

    private fun inferCategory(idea: String, title: String): String {
        val text = "$idea $title".lowercase()
        return when {
            listOf("quiz", "game", "trivia", "puzzle").any { it in text } -> "Games"
            listOf("pay", "shop", "store", "pizza", "coffee", "price", "budget", "invoice", "money", "expense").any { it in text } -> "Finance"
            listOf("gym", "fitness", "water", "health", "workout", "diet").any { it in text } -> "Health"
            listOf("study", "school", "course", "book", "learn").any { it in text } -> "Education"
            listOf("timer", "todo", "task", "booking", "barber", "calendar", "habit").any { it in text } -> "Productivity"
            else -> "Tools"
        }
    }

    private fun inferIconKey(idea: String, title: String): String {
        val text = "$idea $title".lowercase()
        return when {
            listOf("timer", "pomodoro").any { it in text } -> "timer"
            listOf("pay", "shop", "store", "budget", "money", "expense").any { it in text } -> "wallet"
            listOf("todo", "task", "checklist").any { it in text } -> "checklist"
            listOf("quiz", "game").any { it in text } -> "quiz"
            listOf("gym", "fitness", "water").any { it in text } -> "fitness"
            listOf("book", "school", "study").any { it in text } -> "book"
            listOf("calc", "calculator").any { it in text } -> "calculate"
            listOf("booking", "barber", "calendar").any { it in text } -> "calendar"
            else -> "sparkles"
        }
    }

    private fun buildFeatureList(
        includePayments: Boolean,
        includeChatbot: Boolean,
        language: AppLanguage
    ): List<String> {
        val list = mutableListOf<String>()
        if (includePayments) {
            list += when (language) {
                AppLanguage.AR -> "دفع Stripe و PayPal"
                AppLanguage.FR -> "Paiement Stripe & PayPal"
                else -> "Stripe & PayPal Checkout"
            }
        }
        if (includeChatbot) {
            list += when (language) {
                AppLanguage.AR -> "دردشة عملاء ذكية"
                AppLanguage.FR -> "Chatbot client 24/7"
                else -> "24/7 AI Customer Chat"
            }
        }
        list += when (language) {
            AppLanguage.AR -> "رابط مباشر و QR"
            AppLanguage.FR -> "Lien direct & QR"
            else -> "Live Link & QR Ready"
        }
        return list
    }

    private fun languageNameInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> "Arabic (dir=\"rtl\" lang=\"ar\")"
        AppLanguage.FR -> "French (dir=\"ltr\" lang=\"fr\")"
        AppLanguage.ES -> "Spanish (dir=\"ltr\" lang=\"es\")"
        AppLanguage.DE -> "German (dir=\"ltr\" lang=\"de\")"
        AppLanguage.TR -> "Turkish (dir=\"ltr\" lang=\"tr\")"
        AppLanguage.HI -> "Hindi (dir=\"ltr\" lang=\"hi\")"
        AppLanguage.EN -> "English (dir=\"ltr\" lang=\"en\")"
    }

    private fun stripCodeFences(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            val firstNewline = s.indexOf('\n')
            s = if (firstNewline >= 0) s.substring(firstNewline + 1) else s.removePrefix("```")
        }
        if (s.endsWith("```")) {
            s = s.removeSuffix("```")
        }
        return s.trim()
    }

    private fun mergeOverlap(existing: String, addition: String): String {
        if (existing.isBlank()) return addition.trim()
        if (addition.isBlank()) return existing.trim()
        val maxCheck = minOf(120, existing.length, addition.length)
        for (len in maxCheck downTo 12) {
            if (existing.endsWith(addition.substring(0, len))) {
                return existing + addition.substring(len)
            }
        }
        return existing + "\n" + addition
    }

    private fun assembleCompleteHtml(
        title: String,
        bodyHtml: String,
        styleTheme: AppStyleTheme,
        language: AppLanguage
    ): String {
        val dir = if (language.isRtl) "rtl" else "ltr"
        val safeTitle = title.replace("<", "").replace(">", "")
        var bodyContent = bodyHtml.trim()
        val openScripts = Regex("<script\\b", RegexOption.IGNORE_CASE).findAll(bodyContent).count()
        val closeScripts = Regex("</script>", RegexOption.IGNORE_CASE).findAll(bodyContent).count()
        if (openScripts > closeScripts) {
            bodyContent += "\n</script>"
        }

        return """
            <!DOCTYPE html>
            <html lang="${language.code}" dir="$dir">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <title>$safeTitle</title>
              <style>
                * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
                body { margin: 0; padding: 14px; line-height: 1.45; }
                .app, main { max-width: 540px; margin: 0 auto 32px; display: flex; flex-direction: column; gap: 12px; }
                .card, section { border-radius: 16px; padding: 14px; }
                button, .btn { cursor: pointer; border-radius: 12px; padding: 10px 14px; font-weight: 700; border: none; min-height: 44px; }
                input, select, textarea { width: 100%; padding: 10px; border-radius: 10px; border: 1px solid #D8CCF8; font-size: 14px; margin-top: 4px; }
                ${styleTheme.themeCss}
              </style>
            </head>
            <body>
              $bodyContent
            </body>
            </html>
        """.trimIndent()
    }

    private fun injectPatchIntoHtml(existingHtml: String, patch: String): String {
        val bodyCloseIdx = existingHtml.lastIndexOf("</body>", ignoreCase = true)
        return if (bodyCloseIdx >= 0) {
            existingHtml.substring(0, bodyCloseIdx) +
                "\n<!-- AI Update -->\n" +
                patch +
                "\n" +
                existingHtml.substring(bodyCloseIdx)
        } else {
            existingHtml + "\n" + patch
        }
    }

    companion object {
        fun toFriendlyErrorMessage(error: Throwable, fallbackMsg: String): String {
            val raw = error.localizedMessage.orEmpty()
            val lowered = raw.lowercase()
            return if (
                error is ResponseStoppedException ||
                error is TimeoutCancellationException ||
                "content generation stopped" in lowered ||
                "max_tokens" in lowered ||
                "responsestopped" in lowered
            ) {
                fallbackMsg
            } else {
                raw.ifBlank { fallbackMsg }
            }
        }
    }
}
