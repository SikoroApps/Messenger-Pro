package com.sikoro.messengerpro.util

/** A single user-facing rationale for a sensitive Android permission. */
data class PermissionRationale(
    val permission: String,
    val title: String,
    val explanation: String,
)

/**
 * MP-0004: every sensitive runtime permission declared by the app has an
 * explicit, user-readable reason. Permission gates must render these before
 * requesting access; no permission is requested silently.
 */
object PermissionRationales {
    val all: List<PermissionRationale> = listOf(
        PermissionRationale(
            permission = "android.permission.READ_CONTACTS",
            title = "Contacts",
            explanation = "Used only when you choose to find friends who already use Messenger Pro. Your address book is matched on-device and is never uploaded as a contact list.",
        ),
        PermissionRationale(
            permission = "android.permission.CAMERA",
            title = "Camera",
            explanation = "Used only when you take a photo or start a video call. The camera stays off until you start one of those actions.",
        ),
        PermissionRationale(
            permission = "android.permission.RECORD_AUDIO",
            title = "Microphone",
            explanation = "Used only when you record a voice message or join a voice/video call. Recording starts only after you tap record or join.",
        ),
        PermissionRationale(
            permission = "android.permission.POST_NOTIFICATIONS",
            title = "Notifications",
            explanation = "Used to tell you about new messages and calls. You can turn notifications off at any time in Android settings.",
        ),
        PermissionRationale(
            permission = "android.permission.READ_MEDIA_IMAGES",
            title = "Photos",
            explanation = "Used only when you pick an image to send or set as your profile photo. The app reads the item you select, not your whole library.",
        ),
        PermissionRationale(
            permission = "android.permission.READ_MEDIA_VIDEO",
            title = "Videos",
            explanation = "Used only when you pick a video to send. The app reads the item you select, not your whole library.",
        ),
        PermissionRationale(
            permission = "android.permission.READ_EXTERNAL_STORAGE",
            title = "Files on older Android",
            explanation = "Used on Android 12 and older only when you pick a file, image or video to share. Newer Android versions use the scoped photo and video pickers instead.",
        ),
        PermissionRationale(
            permission = "android.permission.FOREGROUND_SERVICE_MICROPHONE",
            title = "Calls in the background",
            explanation = "Used to keep an active voice or video call running while you use another app. It is never used to record outside an active call.",
        ),
        PermissionRationale(
            permission = "android.permission.FOREGROUND_SERVICE_CAMERA",
            title = "Video in the background",
            explanation = "Used to keep an active video call running while you use another app. The camera is active only during that call.",
        ),
    )

    fun forPermission(permission: String): PermissionRationale? =
        all.firstOrNull { it.permission == permission }

    val coveredPermissions: Set<String>
        get() = all.map { it.permission }.toSet()
}
