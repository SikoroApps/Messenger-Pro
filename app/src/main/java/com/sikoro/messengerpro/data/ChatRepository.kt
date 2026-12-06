package com.sikoro.messengerpro.data

import com.sikoro.messengerpro.util.GroupValidation
import com.sikoro.messengerpro.util.MessageValidation

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ChatRepository {
    private val postgrest get() = SupabaseProvider.requireClient().postgrest
    private val realtime get() = SupabaseProvider.requireClient().realtime

    suspend fun listConversations(): List<ConversationSummary> =
        postgrest.rpc("list_my_conversations").decodeList()

    suspend fun conversation(conversationId: String): Conversation =
        postgrest["conversations"]
            .select {
                filter { eq("id", conversationId) }
                limit(1)
            }
            .decodeSingle()

    suspend fun messages(conversationId: String, limit: Long = 100): List<Message> =
        postgrest["message_feed"]
            .select {
                filter { eq("conversation_id", conversationId) }
                order("created_at", Order.ASCENDING)
                limit(limit)
            }
            .decodeList()

    suspend fun message(messageId: String): Message? =
        postgrest["message_feed"]
            .select {
                filter { eq("id", messageId) }
                limit(1)
            }
            .decodeSingleOrNull()

    suspend fun sendMessage(
        conversationId: String,
        senderId: String,
        body: String,
        clientId: String,
    ): Message {
        // Reject invalid input before any write attempt; DB constraints + RLS
        // remain authoritative on the server.
        MessageValidation.validateTextBody(body)?.let { throw IllegalArgumentException(it) }
        MessageValidation.validateClientId(clientId)?.let { throw IllegalArgumentException(it) }
        val safeBody = MessageValidation.normalizeTextBody(body)
        return postgrest["messages"]
            .insert(
                NewMessage(
                    conversationId = conversationId,
                    senderId = senderId,
                    body = safeBody,
                    clientId = clientId,
                ),
            ) {
                select()
            }
            .decodeSingle()
    }

    suspend fun findUserByPhone(phone: String): Profile? =
        postgrest
            .rpc(
                function = "find_profile_by_phone",
                parameters = buildJsonObject { put("lookup_phone", phone) },
            )
            .decodeSingleOrNull()

    suspend fun directConversation(otherUserId: String): String =
        postgrest
            .rpc(
                function = "get_or_create_direct_conversation",
                parameters = buildJsonObject { put("other_user", otherUserId) },
            )
            .decodeAs()

    /**
     * Create a real group conversation via `public.create_group`. The caller
     * supplies group title (validated 2-120 after trimming) and member ids;
     * the backend re-checks auth, excludes self, and skips blocked members.
     * Returns the new conversation id. No client-side fake group is created.
     */
    suspend fun createGroup(title: String, memberIds: List<String>): String {
        val safeTitle = GroupValidation.requireValidTitle(title)
        return postgrest
            .rpc(
                function = "create_group",
                parameters = buildJsonObject {
                    put("group_title", safeTitle)
                    put("member_ids", JsonArray(memberIds.map { JsonPrimitive(it) }))
                },
            )
            .decodeAs()
    }

    fun messageEvents(conversationId: String): Flow<Message> = channelFlow {
        val channel = realtime.channel("messages:$conversationId")
        try {
            val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "messages"
                filter(
                    "conversation_id",
                    io.github.jan.supabase.postgrest.query.filter.FilterOperator.EQ,
                    conversationId,
                )
            }
            channel.subscribe()
            changes.collect { action ->
                send(action.decodeRecord<Message>())
            }
        } finally {
            runCatching { channel.unsubscribe() }
        }
    }
}
