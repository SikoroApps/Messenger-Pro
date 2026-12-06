package com.sikoro.messengerpro.data

import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ProfileRepository {
    private val postgrest get() = SupabaseProvider.requireClient().postgrest

    suspend fun myProfile(userId: String): Profile? =
        postgrest["profiles"]
            .select {
                filter { eq("id", userId) }
                limit(1)
            }
            .decodeSingleOrNull()

    suspend fun saveProfile(input: ProfileInput): Profile =
        postgrest["profiles"]
            .upsert(input) {
                select()
            }
            .decodeSingle()

    /**
     * Exact-number discovery used by the "new chat" flow. This is deliberately
     * exact-match only; no prefix search or address-book enumeration is exposed.
     */
    suspend fun findByPhone(phone: String): Profile? =
        postgrest
            .rpc(
                function = "find_profile_by_phone",
                parameters = buildJsonObject { put("lookup_phone", phone) },
            )
            .decodeSingleOrNull()
}
