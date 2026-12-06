package com.sikoro.messengerpro.data

/**
 * MP-0131/MP-0137: pure ordering, de-duplication and pagination rules for the
 * chat timeline.
 *
 * The screen keeps exactly one list keyed by message id. Realtime inserts, an
 * older page and a reconnect resync all go through [merge], so a reconnect can
 * never duplicate rows or move a message that the server already placed.
 */
object MessageTimeline {
    /** Rows requested per page. Small enough for a fast first paint. */
    const val PAGE_SIZE = 50

    /** Server order: `created_at` ascending, with a deterministic id tie-break. */
    private val ORDER = compareBy<Message>({ it.createdAt }, { it.id })

    /**
     * Merge a page or a realtime insert into the loaded timeline.
     * Later copies win, so a refreshed row replaces its stale version.
     */
    fun merge(existing: List<Message>, incoming: List<Message>): List<Message> {
        if (incoming.isEmpty() && existing.isEmpty()) return emptyList()
        val byId = LinkedHashMap<String, Message>(existing.size + incoming.size)
        for (message in existing) byId[message.id] = message
        for (message in incoming) byId[message.id] = message
        return byId.values.sortedWith(ORDER)
    }

    /**
     * A page is "full" when the server may still hold older rows. A short page
     * is the honest end of history; no further request is made.
     */
    fun hasOlderPage(pageSize: Int, requested: Int = PAGE_SIZE): Boolean =
        requested > 0 && pageSize >= requested

    /** Oldest loaded timestamp, used as the keyset cursor for the next page. */
    fun oldestCursor(messages: List<Message>): String? =
        messages.minOfOrNull { it.createdAt }

    /**
     * True when an older page contributed at least one row that was not already
     * loaded. The cursor boundary row repeats on every `lte` page, so a page
     * made only of already-known rows means history has ended.
     */
    fun advancesHistory(knownIds: Set<String>, page: List<Message>): Boolean =
        page.any { it.id !in knownIds }

    /**
     * True while only the newest page is loaded. In that state a resync may
     * replace the list with server truth; once older pages are loaded the
     * resync merges instead so local history is not thrown away.
     */
    fun isSinglePage(messages: List<Message>, pageSize: Int = PAGE_SIZE): Boolean =
        messages.size <= pageSize
}
