package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.JarvisApiClient
import com.example.data.db.ChatDatabase
import com.example.data.db.ChatMessageEntity
import com.example.data.db.ChatSessionEntity
import com.example.data.repository.JarvisRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class DateGroup {
    data class Group(val label: String, val sessions: List<ChatSessionEntity>)
}

class JarvisViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: JarvisRepository

    init {
        val database = ChatDatabase.getDatabase(application)
        repository = JarvisRepository(JarvisApiClient.apiService, database.chatDao())
        ensureInitialSession()
    }

    val allSessions: StateFlow<List<ChatSessionEntity>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _currentSessionId = MutableStateFlow<Long?>(null)
    val currentSessionId: StateFlow<Long?> = _currentSessionId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentMessages: StateFlow<List<ChatMessageEntity>> = _currentSessionId
        .flatMapLatest { sessionId ->
            if (sessionId != null) {
                repository.getMessagesForSession(sessionId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private fun ensureInitialSession() {
        viewModelScope.launch {
            val sessions = repository.allSessions.first()
            if (sessions.isEmpty()) {
                val newId = repository.createNewSession("New Conversation")
                _currentSessionId.value = newId
            } else {
                _currentSessionId.value = sessions.first().sessionId
            }
        }
    }

    fun onInputTextChanged(newText: String) {
        _inputText.value = newText
    }

    fun selectSession(sessionId: Long) {
        _currentSessionId.value = sessionId
        _errorMessage.value = null
    }

    fun startNewChat() {
        viewModelScope.launch {
            val newId = repository.createNewSession("New Conversation")
            _currentSessionId.value = newId
            _errorMessage.value = null
            _inputText.value = ""
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_currentSessionId.value == sessionId) {
                val remaining = allSessions.value.filter { it.sessionId != sessionId }
                if (remaining.isNotEmpty()) {
                    _currentSessionId.value = remaining.first().sessionId
                } else {
                    val newId = repository.createNewSession("New Conversation")
                    _currentSessionId.value = newId
                }
            }
        }
    }

    fun sendMessage() {
        val rawInput = _inputText.value.trim()
        if (rawInput.isEmpty()) return

        val sessionId = _currentSessionId.value ?: return
        _errorMessage.value = null
        _inputText.value = ""

        viewModelScope.launch {
            _isThinking.value = true
            val result = repository.sendTextMessage(sessionId, rawInput)
            _isThinking.value = false
            if (result.isFailure) {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Jarvis is thinking too hard, try again 🤖"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun getGroupedSessions(sessions: List<ChatSessionEntity>): List<DateGroup.Group> {
        if (sessions.isEmpty()) return emptyList()

        val now = Calendar.getInstance()
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val yesterdayStart = todayStart - (24 * 60 * 60 * 1000)

        val todaySessions = mutableListOf<ChatSessionEntity>()
        val yesterdaySessions = mutableListOf<ChatSessionEntity>()
        val earlierSessions = mutableListOf<ChatSessionEntity>()

        for (session in sessions) {
            when {
                session.updatedAt >= todayStart -> todaySessions.add(session)
                session.updatedAt >= yesterdayStart -> yesterdaySessions.add(session)
                else -> earlierSessions.add(session)
            }
        }

        val groups = mutableListOf<DateGroup.Group>()
        if (todaySessions.isNotEmpty()) groups.add(DateGroup.Group("Today", todaySessions))
        if (yesterdaySessions.isNotEmpty()) groups.add(DateGroup.Group("Yesterday", yesterdaySessions))
        if (earlierSessions.isNotEmpty()) groups.add(DateGroup.Group("Earlier", earlierSessions))
        return groups
    }
}
