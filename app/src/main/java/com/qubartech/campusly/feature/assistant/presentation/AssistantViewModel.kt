package com.qubartech.campusly.feature.assistant.presentation
import com.qubartech.campusly.feature.assistant.domain.PendingStructuredContext

import androidx.lifecycle.viewModelScope
import com.qubartech.campusly.feature.assistant.domain.AssistantChatRepository
import com.qubartech.campusly.core.model.ChatMessage
import com.qubartech.campusly.core.model.ChatRole
import com.qubartech.campusly.core.arch.MviViewModel
import com.qubartech.campusly.core.arch.UiState
import com.qubartech.campusly.core.arch.UiEvent
import com.qubartech.campusly.core.arch.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class AssistantUiState(
    val messages: List<ChatMessage> = emptyList(),
    val quickPrompts: List<String> = emptyList(),
    val inputText: String = "",
    val isLoading: Boolean = false,
    val pendingContext: PendingStructuredContext? = null
) : UiState

sealed interface AssistantEvent : UiEvent {
    data class InputChanged(val value: String) : AssistantEvent
    data class QuickPromptClicked(val prompt: String) : AssistantEvent
    data object SendClicked : AssistantEvent
}

sealed interface AssistantEffect : UiEffect {
    data class ShowToast(val message: String) : AssistantEffect
}

@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val assistantRepository: AssistantChatRepository
) : MviViewModel<AssistantUiState, AssistantEvent, AssistantEffect>(
    AssistantUiState(
        messages = listOf(assistantRepository.welcomeMessage()),
        quickPrompts = emptyList()
    )
) {

    override fun handleEvent(event: AssistantEvent) {
        when (event) {
            is AssistantEvent.InputChanged -> {
                setState { copy(inputText = event.value) }
            }
            is AssistantEvent.QuickPromptClicked -> {
                setState { copy(inputText = event.prompt) }
            }
            AssistantEvent.SendClicked -> sendMessage()
        }
    }

    private fun sendMessage() {
        val state = currentState
        val text = state.inputText.trim()
        if (text.isBlank() || state.isLoading) return

        val userMessage = ChatMessage(
            id = System.nanoTime(),
            role = ChatRole.USER,
            text = text,
            timestamp = LocalTime.now().format(timeFormatter)
        )

        // Capture history before adding the new message, taking only the last 6 messages
        val historyForDetector = state.messages.takeLast(6)

        setState {
            copy(
                messages = messages + userMessage,
                inputText = "",
                isLoading = true
            )
        }

        viewModelScope.launch {
            val current = currentState
            val result = assistantRepository.handleUserMessage(
                userMessage = text,
                history = historyForDetector,
                pendingContext = current.pendingContext
            )

            setState {
                copy(
                    messages = messages + result.message,
                    isLoading = false,
                    pendingContext = result.pendingContext
                )
            }
        }
    }

    private companion object {
        val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
    }
}
