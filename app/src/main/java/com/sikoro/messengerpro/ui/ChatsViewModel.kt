package com.sikoro.messengerpro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sikoro.messengerpro.data.ChatRepository
import com.sikoro.messengerpro.data.ConversationSummary
import com.sikoro.messengerpro.data.ProfileRepository
import com.sikoro.messengerpro.data.toUserMessage
import com.sikoro.messengerpro.util.PhoneNumbers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val loading: Boolean = true,
    val conversations: List<ConversationSummary> = emptyList(),
    val error: String? = null,
    val startingChat: Boolean = false,
    val openConversationId: String? = null,
)

class ChatsViewModel : ViewModel() {
    private val chatRepository = ChatRepository()
    private val profileRepository = ProfileRepository()
    private val _state = MutableStateFlow(ChatsUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { chatRepository.listConversations() }
                .onSuccess { conversations ->
                    _state.update {
                        it.copy(
                            loading = false,
                            conversations = conversations.sortedByDescending { chat ->
                                chat.lastMessageAt.orEmpty()
                            },
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.toUserMessage())
                    }
                }
        }
    }

    fun startChat(internationalPhone: String) {
        val phone = internationalPhone.trim()
        if (!PhoneNumbers.isValidE164(phone)) {
            _state.update { it.copy(error = "Enter a full international number, for example +254712345678.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(startingChat = true, error = null) }
            runCatching {
                val profile = profileRepository.findByPhone(phone)
                    ?: error("No Messenger Pro account was found for that number.")
                chatRepository.directConversation(profile.id)
            }.onSuccess { conversationId ->
                _state.update { it.copy(startingChat = false, openConversationId = conversationId) }
                refresh()
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        startingChat = false,
                        error = if (throwable.message?.startsWith("No Messenger") == true) {
                            throwable.message
                        } else {
                            throwable.toUserMessage()
                        },
                    )
                }
            }
        }
    }

    fun consumeOpenConversation() {
        _state.update { it.copy(openConversationId = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
