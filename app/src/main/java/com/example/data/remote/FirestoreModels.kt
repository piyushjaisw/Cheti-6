package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsUserSettings(
    val userId: String = "",
    val displayName: String = "Dost",
    val modelId: String = "gemini-4-hydrogen",
    val replyLanguage: String = "auto",
    val temperature: Double = 0.7,
    val customSystemPrompt: String = "",
    val darkTheme: Boolean = true,
    val accentTheme: String = "purple",
    val persona: String = "general",
    val messageFontSizeSp: Double = 15.0,
    val speechRate: Double = 1.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsChat(
    @DocumentId val id: String = "",
    val title: String = "Naya chat",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAttachmentMeta(
    val id: String = "",
    val name: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val isImage: Boolean = false,
    val localPreviewUri: String = "",
    val textContent: String = ""
)

@Keep
@IgnoreExtraProperties
data class FsGroundingSource(
    val title: String = "",
    val uri: String = ""
)

@Keep
@IgnoreExtraProperties
data class FsMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val attachments: List<FsAttachmentMeta> = emptyList(),
    val sources: List<FsGroundingSource> = emptyList(),
    val clientTimestamp: Long = 0L,
    val hasError: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
