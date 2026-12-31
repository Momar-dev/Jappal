package com.example.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssociationEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.SessionPreferences
import com.example.data.repository.AssociationDataRepository
import com.example.data.repository.AuthRepository
import com.example.data.service.MediaStorageHelper
import com.example.domain.model.AppLanguage
import com.example.domain.model.AssociationUserAccess
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val association: AssociationEntity? = null,
    val users: List<AssociationUserAccess> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val language: AppLanguage = AppLanguage.FR,
    val currency: String = "FCFA",
    val notificationPrefs: NotificationPreferences = NotificationPreferences(),
    val message: String? = null,
    val isError: Boolean = false
)

class SettingsViewModel(
    private val session: SessionContext,
    private val authRepository: AuthRepository,
    private val dataRepository: AssociationDataRepository,
    private val preferences: SessionPreferences,
    private val mediaStorageHelper: MediaStorageHelper
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null)
    val message: StateFlow<Pair<String, Boolean>?> = _message.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(
            authRepository.observeAssociation(session.associationId),
            authRepository.observeAssociationUsers(session.associationId),
            dataRepository.observeAuditLogs(session.associationId)
        ) { a, u, l -> Triple(a, u, l) },
        combine(
            preferences.language,
            preferences.currency,
            preferences.notificationPreferences
        ) { lang, cur, np -> Triple(lang, cur, np) },
        _message
    ) { (assoc, users, logs), (lang, cur, np), msg ->
        SettingsUiState(
            association = assoc,
            users = users,
            auditLogs = logs,
            language = lang,
            currency = cur,
            notificationPrefs = np,
            message = msg?.first,
            isError = msg?.second ?: false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun clearMessage() {
        _message.value = null
    }

    fun saveMedia(uri: Uri, prefix: String): String? = mediaStorageHelper.copyPickerUriToInternal(uri, prefix)

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
            _message.value = "Langue active : ${language.label}" to false
        }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch {
            preferences.setCurrency(currency)
            _message.value = "Devise mise à jour : $currency" to false
        }
    }

    fun updateNotificationPrefs(prefs: NotificationPreferences) {
        viewModelScope.launch {
            preferences.updateNotificationPreferences(prefs)
        }
    }

    fun updateProfile(firstName: String, lastName: String, phone: String, avatarUri: String?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            authRepository.updateProfile(firstName, lastName, phone, avatarUri).fold(
                onSuccess = {
                    _message.value = "Profil mis à jour." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Modification impossible.") to true
                }
            )
        }
    }

    fun updateAssociation(
        name: String,
        description: String,
        phone: String,
        email: String,
        address: String,
        logoUri: String?,
        currency: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            authRepository.updateAssociation(name, description, phone, email, address, logoUri, currency).fold(
                onSuccess = {
                    _message.value = "Association mise à jour." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Modification impossible.") to true
                }
            )
        }
    }

    fun changePassword(current: String, newPass: String, confirm: String, onSuccess: () -> Unit) {
        if (newPass != confirm) {
            _message.value = "Les mots de passe ne correspondent pas." to true
            return
        }
        viewModelScope.launch {
            authRepository.changePassword(current, newPass).fold(
                onSuccess = {
                    _message.value = "Mot de passe modifié." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Changement impossible.") to true
                }
            )
        }
    }

    fun updateUserRole(membershipId: String, role: UserRole) {
        viewModelScope.launch {
            authRepository.updateUserRole(membershipId, role).fold(
                onSuccess = { _message.value = "Rôle mis à jour." to false },
                onFailure = { _message.value = (it.message ?: "Action refusée.") to true }
            )
        }
    }

    fun createUserAccess(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        tempPassword: String,
        role: UserRole,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            authRepository.createUserAccess(firstName, lastName, email, phone, tempPassword, role).fold(
                onSuccess = {
                    _message.value = "Compte utilisateur créé." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Création impossible.") to true
                }
            )
        }
    }
}
