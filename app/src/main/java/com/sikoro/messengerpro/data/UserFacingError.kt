package com.sikoro.messengerpro.data

const val GENERIC_ERROR = "Something went wrong. Check your connection and try again."

fun Throwable.toUserMessage(): String {
    val raw = message?.lowercase().orEmpty()
    return when {
        raw.contains("timeout") || raw.contains("timed out") ->
            "The request timed out. Check your connection and try again."
        raw.contains("network") || raw.contains("unable to resolve host") || raw.contains("connect") ->
            "No connection to the server. Check your network and retry."
        raw.contains("invalid") && raw.contains("phone") ->
            "That phone number was rejected. Check the country code and number."
        raw.contains("token") && (raw.contains("expired") || raw.contains("invalid")) ->
            "That code is invalid or expired. Request a new one."
        raw.contains("rate limit") || raw.contains("too many") ->
            "Too many attempts. Wait a moment before trying again."
        raw.contains("duplicate key") ->
            "That record already exists."
        raw.isBlank() -> GENERIC_ERROR
        else -> "Request failed: ${message?.take(180) ?: GENERIC_ERROR}"
    }
}
