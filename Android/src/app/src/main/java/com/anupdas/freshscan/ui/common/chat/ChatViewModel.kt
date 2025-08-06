/*
 * Copyright 2025 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.anupdas.freshscan.ui.common.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anupdas.freshscan.common.ResponseProcessor
import com.anupdas.freshscan.common.processLlmResponse
import com.anupdas.freshscan.data.Model
import com.anupdas.freshscan.data.Task
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.graphics.Bitmap

private const val TAG = "AGChatViewModel"

data class ChatUiState(
  /** Indicates whether the runtime is currently processing a message. */
  val inProgress: Boolean = false,

  /** Indicates whether language processing is happening after model inference. */
  val languageProcessing: Boolean = false,

  /** Indicates whether the session is being reset. */
  val isResettingSession: Boolean = false,

  /**
   * Indicates whether the model is preparing (before outputting any result and after initializing).
   */
  val preparing: Boolean = false,

  /** A map of model names to lists of chat messages. */
  val messagesByModel: Map<String, MutableList<ChatMessage>> = mapOf(),

  /** A map of model names to the currently streaming chat message. */
  val streamingMessagesByModel: Map<String, ChatMessage> = mapOf(),

  /*
   * A map of model names to a map of chat messages to a boolean indicating whether the message is
   * showing the stats below it.
   */
  val showingStatsByModel: Map<String, MutableSet<ChatMessage>> = mapOf(),
)

/** ViewModel responsible for managing the chat UI state and handling chat-related operations. */
abstract class ChatViewModel(val task: Task) : ViewModel() {
  private val _uiState = MutableStateFlow(createUiState(task = task))
  val uiState = _uiState.asStateFlow()

  private val _pickedImages = MutableStateFlow<List<Bitmap>>(emptyList())
  val pickedImages = _pickedImages.asStateFlow()

  fun setPickedImages(images: List<Bitmap>) {
    Log.d("ChatViewModel", "setPickedImages: images.size=${images.size}")
    _pickedImages.value = images
  }

  fun clearPickedImages() {
    _pickedImages.value = emptyList()
  }

