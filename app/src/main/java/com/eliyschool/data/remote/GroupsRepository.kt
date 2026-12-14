package com.eliyschool.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eliyschool.data.local.AppDatabase
import com.eliyschool.data.local.StudyGroupMessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.Locale

private val Context.accountStore: DataStore<Preferences> by preferencesDataStore(name = "eliyschool_account")

data class GroupMember(val userId: Int, val name: String, val role: String)

data class StudyGroup(
    val id: String,
    val name: String,
    val isOwner: Boolean,
    val locked: Boolean,
    val members: List<GroupMember>,
    /** Only the owner receives the invite code. */
    val inviteCode: String?
)

/**
 * Private study groups kept on the ELIYSCHOOL server. Every request carries this phone's secret
 * account token; the server only shows a group to its members and only the owner sees the code.
 */
class GroupsRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val api: ApiClient = ApiClient()
) {
    private object Keys {
        val TOKEN = stringPreferencesKey("server_token")
        val USER_ID = intPreferencesKey("server_user_id")
    }

    private val dao = db.studyGroupDao()

    suspend fun myUserId(): Int = context.accountStore.data.first()[Keys.USER_ID] ?: 0

    /** Returns this phone's account token, creating an account on first use. */
    private suspend fun token(displayName: String): String {
        val prefs = context.accountStore.data.first()
        prefs[Keys.TOKEN]?.let { return it }
        val res = api.post("users", JSONObject().put("display_name", displayName.ifBlank { "Learner" }))
        val token = res.getString("token")
        context.accountStore.edit {
            it[Keys.TOKEN] = token
            it[Keys.USER_ID] = res.getInt("user_id")
        }
        return token
    }

    suspend fun updateDisplayName(displayName: String) {
        val t = context.accountStore.data.first()[Keys.TOKEN] ?: return
        runCatching { api.post("users/me", JSONObject().put("display_name", displayName), t) }
    }

    suspend fun listGroups(name: String): List<StudyGroup> {
        val res = api.get("groups", token(name))
        val arr = res.getJSONArray("groups")
        return List(arr.length()) { parseGroup(arr.getJSONObject(it)) }
    }

    suspend fun createGroup(name: String, groupName: String): StudyGroup =
        parseGroup(api.post("groups", JSONObject().put("name", groupName), token(name)).getJSONObject("group"))

    suspend fun joinGroup(name: String, code: String): StudyGroup =
        parseGroup(api.post("groups/join", JSONObject().put("code", code), token(name)).getJSONObject("group"))

    suspend fun leaveGroup(name: String, groupId: String) {
        api.post("groups/$groupId/leave", JSONObject(), token(name))
        dao.clearRoomMessages(groupId)
    }

    suspend fun deleteGroup(name: String, groupId: String) {
        api.delete("groups/$groupId", token(name))
        dao.clearRoomMessages(groupId)
    }

    suspend fun removeMember(name: String, groupId: String, userId: Int): StudyGroup =
        parseGroup(api.post("groups/$groupId/remove", JSONObject().put("user_id", userId), token(name)).getJSONObject("group"))

    suspend fun rotateCode(name: String, groupId: String): StudyGroup =
        parseGroup(api.post("groups/$groupId/rotate-code", JSONObject(), token(name)).getJSONObject("group"))

    suspend fun setLocked(name: String, groupId: String, locked: Boolean): StudyGroup =
        parseGroup(api.post("groups/$groupId/lock", JSONObject().put("locked", locked), token(name)).getJSONObject("group"))

    fun messages(groupId: String): Flow<List<StudyGroupMessageEntity>> = dao.getMessagesForRoom(groupId)

    /** Fetches new messages from the server into the phone's copy of the conversation. */
    suspend fun syncMessages(name: String, groupId: String) {
        val after = dao.getLastMessageId(groupId) ?: 0L
        val res = api.get("groups/$groupId/messages?after=$after", token(name))
        val arr = res.getJSONArray("messages")
        val myId = myUserId()
        val items = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            StudyGroupMessageEntity(
                id = o.getLong("id"),
                roomCode = groupId,
                senderName = o.getString("name"),
                senderId = if (o.getInt("user_id") == myId) "me" else o.getInt("user_id").toString(),
                content = o.getString("body"),
                messageType = o.getString("kind").uppercase(Locale.ROOT),
                isEncryptedVerified = true,
                timestamp = if (o.optLong("ts") > 0) o.getLong("ts") * 1000 else System.currentTimeMillis()
            )
        }
        if (items.isNotEmpty()) dao.insertMessages(items)
    }

    suspend fun send(name: String, groupId: String, kind: String, body: String) {
        api.post("groups/$groupId/messages", JSONObject().put("kind", kind).put("body", body), token(name))
        syncMessages(name, groupId)
    }

    private fun parseGroup(o: JSONObject): StudyGroup {
        val arr = o.getJSONArray("members")
        return StudyGroup(
            id = o.getString("id"),
            name = o.getString("name"),
            isOwner = o.optString("role") == "owner",
            locked = o.optBoolean("locked"),
            members = List(arr.length()) {
                val m = arr.getJSONObject(it)
                GroupMember(m.getInt("user_id"), m.getString("name"), m.getString("role"))
            },
            inviteCode = if (o.has("invite_code")) o.getString("invite_code") else null
        )
    }

    companion object {
        /** Formats a 10-character invite code as XXXXX-XXXXX for reading aloud. */
        fun prettyCode(code: String): String = if (code.length == 10) code.substring(0, 5) + "-" + code.substring(5) else code
    }
}
