package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class GeneratedApp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val tagline: String = "",
    val prompt: String = "",
    val category: String = "أدوات",
    val iconKey: String = "sparkles",
    val accentHex: String = "#7C3AED",
    val features: List<String> = emptyList(),
    val htmlCode: String = "",
    val appStateJson: String = "{}",
    val favorite: Boolean = false,
    val runCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeneratedAppBlueprint(
    val title: String,
    val tagline: String,
    val category: String,
    val iconKey: String,
    val accentHex: String,
    val features: List<String>,
    val htmlCode: String
)
