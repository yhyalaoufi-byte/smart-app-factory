package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.School
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.GlobalCurrency

data class UsBusinessTemplate(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val titleFr: String,
    val titleEs: String,
    val titleDe: String,
    val titleTr: String,
    val titleHi: String,
    val badge: String,
    val category: String,
    val icon: ImageVector,
    val promptTemplate: String
) {
    fun localizedTitle(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> titleEn
        AppLanguage.AR -> titleAr
        AppLanguage.FR -> titleFr
        AppLanguage.ES -> titleEs
        AppLanguage.DE -> titleDe
        AppLanguage.TR -> titleTr
        AppLanguage.HI -> titleHi
    }

    fun localizedPrompt(currency: GlobalCurrency): String =
        promptTemplate.replace("{{CURRENCY}}", currency.label)
}

val US_BUSINESS_TEMPLATES = listOf(
    UsBusinessTemplate(
        id = "food_truck",
        titleEn = "Food Truck",
        titleAr = "شاحنة طعام",
        titleFr = "Food Truck",
        titleEs = "Food Truck",
        titleDe = "Food Truck",
        titleTr = "Yemek Aracı",
        titleHi = "फ़ूड ट्रक",
        badge = "Popular #1",
        category = "Tools",
        icon = Icons.Filled.LocalShipping,
        promptTemplate = "Build a Food Truck ordering app with live street food & burger menu priced in {{CURRENCY}}, pickup time selector, order cart, Stripe + PayPal / Apple Pay 1-click checkout, and a 24/7 AI Customer Chatbot."
    ),
    UsBusinessTemplate(
        id = "real_estate",
        titleEn = "Real Estate",
        titleAr = "عقارات",
        titleFr = "Immobilier",
        titleEs = "Bienes Raíces",
        titleDe = "Immobilien",
        titleTr = "Emlak",
        titleHi = "रियल एस्टेट",
        badge = "Listings",
        category = "Finance",
        icon = Icons.Filled.HomeWork,
        promptTemplate = "Build a Real Estate app featuring home listings priced in {{CURRENCY}}, monthly mortgage calculator, private tour booking form, reservation fee option, and 24/7 AI Customer Chatbot."
    ),
    UsBusinessTemplate(
        id = "plumber",
        titleEn = "Plumber",
        titleAr = "سباك طوارئ",
        titleFr = "Plombier 24/7",
        titleEs = "Plomero 24/7",
        titleDe = "Klempner 24/7",
        titleTr = "Tesisatçı 7/24",
        titleHi = "प्लंबर 24/7",
        badge = "24/7 Local",
        category = "Tools",
        icon = Icons.Filled.Build,
        promptTemplate = "Build an Emergency Plumber service app with area service checker, instant repair quote estimator in {{CURRENCY}}, emergency dispatch form, deposit checkout button, and 24/7 AI Customer Chatbot."
    ),
    UsBusinessTemplate(
        id = "barber_shop",
        titleEn = "Barber Shop",
        titleAr = "صالون حلاقة",
        titleFr = "Barber Shop",
        titleEs = "Barbería",
        titleDe = "Barbershop",
        titleTr = "Berber Salonu",
        titleHi = "बार्बर शॉप",
        badge = "Booking",
        category = "Productivity",
        icon = Icons.Filled.ContentCut,
        promptTemplate = "Build a Barber Shop booking app with haircut & beard trim menu in {{CURRENCY}}, barber selection, appointment time slots, 1-click prepay checkout, and 24/7 AI Customer Chatbot."
    ),
    UsBusinessTemplate(
        id = "gym",
        titleEn = "Gym",
        titleAr = "نادي رياضي",
        titleFr = "Salle de Sport",
        titleEs = "Gimnasio",
        titleDe = "Fitnessstudio",
        titleTr = "Spor Salonu",
        titleHi = "जिम और फिटनेस",
        badge = "Fitness",
        category = "Health",
        icon = Icons.Filled.FitnessCenter,
        promptTemplate = "Build a Fitness Gym app with HIIT & strength class schedule, membership pass in {{CURRENCY}}, daily workout tracker, pass signup, and 24/7 AI Customer Chatbot."
    ),
    UsBusinessTemplate(
        id = "cleaning",
        titleEn = "Cleaning",
        titleAr = "شركة تنظيف",
        titleFr = "Nettoyage Pro",
        titleEs = "Limpieza",
        titleDe = "Reinigung",
        titleTr = "Temizlik",
        titleHi = "क्लीनिंग सेवा",
        badge = "Home Pro",
        category = "Productivity",
        icon = Icons.Filled.CleaningServices,
        promptTemplate = "Build a Home & Office Cleaning booking app with room instant price calculator in {{CURRENCY}}, recurring schedule picker, booking checkout, and 24/7 AI Customer Chatbot."
    ),
    UsBusinessTemplate(
        id = "church",
        titleEn = "Community Hub",
        titleAr = "مركز مجتمعي",
        titleFr = "Communauté",
        titleEs = "Comunidad",
        titleDe = "Gemeinde",
        titleTr = "Topluluk",
        titleHi = "समुदाय केंद्र",
        badge = "Community",
        category = "Education",
        icon = Icons.Filled.Church,
        promptTemplate = "Build a Church & Community Hub app with weekly service & event schedule, notes archive, private local request form, volunteer signup, and 24/7 AI Welcome Chatbot."
    ),
    UsBusinessTemplate(
        id = "school",
        titleEn = "School",
        titleAr = "مدرسة",
        titleFr = "École & Campus",
        titleEs = "Escuela",
        titleDe = "Schule",
        titleTr = "Okul",
        titleHi = "स्कूल",
        badge = "Campus",
        category = "Education",
        icon = Icons.Filled.School,
        promptTemplate = "Build a School & Parent Hub app with class schedule, homework checklist, announcements board, lunch & activity fee calculator in {{CURRENCY}}, and 24/7 AI School Info Chatbot."
    )
)