  fun addMessage(model: Model, message: ChatMessage) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList()
    if (newMessages != null) {
      newMessagesByModel[model.name] = newMessages
      // Remove prompt template message if it is the current last message.
      if (newMessages.size > 0 && newMessages.last().type == ChatMessageType.PROMPT_TEMPLATES) {
        newMessages.removeAt(newMessages.size - 1)
      }
      newMessages.add(message)
    }
    _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
  }

  fun insertMessageAfter(model: Model, anchorMessage: ChatMessage, messageToAdd: ChatMessage) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList()
    if (newMessages != null) {
      newMessagesByModel[model.name] = newMessages
      // Find the index of the anchor message
      val anchorIndex = newMessages.indexOf(anchorMessage)
      if (anchorIndex != -1) {
        // Insert the new message after the anchor message
        newMessages.add(anchorIndex + 1, messageToAdd)
      }
    }
    _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
  }

  fun removeMessageAt(model: Model, index: Int) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList()
    if (newMessages != null) {
      newMessagesByModel[model.name] = newMessages
      newMessages.removeAt(index)
    }
    _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
  }

  fun removeLastMessage(model: Model) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList() ?: mutableListOf()
    if (newMessages.size > 0) {
      newMessages.removeAt(newMessages.size - 1)
    }
    newMessagesByModel[model.name] = newMessages
    _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
  }

  fun clearAllMessages(model: Model) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    newMessagesByModel[model.name] = mutableListOf()
    _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
  }

  fun getLastMessage(model: Model): ChatMessage? {
    return (_uiState.value.messagesByModel[model.name] ?: listOf()).lastOrNull()
  }

  fun updateLastTextMessageContentIncrementally(
    model: Model,
    partialContent: String,
    latencyMs: Float,
    language: String = "English"  // Add language parameter with default value
  ) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList() ?: mutableListOf()
    if (newMessages.size > 0) {
      val lastMessage = newMessages.last()
      if (lastMessage is ChatMessageText) {
        // If this is the final chunk (done), handle language processing separately
        val isDone = latencyMs >= 0
        if (isDone) {
          Log.d(TAG, "Final chunk received, starting language processing flow")
          
          // First, add the language processing message and update UI
          setLanguageProcessing(true)
          newMessages.add(ChatMessageLanguageProcessing(accelerator = lastMessage.accelerator))
          newMessagesByModel[model.name] = newMessages
          _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
          
          Log.d(TAG, "Added language processing message, messages count: ${newMessages.size}")
          
          // Launch async language processing
          processLanguageAsync(model, partialContent, latencyMs, language, lastMessage)
          return
        }
        
        // For streaming chunks (not done), just process normally
        // First process the LLM response for thinking tags
        val processedLlmResponse = processLlmResponse(response = "${lastMessage.content}${partialContent}")
        // Then process the streaming response with current language
        val finalContent = ResponseProcessor.processStreamingResponse(
          chunk = processedLlmResponse,
          isDone = false,
          language = language
        )
        val newLastMessage =
          ChatMessageText(
            content = finalContent,
            side = lastMessage.side,
            latencyMs = latencyMs,
            accelerator = lastMessage.accelerator,
          )
        newMessages.removeAt(newMessages.size - 1)
        newMessages.add(newLastMessage)
      }
    }
    newMessagesByModel[model.name] = newMessages
    val newUiState = _uiState.value.copy(messagesByModel = newMessagesByModel)
    _uiState.update { newUiState }
  }

  private fun processLanguageAsync(
    model: Model,
    partialContent: String,
    latencyMs: Float,
    language: String,
    lastMessage: ChatMessageText
  ) {
    // Use coroutine to allow UI to update before processing
    viewModelScope.launch {
      Log.d(TAG, "Starting language processing for model: ${model.name}")
      
      // Do the actual language processing first (it's fast)
      val processedLlmResponse = processLlmResponse(response = "${lastMessage.content}${partialContent}")
      val finalContent = ResponseProcessor.processStreamingResponse(
        chunk = processedLlmResponse,
        isDone = true,
        language = language
      )
      
      Log.d(TAG, "Language processing done, now simulating processing time for UI")
      
      // Simulate realistic language processing time (2-3 seconds)
      val processingTime = if (finalContent != processedLlmResponse) {
        // If language processing actually changed something, show longer processing
        2500L 
      } else {
        // If no change, shorter processing time
        1500L
      }
      
      delay(processingTime)
      
      Log.d(TAG, "Simulated processing complete, updating UI with final result")
      
      // Update UI with final result and remove language processing message
      val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
      val newMessages = newMessagesByModel[model.name]?.toMutableList() ?: mutableListOf()
      
      Log.d(TAG, "Messages before cleanup: ${newMessages.size}, last message type: ${newMessages.lastOrNull()?.type}")
      
      // Remove language processing message (should be last)
      if (newMessages.lastOrNull() is ChatMessageLanguageProcessing) {
        newMessages.removeAt(newMessages.size - 1)
        Log.d(TAG, "Removed language processing message")
      }
      
      // Update the text message with final processed content
      if (newMessages.size > 0 && newMessages.last() is ChatMessageText) {
        val newLastMessage = ChatMessageText(
          content = finalContent,
          side = lastMessage.side,
          latencyMs = latencyMs,
          accelerator = lastMessage.accelerator,
        )
        newMessages.removeAt(newMessages.size - 1)
        newMessages.add(newLastMessage)
        Log.d(TAG, "Updated final message content")
      }
      
      newMessagesByModel[model.name] = newMessages
      _uiState.update { _uiState.value.copy(messagesByModel = newMessagesByModel) }
      setLanguageProcessing(false)
      setInProgress(false)  // Turn off main progress indicator after language processing completes
      Log.d(TAG, "Language processing UI update complete")
    }
  }

  fun updateLastTextMessageLlmBenchmarkResult(
    model: Model,
    llmBenchmarkResult: ChatMessageBenchmarkLlmResult,
  ) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList() ?: mutableListOf()
    if (newMessages.size > 0) {
      val lastMessage = newMessages.last()
      if (lastMessage is ChatMessageText) {
        lastMessage.llmBenchmarkResult = llmBenchmarkResult
        newMessages.removeAt(newMessages.size - 1)
        newMessages.add(lastMessage)
      }
    }
    newMessagesByModel[model.name] = newMessages
    val newUiState = _uiState.value.copy(messagesByModel = newMessagesByModel)
    _uiState.update { newUiState }
  }

  fun replaceLastMessage(model: Model, message: ChatMessage, type: ChatMessageType) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList() ?: mutableListOf()
    if (newMessages.size > 0) {
      val index = newMessages.indexOfLast { it.type == type }
      if (index >= 0) {
        newMessages[index] = message
      }
    }
    newMessagesByModel[model.name] = newMessages
    val newUiState = _uiState.value.copy(messagesByModel = newMessagesByModel)
    _uiState.update { newUiState }
  }

  fun replaceMessage(model: Model, index: Int, message: ChatMessage) {
    val newMessagesByModel = _uiState.value.messagesByModel.toMutableMap()
    val newMessages = newMessagesByModel[model.name]?.toMutableList() ?: mutableListOf()
    if (newMessages.size > 0) {
      newMessages[index] = message
    }
    newMessagesByModel[model.name] = newMessages
    val newUiState = _uiState.value.copy(messagesByModel = newMessagesByModel)
    _uiState.update { newUiState }
  }

  fun updateStreamingMessage(model: Model, message: ChatMessage) {
    val newStreamingMessagesByModel = _uiState.value.streamingMessagesByModel.toMutableMap()
    newStreamingMessagesByModel[model.name] = message
    _uiState.update { _uiState.value.copy(streamingMessagesByModel = newStreamingMessagesByModel) }
  }

  fun setInProgress(inProgress: Boolean) {
    _uiState.update { _uiState.value.copy(inProgress = inProgress) }
  }

  fun setLanguageProcessing(languageProcessing: Boolean) {
    _uiState.update { _uiState.value.copy(languageProcessing = languageProcessing) }
  }

  fun setIsResettingSession(isResettingSession: Boolean) {
    _uiState.update { _uiState.value.copy(isResettingSession = isResettingSession) }
  }

  fun setPreparing(preparing: Boolean) {
    _uiState.update { _uiState.value.copy(preparing = preparing) }
  }

  fun addConfigChangedMessage(
    oldConfigValues: Map<String, Any>,
    newConfigValues: Map<String, Any>,
    model: Model,
  ) {
    Log.d(TAG, "Adding config changed message. Old: ${oldConfigValues}, new: $newConfigValues")
    val message =
      ChatMessageConfigValuesChange(
        model = model,
        oldValues = oldConfigValues,
        newValues = newConfigValues,
      )
    addMessage(message = message, model = model)
  }

  fun getMessageIndex(model: Model, message: ChatMessage): Int {
    return (_uiState.value.messagesByModel[model.name] ?: listOf()).indexOf(message)
  }

  fun isShowingStats(model: Model, message: ChatMessage): Boolean {
    return _uiState.value.showingStatsByModel[model.name]?.contains(message) ?: false
  }

  fun toggleShowingStats(model: Model, message: ChatMessage) {
    val newShowingStatsByModel = _uiState.value.showingStatsByModel.toMutableMap()
    val newShowingStats = newShowingStatsByModel[model.name]?.toMutableSet() ?: mutableSetOf()
    if (newShowingStats.contains(message)) {
      newShowingStats.remove(message)
    } else {
      newShowingStats.add(message)
    }
    newShowingStatsByModel[model.name] = newShowingStats
    _uiState.update { _uiState.value.copy(showingStatsByModel = newShowingStatsByModel) }
  }

  private fun createUiState(task: Task): ChatUiState {
    val messagesByModel: MutableMap<String, MutableList<ChatMessage>> = mutableMapOf()
    for (model in task.models) {
      val messages: MutableList<ChatMessage> = mutableListOf()
      if (model.llmPromptTemplates.isNotEmpty()) {
        messages.add(ChatMessagePromptTemplates(templates = model.llmPromptTemplates))
      }
      messagesByModel[model.name] = messages
    }
    return ChatUiState(messagesByModel = messagesByModel)
  }
}

