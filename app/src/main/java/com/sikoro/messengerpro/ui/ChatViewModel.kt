package com.sikoro.messengerpro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sikoro.messengerpro.data.AuthRepository
import com.sikoro.messengerpro.data.ChatRepository
import com.sikoro.messengerpro.data.Message
import com.sikoro.messengerpro.data.toUserMessage
import com.sikoro.messengerpro.util.MessageValidation
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val loading: Boolean = true,
    val title: String = "Chat",
    val messages: List<Message> = emptyList(),
    val draft: String = "",
    val sending: Boolean = false,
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
                val messages = chatRepository.messages(conversationId)
                conversation to messages
            }.onSuccess { (conversation, messages) ->
                _state.update {
                    it.copy(
                        loading = false,
                        title = conversation.title,
                        messages = messages,
                        error = null,
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(loading = false, error = throwable.toUserMessage())
                }
            }
        }
    }

    private fun observeIncoming() {
        viewModelScope.launch {
            chatRepository.messageEvents(conversationId)
                .catch { /* The timeline still works through manual refresh. */ }
                .collect { incoming ->
                    val message = if (incoming.senderName == null) {
                        runCatching { chatRepository.message(incoming.id) }.getOrNull() ?: incoming
                    } else {
                        incoming
                    }
                    merge(message)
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

        viewModelScope.launch {
            _state.update { it.copy(sending = true, error = null) }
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
                merge(sent)
                _state.update { it.copy(sending = false, draft = "") }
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

    private fun merge(message: Message) {
        _state.update { current ->
            val withoutDuplicate = current.messages.filterNot { it.id == message.id }
            current.copy(
                messages = (withoutDuplicate + message).sortedBy { it.createdAt },
                error = null,
            )
        }
    }

    companion object {
        fun factory(conversationId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(conversationId) }
        }
    }
}
