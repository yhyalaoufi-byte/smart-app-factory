package com.example.ui.i18n

import android.content.Context
import java.util.Currency
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val shortCode: String,
    val displayName: String,
    val isRtl: Boolean
) {
    EN("en", "EN", "English", false),
    AR("ar", "AR", "العربية", true),
    FR("fr", "FR", "Français", false),
    ES("es", "ES", "Español", false),
    DE("de", "DE", "Deutsch", false),
    TR("tr", "TR", "Türkçe", false),
    HI("hi", "HI", "हिन्दी", false);

    companion object {
        fun fromCode(code: String?): AppLanguage? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }

        fun detectSystemLanguage(): AppLanguage = try {
            val locale = Locale.getDefault()
            when (locale.language.lowercase(Locale.ROOT)) {
                "ar" -> AR
                "fr" -> FR
                "es" -> ES
                "de" -> DE
                "tr" -> TR
                "hi" -> HI
                else -> EN
            }
        } catch (_: Throwable) {
            EN
        }
    }
}

enum class GlobalCurrency(
    val code: String,
    val symbol: String,
    val label: String
) {
    USD("USD", "$", "USD ($)"),
    EUR("EUR", "€", "EUR (€)"),
    DZD("DZD", "DA", "DZD (DA)"),
    GBP("GBP", "£", "GBP (£)"),
    TRY("TRY", "₺", "TRY (₺)"),
    INR("INR", "₹", "INR (₹)"),
    SAR("SAR", "SAR", "SAR"),
    AED("AED", "AED", "AED"),
    CAD("CAD", "CA$", "CAD (CA$)"),
    AUD("AUD", "A$", "AUD (A$)");

    companion object {
        const val AUTO_CODE = "AUTO"

        fun fromCode(code: String?): GlobalCurrency? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }

        fun detectSystemCurrency(): GlobalCurrency = try {
            val locale = Locale.getDefault()
            val country = locale.country.uppercase(Locale.ROOT)
            val byCountry = when (country) {
                "DZ" -> DZD
                "US" -> USD
                "CA" -> CAD
                "AU" -> AUD
                "GB", "UK" -> GBP
                "TR" -> TRY
                "IN" -> INR
                "SA" -> SAR
                "AE" -> AED
                "FR", "DE", "ES", "IT", "NL", "BE", "PT", "AT", "IE", "FI", "GR" -> EUR
                else -> null
            }
            if (byCountry != null) {
                byCountry
            } else {
                val isoCode = Currency.getInstance(locale).currencyCode
                fromCode(isoCode) ?: USD
            }
        } catch (_: Throwable) {
            USD
        }
    }
}

enum class AppThemeMode(val code: String) {
    ORIGINAL("original"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: ORIGINAL
    }
}

object AppPreferences {
    private const val PREFS_NAME = "app_factory_prefs"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_CURRENCY = "app_currency"
    private const val KEY_THEME_MODE = "app_theme_mode"

    fun getLanguage(context: Context): AppLanguage = try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE, null)
        fromCodeSafe(saved) ?: AppLanguage.detectSystemLanguage()
    } catch (_: Throwable) {
        AppLanguage.EN
    }

    private fun fromCodeSafe(saved: String?): AppLanguage? = try {
        AppLanguage.fromCode(saved)
    } catch (_: Throwable) {
        null
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE, language.code)
                .apply()
        } catch (_: Throwable) {
        }
    }

    /** Returns saved currency code or GlobalCurrency.AUTO_CODE when auto-detect is active. */
    fun getCurrencySetting(context: Context): String = try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(KEY_CURRENCY, GlobalCurrency.AUTO_CODE) ?: GlobalCurrency.AUTO_CODE
    } catch (_: Throwable) {
        GlobalCurrency.AUTO_CODE
    }

    fun getActiveCurrency(context: Context): GlobalCurrency = try {
        val setting = getCurrencySetting(context)
        if (setting == GlobalCurrency.AUTO_CODE) {
            GlobalCurrency.detectSystemCurrency()
        } else {
            GlobalCurrency.fromCode(setting) ?: GlobalCurrency.detectSystemCurrency()
        }
    } catch (_: Throwable) {
        GlobalCurrency.USD
    }

    fun setCurrencySetting(context: Context, code: String) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CURRENCY, code)
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun getThemeMode(context: Context): AppThemeMode = try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.ORIGINAL.code))
    } catch (_: Throwable) {
        AppThemeMode.ORIGINAL
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME_MODE, mode.code)
                .apply()
        } catch (_: Throwable) {
        }
    }
}

data class QuickIdeaItem(
    val label: String,
    val prompt: String
)

