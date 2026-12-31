package com.example.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateFormatter
import com.example.core.InputValidator
import com.example.domain.model.AppLanguage
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import com.example.domain.security.PermissionGuard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePasswordField
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleTextField
import com.example.ui.components.RoleBadge
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun SettingsScreen(
    session: SessionContext,
    uiState: SettingsUiState,
    onOpenDelays: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetCurrency: (String) -> Unit,
    onUpdateNotifPrefs: (NotificationPreferences) -> Unit,
    onUpdateProfile: (String, String, String, String?, () -> Unit) -> Unit,
    onUpdateAssociation: (String, String, String, String, String, String?, String, () -> Unit) -> Unit,
    onChangePassword: (String, String, String, () -> Unit) -> Unit,
    onUpdateUserRole: (String, UserRole) -> Unit,
    onCreateUser: (String, String, String, String, String, UserRole, () -> Unit) -> Unit,
    onSaveMedia: (android.net.Uri, String) -> String?,
    onLogout: () -> Unit,
    onClearMessage: () -> Unit
) {
    val isAdmin = PermissionGuard.canManageAssociation(session.role)
    val canFinance = PermissionGuard.canViewFinances(session.role)

    var showProfileDialog by remember { mutableStateOf(false) }
    var showAssociationDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showNotifDialog by remember { mutableStateOf(false) }
    var showUsersDialog by remember { mutableStateOf(false) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.nav_more),
            subtitle = "${session.associationName} • ${session.associationCode}"
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.message?.let {
                item { InlineMessageBanner(it, isError = uiState.isError) }
            }

            item {
                JappaleCard(onClick = { onClearMessage(); showProfileDialog = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (!session.avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = File(session.avatarUri),
                                contentDescription = session.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            InitialsAvatar(fullName = session.fullName, sizeDp = 54)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.fullName, style = MaterialTheme.typography.titleLarge, color = NavyDark)
                            Text(session.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            RoleBadge(session.role)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                    }
                }
            }

            item {
                JappaleCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    Column {
                        if (canFinance) {
                            SettingsMenuRow(Icons.Default.Warning, stringResource(R.string.nav_delays), "Suivi des impayés et rappels", onOpenDelays)
                            HorizontalDivider()
                            SettingsMenuRow(Icons.Default.Assessment, stringResource(R.string.nav_reports), "Exports PDF et CSV", onOpenReports)
                            HorizontalDivider()
                        }
                        SettingsMenuRow(Icons.Default.Notifications, stringResource(R.string.nav_notifications), "Alertes et annonces", onOpenNotifications)
                    }
                }
            }

            item {
                JappaleCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium, color = NavyDark)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppLanguage.entries) { lang ->
                                FilterChip(
                                    selected = uiState.language == lang,
                                    onClick = { onSetLanguage(lang) },
                                    label = { Text(lang.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark),
                                    modifier = Modifier.testTag("lang_chip_${lang.code}")
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_currency), style = MaterialTheme.typography.titleMedium, color = NavyDark)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("FCFA", "XOF")) { cur ->
                                FilterChip(
                                    selected = uiState.currency == cur,
                                    onClick = { onSetCurrency(cur) },
                                    label = { Text(cur) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                                )
                            }
                        }
                    }
                }
            }

            item {
                JappaleCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    Column {
                        SettingsMenuRow(Icons.Default.Person, stringResource(R.string.settings_profile), "Nom, prénom, téléphone +221, photo") {
                            onClearMessage(); showProfileDialog = true
                        }
                        if (isAdmin) {
                            HorizontalDivider()
                            SettingsMenuRow(Icons.Default.Business, stringResource(R.string.settings_association), "Nom, logo, coordonnées et code") {
                                onClearMessage(); showAssociationDialog = true
                            }
                            HorizontalDivider()
                            SettingsMenuRow(Icons.Default.AdminPanelSettings, stringResource(R.string.settings_members_access), "Administrateurs, trésoriers et membres") {
                                onClearMessage(); showUsersDialog = true
                            }
                            HorizontalDivider()
                            SettingsMenuRow(Icons.Default.History, stringResource(R.string.settings_audit), "Historique des opérations sensibles") {
                                showAuditDialog = true
                            }
                        }
                        HorizontalDivider()
                        SettingsMenuRow(Icons.Default.Lock, stringResource(R.string.settings_password), "Sécuriser votre accès local") {
                            onClearMessage(); showPasswordDialog = true
                        }
                        HorizontalDivider()
                        SettingsMenuRow(Icons.Default.Notifications, stringResource(R.string.settings_notifications), "Activer ou filtrer les alertes") {
                            showNotifDialog = true
                        }
                        HorizontalDivider()
                        SettingsMenuRow(Icons.Default.Info, stringResource(R.string.settings_about), "Version 1.0 • JÀPPALE") {
                            showAboutDialog = true
                        }
                    }
                }
            }

            item {
                JappaleOutlinedButton(
                    text = stringResource(R.string.action_logout),
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    borderColor = ErrorRed,
                    contentColor = ErrorRed,
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "logout_button"
                )
            }
        }
    }

    if (showProfileDialog) {
        EditProfileDialog(
            session = session,
            errorMessage = if (uiState.isError) uiState.message else null,
            onSaveMedia = onSaveMedia,
            onDismiss = { showProfileDialog = false },
            onSave = { f, l, p, avatar -> onUpdateProfile(f, l, p, avatar) { showProfileDialog = false } }
        )
    }

    if (showAssociationDialog && uiState.association != null) {
        EditAssociationDialog(
            association = uiState.association,
            errorMessage = if (uiState.isError) uiState.message else null,
            onSaveMedia = onSaveMedia,
            onDismiss = { showAssociationDialog = false },
            onSave = { n, d, p, e, a, logo, cur ->
                onUpdateAssociation(n, d, p, e, a, logo, cur) { showAssociationDialog = false }
            }
        )
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            errorMessage = if (uiState.isError) uiState.message else null,
            onDismiss = { showPasswordDialog = false },
            onSave = { oldP, newP, conf -> onChangePassword(oldP, newP, conf) { showPasswordDialog = false } }
        )
    }

    if (showNotifDialog) {
        NotificationPrefsDialog(
            prefs = uiState.notificationPrefs,
            onDismiss = { showNotifDialog = false },
            onChange = onUpdateNotifPrefs
        )
    }

    if (showUsersDialog) {
        UsersAccessDialog(
            users = uiState.users,
            errorMessage = if (uiState.isError) uiState.message else null,
            onDismiss = { showUsersDialog = false },
            onChangeRole = onUpdateUserRole,
            onCreateUser = onCreateUser
        )
    }

    if (showAuditDialog) {
        AuditLogsDialog(
            logs = uiState.auditLogs,
            onDismiss = { showAuditDialog = false }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("JÀPPALE", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
            text = {
                Text(
                    "« Ensemble, gérons mieux notre association. »\n\nApplication native de gestion associative conçue pour le Sénégal (FCFA / XOF, +221). Fonctionne localement via base relationnelle sécurisée Room avec scripts SQL PostgreSQL/RLS prêts pour synchronisation cloud.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Fermer", color = NavyDark) }
            }
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = NavyDark)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun EditProfileDialog(
    session: SessionContext,
    errorMessage: String?,
    onSaveMedia: (android.net.Uri, String) -> String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit
) {
    var firstName by remember { mutableStateOf(session.firstName) }
    var lastName by remember { mutableStateOf(session.lastName) }
    var phone by remember { mutableStateOf(session.phone) }
    var avatarUri by remember { mutableStateOf(session.avatarUri) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = onSaveMedia(uri, "avatar") ?: avatarUri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil personnel", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMessage?.let { InlineMessageBanner(it, isError = true) }
                JappaleOutlinedButton(
                    text = "Changer la photo",
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
                JappaleTextField(firstName, { firstName = it }, "Prénom")
                JappaleTextField(lastName, { lastName = it }, "Nom")
                JappaleTextField(phone, { phone = it }, "Téléphone (+221)", keyboardType = KeyboardType.Phone)
            }
        },
        confirmButton = {
            JappalePrimaryButton(text = stringResource(R.string.action_save), onClick = { onSave(firstName, lastName, phone, avatarUri) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        }
    )
}

@Composable
private fun EditAssociationDialog(
    association: com.example.data.local.AssociationEntity,
    errorMessage: String?,
    onSaveMedia: (android.net.Uri, String) -> String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?, String) -> Unit
) {
    var name by remember { mutableStateOf(association.name) }
    var desc by remember { mutableStateOf(association.description) }
    var phone by remember { mutableStateOf(association.phone) }
    var email by remember { mutableStateOf(association.email) }
    var address by remember { mutableStateOf(association.address) }
    var logoUri by remember { mutableStateOf(association.logoUri) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoUri = onSaveMedia(uri, "logo") ?: logoUri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Association", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMessage?.let { InlineMessageBanner(it, isError = true) }
                Text("Code d'adhésion : ${association.code}", style = MaterialTheme.typography.labelLarge, color = PrimaryBlue)
                JappaleOutlinedButton(
                    text = if (logoUri != null) "Mettre à jour le logo" else "Ajouter le logo",
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
                JappaleTextField(name, { name = it }, "Nom de l'association")
                JappaleTextField(desc, { desc = it }, "Présentation", singleLine = false)
                JappaleTextField(phone, { phone = it }, "Téléphone (+221)", keyboardType = KeyboardType.Phone)
                JappaleTextField(email, { email = it }, "E-mail", keyboardType = KeyboardType.Email)
                JappaleTextField(address, { address = it }, "Adresse / Quartier")
            }
        },
        confirmButton = {
            JappalePrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(name, desc, phone, email, address, logoUri, association.currency) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mot de passe", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMessage?.let { InlineMessageBanner(it, isError = true) }
                JappalePasswordField(current, { current = it }, "Mot de passe actuel")
                JappalePasswordField(newPass, { newPass = it }, "Nouveau mot de passe")
                JappalePasswordField(confirm, { confirm = it }, "Confirmer le nouveau")
            }
        },
        confirmButton = {
            JappalePrimaryButton(text = stringResource(R.string.action_save), onClick = { onSave(current, newPass, confirm) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        }
    )
}

@Composable
private fun NotificationPrefsDialog(
    prefs: NotificationPreferences,
    onDismiss: () -> Unit,
    onChange: (NotificationPreferences) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NotifSwitchRow("Nouvelle cotisation", prefs.newContribution) { onChange(prefs.copy(newContribution = it)) }
                NotifSwitchRow("Échéance proche", prefs.deadlineSoon) { onChange(prefs.copy(deadlineSoon = it)) }
                NotifSwitchRow("Paiement enregistré", prefs.paymentRecorded) { onChange(prefs.copy(paymentRecorded = it)) }
                NotifSwitchRow("Confirmation de paiement", prefs.paymentConfirmed) { onChange(prefs.copy(paymentConfirmed = it)) }
                NotifSwitchRow("Rappels de retard", prefs.overdueReminder) { onChange(prefs.copy(overdueReminder = it)) }
                NotifSwitchRow("Annonces", prefs.announcements) { onChange(prefs.copy(announcements = it)) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = NavyDark) }
        }
    )
}

