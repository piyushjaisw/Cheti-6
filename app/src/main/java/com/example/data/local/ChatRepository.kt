package com.example.data.local

import android.content.Context
import com.example.data.model.AttachmentItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.GroundingSource
import com.example.data.model.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ChatRepository(
    private val dao: ChetiDao,
    private val appContext: Context
) {
    val allChats: Flow<List<ChatSession>> = dao.getAllChats().map { list ->
        list.map { ChatSession(it.id, it.title, it.createdAt, it.updatedAt, it.isPinned) }
    }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        dao.getMessagesForChat(chatId).map { list -> list.map { it.toDomain() } }

    suspend fun getMessagesSnapshot(chatId: String): List<ChatMessage> =
        dao.getMessagesSnapshot(chatId).map { it.toDomain() }

    suspend fun createOrUpdateChat(session: ChatSession) {
        dao.upsertChat(
            ChatEntity(
                id = session.id,
                title = session.title.take(80),
                createdAt = session.createdAt,
                updatedAt = session.updatedAt,
                isPinned = session.isPinned
            )
        )
    }

    suspend fun renameChat(chatId: String, newTitle: String) {
        val clean = newTitle.replace("\n", " ").trim().take(80)
        if (clean.isNotEmpty()) {
            dao.updateChatTitle(chatId, clean)
        }
    }

    suspend fun setChatPinned(chatId: String, pinned: Boolean) {
        dao.updateChatPinned(chatId, pinned)
    }

    suspend fun saveMessage(message: ChatMessage) {
        dao.upsertMessage(message.toEntity())
        dao.touchChat(message.chatId, message.timestamp)
    }

    suspend fun deleteMessagesFrom(chatId: String, fromTimestamp: Long) {
        dao.deleteMessagesFromTimestamp(chatId, fromTimestamp)
    }

    suspend fun deleteMessage(messageId: String) {
        dao.deleteMessage(messageId)
    }

    /** Clones conversation history up to and including [targetMessageId] into a brand-new branch chat. */
    suspend fun branchChatFromMessage(
        sourceChatId: String,
        sourceTitle: String,
        targetMessageId: String
    ): String? = withContext(Dispatchers.IO) {
        val messages = dao.getMessagesSnapshot(sourceChatId)
        val idx = messages.indexOfFirst { it.id == targetMessageId }
        if (idx < 0) return@withContext null

        val subset = messages.subList(0, idx + 1)
        val newChatId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val branchTitle = if (sourceTitle.endsWith("(Branch)")) sourceTitle
        else "${sourceTitle.take(44)} (Branch)"

        dao.upsertChat(
            ChatEntity(
                id = newChatId,
                title = branchTitle,
                createdAt = now,
                updatedAt = now,
                isPinned = false
            )
        )
        val cloned = subset.mapIndexed { i, m ->
            m.copy(
                id = UUID.randomUUID().toString(),
                chatId = newChatId,
                timestamp = now - (subset.size - i) * 10L
            )
        }
        dao.upsertMessages(cloned)
        newChatId
    }

    suspend fun deleteChat(chatId: String) {
        val messages = dao.getMessagesSnapshot(chatId)
        deleteAttachmentFiles(messages)
        dao.deleteChat(chatId)
    }

    suspend fun deleteAllChats() = withContext(Dispatchers.IO) {
        dao.deleteAllChats()
        val attachmentsDir = File(appContext.filesDir, "attachments")
        if (attachmentsDir.exists()) {
            attachmentsDir.deleteRecursively()
        }
    }

    /** Exports all chats and messages into portable JSON (excludes sensitive API key). */
    suspend fun exportAllChatsBackupJson(): String = withContext(Dispatchers.IO) {
        val chats = dao.getAllChatsSnapshot()
        val messages = dao.getAllMessagesSnapshot()
        val root = JSONObject().apply {
            put("app", "CHETI AI")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("chats", JSONArray().apply {
                chats.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("id", c.id)
                            put("title", c.title)
                            put("createdAt", c.createdAt)
                            put("updatedAt", c.updatedAt)
                            put("isPinned", c.isPinned)
                        }
                    )
                }
            })
            put("messages", JSONArray().apply {
                messages.forEach { m ->
                    put(
                        JSONObject().apply {
                            put("id", m.id)
                            put("chatId", m.chatId)
                            put("role", m.role)
                            put("text", m.text)
                            put("attachmentsJson", m.attachmentsJson)
                            put("sourcesJson", m.sourcesJson)
                            put("timestamp", m.timestamp)
                            put("isError", m.isError)
                        }
                    )
                }
            })
        }
        root.toString(2)
    }

    /** Imports chats & messages from a CHETI AI JSON backup, returning the count of imported chats. */
    suspend fun importChatsBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            val chatsArr = root.optJSONArray("chats") ?: JSONArray()
            val msgsArr = root.optJSONArray("messages") ?: JSONArray()
            if (chatsArr.length() == 0) {
                throw IllegalArgumentException("Backup file mein koi chat nahi mili.")
            }

            val chats = buildList {
                for (i in 0 until chatsArr.length()) {
                    val o = chatsArr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    add(
                        ChatEntity(
                            id = id,
                            title = o.optString("title", "Imported chat").take(80),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                            isPinned = o.optBoolean("isPinned", false)
                        )
                    )
                }
            }
            val validChatIds = chats.map { it.id }.toSet()

            val messages = buildList {
                for (i in 0 until msgsArr.length()) {
                    val o = msgsArr.getJSONObject(i)
                    val chatId = o.optString("chatId")
                    if (chatId !in validChatIds) continue
                    add(
                        MessageEntity(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            chatId = chatId,
                            role = o.optString("role", "user"),
                            text = o.optString("text", ""),
                            attachmentsJson = o.optString("attachmentsJson", "[]"),
                            sourcesJson = o.optString("sourcesJson", "[]"),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                            isError = o.optBoolean("isError", false)
                        )
                    )
                }
            }

            dao.upsertChats(chats)
            if (messages.isNotEmpty()) {
                dao.upsertMessages(messages)
            }
            chats.size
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

    private suspend fun deleteAttachmentFiles(messages: List<MessageEntity>) =
        withContext(Dispatchers.IO) {
            messages.forEach { entity ->
                val items = parseAttachmentsJson(entity.attachmentsJson)
                items.forEach { att ->
                    att.localPreviewUri?.let { path ->
                        runCatching {
                            val file = File(path)
                            if (file.exists() && file.absolutePath.startsWith(appContext.filesDir.absolutePath)) {
                                file.delete()
                            }
                        }
                    }
                }
            }
        }

    private fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
        id = id,
        chatId = chatId,
        role = role.key,
        text = text,
        attachmentsJson = encodeAttachmentsJson(attachments),
        sourcesJson = encodeSourcesJson(sources),
        timestamp = timestamp,
        isError = isError
    )

    private fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
        id = id,
        chatId = chatId,
        role = MessageRole.fromKey(role),
        text = text,
        attachments = parseAttachmentsJson(attachmentsJson),
        sources = parseSourcesJson(sourcesJson),
        timestamp = timestamp,
        isError = isError
    )

    private fun encodeAttachmentsJson(items: List<AttachmentItem>): String {
        if (items.isEmpty()) return "[]"
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("mimeType", item.mimeType)
                    put("sizeBytes", item.sizeBytes)
                    put("isImage", item.isImage)
                    put("localPreviewUri", item.localPreviewUri ?: "")
                    put("textContent", if (item.isImage) "" else item.textContent.take(150_000))
                }
            )
        }
        return arr.toString()
    }

    private fun parseAttachmentsJson(raw: String): List<AttachmentItem> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { index ->
                val obj = arr.getJSONObject(index)
                AttachmentItem(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    mimeType = obj.optString("mimeType"),
                    sizeBytes = obj.optLong("sizeBytes"),
                    isImage = obj.optBoolean("isImage"),
                    localPreviewUri = obj.optString("localPreviewUri").takeIf { it.isNotBlank() },
                    textContent = obj.optString("textContent")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSourcesJson(items: List<GroundingSource>): String {
        if (items.isEmpty()) return "[]"
        val arr = JSONArray()
        items.forEach { source ->
            arr.put(
                JSONObject().apply {
                    put("title", source.title)
                    put("uri", source.uri)
                }
            )
        }
        return arr.toString()
    }

    private fun parseSourcesJson(raw: String): List<GroundingSource> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { index ->
                val obj = arr.getJSONObject(index)
                GroundingSource(
                    title = obj.optString("title", obj.optString("uri")),
                    uri = obj.optString("uri")
                )
            }.filter { it.uri.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