data class AppCopy(
    val brandTitle: String,
    val freeBadge: String,
    val authTitle: String,
    val authSubtitle: String,
    val authFeature1Title: String,
    val authFeature1Subtitle: String,
    val authFeature2Title: String,
    val authFeature2Subtitle: String,
    val authFeature3Title: String,
    val authFeature3Subtitle: String,
    val signInGoogle: String,
    val signOut: String,
    val navFactory: String,
    val navMyApps: String,
    val heroBadge: String,
    val heroHeadline: String,
    val heroSubtitle: String,
    val usTemplatesTitle: String,
    val usTemplatesSubtitle: String,
    val moneyMakerTitle: String,
    val moneyMakerSubtitle: String,
    val moneyMakerBtn: String,
    val promptCardTitle: String,
    val promptPlaceholder: String,
    val includeStripePaypalLabel: String,
    val includeChatbotLabel: String,
    val styleTitle: String,
    val buildButtonCta: String,
    val buildingCta: String,
    val buildingHelper: String,
    val wixToolsTitle: String,
    val wixStudioBtn: String,
    val wixVeloLabel: String,
    val aiSeoUsaBtn: String,
    val aiAdsBtn: String,
    val aiBlogBtn: String,
    val emailMarketingBtn: String,
    val quickIdeasTitle: String,
    val quickIdeas: List<QuickIdeaItem>,
    val recentAppsTitle: String,
    val viewAllApps: String,
    val searchAppsHint: String,
    val categoryAll: String,
    val categoryFavorites: String,
    val openLiveApp: String,
    val openInBrowser: String,
    val downloadAppHtml: String,
    val qrCodeLabel: String,
    val publishPlayStore: String,
    val shareAppLabel: String,
    val shareWhatsApp: String,
    val customSlugLabel: String,
    val saveSlugBtn: String,
    val exportHubTitle: String,
    val refineApp: String,
    val codeAndFeatures: String,
    val deleteApp: String,
    val privacyPolicy: String,
    val emptyAppsTitle: String,
    val emptyAppsSubtitle: String,
    val goToFactory: String,
    val liveTabLabel: String,
    val backLabel: String,
    val cancelLabel: String,
    val closeLabel: String,
    val copyCodeLabel: String,
    val copiedLabel: String,
    val settingsTitle: String,
    val settingsLanguageSection: String,
    val settingsThemeSection: String,
    val themeOriginalLabel: String,
    val themeLightLabel: String,
    val themeDarkLabel: String,
    val settingsPrivacySection: String,
    val clearMyChatBtn: String,
    val clearMyChatDone: String,
    val deleteMyDataBtn: String,
    val deleteMyDataConfirm: String,
    val settingsOwnerSection: String,
    val settingsAboutSection: String,
    val appVersionLabel: String,
    val contactLabel: String,
    val ownerAccessLabel: String,
    val adminPanelTitle: String,
    val setOwnerPasswordTitle: String,
    val ownerUnlockTitle: String,
    val enterOwnerPasswordHint: String,
    val confirmPasswordHint: String,
    val unlockBtn: String,
    val savePasswordBtn: String,
    val lockToViewerBtn: String,
    val ownerChatHistoryTitle: String,
    val clearLocalChatBtn: String,
    val wrongPasswordMsg: String,
    val passwordMismatchMsg: String,
    val passwordTooShortMsg: String,
    val privacyLocalBadge: String,
    val currencySectionTitle: String,
    val currencyAutoLabel: String,
    val privateSpaceBadge: String,
    val autoSavedLabel: String,
    val worldLinkLabel: String,
    val copyLinkLabel: String,
    val linkCopiedLabel: String,
    val browserLaunchNote: String,
    val creatingAppProgressPrefix: String,
    val errorFriendlyMsg: String,
    val loadingLabel: String,
    val publishSectionTitle: String,
    val publishSectionSubtitle: String,
    val publishNowBtn: String,
    val installAsAppBtn: String,
    val exportPwaBundleBtn: String,
    val shareToolsLabel: String,
    val viralPostBtn: String,
    val playStoreToolsLabel: String,
    val generatePlayListingBtn: String,
    val generateLegalPagesBtn: String,
    val generateGraphicsBtn: String,
    val appStoreToolsLabel: String,
    val generateAppStoreBtn: String,
    val seoAnalyticsLabel: String,
    val generateSeoTitlesBtn: String,
    val visitorsLabel: String,
    val appsCreatedLabel: String,
    val sharesCountLabel: String,
    val publicSocialProofFormat: String,
    val analyticsDashboardTitle: String,
    val totalVisitorsLabel: String,
    val totalUsersLabel: String,
    val totalAppsCreatedLabel: String,
    val todayLabel: String,
    val thisWeekChartLabel: String,
    val topCountriesLabel: String,
    val liveNowLabel: String,
    val onlineSuffix: String,
    val firebaseSyncedLabel: String,
    val localBackupLabel: String,
    val refreshStatsBtn: String,
    val secretTriggerHint: String
)

