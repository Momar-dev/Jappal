package com.example.feature.members

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.core.InputValidator
import com.example.data.local.AssociationMemberEntity
import com.example.domain.model.RecordStatus
import com.example.domain.model.SessionContext
import com.example.domain.security.PermissionGuard
import com.example.ui.components.AssignmentStatePill
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleSearchField
import com.example.ui.components.JappaleTextField
import com.example.ui.components.MethodBadgeLabel
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun MembersListScreen(
    session: SessionContext,
    uiState: MemberListUiState,
    onOpenMember: (String) -> Unit,
    onAddMember: (String, String, String, String, String, String?, () -> Unit) -> Unit,
    onPickPhoto: (android.net.Uri) -> String?,
    onClearMessage: () -> Unit
) {
    val canManage = PermissionGuard.canManageMembers(session.role)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MemberFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(uiState.members, uiState.overdueMemberIds, query, filter) {
        uiState.members.filter { m ->
            val matchesQuery = query.isBlank() ||
                m.fullName.contains(query, ignoreCase = true) ||
                m.memberNumber.contains(query, ignoreCase = true) ||
                m.phone.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                MemberFilter.ALL -> true
                MemberFilter.ACTIVE -> m.status == RecordStatus.ACTIVE.key
                MemberFilter.INACTIVE -> m.status == RecordStatus.INACTIVE.key
                MemberFilter.OVERDUE -> m.id in uiState.overdueMemberIds
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { onClearMessage(); showAddDialog = true },
                    containerColor = AccentGold,
                    contentColor = NavyDark,
                    modifier = Modifier.testTag("add_member_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter un membre")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            JappaleScreenHeader(
                title = stringResource(R.string.nav_members),
                subtitle = "${uiState.members.size} membre(s) • ${uiState.members.count { it.status == RecordStatus.ACTIVE.key }} actif(s)"
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                uiState.message?.let { InlineMessageBanner(it, isError = uiState.isError) }
                JappaleSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Nom, numéro ou téléphone…"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        MemberFilter.ALL to "Tous",
                        MemberFilter.ACTIVE to "Actifs",
                        MemberFilter.OVERDUE to "En retard",
                        MemberFilter.INACTIVE to "Inactifs"
                    )
                    items(chips) { (item, label) ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryBlueLight,
                                selectedLabelColor = NavyDark
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                JappaleEmptyState(
                    icon = Icons.Default.Group,
                    title = stringResource(R.string.empty_members_title),
                    description = stringResource(R.string.empty_members_desc),
                    actionLabel = if (canManage && uiState.members.isEmpty()) "Ajouter un membre" else null,
                    onAction = if (canManage && uiState.members.isEmpty()) ({ showAddDialog = true }) else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { member ->
                        val isOverdue = member.id in uiState.overdueMemberIds
                        JappaleCard(onClick = { onOpenMember(member.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!member.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(member.photoUri),
                                        contentDescription = member.fullName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    InitialsAvatar(fullName = member.fullName, sizeDp = 48)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${member.memberNumber} • ${InputValidator.formatDisplayPhone(member.phone)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (member.address.isNotBlank()) {
                                        Text(
                                            text = member.address,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (member.status == RecordStatus.ACTIVE.key) {
                                        StatusPill("Actif", SuccessGreenSoft, SuccessGreen)
                                    } else {
                                        StatusPill("Inactif", SurfaceMuted, TextSecondary)
                                    }
                                    if (isOverdue) {
                                        StatusPill("Retard", ErrorRedSoft, ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MemberFormDialog(
            title = "Nouveau membre",
            initial = null,
            errorMessage = if (uiState.isError) uiState.message else null,
            onPickPhoto = onPickPhoto,
            onDismiss = { showAddDialog = false; onClearMessage() },
            onSave = { f, l, p, e, a, photo ->
                onAddMember(f, l, p, e, a, photo) { showAddDialog = false }
            }
        )
    }
}

@Composable
fun MemberDetailScreen(
    session: SessionContext,
    detailState: MemberDetailUiState,
    currency: String,
    message: Pair<String, Boolean>?,
    onBack: () -> Unit,
    onUpdateMember: (String, String, String, String, String, String, String?, () -> Unit) -> Unit,
    onToggleStatus: (AssociationMemberEntity) -> Unit,
    onPickPhoto: (android.net.Uri) -> String?,
    onClearMessage: () -> Unit
) {
    val member = detailState.member
    val canManage = PermissionGuard.canManageMembers(session.role)
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        JappaleScreenHeader(
            title = member?.fullName ?: "Fiche membre",
            subtitle = member?.memberNumber,
            onBack = onBack,
            actions = {
                if (canManage && member != null) {
                    IconButton(onClick = { onClearMessage(); showEditDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = PrimaryBlue)
                    }
                }
            }
        )

        if (member == null) {
            JappaleEmptyState(
                icon = Icons.Default.Person,
                title = "Membre introuvable",
                description = "Cette fiche n'est plus disponible."
            )
            return@Column
        }

        val totalConfirmed = detailState.payments
            .filter { it.status == com.example.domain.model.PaymentStatus.CONFIRMED }
            .sumOf { it.amountXof }
        val totalRemaining = detailState.assignments.sumOf { it.unpaidAmountXof }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            message?.let { (text, isErr) ->
                item { InlineMessageBanner(text, isError = isErr) }
            }

            item {
                JappaleCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        if (!member.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = File(member.photoUri),
                                contentDescription = member.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            InitialsAvatar(fullName = member.fullName, sizeDp = 76)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(member.fullName, style = MaterialTheme.typography.headlineSmall, color = NavyDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(member.memberNumber, style = MaterialTheme.typography.labelMedium, color = PrimaryBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (member.status == RecordStatus.ACTIVE.key) {
                            StatusPill("Actif", SuccessGreenSoft, SuccessGreen, Icons.Default.CheckCircle)
                        } else {
                            StatusPill("Inactif", SurfaceMuted, TextSecondary, Icons.Default.Block)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        DetailInfoRow(Icons.Default.Phone, InputValidator.formatDisplayPhone(member.phone))
                        if (member.email.isNotBlank()) DetailInfoRow(Icons.Default.Email, member.email)
                        if (member.address.isNotBlank()) DetailInfoRow(Icons.Default.LocationOn, member.address)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Adhésion : ${DateFormatter.formatDate(member.joinedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        if (canManage) {
                            Spacer(modifier = Modifier.height(14.dp))
                            JappaleOutlinedButton(
                                text = if (member.status == RecordStatus.ACTIVE.key) "Désactiver le membre" else "Réactiver le membre",
                                onClick = { onToggleStatus(member) },
                                borderColor = if (member.status == RecordStatus.ACTIVE.key) ErrorRed else SuccessGreen,
                                contentColor = if (member.status == RecordStatus.ACTIVE.key) ErrorRed else SuccessGreen,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    JappaleCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text("Confirmé", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                FcfaFormatter.format(totalConfirmed, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = SuccessGreen
                            )
                        }
                    }
                    JappaleCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text("Restant dû", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                FcfaFormatter.format(totalRemaining, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (totalRemaining > 0L) ErrorRed else NavyDark
                            )
                        }
                    }
                }
            }

            item {
                Text("Cotisations assignées", style = MaterialTheme.typography.titleLarge, color = NavyDark)
            }

            if (detailState.assignments.isEmpty()) {
                item {
                    JappaleCard {
                        Text("Aucune cotisation assignée pour le moment.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            } else {
                items(detailState.assignments, key = { it.assignmentId }) { item ->
                    JappaleCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.contributionName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "Payé : ${FcfaFormatter.format(item.confirmedPaidXof, currency)} / ${FcfaFormatter.format(item.expectedAmountXof, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Échéance : ${DateFormatter.formatDate(item.dueDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            AssignmentStatePill(item.state)
                        }
                    }
                }
            }

            item {
                Text("Historique des paiements", style = MaterialTheme.typography.titleLarge, color = NavyDark)
            }

            if (detailState.payments.isEmpty()) {
                item {
                    JappaleCard {
                        Text("Aucun paiement enregistré pour ce membre.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            } else {
                items(detailState.payments, key = { it.id }) { p ->
                    JappaleCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.contributionName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${MethodBadgeLabel(p.method)} • ${DateFormatter.formatDate(p.paymentDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    FcfaFormatter.format(p.amountXof, currency),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = NavyDark
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                PaymentStatusPill(p.status)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && member != null) {
        MemberFormDialog(
            title = "Modifier le membre",
            initial = member,
            errorMessage = if (message?.second == true) message.first else null,
            onPickPhoto = onPickPhoto,
            onDismiss = { showEditDialog = false; onClearMessage() },
            onSave = { f, l, p, e, a, photo ->
                onUpdateMember(member.id, f, l, p, e, a, photo) { showEditDialog = false }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun MemberFormDialog(
    title: String,
    initial: AssociationMemberEntity?,
    errorMessage: String?,
    onPickPhoto: (android.net.Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?) -> Unit
) {
    var firstName by remember { mutableStateOf(initial?.firstName ?: "") }
    var lastName by remember { mutableStateOf(initial?.lastName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "+221 ") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = onPickPhoto(uri) ?: photoUri
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorMessage?.let { InlineMessageBanner(it, isError = true) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = File(photoUri!!),
                            contentDescription = "Photo de profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlueLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = PrimaryBlue)
                        }
                    }
                    JappaleOutlinedButton(
                        text = "Choisir photo",
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }
                JappaleTextField(firstName, { firstName = it }, "Prénom")
                JappaleTextField(lastName, { lastName = it }, "Nom")
                JappaleTextField(phone, { phone = it }, "Téléphone (+221)", keyboardType = KeyboardType.Phone)
                JappaleTextField(email, { email = it }, "E-mail (facultatif)", keyboardType = KeyboardType.Email)
                JappaleTextField(address, { address = it }, "Adresse ou quartier")
            }
        },
        confirmButton = {
            JappalePrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(firstName, lastName, phone, email, address, photoUri) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        }
    )
}
