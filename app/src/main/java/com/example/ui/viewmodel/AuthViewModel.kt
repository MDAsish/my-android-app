package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.model.AppLanguage
import com.example.data.model.UserEntity
import com.example.data.repository.StoreRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModel(
    private val repository: StoreRepository,
    private val prefs: PreferencesManager
) : ViewModel() {

    val ownerCount: StateFlow<Int> = repository.ownerCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1)

    val activeUsers: StateFlow<List<UserEntity>> = repository.activeUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentUser: StateFlow<UserEntity?> = prefs.loggedInUserId
        .flatMapLatest { uid ->
            if (uid == null) flowOf(null) else repository.observeUserById(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val language: StateFlow<AppLanguage> = prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.BENGALI)

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
            prefs.setLanguage(next)
        }
    }

    fun clearError() {
        _authError.value = null
    }

    fun registerInitialOwner(fullName: String, username: String, pin: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            repository.registerInitialOwner(fullName, username, pin)
                .onSuccess { owner ->
                    prefs.setLoggedInUserId(owner.id)
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "Failed to create Owner account"
                }
            _isLoading.value = false
        }
    }

    fun login(username: String, pin: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            repository.login(username, pin)
                .onSuccess { user ->
                    prefs.setLoggedInUserId(user.id)
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "Login failed"
                }
            _isLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.setLoggedInUserId(null)
        }
    }
}
