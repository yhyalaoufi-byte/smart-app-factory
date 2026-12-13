package com.example.data

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.GlobalCurrency
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val GROWTH_MAX_OUTPUT_TOKENS = 700

data class MoneyMakerSuggestion(
    val title: String,
    val niche: String,
    val revenuePlan: String,
    val prompt: String
)

data class GoogleSeoResult(
    val seoTitle: String,
    val metaDescription: String,
    val keywords: String
)

data class AdsPackResult(
    val tiktokHook: String,
    val tiktokScript: String,
    val facebookHeadline: String,
    val facebookAdCopy: String
)

data class BlogPostIdea(
    val title: String,
    val keyword: String,
    val summary: String
)

data class ViralSocialPostResult(
    val tiktokHook: String,
    val tiktokCaption: String,
    val instagramCaption: String,
    val hashtags: String
)

data class PlayStoreListingResult(
    val title: String,
    val shortDescription: String,
    val fullDescription: String,
    val keywords: String,
    val screenshotsPlan: String
)

data class AppStoreListingResult(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val description: String
)

data class SeoTitlesResult(
    val seoTitles: List<String>,
    val metaDescription: String,
    val keywords: String
)

class UsGrowthAiService {

    private fun languageName(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> "Arabic"
        AppLanguage.EN -> "English"
        AppLanguage.FR -> "French"
        AppLanguage.ES -> "Spanish"
        AppLanguage.DE -> "German"
        AppLanguage.TR -> "Turkish"
        AppLanguage.HI -> "Hindi"
    }

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = GROWTH_MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private suspend fun runGrowthJson(schema: Schema, prompt: String): String {
        val primary = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)
        val fallback = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)

        suspend fun collectText(model: GenerativeModel, timeoutMs: Long): String {
            return withTimeout(timeoutMs) {
                val buf = StringBuilder()
                try {
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    buf.toString()
                } catch (stopped: ResponseStoppedException) {
                    val extra = stopped.response.text
                    if (!extra.isNullOrEmpty() && !buf.endsWith(extra)) {
                        buf.append(extra)
                    }
                    if (buf.isNotBlank()) buf.toString() else throw stopped
                }
            }
        }

        var lastErr: Exception? = null
        for (attempt in 1..3) {
            currentCoroutineContext().ensureActive()
            try {
                return collectText(if (attempt == 2) fallback else primary, 20_000L)
            } catch (e: TimeoutCancellationException) {
                lastErr = e
                currentCoroutineContext().ensureActive()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isTransient = e is RequestTimeoutException ||
                    e is QuotaExceededException ||
                    e is ResponseStoppedException ||
                    (e is ServerException && e.message.orEmpty().lowercase().let {
                        "429" in it || "503" in it || "504" in it || "overloaded" in it || "quota" in it
                    })
                if (!isTransient) throw e
                lastErr = e
            }
            if (attempt < 3) delay(1_200L)
        }
        throw (lastErr ?: IllegalStateException("AI request failed"))
    }

    suspend fun suggestMoneyMakerIdea(
        language: AppLanguage,
        currency: GlobalCurrency = GlobalCurrency.USD
    ): MoneyMakerSuggestion {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short app name (2-4 words)"),
                "niche" to Schema.string(description = "Short market niche"),
                "revenuePlan" to Schema.string(description = "1 short sentence explaining monthly earnings in ${currency.label}"),
                "prompt" to Schema.string(description = "Concise 2-sentence app builder prompt with ${currency.label} pricing")
            )
        )
        val prompt = """
            Suggest one profitable local/micro-SaaS app idea priced in ${currency.label}.
            Respond concisely in ${languageName(language)} (keep every field brief, total output under 400 tokens).
        """.trimIndent()

        val raw = runGrowthJson(schema, prompt)
        val json = JSONObject(raw)
        return MoneyMakerSuggestion(
            title = json.optString("title", "Global Local Service Pro"),
            niche = json.optString("niche", "Local & Global Services"),
            revenuePlan = json.optString("revenuePlan", "Charge ${currency.symbol}49/mo per local business or ${currency.symbol}15 per booking."),
            prompt = json.optString("prompt", "Build a mobile quote & booking app with ${currency.label} pricing, Stripe/PayPal checkout, and 24/7 AI Customer Chatbot.")
        )
    }

    suspend fun generateGoogleUsaSeo(
        appName: String,
        appDescription: String,
        language: AppLanguage
    ): GoogleSeoResult {
        val schema = Schema.obj(
            properties = mapOf(
                "seoTitle" to Schema.string(description = "SEO title under 60 chars"),
                "metaDescription" to Schema.string(description = "Meta description under 150 chars"),
                "keywords" to Schema.string(description = "6 comma-separated search keywords")
            )
        )
        val prompt = """
            Generate concise Google SEO metadata for:
            App: "$appName"
            Details: "${appDescription.take(240)}"
            Language: ${languageName(language)}. Keep total output under 300 tokens.
        """.trimIndent()

        val raw = runGrowthJson(schema, prompt)
        val json = JSONObject(raw)
        return GoogleSeoResult(
            seoTitle = json.optString("seoTitle", appName),
            metaDescription = json.optString("metaDescription", appDescription.take(150)),
            keywords = json.optString("keywords", "small business app, online booking")
        )
    }

    suspend fun generateAdsPack(
        appName: String,
        appDescription: String,
        language: AppLanguage
    ): AdsPackResult {
        val schema = Schema.obj(
            properties = mapOf(
                "tiktokHook" to Schema.string(description = "1 punchy 3-second hook"),
                "tiktokScript" to Schema.string(description = "Short 3-line TikTok Ad script"),
                "facebookHeadline" to Schema.string(description = "Short Facebook Ad headline"),
                "facebookAdCopy" to Schema.string(description = "2-sentence Facebook Ad text + CTA")
            )
        )
        val prompt = """
            Write short TikTok + Facebook ad copy for "$appName" (${appDescription.take(200)}).
            Language: ${languageName(language)}. Keep every field short (under 350 tokens total).
        """.trimIndent()

        val raw = runGrowthJson(schema, prompt)
        val json = JSONObject(raw)
        return AdsPackResult(
            tiktokHook = json.optString("tiktokHook", ""),
            tiktokScript = json.optString("tiktokScript", ""),
            facebookHeadline = json.optString("facebookHeadline", ""),
            facebookAdCopy = json.optString("facebookAdCopy", "")
        )
    }

    suspend fun generateTenBlogPosts(
        appName: String,
        appDescription: String,
        language: AppLanguage
    ): List<BlogPostIdea> {
        val schema = Schema.obj(
            properties = mapOf(
                "posts" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Short blog title (5-8 words)"),
                            "keyword" to Schema.string(description = "2-3 word keyword"),
                            "summary" to Schema.string(description = "1 concise sentence (max 12 words)")
                        )
                    ),
                    description = "10 ultra-concise SEO blog post ideas"
                )
            )
        )
        val prompt = """
            List 10 ultra-concise SEO blog post ideas for "$appName" (${appDescription.take(160)}).
            Language: ${languageName(language)}. Keep each item very brief (1 short sentence summary) so all 10 fit under 550 tokens.
        """.trimIndent()

        val raw = runGrowthJson(schema, prompt)
        val json = JSONObject(raw)
        val arr = json.optJSONArray("posts") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            BlogPostIdea(
                title = obj.optString("title", "Post ${idx + 1}"),
                keyword = obj.optString("keyword", ""),
                summary = obj.optString("summary", "")
            )
        }
    }

    suspend fun generateViralSocialPost(
        appName: String,
        appUrl: String,
        language: AppLanguage
    ): ViralSocialPostResult {
        val schema = Schema.obj(
            properties = mapOf(
                "tiktokHook" to Schema.string(description = "3-second viral TikTok hook"),
                "tiktokCaption" to Schema.string(description = "Short punchy TikTok caption with CTA"),
                "instagramCaption" to Schema.string(description = "Engaging Instagram Reel caption"),
                "hashtags" to Schema.string(description = "6 viral hashtags")
            )
        )
        val prompt = """
            Write a viral TikTok + Instagram promotional post for "$appName" ($appUrl).
            Language: ${languageName(language)}. Keep concise (under 350 tokens).
        """.trimIndent()

        val json = JSONObject(runGrowthJson(schema, prompt))
        return ViralSocialPostResult(
            tiktokHook = json.optString("tiktokHook", ""),
            tiktokCaption = json.optString("tiktokCaption", ""),
            instagramCaption = json.optString("instagramCaption", ""),
            hashtags = json.optString("hashtags", "#AppBuilder #AI #NoCode")
        )
    }

    suspend fun generatePlayStoreListing(
        appName: String,
        appSummary: String,
        language: AppLanguage
    ): PlayStoreListingResult {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Play Store Title <= 30 chars"),
                "shortDescription" to Schema.string(description = "Short description <= 80 chars"),
                "fullDescription" to Schema.string(description = "Concise 2-paragraph store description + bullets"),
                "keywords" to Schema.string(description = "8 ASO search keywords"),
                "screenshotsPlan" to Schema.string(description = "4 concise screenshot captions")
            )
        )
        val prompt = """
            Generate Google Play Store listing metadata for "$appName" (${appSummary.take(180)}).
            Language: ${languageName(language)}. Keep output concise under 450 tokens.
        """.trimIndent()

        val json = JSONObject(runGrowthJson(schema, prompt))
        return PlayStoreListingResult(
            title = json.optString("title", appName.take(30)),
            shortDescription = json.optString("shortDescription", appSummary.take(80)),
            fullDescription = json.optString("fullDescription", appSummary),
            keywords = json.optString("keywords", "app builder, ai apps, free app"),
            screenshotsPlan = json.optString("screenshotsPlan", "1. Build in seconds\n2. Live link & QR\n3. Offline PWA\n4. 100% Free")
        )
    }

    suspend fun generateAppStoreListing(
        appName: String,
        appSummary: String,
        language: AppLanguage
    ): AppStoreListingResult {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "iPhone App Store Title <= 30 chars"),
                "subtitle" to Schema.string(description = "App Store Subtitle <= 30 chars"),
                "keywords" to Schema.string(description = "Comma-separated keywords <= 100 chars"),
                "description" to Schema.string(description = "Concise 2-paragraph iOS App Store description")
            )
        )
        val prompt = """
            Generate Apple App Store (iPhone) metadata for "$appName" (${appSummary.take(180)}).
            Language: ${languageName(language)}. Keep total under 400 tokens.
        """.trimIndent()

        val json = JSONObject(runGrowthJson(schema, prompt))
        return AppStoreListingResult(
            title = json.optString("title", appName.take(30)),
            subtitle = json.optString("subtitle", "AI App Builder Free".take(30)),
            keywords = json.optString("keywords", "ai,app,builder,store,free,link,qr"),
            description = json.optString("description", appSummary)
        )
    }

    suspend fun generateSeoTitlesPack(
        appName: String,
        appSummary: String,
        language: AppLanguage
    ): SeoTitlesResult {
        val schema = Schema.obj(
            properties = mapOf(
                "seoTitles" to Schema.array(
                    items = Schema.string(),
                    description = "4 high-CTR Google SEO title tags (each <= 60 chars)"
                ),
                "metaDescription" to Schema.string(description = "Google meta description <= 155 chars"),
                "keywords" to Schema.string(description = "8 high-intent search keywords")
            )
        )
        val prompt = """
            Generate 4 Google SEO titles + meta description for "$appName" (${appSummary.take(180)}).
            Language: ${languageName(language)}. Keep total under 350 tokens.
        """.trimIndent()

        val json = JSONObject(runGrowthJson(schema, prompt))
        val arr = json.optJSONArray("seoTitles")
        val titles = if (arr != null) {
            (0 until arr.length()).mapNotNull { arr.optString(it)?.takeIf { s -> s.isNotBlank() } }
        } else {
            emptyList()
        }
        return SeoTitlesResult(
            seoTitles = titles.ifEmpty { listOf(appName) },
            metaDescription = json.optString("metaDescription", appSummary.take(155)),
            keywords = json.optString("keywords", "ai app factory, free app builder")
        )
    }
}
