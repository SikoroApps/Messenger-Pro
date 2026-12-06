package com.sikoro.messengerpro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageTimelineTest {

    private fun message(id: String, at: String, body: String = id) = Message(
        id = id,
        conversationId = "c1",
        senderId = "s1",
        body = body,
        createdAt = at,
    )

    @Test
    fun `merge orders messages chronologically`() {
        val merged = MessageTimeline.merge(
            listOf(message("b", "2026-12-06T10:00:02Z")),
            listOf(
                message("a", "2026-12-06T10:00:01Z"),
                message("c", "2026-12-06T10:00:03Z"),
            ),
        )
        assertEquals(listOf("a", "b", "c"), merged.map { it.id })
    }

    @Test
    fun `realtime duplicate does not grow the list`() {
        val existing = listOf(
            message("a", "2026-12-06T10:00:01Z"),
            message("b", "2026-12-06T10:00:02Z"),
        )
        val merged = MessageTimeline.merge(
            existing,
            listOf(message("b", "2026-12-06T10:00:02Z")),
        )
        assertEquals(2, merged.size)
        assertEquals(listOf("a", "b"), merged.map { it.id })
    }

    @Test
    fun `newer copy replaces a stale row`() {
        val stale = message("a", "2026-12-06T10:00:01Z", body = "before edit")
        val fresh = stale.copy(body = "after edit")
        val merged = MessageTimeline.merge(listOf(stale), listOf(fresh))
        assertEquals(1, merged.size)
        assertEquals("after edit", merged.single().body)
    }

    @Test
    fun `older page is placed before the loaded newest page`() {
        val newest = listOf(message("c", "2026-12-06T10:00:03Z"))
        val older = listOf(
            message("a", "2026-12-06T10:00:01Z"),
            message("b", "2026-12-06T10:00:02Z"),
        )
        val merged = MessageTimeline.merge(newest, older)
        assertEquals(listOf("a", "b", "c"), merged.map { it.id })
        assertEquals(newest.single(), merged.last())
    }

    @Test
    fun `resync page merges into loaded history without duplicates`() {
        val history = listOf(
            message("a", "2026-12-06T10:00:01Z"),
            message("b", "2026-12-06T10:00:02Z"),
        )
        val resync = listOf(
            message("b", "2026-12-06T10:00:02Z"),
            message("c", "2026-12-06T10:00:03Z"),
        )
        val merged = MessageTimeline.merge(history, resync)
        assertEquals(listOf("a", "b", "c"), merged.map { it.id })
    }

    @Test
    fun `merge tolerates empty inputs`() {
        assertTrue(MessageTimeline.merge(emptyList(), emptyList()).isEmpty())
        val one = listOf(message("a", "2026-12-06T10:00:01Z"))
        assertEquals(one, MessageTimeline.merge(one, emptyList()))
        assertEquals(one, MessageTimeline.merge(emptyList(), one))
    }

    @Test
    fun `equal timestamps order deterministically by id`() {
        val at = "2026-12-06T10:00:00Z"
        val merged = MessageTimeline.merge(
            listOf(message("b", at)),
            listOf(message("a", at)),
        )
        assertEquals(listOf("a", "b"), merged.map { it.id })
    }

    @Test
    fun `only a full page signals more history`() {
        assertTrue(MessageTimeline.hasOlderPage(50, 50))
        assertTrue(MessageTimeline.hasOlderPage(51, 50))
        assertFalse(MessageTimeline.hasOlderPage(49, 50))
        assertFalse(MessageTimeline.hasOlderPage(0, 50))
        assertFalse(MessageTimeline.hasOlderPage(10, 0))
    }

    @Test
    fun `oldest cursor is the keyset for the next page`() {
        assertNull(MessageTimeline.oldestCursor(emptyList()))
        val messages = listOf(
            message("c", "2026-12-06T10:00:03Z"),
            message("a", "2026-12-06T10:00:01Z"),
        )
        assertEquals("2026-12-06T10:00:01Z", MessageTimeline.oldestCursor(messages))
    }

    @Test
    fun `an older page that only repeats known rows ends pagination`() {
        val known = listOf(
            message("a", "2026-12-06T10:00:01Z"),
            message("b", "2026-12-06T10:00:02Z"),
        )
        val knownIds = known.mapTo(HashSet()) { it.id }
        assertFalse(MessageTimeline.advancesHistory(knownIds, known))
        assertTrue(
            MessageTimeline.advancesHistory(
                knownIds,
                listOf(message("a", "2026-12-06T10:00:01Z"), message("0", "2026-12-06T09:59:59Z")),
            ),
        )
        assertFalse(MessageTimeline.advancesHistory(knownIds, emptyList()))
    }

    @Test
    fun `single page boundary decides replace versus merge`() {
        val page = List(50) { index ->
            message("m$index", "2026-12-06T10:00:00Z")
        }
        assertTrue(MessageTimeline.isSinglePage(page))
        assertFalse(MessageTimeline.isSinglePage(page + message("extra", "2026-12-06T11:00:00Z")))
        assertTrue(MessageTimeline.isSinglePage(emptyList()))
    }
}
