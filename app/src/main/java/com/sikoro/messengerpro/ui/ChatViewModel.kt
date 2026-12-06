package com.sikoro.messengerpro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sikoro.messengerpro.data.AuthRepository
import com.sikoro.messengerpro.data.ChatRepository
import com.sikoro.messengerpro.data.Message
import com.sikoro.messengerpro.data.MessageTimeline
import com.sikoro.messengerpro.data.toUserMessage
import com.sikoro.messengerpro.util.MessageValidation
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val loading: Boolean = true,
    val title: String = "Chat",
    val messages: List<Message> = emptyList(),
    val draft: String = "",
    val sending: Boolean = false,
    val loadingOlder: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
    val currentUserId: String? = null,
)

class ChatViewModel(private val conversationId: String) : ViewModel() {
    private val chatRepository = ChatRepository()
    private val authRepository = AuthRepository()
    private val _state = MutableStateFlow(
        ChatUiState(currentUserId = authRepository.currentUserId),
    )
    val state = _state.asStateFlow()

    init {
        load()
        observeIncoming()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                val conversation = chatRepository.conversation(conversationId)
                val page = chatRepository.latestPage(conversationId)
                conversation to page
            }.onSuccess { (conversation, page) ->
                _state.update {
                    it.copy(
                        loading = false,
                        title = conversation.title,
                        messages = page,
                        hasMore = MessageTimeline.hasOlderPage(page.size),
                        error = null,
                    )
                }
                markRead()
            }.onFailure { throwable ->
                _state.update {
                    it.copy(loading = false, error = throwable.toUserMessage())
                }
            }
        }
    }

    /**
     * Load one older page, keyed by the oldest loaded timestamp. Duplicated
     * boundary rows are removed by [MessageTimeline.merge]; a short page, or a
     * full page that added nothing new, ends pagination instead of showing a
     * "load more" control forever.
     */
    fun loadOlder() {
        val current = _state.value
        if (current.loadingOlder || !current.hasMore) return
        val cursor = MessageTimeline.oldestCursor(current.messages) ?: return
        val knownIds = current.messages.mapTo(HashSet(current.messages.size)) { it.id }
        // Flip the guard before launching so a double tap cannot start two pages.
        _state.update { it.copy(loadingOlder = true, error = null) }
        viewModelScope.launch {
            runCatching { chatRepository.pageBefore(conversationId, cursor) }
                .onSuccess { older ->
                    _state.update { state ->
                        state.copy(
                            loadingOlder = false,
                            messages = MessageTimeline.merge(state.messages, older),
                            hasMore = MessageTimeline.hasOlderPage(older.size) &&
                                MessageTimeline.advancesHistory(knownIds, older),
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loadingOlder = false, error = throwable.toUserMessage())
                    }
                }
        }
    }

    /**
     * Converge to server truth after a realtime reconnect. While only the newest
     * page is loaded the list is replaced, which also drops rows deleted
     * server-side; once older pages exist the resync merges instead.
     */
    fun resync() {
        viewModelScope.launch {
            runCatching { chatRepository.latestPage(conversationId) }
                .onSuccess { page ->
                    _state.update { state ->
                        val singlePage = MessageTimeline.isSinglePage(state.messages)
                        state.copy(
                            messages = if (singlePage) {
                                page
                            } else {
                                MessageTimeline.merge(state.messages, page)
                            },
                            hasMore = if (singlePage) {
                                MessageTimeline.hasOlderPage(page.size)
                            } else {
                                state.hasMore
                            },
                        )
                    }
                }
        }
    }

    fun updateDraft(value: String) {
        _state.update { it.copy(draft = value) }
    }

    fun send() {
        val current = _state.value
        val senderId = current.currentUserId
        if (current.sending) return

        val validationError = MessageValidation.validateTextBody(current.draft)
        if (validationError != null) {
            _state.update { it.copy(error = validationError) }
            return
        }
        if (senderId == null) {
            _state.update { it.copy(error = "You must be signed in to send a message.") }
            return
        }
        val body = MessageValidation.normalizeTextBody(current.draft)

        // Flip the guard before launching so a double tap cannot send twice.
        _state.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val clientId = UUID.randomUUID().toString()
            runCatching {
                val sent = chatRepository.sendMessage(
                    conversationId = conversationId,
                    senderId = senderId,
                    body = body,
                    clientId = clientId,
                )
                chatRepository.message(sent.id) ?: sent
            }.onSuccess { sent ->
                _state.update {
                    it.copy(
                        sending = false,
                        draft = "",
                        messages = MessageTimeline.merge(it.messages, listOf(sent)),
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(sending = false, error = throwable.toUserMessage())
                }
            }
        }
    }

    fun retry() = load()

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun markRead() {
        viewModelScope.launch {
            runCatching { chatRepository.markConversationRead(conversationId) }
        }
    }

    /**
     * Subscribe to inserts. Every re-subscription after the first triggers a
     * resync, because inserts can be missed while the socket is down. Retries
     * are bounded and back off, and the timeline still works through [retry]
     * when realtime gives up entirely.
     */
    private fun observeIncoming() {
        viewModelScope.launch {
            var subscriptions = 0
            chatRepository.messageEvents(conversationId)
                .onStart {
                    if (subscriptions > 0) resync()
                    subscriptions += 1
                }
                .retryWhen { _, attempt ->
                    if (attempt >= MAX_REALTIME_RETRIES) {
                        false
                    } else {
                        delay(realtimeBackoffMillis(attempt))
                        true
                    }
                }
                .catch { /* The timeline stays usable through the retry action. */ }
                .collect { incoming ->
                    val message = if (incoming.senderName == null) {
                        runCatching { chatRepository.message(incoming.id) }.getOrNull() ?: incoming
                    } else {
                        incoming
                    }
                    _state.update { state ->
                        state.copy(
                            messages = MessageTimeline.merge(state.messages, listOf(message)),
                            error = null,
                        )
                    }
                    markRead()
                }
        }
    }

    companion object {
        private const val MAX_REALTIME_RETRIES = 5L

        private fun realtimeBackoffMillis(attempt: Long): Long =
            (1_000L * (attempt + 1)).coerceAtMost(10_000L)

        fun factory(conversationId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(conversationId) }
        }
    }
}