@Composable
private fun NotifSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NavyDark)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun UsersAccessDialog(
    users: List<com.example.domain.model.AssociationUserAccess>,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onChangeRole: (String, UserRole) -> Unit,
    onCreateUser: (String, String, String, String, String, UserRole, () -> Unit) -> Unit
) {
    var adding by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+221 ") }
    var pass by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf(UserRole.TREASURER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Utilisateurs et rôles", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMessage?.let { InlineMessageBanner(it, isError = true) }
                if (!adding) {
                    users.forEach { u ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(u.fullName, style = MaterialTheme.typography.titleSmall, color = NavyDark)
                            Text("${u.email} • ${InputValidator.formatDisplayPhone(u.phone)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(UserRole.entries) { role ->
                                    FilterChip(
                                        selected = u.role == role,
                                        onClick = { onChangeRole(u.membershipId, role) },
                                        label = {
                                            Text(
                                                when (role) {
                                                    UserRole.ADMIN -> "Admin"
                                                    UserRole.TREASURER -> "Trésorier"
                                                    UserRole.MEMBER -> "Membre"
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                    JappaleOutlinedButton(
                        text = "Créer un accès (Trésorier / Membre)",
                        icon = Icons.Default.PersonAdd,
                        onClick = { adding = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    JappaleTextField(first, { first = it }, "Prénom")
                    JappaleTextField(last, { last = it }, "Nom")
                    JappaleTextField(email, { email = it }, "E-mail", keyboardType = KeyboardType.Email)
                    JappaleTextField(phone, { phone = it }, "Téléphone (+221)", keyboardType = KeyboardType.Phone)
                    JappalePasswordField(pass, { pass = it }, "Mot de passe initial")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(UserRole.entries) { role ->
                            FilterChip(
                                selected = newRole == role,
                                onClick = { newRole = role },
                                label = { Text(role.name) }
                            )
                        }
                    }
                    JappalePrimaryButton(
                        text = "Créer l'utilisateur",
                        onClick = {
                            onCreateUser(first, last, email, phone, pass, newRole) { adding = false }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = NavyDark) }
        }
    )
}

@Composable
private fun AuditLogsDialog(
    logs: List<com.example.data.local.AuditLogEntity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Journal d'audit", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (logs.isEmpty()) {
                    Text("Aucune opération enregistrée.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    logs.take(50).forEach { log ->
                        Column {
                            Text("${log.action} • ${log.actorName}", style = MaterialTheme.typography.labelLarge, color = NavyDark)
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(DateFormatter.formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = NavyDark) }
        }
    )
}
