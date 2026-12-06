package com.sikoro.messengerpro.util

/**
 * Client-side message composition validation matching the server `messages`
 * checks. Server-side RLS + DB constraints remain authoritative; this exists
 * to reject invalid input before any write attempt and to show a clear message.
 */
object MessageValidation {
    const val MAX_BODY_CHARS = 10_000
    const val MAX_CLIENT_ID_CHARS = 255

    /** Validate trimmed text body for a `text` message. Returns null if valid. */
    fun validateTextBody(body: String): String? {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return "Message cannot be empty."
        if (trimmed.codePointCount(0, trimmed.length) > MAX_BODY_CHARS) {
            return "Message is too long (maximum $MAX_BODY_CHARS characters)."
        }
        // Reject NUL/control characters that could break rendering or storage;
        // ordinary Unicode (including non-BMP) is allowed. PostgreSQL `length`
        // counts Unicode characters; Kotlin `length` counts UTF-16 units, so use
        // codePointCount for the boundary check.
        if (trimmed.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) {
            return "Message contains unsupported control characters."
        }
        return null
    }

    /** Client id used for idempotent insert de-duplication; non-blank, bounded. */
    fun validateClientId(clientId: String): String? {
        if (clientId.isBlank()) return "Missing client message id."
        if (clientId.length > MAX_CLIENT_ID_CHARS) return "Client message id is too long."
        if (clientId.any { it.isISOControl() }) return "Client message id contains control characters."
        return null
    }

    /** Normalize before sending; callers should check [validateTextBody] first. */
    fun normalizeTextBody(body: String): String = body.trim()
}
