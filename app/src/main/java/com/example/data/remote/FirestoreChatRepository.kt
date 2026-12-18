package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.AttachmentItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPersona
import com.example.data.model.ChatSession
import com.example.data.model.ChetiAccentTheme
import com.example.data.model.GeminiModel
import com.example.data.model.GroundingSource
import com.example.data.model.MessageRole
import com.example.data.model.ReplyLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirestoreChatRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val uid: String
) {
    constructor(context: Context, uid: String) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        appContext = context.applicationContext,
        uid = uid
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val current = auth.currentUser?.uid
        if (current.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return current
    }

    private fun userDoc() = db.collection("users").document(uid)
    private fun chatsCol() = userDoc().collection("chats")
    private fun messagesCol(chatId: String) = chatsCol().document(chatId).collection("messages")

    // --- Settings ---

    fun observeSettings(fallbackDisplayName: String): Flow<AppSettings> = flow {
        val activeUid = requireUserId()
        val path = "users/$activeUid"
        emitAll(
            db.collection("users").document(activeUid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        AppSettings(userName = fallbackDisplayName.ifBlank { "Dost" })
                    } else {
                        val fs = snapshot.toObject(
                            FsUserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        AppSettings(
                            userName = fs?.displayName?.takeIf { it.isNotBlank() }
                                ?: fallbackDisplayName.ifBlank { "Dost" },
                            model = GeminiModel.fromId(fs?.modelId),
                            replyLanguage = ReplyLanguage.fromKey(fs?.replyLanguage),
                            temperature = (fs?.temperature ?: 0.7).toFloat().coerceIn(0f, 1.5f),
                            customSystemPrompt = fs?.customSystemPrompt.orEmpty(),
                            darkTheme = fs?.darkTheme ?: true,
                            accentTheme = ChetiAccentTheme.fromKey(fs?.accentTheme),
                            persona = ChatPersona.fromKey(fs?.persona),
                            messageFontSizeSp = (fs?.messageFontSizeSp ?: 15.0).toFloat().coerceIn(13f, 19f),
                            speechRate = (fs?.speechRate ?: 1.0).toFloat().coerceIn(0.75f, 1.5f)
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSettings(settings: AppSettings): Result<Unit> {
        var docPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            val ref = db.collection("users").document(activeUid)
            docPath = ref.path
            val existing = ref.get().await()
            val safeName = settings.userName.trim().ifBlank { "Dost" }.take(60)
            val safePrompt = settings.customSystemPrompt.trim().take(2000)
            val safeTemp = settings.temperature.coerceIn(0f, 1.5f).toDouble()
            val safeFont = settings.messageFontSizeSp.coerceIn(13f, 19f).toDouble()
            val safeSpeech = settings.speechRate.coerceIn(0.75f, 1.5f).toDouble()

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to activeUid,
                    "displayName" to safeName,
                    "modelId" to settings.model.id,
                    "replyLanguage" to settings.replyLanguage.key,
                    "temperature" to safeTemp,
                    "customSystemPrompt" to safePrompt,
                    "darkTheme" to settings.darkTheme,
                    "accentTheme" to settings.accentTheme.key,
                    "persona" to settings.persona.key,
                    "messageFontSizeSp" to safeFont,
                    "speechRate" to safeSpeech,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "modelId" to settings.model.id,
                    "replyLanguage" to settings.replyLanguage.key,
                    "temperature" to safeTemp,
                    "customSystemPrompt" to safePrompt,
                    "darkTheme" to settings.darkTheme,
                    "accentTheme" to settings.accentTheme.key,
                    "persona" to settings.persona.key,
                    "messageFontSizeSp" to safeFont,
                    "speechRate" to safeSpeech,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Chats ---

    fun observeChats(): Flow<List<ChatSession>> = flow {
        val activeUid = requireUserId()
        val path = "users/$activeUid/chats"
        emitAll(
            db.collection("users").document(activeUid).collection("chats")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FsChat::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { chat ->
                        ChatSession(
                            id = chat.id,
                            title = chat.title,
                            createdAt = chat.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAt = chat.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            isPinned = chat.pinned
                        )
                    }.sortedWith(
                        compareByDescending<ChatSession> { it.isPinned }
                            .thenByDescending { it.updatedAt }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> = flow {
        val activeUid = requireUserId()
        val path = "users/$activeUid/chats/$chatId/messages"
        emitAll(
            db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .collection("messages")
                .orderBy("clientTimestamp", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FsMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { msg -> msg.toDomain(chatId) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getMessagesSnapshot(chatId: String): List<ChatMessage> {
        val path = "users/$uid/chats/$chatId/messages"
        return try {
            val activeUid = requireUserId()
            val snap = db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .collection("messages")
                .orderBy("clientTimestamp", Query.Direction.ASCENDING)
                .get()
                .await()
            snap.toObjects(
                FsMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { it.toDomain(chatId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun createChat(session: ChatSession): Result<Unit> {
        val path = "users/$uid/chats/${session.id}"
        return try {
            val activeUid = requireUserId()
            val safeTitle = session.title.replace("\n", " ").trim().ifBlank { "Naya chat" }.take(80)
            val payload = mapOf(
                "title" to safeTitle,
                "pinned" to session.isPinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(activeUid)
                .collection("chats").document(session.id)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameChat(chatId: String, newTitle: String): Result<Unit> {
        val clean = newTitle.replace("\n", " ").trim().take(80)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/chats/$chatId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .update(
                    mapOf(
                        "title" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setChatPinned(chatId: String, pinned: Boolean): Result<Unit> {
        val path = "users/$uid/chats/$chatId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .update(
                    mapOf(
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMessage(message: ChatMessage): Result<Unit> {
        val path = "users/$uid/chats/${message.chatId}/messages/${message.id}"
        return try {
            val activeUid = requireUserId()
            val payload = message.toCreateMap()
            val batch = db.batch()
            val msgRef = db.collection("users").document(activeUid)
                .collection("chats").document(message.chatId)
                .collection("messages").document(message.id)
            val chatRef = db.collection("users").document(activeUid)
                .collection("chats").document(message.chatId)

            batch.set(msgRef, payload)
            batch.update(chatRef, "updatedAt", FieldValue.serverTimestamp())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessagesFrom(chatId: String, fromTimestamp: Long): Result<Unit> {
        val path = "users/$uid/chats/$chatId/messages"
        return try {
            val activeUid = requireUserId()
            val snap = db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .collection("messages")
                .whereGreaterThanOrEqualTo("clientTimestamp", fromTimestamp)
                .get()
                .await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
        val path = "users/$uid/chats/$chatId/messages/$messageId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun branchChatFromMessage(
        sourceChatId: String,
        sourceTitle: String,
        targetMessageId: String
    ): Result<String?> {
        val path = "users/$uid/chats/$sourceChatId"
        return try {
            val activeUid = requireUserId()
            val messages = getMessagesSnapshot(sourceChatId)
            val idx = messages.indexOfFirst { it.id == targetMessageId }
            if (idx < 0) return Result.success(null)

            val subset = messages.subList(0, idx + 1)
            val newChatId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val branchTitle = if (sourceTitle.endsWith("(Branch)")) sourceTitle
            else "${sourceTitle.take(44)} (Branch)"

            val newChatRef = db.collection("users").document(activeUid)
                .collection("chats").document(newChatId)
            val batch = db.batch()
            batch.set(
                newChatRef,
                mapOf(
                    "title" to branchTitle.take(80),
                    "pinned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            subset.forEachIndexed { i, m ->
                val cloned = m.copy(
                    id = UUID.randomUUID().toString(),
                    chatId = newChatId,
                    timestamp = now - (subset.size - i) * 10L
                )
                batch.set(newChatRef.collection("messages").document(cloned.id), cloned.toCreateMap())
            }
            batch.commit().await()
            Result.success(newChatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChat(chatId: String): Result<Unit> {
        val path = "users/$uid/chats/$chatId"
        return try {
            val activeUid = requireUserId()
            val msgSnap = db.collection("users").document(activeUid)
                .collection("chats").document(chatId)
                .collection("messages")
                .get()
                .await()

            val localPaths = msgSnap.toObjects(FsMessage::class.java)
                .flatMap { it.attachments }
                .mapNotNull { it.localPreviewUri.takeIf { p -> p.isNotBlank() } }

            val batch = db.batch()
            msgSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(
                db.collection("users").document(activeUid).collection("chats").document(chatId)
            )
            batch.commit().await()

            withContext(Dispatchers.IO) {
                localPaths.forEach { p ->
                    runCatching {
                        val file = File(p)
                        if (file.exists() && file.absolutePath.startsWith(appContext.filesDir.absolutePath)) {
                            file.delete()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllChats(): Result<Unit> {
        val path = "users/$uid/chats"
        return try {
            val activeUid = requireUserId()
            val chatSnap = db.collection("users").document(activeUid)
                .collection("chats")
                .get()
                .await()
            chatSnap.documents.forEach { chatDoc ->
                deleteChat(chatDoc.id)
            }
            withContext(Dispatchers.IO) {
                val dir = File(appContext.filesDir, "attachments")
                if (dir.exists()) dir.deleteRecursively()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Backup & Export ---

    suspend fun exportAllChatsBackupJson(): Result<String> {
        val path = "users/$uid/chats"
        return try {
            val activeUid = requireUserId()
            val chatSnap = db.collection("users").document(activeUid)
                .collection("chats")
                .get()
                .await()
            val chats = chatSnap.toObjects(
                FsChat::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val allMessages = mutableListOf<Pair<String, FsMessage>>()
            for (chat in chats) {
                val mSnap = db.collection("users").document(activeUid)
                    .collection("chats").document(chat.id)
                    .collection("messages")
                    .orderBy("clientTimestamp", Query.Direction.ASCENDING)
                    .get()
                    .await()
                mSnap.toObjects(
                    FsMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).forEach { msg -> allMessages.add(chat.id to msg) }
            }

            val json = withContext(Dispatchers.IO) {
                JSONObject().apply {
                    put("app", "CHETI AI")
                    put("version", 2)
                    put("exportedAt", System.currentTimeMillis())
                    put("chats", JSONArray().apply {
                        chats.forEach { c ->
                            put(
                                JSONObject().apply {
                                    put("id", c.id)
                                    put("title", c.title)
                                    put("createdAt", c.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                                    put("updatedAt", c.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
                                    put("isPinned", c.pinned)
                                }
                            )
                        }
                    })
                    put("messages", JSONArray().apply {
                        allMessages.forEach { (chatId, m) ->
                            put(
                                JSONObject().apply {
                                    put("id", m.id)
                                    put("chatId", chatId)
                                    put("role", m.role)
                                    put("text", m.text)
                                    put("timestamp", m.clientTimestamp)
                                    put("isError", m.hasError)
                                }
                            )
                        }
                    })
                }.toString(2)
            }
            Result.success(json)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun importChatsBackupJson(rawJson: String): Result<Int> {
        val path = "users/$uid/chats"
        return try {
            val activeUid = requireUserId()
            val root = JSONObject(rawJson)
            val chatsArr = root.optJSONArray("chats") ?: JSONArray()
            val msgsArr = root.optJSONArray("messages") ?: JSONArray()
            if (chatsArr.length() == 0) {
                return Result.failure(IllegalArgumentException("Backup file mein koi chat nahi mili."))
            }

            val validChatIds = mutableSetOf<String>()
            var importedCount = 0

            for (i in 0 until chatsArr.length()) {
                val o = chatsArr.getJSONObject(i)
                val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(128)
                val title = o.optString("title", "Imported chat").replace("\n", " ").trim()
                    .ifBlank { "Imported chat" }.take(80)
                val pinned = o.optBoolean("isPinned", o.optBoolean("pinned", false))
                val chatRef = db.collection("users").document(activeUid).collection("chats").document(id)
                chatRef.set(
                    mapOf(
                        "title" to title,
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                validChatIds.add(id)
                importedCount++
            }

            for (i in 0 until msgsArr.length()) {
                val o = msgsArr.getJSONObject(i)
                val rawChatId = o.optString("chatId")
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(128)
                if (rawChatId !in validChatIds) continue
                val msgId = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(128)
                val role = if (o.optString("role", "user") == "user") "user" else "model"
                val text = o.optString("text", "").take(100_000)
                val ts = o.optLong("timestamp", System.currentTimeMillis()).coerceAtLeast(1L)
                val hasError = o.optBoolean("isError", o.optBoolean("hasError", false))

                db.collection("users").document(activeUid)
                    .collection("chats").document(rawChatId)
                    .collection("messages").document(msgId)
                    .set(
                        mapOf(
                            "role" to role,
                            "text" to text,
                            "attachments" to emptyList<Map<String, Any>>(),
                            "sources" to emptyList<Map<String, Any>>(),
                            "clientTimestamp" to ts,
                            "hasError" to hasError,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(importedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun buildMarkdownExport(chatTitle: String, messages: List<ChatMessage>): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return buildString {
            appendLine("# $chatTitle")
            appendLine()
            appendLine("*Exported from CHETI AI — ${dateFormat.format(Date())}*")
            appendLine()
            appendLine("---")
            appendLine()
            messages.forEach { msg ->
                val header = if (msg.role == MessageRole.USER) "## You" else "## CHETI AI"
                appendLine(header)
                appendLine()
                if (msg.attachments.isNotEmpty()) {
                    appendLine(
                        msg.attachments.joinToString(" | ") { "**Attachment:** `${it.name}`" }
                    )
                    appendLine()
                }
                appendLine(msg.text)
                if (msg.sources.isNotEmpty()) {
                    appendLine()
                    appendLine("**Sources:**")
                    msg.sources.forEach { src ->
                        appendLine("- [${src.title}](${src.uri})")
                    }
                }
                appendLine()
                appendLine("---")
                appendLine()
            }
        }
    }

    private fun ChatMessage.toCreateMap(): Map<String, Any> {
        val safeAttachments = attachments.take(5).map { att ->
            mapOf(
                "id" to att.id,
                "name" to att.name.take(160),
                "mimeType" to att.mimeType.take(80),
                "sizeBytes" to att.sizeBytes,
                "isImage" to att.isImage,
                "localPreviewUri" to att.localPreviewUri.orEmpty(),
                "textContent" to if (att.isImage) "" else att.textContent.take(20_000)
            )
        }
        val safeSources = sources.take(20).map { src ->
            mapOf(
                "title" to src.title.take(200),
                "uri" to src.uri.take(1000)
            )
        }
        return mapOf(
            "role" to role.key,
            "text" to text.take(100_000),
            "attachments" to safeAttachments,
            "sources" to safeSources,
            "clientTimestamp" to timestamp.coerceAtLeast(1L),
            "hasError" to isError,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    private fun FsMessage.toDomain(chatId: String): ChatMessage = ChatMessage(
        id = id,
        chatId = chatId,
        role = MessageRole.fromKey(role),
        text = text,
        attachments = attachments.map { a ->
            AttachmentItem(
                id = a.id,
                name = a.name,
                mimeType = a.mimeType,
                sizeBytes = a.sizeBytes,
                isImage = a.isImage,
                localPreviewUri = a.localPreviewUri.takeIf { it.isNotBlank() },
                textContent = a.textContent
            )
        },
        sources = sources.map { s -> GroundingSource(title = s.title, uri = s.uri) },
        timestamp = if (clientTimestamp > 0L) clientTimestamp
        else createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isError = hasError
    )
}