fun stringsFor(language: AppLanguage): AppCopy = when (language) {
    AppLanguage.AR -> AppCopy(
        brandTitle = "مصنع التطبيقات",
        freeBadge = "مجاني ١٠٠٪",
        authTitle = "مصنع التطبيقات الذكي",
        authSubtitle = "تطبيق عالمي بـ ٧ لغات، عملة تلقائية، مساحة سحابية خاصة لكل مستخدم، وروابط قابلة للمشاركة مجاناً.",
        authFeature1Title = "عالمي • ٧ لغات وعملة تلقائية",
        authFeature1Subtitle = "يعمل في أمريكا والجزائر وأوروبا والعالم العربي والعالم أجمع",
        authFeature2Title = "رابط appfactory.world + QR + متصفح",
        authFeature2Subtitle = "رابط https://appname.appfactory.world مع رمز QR وتنزيل ومشاركة",
        authFeature3Title = "سيرفر خاص لكل مستخدم وحفظ تلقائي",
        authFeature3Subtitle = "مساحة /users/{uid}/apps خاصة بك لا يمكن لأي زائر آخر رؤيتها",
        signInGoogle = "تسجيل الدخول عبر Google",
        signOut = "تسجيل الخروج",
        navFactory = "المصنع",
        navMyApps = "تطبيقاتي",
        heroBadge = "مجاني ١٠٠٪ • عالمي • خاص",
        heroHeadline = "اصنع تطبيقك القادم بالذكاء الاصطناعي",
        heroSubtitle = "٧ لغات، عملة تلقائية، Wix Studio، دفع إلكتروني، وسيرفر خاص لكل مستخدم",
        usTemplatesTitle = "قوالب أعمال عالمية وأمريكية",
        usTemplatesSubtitle = "اختر أي قالب لبناء تطبيق متكامل خلال ثوانٍ بعملتك المحلية",
        moneyMakerTitle = "أنشئ تطبيقاً يحقق دخلاً",
        moneyMakerSubtitle = "يقترح الذكاء الاصطناعي أفضل فكرة مربحة لسوقك العالمي والمحلي",
        moneyMakerBtn = "اقترح فكرة مربحة الآن",
        promptCardTitle = "فكرة تطبيقك",
        promptPlaceholder = "مثال: تطبيق طلبات وتوصيل مع عملتك المحلية، دفع إلكتروني ودردشة عملاء ٢٤/٧...",
        includeStripePaypalLabel = "Stripe + PayPal (Visa / Apple Pay)",
        includeChatbotLabel = "دردشة عملاء ذكية ٢٤/٧",
        styleTitle = "طابع الألوان للتطبيق المبني",
        buildButtonCta = "إنشاء التطبيق الآن",
        buildingCta = "جاري البناء...",
        buildingHelper = "جاري بناء التطبيق وحفظه تلقائياً في مساحتك الخاصة...",
        wixToolsTitle = "استوديو Wix وأدوات النمو العالمي",
        wixStudioBtn = "محرر Wix Studio + كود Velo",
        wixVeloLabel = "كود Wix Velo",
        aiSeoUsaBtn = "SEO لجوجل",
        aiAdsBtn = "إعلانات TikTok وFB",
        aiBlogBtn = "كاتب ١٠ مقالات SEO",
        emailMarketingBtn = "حملة بريد إلكتروني",
        quickIdeasTitle = "أفكار سريعة إضافية",
        quickIdeas = listOf(
            QuickIdeaItem("متتبع المصاريف", "تطبيق متتبع المصاريف الشهرية مع ميزانية وتصنيفات وشريط تقدم."),
            QuickIdeaItem("مؤقت بومودورو", "تطبيق مؤقت بومودورو للدراسة والتركيز (٢٥ دقيقة عمل و٥ راحة)."),
            QuickIdeaItem("تحدي أسئلة", "لعبة مسابقة ثقافية من ١٠ أسئلة مع نقاط ومؤقت وملخص."),
            QuickIdeaItem("متتبع شرب الماء", "تطبيق لمتابعة شرب الماء يومياً مع هدف ٨ أكواب.")
        ),
        recentAppsTitle = "آخر تطبيقاتك المبنية",
        viewAllApps = "كل تطبيقاتي",
        searchAppsHint = "ابحث في تطبيقاتك المبنية...",
        categoryAll = "الكل",
        categoryFavorites = "المفضلة",
        openLiveApp = "تشغيل التطبيق",
        openInBrowser = "فتح في المتصفح",
        downloadAppHtml = "تنزيل التطبيق (.html)",
        qrCodeLabel = "رمز QR",
        publishPlayStore = "نشر على Play Store",
        shareAppLabel = "مشاركة",
        shareWhatsApp = "واتساب",
        customSlugLabel = "رابط التطبيق المخصص (Subdomain)",
        saveSlugBtn = "حفظ الرابط",
        exportHubTitle = "الرابط، QR، التنزيل والمشاركة",
        refineApp = "تعديل بالذكاء الاصطناعي",
        codeAndFeatures = "الميزات والتصدير",
        deleteApp = "حذف التطبيق",
        privacyPolicy = "سياسة الخصوصية",
        emptyAppsTitle = "مساحتك الخاصة بانتظار إبداعك",
        emptyAppsSubtitle = "اختر قالباً أو اكتب فكرتك وسنحفظ التطبيق تلقائياً في مساحتك!",
        goToFactory = "اذهب إلى المصنع",
        liveTabLabel = "تشغيل حي",
        backLabel = "العودة",
        cancelLabel = "إلغاء",
        closeLabel = "إغلاق",
        copyCodeLabel = "نسخ",
        copiedLabel = "تم النسخ!",
        settingsTitle = "الإعدادات",
        settingsLanguageSection = "اللغة (اكتشاف تلقائي)",
        settingsThemeSection = "المظهر والألوان",
        themeOriginalLabel = "الألوان الأصلية (بنفسجي وبرتقالي)",
        themeLightLabel = "فاتح",
        themeDarkLabel = "داكن",
        settingsPrivacySection = "الخصوصية ١٠٠٪",
        clearMyChatBtn = "مسح محادثتي",
        clearMyChatDone = "تم مسح محادثتك وتجديد جلسة الزائر.",
        deleteMyDataBtn = "حذف جميع بياناتي",
        deleteMyDataConfirm = "هل تريد حذف السجل المحلي وكل التطبيقات المحفوظة نهائياً؟",
        settingsOwnerSection = "للمالك فقط (Owner Only)",
        settingsAboutSection = "حول التطبيق",
        appVersionLabel = "إصدار التطبيق",
        contactLabel = "تواصل معنا",
        ownerAccessLabel = "التحقق من المالك",
        adminPanelTitle = "لوحة المالك",
        setOwnerPasswordTitle = "تعيين كلمة مرور المالك",
        ownerUnlockTitle = "أدخل كلمة مرور المالك",
        enterOwnerPasswordHint = "كلمة مرور المالك",
        confirmPasswordHint = "تأكيد كلمة المرور",
        unlockBtn = "فتح",
        savePasswordBtn = "حفظ كلمة المرور",
        lockToViewerBtn = "قفل (وضع الزائر • محادثة فارغة)",
        ownerChatHistoryTitle = "سجل المالك المحلي (ownerId فقط)",
        clearLocalChatBtn = "مسح سجل المالك المحلي",
        wrongPasswordMsg = "كلمة المرور غير صحيحة.",
        passwordMismatchMsg = "كلمتا المرور غير متطابقتين.",
        passwordTooShortMsg = "كلمة المرور يجب أن تكون ٤ أحرف على الأقل.",
        privacyLocalBadge = "عزل خاص ١٠٠٪",
        currencySectionTitle = "العملة (اكتشاف تلقائي)",
        currencyAutoLabel = "تلقائي",
        privateSpaceBadge = "سيرفر خاص",
        autoSavedLabel = "حفظ تلقائي فعّال",
        worldLinkLabel = "رابط التطبيق العالمي",
        copyLinkLabel = "نسخ الرابط",
        linkCopiedLabel = "تم نسخ الرابط!",
        browserLaunchNote = "يفتح المتصفح ملف HTML5 المستقل لتطبيقك فوراً ويعمل دون انقطاع.",
        creatingAppProgressPrefix = "جاري إنشاء تطبيقك...",
        errorFriendlyMsg = "تعذر إكمال الإنشاء الآن. يرجى المحاولة مرة أخرى بعد قليل.",
        loadingLabel = "جاري التحميل...",
        publishSectionTitle = "انشر تطبيقك 🚀",
        publishSectionSubtitle = "انشر للعالم عبر رابط مباشر، رمز QR، PWA، WhatsApp وGoogle Play وApp Store",
        publishNowBtn = "انشر الآن",
        installAsAppBtn = "تثبيت كتطبيق (PWA)",
        exportPwaBundleBtn = "تصدير ملفات PWA والأيقونات",
        shareToolsLabel = "المشاركة السريعة والانتشار",
        viralPostBtn = "بوست فيروسي لـ TikTok و Instagram",
        playStoreToolsLabel = "أدوات Google Play",
        generatePlayListingBtn = "توليد وصف Play Store",
        generateLegalPagesBtn = "توليد الخصوصية والشروط (HTML)",
        generateGraphicsBtn = "أيقونة 512x512 + بانر المتجر",
        appStoreToolsLabel = "أدوات App Store (iPhone)",
        generateAppStoreBtn = "توليد وصف App Store",
        seoAnalyticsLabel = "SEO والإحصائيات",
        generateSeoTitlesBtn = "عناوين SEO لجوجل",
        visitorsLabel = "الزيارات",
        appsCreatedLabel = "التطبيقات",
        sharesCountLabel = "المشاركات",
        publicSocialProofFormat = "🔥 %s شخصاً بنوا تطبيقاتهم هنا بالفعل",
        analyticsDashboardTitle = "لوحة إحصائيات المالك",
        totalVisitorsLabel = "إجمالي الزيارات",
        totalUsersLabel = "إجمالي المستخدمين",
        totalAppsCreatedLabel = "التطبيقات المنشأة",
        todayLabel = "زوار اليوم",
        thisWeekChartLabel = "هذا الأسبوع (آخر ٧ أيام)",
        topCountriesLabel = "أكثر الدول زيارة",
        liveNowLabel = "متصل الآن",
        onlineSuffix = "نشط الآن",
        firebaseSyncedLabel = "متزامن مع Firebase",
        localBackupLabel = "نسخ محلي احتياطي",
        refreshStatsBtn = "تحديث الإحصائيات",
        secretTriggerHint = "تم الفتح عبر الشعار (٥ نقرات) أو ?admin=true"
    )

    AppLanguage.EN -> AppCopy(
        brandTitle = "Smart App Factory",
        freeBadge = "100% FREE",
        authTitle = "Smart App Factory",
        authSubtitle = "Global AI app builder with 7 auto-detected languages, auto currency, private cloud space per user, and shareable links — 100% free.",
        authFeature1Title = "Global • 7 Languages & Auto Currency",
        authFeature1Subtitle = "Works in USA, Algeria, Europe, Arab world, and everywhere",
        authFeature2Title = "Live Links, QR & Browser Launch",
        authFeature2Subtitle = "https://appname.appfactory.world + QR Code + Download + Share",
        authFeature3Title = "Private Cloud Server & Auto-Save",
        authFeature3Subtitle = "Isolated /users/{uid}/apps space — zero data mixing across users",
        signInGoogle = "Continue with Google",
        signOut = "Sign Out",
        navFactory = "Studio",
        navMyApps = "My Apps",
        heroBadge = "100% FREE • Global • Private",
        heroHeadline = "Build Your Next App With AI",
        heroSubtitle = "7 languages, auto currency, Wix Studio, payments & your own private space",
        usTemplatesTitle = "Global Business Templates",
        usTemplatesSubtitle = "Tap any high-demand template to build in your language & currency",
        moneyMakerTitle = "Create App That Makes Money",
        moneyMakerSubtitle = "AI picks a proven monetizable app idea for your market",
        moneyMakerBtn = "Suggest Profitable Idea",
        promptCardTitle = "Your App Idea",
        promptPlaceholder = "e.g., Local delivery & booking app in your currency with Stripe/PayPal and 24/7 chatbot...",
        includeStripePaypalLabel = "Stripe + PayPal (Visa / Apple Pay)",
        includeChatbotLabel = "24/7 AI Customer Chatbot",
        styleTitle = "App Color Theme",
        buildButtonCta = "Create App",
        buildingCta = "Building...",
        buildingHelper = "AI is building your app and auto-saving to your private space...",
        wixToolsTitle = "Wix Studio & Global Growth Suite",
        wixStudioBtn = "Wix Studio + Velo Code",
        wixVeloLabel = "Wix Velo Code",
        aiSeoUsaBtn = "AI Google SEO",
        aiAdsBtn = "AI TikTok & FB Ads",
        aiBlogBtn = "AI 10 Blog Posts",
        emailMarketingBtn = "Email Marketing",
        quickIdeasTitle = "More Quick Ideas",
        quickIdeas = listOf(
            QuickIdeaItem("Expense Tracker", "Monthly expense tracker with budget limit, categories, and progress bar."),
            QuickIdeaItem("Pomodoro Timer", "Focus Pomodoro timer (25 min work, 5 min break) with daily stats."),
            QuickIdeaItem("Trivia Quiz", "10-question interactive trivia quiz with score, timer, and summary."),
            QuickIdeaItem("Water Tracker", "Daily water intake tracker with 8-cup target and quick-add buttons.")
        ),
        recentAppsTitle = "Recently Built Apps",
        viewAllApps = "All My Apps",
        searchAppsHint = "Search your built apps...",
        categoryAll = "All",
        categoryFavorites = "Favorites",
        openLiveApp = "Open Live App",
        openInBrowser = "Open in Browser",
        downloadAppHtml = "Download App (.html)",
        qrCodeLabel = "QR Code",
        publishPlayStore = "Publish to Play Store",
        shareAppLabel = "Share",
        shareWhatsApp = "WhatsApp",
        customSlugLabel = "Custom App Link (Subdomain)",
        saveSlugBtn = "Save Link",
        exportHubTitle = "Live Link, QR, Download & Share",
        refineApp = "AI Iterate",
        codeAndFeatures = "Export & Code",
        deleteApp = "Delete App",
        privacyPolicy = "Privacy Policy",
        emptyAppsTitle = "Your Private App Space Awaits",
        emptyAppsSubtitle = "Pick a template or write your idea — everything auto-saves to your private server!",
        goToFactory = "Go to Studio",
        liveTabLabel = "Live App",
        backLabel = "Back",
        cancelLabel = "Cancel",
        closeLabel = "Close",
        copyCodeLabel = "Copy",
        copiedLabel = "Copied!",
        settingsTitle = "Settings",
        settingsLanguageSection = "Language (Auto-Detect)",
        settingsThemeSection = "Theme",
        themeOriginalLabel = "Original Colors (Purple & Orange)",
        themeLightLabel = "Light",
        themeDarkLabel = "Dark",
        settingsPrivacySection = "Privacy (100% Private)",
        clearMyChatBtn = "Clear My Chat",
        clearMyChatDone = "Your chat session has been cleared with a fresh visitor ID.",
        deleteMyDataBtn = "Delete My Data",
        deleteMyDataConfirm = "Permanently delete your local history and all saved apps?",
        settingsOwnerSection = "Owner Only",
        settingsAboutSection = "About",
        appVersionLabel = "App Version",
        contactLabel = "Contact Support",
        ownerAccessLabel = "Owner Verification",
        adminPanelTitle = "Admin Panel",
        setOwnerPasswordTitle = "Set Owner Password",
        ownerUnlockTitle = "Enter Owner Password",
        enterOwnerPasswordHint = "Owner password",
        confirmPasswordHint = "Confirm password",
        unlockBtn = "Unlock",
        savePasswordBtn = "Save Password",
        lockToViewerBtn = "Lock to Viewer Mode (Empty Chat)",
        ownerChatHistoryTitle = "Local Owner History (ownerId only)",
        clearLocalChatBtn = "Clear Local Owner History",
        wrongPasswordMsg = "Incorrect password.",
        passwordMismatchMsg = "Passwords do not match.",
        passwordTooShortMsg = "Password must be at least 4 characters.",
        privacyLocalBadge = "100% Private",
        currencySectionTitle = "Currency (Auto-Detect)",
        currencyAutoLabel = "Auto",
        privateSpaceBadge = "Private Server",
        autoSavedLabel = "Auto-Save ON",
        worldLinkLabel = "Global App Link",
        copyLinkLabel = "Copy Link",
        linkCopiedLabel = "Link copied!",
        browserLaunchNote = "Browser opens your standalone HTML5 app instantly and works offline forever.",
        creatingAppProgressPrefix = "Creating your app...",
        errorFriendlyMsg = "Could not finish right now. Please try creating your app again in a moment.",
        loadingLabel = "Loading...",
        publishSectionTitle = "Publish Your App 🚀",
        publishSectionSubtitle = "Publish globally with Live Link, QR, offline PWA install, Social Share, Google Play & App Store",
        publishNowBtn = "Publish Now",
        installAsAppBtn = "Install as App",
        exportPwaBundleBtn = "Export PWA Manifest & Icons",
        shareToolsLabel = "1-Click Social Share & Viral AI",
        viralPostBtn = "AI Viral TikTok & IG Post",
        playStoreToolsLabel = "Google Play Store Tools",
        generatePlayListingBtn = "Generate Play Store Listing",
        generateLegalPagesBtn = "Export Privacy Policy & Terms",
        generateGraphicsBtn = "Generate 512 Icon & Banner",
        appStoreToolsLabel = "App Store (iPhone) Tools",
        generateAppStoreBtn = "Generate App Store Listing",
        seoAnalyticsLabel = "SEO & Analytics",
        generateSeoTitlesBtn = "Generate Google SEO Titles",
        visitorsLabel = "Visitors",
        appsCreatedLabel = "Apps Built",
        sharesCountLabel = "Shares",
        publicSocialProofFormat = "🔥 %s people already built apps here",
        analyticsDashboardTitle = "Admin Analytics Dashboard",
        totalVisitorsLabel = "TOTAL VISITORS",
        totalUsersLabel = "TOTAL USERS",
        totalAppsCreatedLabel = "TOTAL APPS CREATED",
        todayLabel = "TODAY",
        thisWeekChartLabel = "THIS WEEK (Last 7 Days)",
        topCountriesLabel = "TOP COUNTRIES",
        liveNowLabel = "LIVE NOW",
        onlineSuffix = "online",
        firebaseSyncedLabel = "Firebase Cloud Synced",
        localBackupLabel = "Local Backup Active",
        refreshStatsBtn = "Refresh Stats",
        secretTriggerHint = "Secret Admin View • 5x logo tap or ?admin=true"
    )

    AppLanguage.FR -> AppCopy(
        brandTitle = "Smart App Factory",
        freeBadge = "100% GRATUIT",
        authTitle = "Smart App Factory",
        authSubtitle = "Créateur d'apps mondial : 7 langues auto, devise auto, espace cloud privé par utilisateur et liens partageables — 100% gratuit.",
        authFeature1Title = "Global • 7 Langues & Devise Auto",
        authFeature1Subtitle = "Fonctionne aux USA, Algérie, Europe, Monde Arabe et partout",
        authFeature2Title = "Liens, QR & Ouverture Navigateur",
        authFeature2Subtitle = "https://appname.appfactory.world + Code QR + Télécharger + Partager",
        authFeature3Title = "Serveur Privé & Sauvegarde Auto",
        authFeature3Subtitle = "Espace /users/{uid}/apps isolé — aucune donnée mélangée",
        signInGoogle = "Continuer avec Google",
        signOut = "Déconnexion",
        navFactory = "Studio",
        navMyApps = "Mes Apps",
        heroBadge = "100% GRATUIT • Global • Privé",
        heroHeadline = "Créez votre prochaine app avec l'IA",
        heroSubtitle = "7 langues, devise auto, Wix Studio, paiements et serveur cloud privé",
        usTemplatesTitle = "Modèles Business Globaux",
        usTemplatesSubtitle = "Choisissez un modèle prêt à lancer dans votre langue et devise",
        moneyMakerTitle = "Créer une App Rentable",
        moneyMakerSubtitle = "L'IA propose une idée rentable adaptée à votre marché",
        moneyMakerBtn = "Suggérer une idée rentable",
        promptCardTitle = "Votre idée d'application",
        promptPlaceholder = "Ex: App de commande locale dans votre devise avec paiements et chatbot 24/7...",
        includeStripePaypalLabel = "Stripe + PayPal (Visa / Apple Pay)",
        includeChatbotLabel = "Chatbot Client IA 24/7",
        styleTitle = "Thème de couleurs",
        buildButtonCta = "Créer l'application",
        buildingCta = "Création...",
        buildingHelper = "L'IA génère l'app et sauvegarde automatiquement dans votre espace...",
        wixToolsTitle = "Wix Studio & Croissance Globale",
        wixStudioBtn = "Éditeur Wix Studio + Velo",
        wixVeloLabel = "Code Wix Velo",
        aiSeoUsaBtn = "SEO Google IA",
        aiAdsBtn = "Pubs TikTok & FB",
        aiBlogBtn = "10 Articles Blog IA",
        emailMarketingBtn = "Email Marketing",
        quickIdeasTitle = "Autres idées rapides",
        quickIdeas = listOf(
            QuickIdeaItem("Suivi Dépenses", "Suivi des dépenses mensuelles avec budget, catégories et graphique."),
            QuickIdeaItem("Minuteur Pomodoro", "Minuteur Pomodoro (25 min travail, 5 min pause) avec statistiques."),
            QuickIdeaItem("Quiz Culture", "Jeu de quiz interactif à 10 questions avec score et chrono."),
            QuickIdeaItem("Suivi Hydratation", "Suivi d'eau quotidien objectif 8 verres avec ajout rapide.")
        ),
        recentAppsTitle = "Applications récentes",
        viewAllApps = "Toutes mes apps",
        searchAppsHint = "Rechercher dans vos apps...",
        categoryAll = "Tout",
        categoryFavorites = "Favoris",
        openLiveApp = "Ouvrir l'app",
        openInBrowser = "Ouvrir dans le navigateur",
        downloadAppHtml = "Télécharger (.html)",
        qrCodeLabel = "Code QR",
        publishPlayStore = "Publier sur Play Store",
        shareAppLabel = "Partager",
        shareWhatsApp = "WhatsApp",
        customSlugLabel = "Lien personnalisé (Sous-domaine)",
        saveSlugBtn = "Enregistrer",
        exportHubTitle = "Lien, QR, Téléchargement & Partage",
        refineApp = "Modifier avec l'IA",
        codeAndFeatures = "Export & Code",
        deleteApp = "Supprimer",
        privacyPolicy = "Politique de confidentialité",
        emptyAppsTitle = "Votre espace privé est vide",
        emptyAppsSubtitle = "Choisissez un modèle ou écrivez une idée — sauvegarde automatique incluse !",
        goToFactory = "Aller au Studio",
        liveTabLabel = "En direct",
        backLabel = "Retour",
        cancelLabel = "Annuler",
        closeLabel = "Fermer",
        copyCodeLabel = "Copier",
        copiedLabel = "Copié !",
        settingsTitle = "Paramètres",
        settingsLanguageSection = "Langue (Détection Auto)",
        settingsThemeSection = "Thème",
        themeOriginalLabel = "Couleurs Originales (Violet & Orange)",
        themeLightLabel = "Clair",
        themeDarkLabel = "Sombre",
        settingsPrivacySection = "Confidentialité 100%",
        clearMyChatBtn = "Effacer mon chat",
        clearMyChatDone = "Discussion effacée avec un nouvel identifiant visiteur.",
        deleteMyDataBtn = "Supprimer mes données",
        deleteMyDataConfirm = "Supprimer définitivement votre historique local et toutes vos apps ?",
        settingsOwnerSection = "Propriétaire uniquement",
        settingsAboutSection = "À propos",
        appVersionLabel = "Version",
        contactLabel = "Contacter",
        ownerAccessLabel = "Vérification Propriétaire",
        adminPanelTitle = "Panneau Admin",
        setOwnerPasswordTitle = "Définir le mot de passe",
        ownerUnlockTitle = "Mot de passe Propriétaire",
        enterOwnerPasswordHint = "Mot de passe propriétaire",
        confirmPasswordHint = "Confirmer le mot de passe",
        unlockBtn = "Déverrouiller",
        savePasswordBtn = "Enregistrer",
        lockToViewerBtn = "Verrouiller (Mode Visiteur • Chat vide)",
        ownerChatHistoryTitle = "Historique local Propriétaire (ownerId)",
        clearLocalChatBtn = "Effacer l'historique local",
        wrongPasswordMsg = "Mot de passe incorrect.",
        passwordMismatchMsg = "Les mots de passe ne correspondent pas.",
        passwordTooShortMsg = "Minimum 4 caractères requis.",
        privacyLocalBadge = "100% Privé",
        currencySectionTitle = "Devise (Détection Auto)",
        currencyAutoLabel = "Auto",
        privateSpaceBadge = "Serveur Privé",
        autoSavedLabel = "Sauvegarde Auto",
        worldLinkLabel = "Lien Global de l'App",
        copyLinkLabel = "Copier le lien",
        linkCopiedLabel = "Lien copié !",
        browserLaunchNote = "Le navigateur ouvre votre app HTML5 autonome immédiatement et hors ligne.",
        creatingAppProgressPrefix = "Création de votre application...",
        errorFriendlyMsg = "Impossible de terminer pour le moment. Réessayez dans un instant.",
        loadingLabel = "Chargement...",
        publishSectionTitle = "Publiez votre App 🚀",
        publishSectionSubtitle = "Lien direct, QR Code, installation PWA hors ligne, réseaux sociaux, Google Play & App Store",
        publishNowBtn = "Publier maintenant",
        installAsAppBtn = "Installer en App",
        exportPwaBundleBtn = "Exporter Manifest PWA & Icônes",
        shareToolsLabel = "Partage Social & Post Viral IA",
        viralPostBtn = "Post Viral TikTok & Instagram",
        playStoreToolsLabel = "Outils Google Play",
        generatePlayListingBtn = "Générer Fiche Play Store",
        generateLegalPagesBtn = "Exporter Confidentialité & CGU",
        generateGraphicsBtn = "Icône 512x512 & Bannière",
        appStoreToolsLabel = "Outils App Store (iPhone)",
        generateAppStoreBtn = "Générer Fiche App Store",
        seoAnalyticsLabel = "SEO & Analytique",
        generateSeoTitlesBtn = "Générer Titres SEO Google",
        visitorsLabel = "Visites",
        appsCreatedLabel = "Apps créées",
        sharesCountLabel = "Partages",
        publicSocialProofFormat = "🔥 %s personnes ont déjà créé des apps ici",
        analyticsDashboardTitle = "Tableau Analytique Admin",
        totalVisitorsLabel = "TOTAL VISITEURS",
        totalUsersLabel = "UTILISATEURS UNIQUES",
        totalAppsCreatedLabel = "APPS CRÉÉES",
        todayLabel = "AUJOURD'HUI",
        thisWeekChartLabel = "CETTE SEMAINE (7 derniers jours)",
        topCountriesLabel = "TOP PAYS",
        liveNowLabel = "EN DIRECT",
        onlineSuffix = "en ligne",
        firebaseSyncedLabel = "Synchronisé Firebase",
        localBackupLabel = "Sauvegarde locale active",
        refreshStatsBtn = "Actualiser",
        secretTriggerHint = "Accès Admin secret • 5 clics logo ou ?admin=true"
    )

    AppLanguage.ES -> AppCopy(
        brandTitle = "Smart App Factory",
        freeBadge = "100% GRATIS",
        authTitle = "Smart App Factory",
        authSubtitle = "Creador global de apps: 7 idiomas auto, moneda auto, servidor privado por usuario y enlaces compartibles — 100% gratis.",
        authFeature1Title = "Global • 7 Idiomas y Moneda Auto",
        authFeature1Subtitle = "Funciona en EE. UU., Argelia, Europa, mundo árabe y todo el mundo",
        authFeature2Title = "Enlaces, QR y Apertura en Navegador",
        authFeature2Subtitle = "https://appname.appfactory.world + Código QR + Descarga + Compartir",
        authFeature3Title = "Servidor Privado y Auto-Guardado",
        authFeature3Subtitle = "Espacio /users/{uid}/apps aislado — cero mezcla de datos",
        signInGoogle = "Continuar con Google",
        signOut = "Cerrar sesión",
        navFactory = "Estudio",
        navMyApps = "Mis Apps",
        heroBadge = "100% GRATIS • Global • Privado",
        heroHeadline = "Crea tu próxima app con IA",
        heroSubtitle = "7 idiomas, moneda auto, Wix Studio, pagos y tu servidor privado",
        usTemplatesTitle = "Plantillas Globales de Negocios",
        usTemplatesSubtitle = "Toca una plantilla para crear tu app en tu idioma y moneda",
        moneyMakerTitle = "Crea una App que Genere Dinero",
        moneyMakerSubtitle = "La IA sugiere una idea rentable adaptada a tu mercado",
        moneyMakerBtn = "Sugerir idea rentable",
        promptCardTitle = "Tu idea de aplicación",
        promptPlaceholder = "Ej: App de pedidos locales en tu moneda con pagos y chatbot 24/7...",
        includeStripePaypalLabel = "Stripe + PayPal (Visa / Apple Pay)",
        includeChatbotLabel = "Chatbot IA de Clientes 24/7",
        styleTitle = "Tema de colores",
        buildButtonCta = "Crear App",
        buildingCta = "Creando...",
        buildingHelper = "La IA construye tu app y la guarda automáticamente en tu espacio...",
        wixToolsTitle = "Wix Studio y Crecimiento Global",
        wixStudioBtn = "Editor Wix Studio + Velo",
        wixVeloLabel = "Código Wix Velo",
        aiSeoUsaBtn = "SEO Google IA",
        aiAdsBtn = "Anuncios TikTok y FB",
        aiBlogBtn = "10 Artículos SEO",
        emailMarketingBtn = "Email Marketing",
        quickIdeasTitle = "Más ideas rápidas",
        quickIdeas = listOf(
            QuickIdeaItem("Control de Gastos", "Control mensual de gastos con presupuesto, categorías y progreso."),
            QuickIdeaItem("Temporizador Pomodoro", "Temporizador Pomodoro (25 min enfoque, 5 min descanso) con estadísticas."),
            QuickIdeaItem("Trivia Quiz", "Juego de trivia de 10 preguntas con puntaje, reloj y resumen."),
            QuickIdeaItem("Control de Agua", "Registro diario de agua con meta de 8 vasos y botones rápidos.")
        ),
        recentAppsTitle = "Apps creadas recientemente",
        viewAllApps = "Todas mis apps",
        searchAppsHint = "Buscar en tus apps...",
        categoryAll = "Todo",
        categoryFavorites = "Favoritos",
        openLiveApp = "Abrir App",
        openInBrowser = "Abrir en navegador",
        downloadAppHtml = "Descargar (.html)",
        qrCodeLabel = "Código QR",
        publishPlayStore = "Publicar en Play Store",
        shareAppLabel = "Compartir",
        shareWhatsApp = "WhatsApp",
        customSlugLabel = "Enlace personalizado (Subdominio)",
        saveSlugBtn = "Guardar",
        exportHubTitle = "Enlace, QR, Descarga y Compartir",
        refineApp = "Mejorar con IA",
        codeAndFeatures = "Exportar y Código",
        deleteApp = "Eliminar",
        privacyPolicy = "Política de Privacidad",
        emptyAppsTitle = "Tu espacio privado está vacío",
        emptyAppsSubtitle = "¡Elige una plantilla o escribe tu idea — todo se guarda automáticamente!",
        goToFactory = "Ir al Estudio",
        liveTabLabel = "En vivo",
        backLabel = "Volver",
        cancelLabel = "Cancelar",
        closeLabel = "Cerrar",
        copyCodeLabel = "Copiar",
        copiedLabel = "¡Copiado!",
        settingsTitle = "Ajustes",
        settingsLanguageSection = "Idioma (Auto-Detección)",
        settingsThemeSection = "Tema",
        themeOriginalLabel = "Colores Originales (Morado y Naranja)",
        themeLightLabel = "Claro",
        themeDarkLabel = "Oscuro",
        settingsPrivacySection = "Privacidad 100%",
        clearMyChatBtn = "Borrar mi chat",
        clearMyChatDone = "Chat borrado con un nuevo ID de visitante.",
        deleteMyDataBtn = "Eliminar mis datos",
        deleteMyDataConfirm = "¿Eliminar permanentemente tu historial local y todas tus apps?",
        settingsOwnerSection = "Solo Propietario",
        settingsAboutSection = "Acerca de",
        appVersionLabel = "Versión",
        contactLabel = "Contacto",
        ownerAccessLabel = "Verificación de Propietario",
        adminPanelTitle = "Panel Admin",
        setOwnerPasswordTitle = "Crear contraseña",
        ownerUnlockTitle = "Contraseña de Propietario",
        enterOwnerPasswordHint = "Contraseña de propietario",
        confirmPasswordHint = "Confirmar contraseña",
        unlockBtn = "Desbloquear",
        savePasswordBtn = "Guardar contraseña",
        lockToViewerBtn = "Bloquear (Modo Visitante • Chat vacío)",
        ownerChatHistoryTitle = "Historial local del Propietario (ownerId)",
        clearLocalChatBtn = "Borrar historial local",
        wrongPasswordMsg = "Contraseña incorrecta.",
        passwordMismatchMsg = "Las contraseñas no coinciden.",
        passwordTooShortMsg = "Mínimo 4 caracteres.",
        privacyLocalBadge = "100% Privado",
        currencySectionTitle = "Moneda (Auto-Detección)",
        currencyAutoLabel = "Auto",
        privateSpaceBadge = "Servidor Privado",
        autoSavedLabel = "Auto-Guardado",
        worldLinkLabel = "Enlace Global de la App",
        copyLinkLabel = "Copiar enlace",
        linkCopiedLabel = "¡Enlace copiado!",
        browserLaunchNote = "El navegador abre tu app HTML5 independiente al instante y funciona sin conexión.",
        creatingAppProgressPrefix = "Creando tu aplicación...",
        errorFriendlyMsg = "No se pudo completar en este momento. Intenta crear tu app de nuevo en un momento.",
        loadingLabel = "Cargando...",
        publishSectionTitle = "Publica tu App 🚀",
        publishSectionSubtitle = "Enlace global, QR, instalación PWA sin conexión, redes sociales, Google Play y App Store",
        publishNowBtn = "Publicar ahora",
        installAsAppBtn = "Instalar como App",
        exportPwaBundleBtn = "Exportar Manifest PWA e Iconos",
        shareToolsLabel = "Compartir y Post Viral IA",
        viralPostBtn = "Post Viral TikTok e Instagram",
        playStoreToolsLabel = "Herramientas Google Play",
        generatePlayListingBtn = "Generar Ficha Play Store",
        generateLegalPagesBtn = "Exportar Privacidad y Términos",
        generateGraphicsBtn = "Generar Icono 512 y Banner",
        appStoreToolsLabel = "Herramientas App Store (iPhone)",
        generateAppStoreBtn = "Generar Ficha App Store",
        seoAnalyticsLabel = "SEO y Analítica",
        generateSeoTitlesBtn = "Generar Títulos SEO Google",
        visitorsLabel = "Visitas",
        appsCreatedLabel = "Apps creadas",
        sharesCountLabel = "Compartidos",
        publicSocialProofFormat = "🔥 %s personas ya crearon apps aquí",
        analyticsDashboardTitle = "Panel Analítico Admin",
        totalVisitorsLabel = "TOTAL VISITANTES",
        totalUsersLabel = "USUARIOS ÚNICOS",
        totalAppsCreatedLabel = "APPS CREADAS",
        todayLabel = "HOY",
        thisWeekChartLabel = "ESTA SEMANA (Últimos 7 días)",
        topCountriesLabel = "PRINCIPALES PAÍSES",
        liveNowLabel = "EN VIVO AHORA",
        onlineSuffix = "en línea",
        firebaseSyncedLabel = "Sincronizado Firebase",
        localBackupLabel = "Respaldo local activo",
        refreshStatsBtn = "Actualizar",
        secretTriggerHint = "Vista Admin secreta • 5 toques al logo o ?admin=true"
    )

    AppLanguage.DE -> stringsDe()
    AppLanguage.TR -> stringsTr()
    AppLanguage.HI -> stringsHi()
}
