package com.museai.container

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Model & penyimpanan fitur Grup Chat.
 *
 * Grup chat mengadaptasi konsep kolaborasi multi-akun dari repo referensi
 * (multi-agent-account-manager), tetapi tanpa protokol native: pesan dikirim
 * lewat WebView muse.ai tiap akun anggota dan balasan dibaca dari halaman.
 * Data disimpan sebagai JSON di SharedPreferences, riwayat dibatasi
 * [MAX_MESSAGES_PER_GROUP] pesan terakhir per grup.
 */

enum class GroupSenderType { USER, ACCOUNT, SYSTEM }

enum class GroupMessageStatus { SENT, WAITING, FAILED, TIMEOUT }

data class ChatGroup(
    val id: String,
    val name: String,
    val memberAccountIds: List<String>,
    val createdAtEpochMs: Long
)

data class GroupChatMessage(
    val id: String,
    val groupId: String,
    val senderType: GroupSenderType,
    val accountId: String? = null,
    val text: String,
    val timestampEpochMs: Long,
    val status: GroupMessageStatus = GroupMessageStatus.SENT,
    val attachmentName: String? = null
)

class GroupChatRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGroups(): List<ChatGroup> {
        val raw = prefs.getString(KEY_GROUPS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val members = obj.optJSONArray("memberAccountIds")?.let { arr ->
                        buildList(arr.length()) {
                            for (j in 0 until arr.length()) {
                                val id = arr.optString(j, "").trim()
                                if (id.isNotEmpty()) add(id)
                            }
                        }
                    } ?: emptyList()
                    add(
                        ChatGroup(
                            id = obj.getString("id"),
                            name = obj.optString("name", "Grup"),
                            memberAccountIds = members,
                            createdAtEpochMs = obj.optLong("createdAtEpochMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveGroups(groups: List<ChatGroup>) {
        val array = JSONArray()
        groups.forEach { group ->
            array.put(
                JSONObject().apply {
                    put("id", group.id)
                    put("name", group.name)
                    put("memberAccountIds", JSONArray(group.memberAccountIds))
                    put("createdAtEpochMs", group.createdAtEpochMs)
                }
            )
        }
        prefs.edit().putString(KEY_GROUPS, array.toString()).apply()
    }

    fun loadMessages(groupId: String): List<GroupChatMessage> {
        val raw = prefs.getString(KEY_MESSAGES_PREFIX + groupId, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        GroupChatMessage(
                            id = obj.getString("id"),
                            groupId = obj.optString("groupId", groupId),
                            senderType = runCatching {
                                GroupSenderType.valueOf(obj.optString("senderType", "USER"))
                            }.getOrDefault(GroupSenderType.USER),
                            accountId = obj.optString("accountId", "").takeIf { it.isNotBlank() },
                            text = obj.optString("text", ""),
                            timestampEpochMs = obj.optLong("timestampEpochMs", 0L),
                            status = runCatching {
                                GroupMessageStatus.valueOf(obj.optString("status", "SENT"))
                            }.getOrDefault(GroupMessageStatus.SENT),
                            attachmentName = obj.optString("attachmentName", "")
                                .takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveMessages(groupId: String, messages: List<GroupChatMessage>) {
        val bounded = messages.takeLast(MAX_MESSAGES_PER_GROUP)
        val array = JSONArray()
        bounded.forEach { message ->
            array.put(
                JSONObject().apply {
                    put("id", message.id)
                    put("groupId", message.groupId)
                    put("senderType", message.senderType.name)
                    if (!message.accountId.isNullOrBlank()) put("accountId", message.accountId)
                    put("text", message.text)
                    put("timestampEpochMs", message.timestampEpochMs)
                    put("status", message.status.name)
                    if (!message.attachmentName.isNullOrBlank()) {
                        put("attachmentName", message.attachmentName)
                    }
                }
            )
        }
        prefs.edit().putString(KEY_MESSAGES_PREFIX + groupId, array.toString()).apply()
    }

    fun deleteGroupData(groupId: String) {
        prefs.edit().remove(KEY_MESSAGES_PREFIX + groupId).apply()
    }

    fun newGroupId(): String = "group_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    fun newMessageId(): String = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    companion object {
        private const val PREFS_NAME = "muse_multi_group_chat"
        private const val KEY_GROUPS = "groups_json"
        private const val KEY_MESSAGES_PREFIX = "messages_"
        const val MAX_MESSAGES_PER_GROUP = 200
    }
}
