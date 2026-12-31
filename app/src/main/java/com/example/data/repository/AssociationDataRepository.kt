package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.FcfaFormatter
import com.example.core.InputValidator
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ContributionAssignmentEntity
import com.example.data.local.ContributionEntity
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.JappaleDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentReceiptEntity
import com.example.data.service.LocalNotificationHelper
import com.example.data.service.PdfReceiptGenerator
import com.example.domain.model.ContributionStatus
import com.example.domain.model.NotificationType
import com.example.domain.model.PaymentDetail
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.Periodicity
import com.example.domain.model.RecordStatus
import com.example.domain.model.SessionContext
import com.example.domain.model.SyncStatus
import com.example.domain.model.UserRole
import com.example.domain.security.PermissionGuard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.util.UUID

class AssociationDataRepository(
    private val database: JappaleDatabase,
    private val notificationHelper: LocalNotificationHelper,
    private val pdfGenerator: PdfReceiptGenerator
) {
    private val memberDao = database.memberDao()
    private val contributionDao = database.contributionDao()
    private val paymentDao = database.paymentDao()
    private val financeDao = database.financeDao()
    private val notificationDao = database.notificationDao()
    private val auditLogDao = database.auditLogDao()
    private val associationDao = database.associationDao()

    fun observeMembers(associationId: String): Flow<List<AssociationMemberEntity>> =
        memberDao.observeByAssociation(associationId)

    fun observeMember(associationId: String, memberId: String): Flow<AssociationMemberEntity?> =
        memberDao.observeById(associationId, memberId)

    fun observeContributions(associationId: String): Flow<List<ContributionEntity>> =
        contributionDao.observeByAssociation(associationId)

    fun observeContribution(associationId: String, id: String): Flow<ContributionEntity?> =
        contributionDao.observeById(associationId, id)

    fun observeAssignments(associationId: String): Flow<List<ContributionAssignmentEntity>> =
        contributionDao.observeAssignments(associationId)

    fun observeRawPayments(associationId: String): Flow<List<PaymentEntity>> =
        paymentDao.observeByAssociation(associationId)

    fun observeReceipts(associationId: String): Flow<List<PaymentReceiptEntity>> =
        paymentDao.observeReceipts(associationId)

    fun observePaymentDetails(associationId: String): Flow<List<PaymentDetail>> {
        return combine(
            paymentDao.observeByAssociation(associationId),
            memberDao.observeByAssociation(associationId),
            contributionDao.observeByAssociation(associationId),
            paymentDao.observeReceipts(associationId)
        ) { payments, members, contributions, receipts ->
            val memberMap = members.associateBy { it.id }
            val contribMap = contributions.associateBy { it.id }
            val receiptMap = receipts.associateBy { it.paymentId }
            payments.map { p ->
                val member = memberMap[p.memberId]
                val contrib = contribMap[p.contributionId]
                val receipt = receiptMap[p.id]
                PaymentDetail(
                    id = p.id,
                    associationId = p.associationId,
                    memberId = p.memberId,
                    memberName = member?.fullName ?: "Membre",
                    memberNumber = member?.memberNumber ?: "-",
                    memberPhone = member?.phone ?: "",
                    contributionId = p.contributionId,
                    contributionName = contrib?.name ?: "Cotisation",
                    assignmentId = p.assignmentId,
                    amountXof = p.amountXof,
                    paymentDate = p.paymentDate,
                    method = PaymentMethod.fromKey(p.method),
                    transactionReference = p.transactionReference,
                    description = p.description,
                    status = PaymentStatus.fromKey(p.status),
                    cancellationReason = p.cancellationReason,
                    syncStatus = SyncStatus.fromKey(p.syncStatus),
                    recordedByName = p.recordedByName,
                    verifiedByName = p.verifiedByName,
                    verifiedAt = p.verifiedAt,
                    receiptNumber = receipt?.receiptNumber,
                    receiptPdfPath = receipt?.pdfPath?.ifBlank { null },
                    batchId = p.batchId
                )
            }
        }
    }

    fun observeExpenseCategories(associationId: String): Flow<List<ExpenseCategoryEntity>> =
        financeDao.observeCategories(associationId)

    fun observeExpenses(associationId: String): Flow<List<ExpenseEntity>> =
        financeDao.observeExpenses(associationId)

    fun observeNotifications(associationId: String, profileId: String): Flow<List<NotificationEntity>> =
        notificationDao.observeForUser(associationId, profileId)

    fun observeAuditLogs(associationId: String): Flow<List<AuditLogEntity>> =
        auditLogDao.observeByAssociation(associationId)

    suspend fun addMember(
        session: SessionContext?,
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        address: String,
        joinedAt: Long,
        photoUri: String?
    ): Result<AssociationMemberEntity> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN))
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        require(cleanFirst.length >= 2) { "Le prénom est obligatoire." }
        require(cleanLast.length >= 2) { "Le nom est obligatoire." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Numéro sénégalais (+221) invalide." }
        if (email.isNotBlank()) {
            require(InputValidator.isValidEmail(email)) { "Adresse e-mail invalide." }
        }

        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val member = database.withTransaction {
            val number = memberDao.countByAssociation(active.associationId) + 1
            val entity = AssociationMemberEntity(
                id = id,
                associationId = active.associationId,
                memberNumber = "MBR-${number.toString().padStart(4, '0')}",
                firstName = cleanFirst,
                lastName = cleanLast,
                phone = normalizedPhone,
                email = email.trim(),
                address = address.trim(),
                joinedAt = joinedAt,
                status = RecordStatus.ACTIVE.key,
                photoUri = photoUri,
                createdAt = now,
                updatedAt = now
            )
            memberDao.insert(entity)
            logAudit(active, "MEMBER_ADDED", "MEMBER", id, "Ajout du membre ${entity.fullName} (${entity.memberNumber}).")
            entity
        }
        member
    }

    suspend fun updateMember(
        session: SessionContext?,
        memberId: String,
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        address: String,
        photoUri: String?
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN))
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        require(firstName.trim().length >= 2) { "Le prénom est obligatoire." }
        require(lastName.trim().length >= 2) { "Le nom est obligatoire." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Numéro +221 invalide." }
        if (email.isNotBlank()) {
            require(InputValidator.isValidEmail(email)) { "E-mail invalide." }
        }

        val existing = memberDao.getById(active.associationId, memberId)
            ?: throw IllegalArgumentException("Membre introuvable.")
        memberDao.update(
            existing.copy(
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                phone = normalizedPhone,
                email = email.trim(),
                address = address.trim(),
                photoUri = photoUri ?: existing.photoUri,
                updatedAt = System.currentTimeMillis()
            )
        )
        logAudit(active, "MEMBER_UPDATED", "MEMBER", memberId, "Mise à jour de ${firstName.trim()} ${lastName.trim()}.")
    }

    suspend fun setMemberStatus(
        session: SessionContext?,
        memberId: String,
        newStatus: RecordStatus
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN))
        val existing = memberDao.getById(active.associationId, memberId)
            ?: throw IllegalArgumentException("Membre introuvable.")
        memberDao.update(existing.copy(status = newStatus.key, updatedAt = System.currentTimeMillis()))
        val action = if (newStatus == RecordStatus.ACTIVE) "MEMBER_REACTIVATED" else "MEMBER_DEACTIVATED"
        logAudit(active, action, "MEMBER", memberId, "Statut de ${existing.fullName} : ${newStatus.key}.")
    }

    suspend fun createContribution(
        session: SessionContext?,
        name: String,
        description: String,
        amountXof: Long,
        periodicity: Periodicity,
        startDate: Long,
        dueDate: Long,
        targetAllMembers: Boolean,
        selectedMemberIds: List<String>
    ): Result<ContributionEntity> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN))
        val cleanName = name.trim()
        require(cleanName.length >= 3) { "Nom de cotisation requis." }
        require(amountXof > 0L) { "Le montant doit être supérieur à 0 FCFA." }
        require(dueDate >= startDate) { "La date limite doit être postérieure au début." }

        val targetMembers = if (targetAllMembers) {
            memberDao.getActiveByAssociation(active.associationId)
        } else {
            require(selectedMemberIds.isNotEmpty()) { "Sélectionnez au moins un membre." }
            selectedMemberIds.mapNotNull { memberDao.getById(active.associationId, it) }
        }
        require(targetMembers.isNotEmpty()) { "Aucun membre actif à assigner." }

        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val contribution = database.withTransaction {
            val entity = ContributionEntity(
                id = id,
                associationId = active.associationId,
                name = cleanName,
                description = description.trim(),
                amountXof = amountXof,
                periodicity = periodicity.key,
                startDate = startDate,
                dueDate = dueDate,
                targetAllMembers = targetAllMembers,
                status = ContributionStatus.ACTIVE.key,
                createdBy = active.profileId,
                createdAt = now,
                updatedAt = now
            )
            contributionDao.insert(entity)

            val assignments = targetMembers.map { m ->
                ContributionAssignmentEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = active.associationId,
                    contributionId = id,
                    memberId = m.id,
                    expectedAmountXof = amountXof,
                    dueDate = dueDate,
                    createdAt = now
                )
            }
            contributionDao.insertAssignments(assignments)

            val message = "$cleanName : ${FcfaFormatter.format(amountXof)} attendus pour ${targetMembers.size} membre(s)."
            notificationDao.insert(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = active.associationId,
                    type = NotificationType.NEW_CONTRIBUTION.key,
                    title = "Nouvelle cotisation",
                    message = message,
                    createdAt = now
                )
            )
            logAudit(active, "CONTRIBUTION_CREATED", "CONTRIBUTION", id, message)
            entity
        }
        notificationHelper.showNotification(
            id = id.hashCode(),
            title = "Nouvelle cotisation",
            message = "$cleanName — ${FcfaFormatter.format(amountXof)}"
        )
        contribution
    }

    suspend fun updateContribution(
        session: SessionContext?,
        contributionId: String,
        name: String,
        description: String,
        dueDate: Long,
        status: ContributionStatus
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN))
        val existing = contributionDao.getById(active.associationId, contributionId)
            ?: throw IllegalArgumentException("Cotisation introuvable.")
        require(name.trim().length >= 3) { "Nom invalide." }
        require(dueDate >= existing.startDate) { "Date limite invalide." }
        contributionDao.update(
            existing.copy(
                name = name.trim(),
                description = description.trim(),
                dueDate = dueDate,
                status = status.key,
                updatedAt = System.currentTimeMillis()
            )
        )
        logAudit(active, "CONTRIBUTION_UPDATED", "CONTRIBUTION", contributionId, "Modification de ${name.trim()} (${status.key}).")
    }

    suspend fun recordPayments(
        session: SessionContext?,
        memberId: String,
        items: List<Pair<String, Long>>,
        paymentDate: Long,
        method: PaymentMethod,
        transactionReference: String,
        description: String,
        isOnline: Boolean
    ): Result<List<PaymentEntity>> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        val member = memberDao.getById(active.associationId, memberId)
            ?: throw IllegalArgumentException("Membre introuvable.")
        require(items.isNotEmpty()) { "Sélectionnez au moins une cotisation." }
        require(items.all { it.second > 0L }) { "Chaque montant doit être supérieur à 0 FCFA." }

        val cleanRef = transactionReference.trim()
        if (method.requiresManualVerification) {
            require(cleanRef.length >= 4) { "La référence de transaction est obligatoire pour ${method.name}." }
        }
        if (cleanRef.isNotEmpty()) {
            val duplicates = paymentDao.countActiveByReference(active.associationId, cleanRef)
            require(duplicates == 0) { "Cette référence de transaction existe déjà." }
        }

        val status = if (method.requiresManualVerification) {
            PaymentStatus.PENDING_VERIFICATION
        } else {
            PaymentStatus.CONFIRMED
        }
        val syncStatus = if (isOnline) SyncStatus.LOCAL_ONLY else SyncStatus.PENDING_SYNC
        val now = System.currentTimeMillis()
        val batchId = if (items.size > 1) UUID.randomUUID().toString().take(8).uppercase() else ""

        val saved = database.withTransaction {
            val resultList = mutableListOf<PaymentEntity>()
            var receiptSeq = paymentDao.countReceiptsByAssociation(active.associationId)

            items.forEachIndexed { index, (contributionId, amountXof) ->
                val contribution = contributionDao.getById(active.associationId, contributionId)
                    ?: throw IllegalArgumentException("Cotisation introuvable.")
                val assignment = contributionDao.getAssignment(contributionId, memberId)
                val paymentRef = if (cleanRef.isNotEmpty() && items.size > 1) {
                    "$cleanRef-${index + 1}"
                } else {
                    cleanRef
                }

                val paymentId = UUID.randomUUID().toString()
                val payment = PaymentEntity(
                    id = paymentId,
                    associationId = active.associationId,
                    memberId = memberId,
                    contributionId = contributionId,
                    assignmentId = assignment?.id,
                    amountXof = amountXof,
                    paymentDate = paymentDate,
                    method = method.key,
                    transactionReference = paymentRef,
                    description = description.trim(),
                    status = status.key,
                    syncStatus = syncStatus.key,
                    recordedBy = active.profileId,
                    recordedByName = active.fullName,
                    verifiedBy = if (status == PaymentStatus.CONFIRMED) active.profileId else null,
                    verifiedByName = if (status == PaymentStatus.CONFIRMED) active.fullName else null,
                    verifiedAt = if (status == PaymentStatus.CONFIRMED) now else null,
                    batchId = batchId,
                    createdAt = now,
                    updatedAt = now
                )
                paymentDao.insert(payment)

                if (status == PaymentStatus.CONFIRMED) {
                    receiptSeq += 1
                    val receiptNum = generateReceiptNumber(receiptSeq)
                    paymentDao.insertReceipt(
                        PaymentReceiptEntity(
                            id = UUID.randomUUID().toString(),
                            associationId = active.associationId,
                            paymentId = paymentId,
                            receiptNumber = receiptNum,
                            issuedAt = now,
                            createdAt = now
                        )
                    )
                }

                val notifType = if (status == PaymentStatus.CONFIRMED) {
                    NotificationType.PAYMENT_CONFIRMED
                } else {
                    NotificationType.PAYMENT_RECORDED
                }
                val notifTitle = if (status == PaymentStatus.CONFIRMED) {
                    "Paiement confirmé"
                } else {
                    "Paiement à vérifier"
                }
                val notifMessage = "${member.fullName} — ${FcfaFormatter.format(amountXof)} (${contribution.name})"
                notificationDao.insert(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        associationId = active.associationId,
                        recipientProfileId = member.profileId,
                        type = notifType.key,
                        title = notifTitle,
                        message = notifMessage,
                        createdAt = now
                    )
                )
                logAudit(
                    active,
                    if (status == PaymentStatus.CONFIRMED) "PAYMENT_CONFIRMED" else "PAYMENT_RECORDED",
                    "PAYMENT",
                    paymentId,
                    "$notifMessage • ${method.key} • ${status.key}"
                )
                resultList.add(payment)
            }
            resultList
        }

        val totalAmount = items.sumOf { it.second }
        notificationHelper.showNotification(
            id = saved.first().id.hashCode(),
            title = if (status == PaymentStatus.CONFIRMED) "Paiement confirmé" else "Paiement enregistré (à vérifier)",
            message = "${member.fullName} — ${FcfaFormatter.format(totalAmount)}"
        )
        saved
    }

    suspend fun verifyPayment(session: SessionContext?, paymentId: String): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        val existing = paymentDao.getById(active.associationId, paymentId)
            ?: throw IllegalArgumentException("Paiement introuvable.")
        require(existing.status == PaymentStatus.PENDING_VERIFICATION.key) {
            "Seul un paiement en attente peut être validé."
        }
        val member = memberDao.getById(active.associationId, existing.memberId)
        val now = System.currentTimeMillis()
        database.withTransaction {
            paymentDao.update(
                existing.copy(
                    status = PaymentStatus.CONFIRMED.key,
                    verifiedBy = active.profileId,
                    verifiedByName = active.fullName,
                    verifiedAt = now,
                    updatedAt = now
                )
            )
            if (paymentDao.getReceiptByPayment(paymentId) == null) {
                val seq = paymentDao.countReceiptsByAssociation(active.associationId) + 1
                paymentDao.insertReceipt(
                    PaymentReceiptEntity(
                        id = UUID.randomUUID().toString(),
                        associationId = active.associationId,
                        paymentId = paymentId,
                        receiptNumber = generateReceiptNumber(seq),
                        issuedAt = now,
                        createdAt = now
                    )
                )
            }
            notificationDao.insert(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = active.associationId,
                    recipientProfileId = member?.profileId,
                    type = NotificationType.PAYMENT_CONFIRMED.key,
                    title = "Paiement vérifié",
                    message = "${member?.fullName ?: "Membre"} — ${FcfaFormatter.format(existing.amountXof)} confirmés.",
                    createdAt = now
                )
            )
            logAudit(
                active,
                "PAYMENT_VERIFIED",
                "PAYMENT",
                paymentId,
                "Validation du paiement ${FcfaFormatter.format(existing.amountXof)} (${existing.transactionReference})."
            )
        }
    }

    suspend fun cancelPayment(
        session: SessionContext?,
        paymentId: String,
        reason: String
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        val cleanReason = reason.trim()
        require(cleanReason.length >= 5) { "Veuillez indiquer une justification (min. 5 caractères)." }
        val existing = paymentDao.getById(active.associationId, paymentId)
            ?: throw IllegalArgumentException("Paiement introuvable.")
        require(existing.status != PaymentStatus.CANCELLED.key) { "Ce paiement est déjà annulé." }

        paymentDao.update(
            existing.copy(
                status = PaymentStatus.CANCELLED.key,
                cancellationReason = cleanReason,
                updatedAt = System.currentTimeMillis()
            )
        )
        logAudit(
            active,
            "PAYMENT_CANCELLED",
            "PAYMENT",
            paymentId,
            "Annulation (${FcfaFormatter.format(existing.amountXof)}) : $cleanReason"
        )
    }

    suspend fun updatePaymentDetails(
        session: SessionContext?,
        paymentId: String,
        transactionReference: String,
        description: String
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        val existing = paymentDao.getById(active.associationId, paymentId)
            ?: throw IllegalArgumentException("Paiement introuvable.")
        require(existing.status != PaymentStatus.CANCELLED.key) { "Un paiement annulé ne peut être modifié." }
        val cleanRef = transactionReference.trim()
        if (cleanRef.isNotEmpty() && !cleanRef.equals(existing.transactionReference, ignoreCase = true)) {
            val duplicates = paymentDao.countActiveByReference(active.associationId, cleanRef)
            require(duplicates == 0) { "Cette référence de transaction est déjà utilisée." }
        }
        paymentDao.update(
            existing.copy(
                transactionReference = cleanRef,
                description = description.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
        logAudit(active, "PAYMENT_UPDATED", "PAYMENT", paymentId, "Mise à jour référence/note du paiement.")
    }

    suspend fun generateOrGetReceiptPdf(
        session: SessionContext?,
        payment: PaymentDetail
    ): Result<File> = runCatching {
        val active = PermissionGuard.requireAssociation(session, payment.associationId)
        val association = associationDao.getById(active.associationId)
            ?: throw IllegalStateException("Association introuvable.")
        val existingReceipt = paymentDao.getReceiptByPayment(payment.id)
        val receipt = existingReceipt ?: run {
            val seq = paymentDao.countReceiptsByAssociation(active.associationId) + 1
            val created = PaymentReceiptEntity(
                id = UUID.randomUUID().toString(),
                associationId = active.associationId,
                paymentId = payment.id,
                receiptNumber = generateReceiptNumber(seq),
                issuedAt = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis()
            )
            paymentDao.insertReceipt(created)
            created
        }
        val file = pdfGenerator.generateReceipt(association, payment, receipt.receiptNumber)
        paymentDao.updateReceipt(receipt.copy(pdfPath = file.absolutePath))
        file
    }

    suspend fun addExpenseCategory(
        session: SessionContext?,
        name: String,
        colorHex: String
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        require(name.trim().length >= 2) { "Nom de catégorie requis." }
        financeDao.insertCategory(
            ExpenseCategoryEntity(
                id = UUID.randomUUID().toString(),
                associationId = active.associationId,
                name = name.trim(),
                colorHex = colorHex.ifBlank { "#164E78" },
                isDefault = false
            )
        )
    }

    suspend fun addExpense(
        session: SessionContext?,
        categoryId: String,
        title: String,
        description: String,
        beneficiary: String,
        amountXof: Long,
        expenseDate: Long,
        justificationUri: String?
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        require(title.trim().length >= 3) { "Libellé de dépense requis." }
        require(amountXof > 0L) { "Le montant doit être supérieur à 0 FCFA." }
        val category = financeDao.getCategoryById(active.associationId, categoryId)
            ?: throw IllegalArgumentException("Catégorie introuvable.")

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        financeDao.insertExpense(
            ExpenseEntity(
                id = id,
                associationId = active.associationId,
                categoryId = category.id,
                title = title.trim(),
                description = description.trim(),
                beneficiary = beneficiary.trim(),
                amountXof = amountXof,
                expenseDate = expenseDate,
                justificationUri = justificationUri,
                status = "APPROVED",
                recordedBy = active.profileId,
                recordedByName = active.fullName,
                createdAt = now,
                updatedAt = now
            )
        )
        logAudit(
            active,
            "EXPENSE_ADDED",
            "EXPENSE",
            id,
            "${title.trim()} (${category.name}) : ${FcfaFormatter.format(amountXof)}."
        )
    }

    suspend fun cancelExpense(session: SessionContext?, expenseId: String): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        val existing = financeDao.getExpenseById(active.associationId, expenseId)
            ?: throw IllegalArgumentException("Dépense introuvable.")
        financeDao.updateExpense(existing.copy(status = "CANCELLED", updatedAt = System.currentTimeMillis()))
        logAudit(active, "EXPENSE_CANCELLED", "EXPENSE", expenseId, "Annulation de la dépense ${existing.title}.")
    }

    suspend fun sendAnnouncement(
        session: SessionContext?,
        title: String,
        message: String
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(session, setOf(UserRole.ADMIN, UserRole.TREASURER))
        require(title.trim().length >= 3) { "Titre requis." }
        require(message.trim().length >= 5) { "Message requis." }
        val id = UUID.randomUUID().toString()
        notificationDao.insert(
            NotificationEntity(
                id = id,
                associationId = active.associationId,
                type = NotificationType.ANNOUNCEMENT.key,
                title = title.trim(),
                message = message.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
        logAudit(active, "ANNOUNCEMENT_SENT", "NOTIFICATION", id, title.trim())
        notificationHelper.showNotification(id.hashCode(), title.trim(), message.trim())
    }

    suspend fun logReminderSent(
        session: SessionContext?,
        memberId: String,
        memberName: String,
        contributionName: String,
        unpaidAmountXof: Long
    ) {
        val active = session ?: return
        val member = memberDao.getById(active.associationId, memberId)
        val message = "Rappel de cotisation ($contributionName) : reste ${FcfaFormatter.format(unpaidAmountXof)} à régler."
        val id = UUID.randomUUID().toString()
        notificationDao.insert(
            NotificationEntity(
                id = id,
                associationId = active.associationId,
                recipientProfileId = member?.profileId,
                type = NotificationType.OVERDUE.key,
                title = "Rappel envoyé à $memberName",
                message = message,
                createdAt = System.currentTimeMillis()
            )
        )
        logAudit(active, "REMINDER_SENT", "MEMBER", memberId, message)
    }

    suspend fun markNotificationRead(associationId: String, id: String) {
        notificationDao.markAsRead(associationId, id)
    }

    suspend fun markAllNotificationsRead(associationId: String, profileId: String) {
        notificationDao.markAllAsRead(associationId, profileId)
    }

    private suspend fun logAudit(
        session: SessionContext,
        action: String,
        entityType: String,
        entityId: String,
        details: String
    ) {
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                associationId = session.associationId,
                actorProfileId = session.profileId,
                actorName = session.fullName,
                action = action,
                entityType = entityType,
                entityId = entityId,
                details = details,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private fun generateReceiptNumber(sequence: Int): String {
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val token = UUID.randomUUID().toString().replace("-", "").take(4).uppercase()
        return "JAP-$year-${sequence.toString().padStart(4, '0')}-$token"
    }
}
