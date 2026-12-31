package com.example.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.repository.AuthRepository
import com.example.domain.model.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val resetProfileId: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferences: SessionPreferences
) : ViewModel() {

    val session: StateFlow<SessionContext?> = authRepository.session
    val isRestoring: StateFlow<Boolean> = authRepository.isRestoring
    val onboardingDone: StateFlow<Boolean> = preferences.onboardingDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val hasAnyAccount: StateFlow<Boolean> = authRepository.observeHasAnyAccount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.restoreSession()
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingDone()
        }
    }

    fun login(email: String, password: String, rememberMe: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.login(email, password, rememberMe)
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState(errorMessage = err.message ?: "Connexion impossible.")
                }
            )
        }
    }

    fun registerCreateAssociation(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        associationName: String,
        associationAddress: String,
        rememberMe: Boolean,
        onSuccess: () -> Unit
    ) {
        if (password != confirmPassword) {
            _uiState.value = AuthUiState(errorMessage = "Les mots de passe ne correspondent pas.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.registerCreatingAssociation(
                firstName = firstName,
                lastName = lastName,
                email = email,
                phone = phone,
                password = password,
                associationName = associationName,
                associationAddress = associationAddress,
                rememberMe = rememberMe
            )
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState(errorMessage = err.message ?: "Inscription impossible.")
                }
            )
        }
    }

    fun registerJoinAssociation(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        associationCode: String,
        rememberMe: Boolean,
        onSuccess: () -> Unit
    ) {
        if (password != confirmPassword) {
            _uiState.value = AuthUiState(errorMessage = "Les mots de passe ne correspondent pas.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.registerJoiningAssociation(
                firstName = firstName,
                lastName = lastName,
                email = email,
                phone = phone,
                password = password,
                associationCode = associationCode,
                rememberMe = rememberMe
            )
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState(errorMessage = err.message ?: "Adhésion impossible.")
                }
            )
        }
    }

    fun verifyForReset(email: String, phone: String, onVerified: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.verifyAccountForReset(email, phone)
            result.fold(
                onSuccess = { profileId ->
                    _uiState.value = AuthUiState(resetProfileId = profileId)
                    onVerified()
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState(errorMessage = err.message ?: "Vérification impossible.")
                }
            )
        }
    }

    fun resetPassword(newPassword: String, confirmPassword: String, onDone: () -> Unit) {
        val profileId = _uiState.value.resetProfileId
        if (profileId == null) {
            _uiState.value = AuthUiState(errorMessage = "Veuillez recommencer la vérification.")
            return
        }
        if (newPassword != confirmPassword) {
            _uiState.value = AuthUiState(errorMessage = "Les mots de passe ne correspondent pas.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.resetPassword(profileId, newPassword)
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState(successMessage = "Mot de passe mis à jour. Connectez-vous.")
                    onDone()
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Réinitialisation impossible."
                    )
                }
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}
