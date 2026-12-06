package com.sikoro.messengerpro.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionRationalesTest {
    @Test fun `every sensitive manifest permission has a rationale`() {
        val expected = setOf(
            "android.permission.READ_CONTACTS",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.FOREGROUND_SERVICE_MICROPHONE",
            "android.permission.FOREGROUND_SERVICE_CAMERA",
        )
        assertTrue(PermissionRationales.coveredPermissions.containsAll(expected))
    }

    @Test fun `rationales are non-empty and unique`() {
        assertEquals(PermissionRationales.all.size, PermissionRationales.all.map { it.permission }.toSet().size)
        PermissionRationales.all.forEach { rationale ->
            assertTrue(rationale.permission.isNotBlank())
            assertTrue(rationale.title.isNotBlank())
            assertTrue(rationale.explanation.length >= 40)
        }
    }

    @Test fun `lookup returns the matching rationale`() {
        assertNotNull(PermissionRationales.forPermission("android.permission.RECORD_AUDIO"))
        assertNull(PermissionRationales.forPermission("android.permission.INTERNET"))
    }
}
