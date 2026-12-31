package com.example.feature.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.DateFormatter
import com.example.data.local.NotificationEntity
import com.example.data.repository.AssociationDataRepository
import com.example.domain.model.NotificationType
import com.example.domain.model.SessionContext
import com.example.domain.security.PermissionGuard
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleTextField
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val items: List<NotificationEntity> = emptyList(),
    val message: String? = null,
    val isError: Boolean = false
)

class NotificationsViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null)

    val uiState: StateFlow<NotificationsUiState> = combine(
        dataRepository.observeNotifications(session.associationId, session.profileId),
        _message
    ) { items, msg ->
        NotificationsUiState(items = items, message = msg?.first, isError = msg?.second ?: false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationsUiState())

    fun markRead(id: String) {
        viewModelScope.launch {
            dataRepository.markNotificationRead(session.associationId, id)
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            dataRepository.markAllNotificationsRead(session.associationId, session.profileId)
        }
    }

    fun sendAnnouncement(title: String, message: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            dataRepository.sendAnnouncement(session, title, message).fold(
                onSuccess = {
                    _message.value = "Annonce diffusée." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Diffusion impossible.") to true
                }
            )
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

@Composable
fun NotificationsScreen(
    session: SessionContext,
    uiState: NotificationsUiState,
    onBack: (() -> Unit)?,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onSendAnnouncement: (String, String, () -> Unit) -> Unit,
    onClearMessage: () -> Unit
) {
    val canBroadcast = PermissionGuard.canSendReminders(session.role)
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    Scaffold(
        containerColor = BackgroundLight,
        floatingActionButton = {
            if (canBroadcast) {
                FloatingActionButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onClearMessage()
                        showAnnouncementDialog = true
                    },
                    containerColor = AccentGold,
                    contentColor = NavyDark
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = "Nouvelle annonce")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            JappaleScreenHeader(
                title = stringResource(R.string.nav_notifications),
                subtitle = "${uiState.items.count { !it.isRead }} non lue(s)",
                onBack = onBack,
                actions = {
                    if (uiState.items.any { !it.isRead }) {
                        IconButton(onClick = onMarkAllRead) {
                            Icon(Icons.Default.DoneAll, contentDescription = "Tout marquer lu", tint = PrimaryBlue)
                        }
                    }
                }
            )

            uiState.message?.let {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    InlineMessageBanner(it, isError = uiState.isError)
                }
            }

            if (uiState.items.isEmpty()) {
                JappaleEmptyState(
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.empty_notifications_title),
                    description = stringResource(R.string.empty_notifications_desc)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.items, key = { it.id }) { notif ->
                        val type = NotificationType.fromKey(notif.type)
                        val (icon, tint, bg) = when (type) {
                            NotificationType.PAYMENT_CONFIRMED -> Triple(Icons.Default.CheckCircle, SuccessGreen, SuccessGreenSoft)
                            NotificationType.PAYMENT_RECORDED -> Triple(Icons.Default.Payments, PrimaryBlue, PrimaryBlueLight)
                            NotificationType.OVERDUE -> Triple(Icons.Default.Warning, ErrorRed, ErrorRedSoft)
                            NotificationType.ANNOUNCEMENT -> Triple(Icons.Default.Campaign, NavyDark, PrimaryBlueLight)
                            else -> Triple(Icons.Default.Notifications, PrimaryBlue, PrimaryBlueLight)
                        }
                        JappaleCard(
                            onClick = { onMarkRead(notif.id) },
                            containerColor = if (notif.isRead) SurfaceWhite else PrimaryBlueLight.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(DateFormatter.formatDateTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Diffuser une annonce", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.message?.let { if (uiState.isError) InlineMessageBanner(it, isError = true) }
                    JappaleTextField(title, { title = it }, "Titre")
                    JappaleTextField(body, { body = it }, "Message aux membres", singleLine = false)
                }
            },
            confirmButton = {
                JappalePrimaryButton(
                    text = "Envoyer",
                    onClick = { onSendAnnouncement(title, body) { showAnnouncementDialog = false } }
                )
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}
