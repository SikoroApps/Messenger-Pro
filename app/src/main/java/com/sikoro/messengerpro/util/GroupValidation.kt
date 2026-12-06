package com.sikoro.messengerpro.util

/**
 * Pure validation for group titles, matching the server contract in
 * `public.create_group` (title length 2..120 after trimming). Kept separate so
 * it can be unit tested without a Supabase session or network.
 */
object GroupValidation {
    const val MIN_LENGTH = 2
    const val MAX_LENGTH = 120

    /** True only if [title], once trimmed, has length in [MIN_LENGTH]..[MAX_LENGTH]. */
    fun isValidTitle(title: String?): Boolean {
        if (title == null) return false
        val trimmed = title.trim()
        return trimmed.length in MIN_LENGTH..MAX_LENGTH
    }

    /** Normalized title for sending to the backend; throws on invalid input. */
    fun requireValidTitle(title: String): String {
        val trimmed = title.trim()
        require(isValidTitle(trimmed)) {
            "group title must be $MIN_LENGTH-$MAX_LENGTH characters"
        }
        return trimmed
    }
}
