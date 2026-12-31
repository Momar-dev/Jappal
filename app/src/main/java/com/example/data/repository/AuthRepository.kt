package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.InputValidator
import com.example.core.PasswordHasher
import com.example.data.local.AssociationEntity
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.JappaleDatabase
import com.example.data.local.MembershipEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.StoredSession
import com.example.domain.model.AssociationUserAccess
import com.example.domain.model.RecordStatus
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import com.example.domain.security.PermissionGuard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class AuthRepository(
    private val database: JappaleDatabase,
    private val preferences: SessionPreferences
) {
    private val _session = MutableStateFlow<SessionContext?>(null)
    val session: StateFlow<SessionContext?> = _session.asStateFlow()

    private val _isRestoring = MutableStateFlow(true)
    val isRestoring: StateFlow<Boolean> = _isRestoring.asStateFlow()

    private val profileDao = database.profileDao()
    private val associationDao = database.associationDao()
    private val membershipDao = database.membershipDao()
    private val memberDao = database.memberDao()
    private val financeDao = database.financeDao()
    private val auditLogDao = database.auditLogDao()

    companion object {
        private const val SESSION_STANDARD_MS = 24L * 60L * 60L * 1000L
        private const val SESSION_REMEMBER_MS = 30L * 24L * 60L * 60L * 1000L
    }

    suspend fun restoreSession(): SessionContext? {
        _isRestoring.value = true
        return try {
            val stored = preferences.storedSession.first() ?: return null
            if (stored.expiresAt < System.currentTimeMillis() || !stored.rememberMe) {
                preferences.clearSession()
                _session.value = null
                return null
            }
            val built = buildSessionContext(stored.profileId, stored.associationId, stored.expiresAt)
            if (built == null) {
                preferences.clearSession()
            }
            _session.value = built
            built
        } finally {
            _isRestoring.value = false
        }
    }

    private suspend fun buildSessionContext(
        profileId: String,
        associationId: String,
        expiresAt: Long
    ): SessionContext? {
        val profile = profileDao.getById(profileId) ?: return null
        if (!profile.isActive) return null
        val association = associationDao.getById(associationId) ?: return null
        if (!association.isActive) return null
        val membership = membershipDao.getMembership(associationId, profileId) ?: return null
        if (membership.status != RecordStatus.ACTIVE.key) return null
        val linkedMember = memberDao.getByProfile(associationId, profileId)
        return SessionContext(
            profileId = profile.id,
            associationId = association.id,
            associationName = association.name,
            associationCode = association.code,
            fullName = "${profile.firstName} ${profile.lastName}".trim(),
            firstName = profile.firstName,
            lastName = profile.lastName,
            email = profile.email,
            phone = profile.phone,
            avatarUri = profile.avatarUri,
            role = UserRole.fromKey(membership.role),
            linkedMemberId = linkedMember?.id,
            expiresAt = expiresAt
        )
    }

    suspend fun refreshSession() {
        val current = _session.value ?: return
        val refreshed = buildSessionContext(current.profileId, current.associationId, current.expiresAt)
        _session.value = refreshed
        if (refreshed == null) {
            preferences.clearSession()
        }
    }

    suspend fun registerCreatingAssociation(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String,
        associationName: String,
        associationAddress: String,
        rememberMe: Boolean
    ): Result<SessionContext> = runCatching {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanEmail = email.trim().lowercase()
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        val cleanAssocName = associationName.trim()

        require(cleanFirst.length >= 2) { "Le prénom est requis." }
        require(cleanLast.length >= 2) { "Le nom est requis." }
        require(InputValidator.isValidEmail(cleanEmail)) { "Adresse e-mail invalide." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Numéro sénégalais (+221) invalide." }
        InputValidator.validatePassword(password)?.let { throw IllegalArgumentException(it) }
        require(cleanAssocName.length >= 3) { "Le nom de l'association est requis (min. 3 caractères)." }

        val existing = profileDao.getByEmail(cleanEmail)
        require(existing == null) { "Un compte existe déjà avec cet e-mail." }

        val now = System.currentTimeMillis()
        val profileId = UUID.randomUUID().toString()
        val associationId = UUID.randomUUID().toString()
        val assocCode = generateAssociationCode(cleanAssocName)
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password.toCharArray(), salt)

        database.withTransaction {
            val profile = ProfileEntity(
                id = profileId,
                email = cleanEmail,
                firstName = cleanFirst,
                lastName = cleanLast,
                phone = normalizedPhone,
                passwordHash = hash,
                passwordSalt = salt,
                createdAt = now,
                updatedAt = now
            )
            profileDao.insert(profile)

            val association = AssociationEntity(
                id = associationId,
                code = assocCode,
                name = cleanAssocName,
                phone = normalizedPhone,
                email = cleanEmail,
                address = associationAddress.trim(),
                currency = "XOF",
                createdAt = now,
                updatedAt = now
            )
            associationDao.insert(association)

            membershipDao.insert(
                MembershipEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = associationId,
                    profileId = profileId,
                    role = UserRole.ADMIN.key,
                    status = RecordStatus.ACTIVE.key,
                    createdAt = now,
                    updatedAt = now
                )
            )

            memberDao.insert(
                AssociationMemberEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = associationId,
                    profileId = profileId,
                    memberNumber = "MBR-0001",
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    phone = normalizedPhone,
                    email = cleanEmail,
                    address = associationAddress.trim(),
                    joinedAt = now,
                    status = RecordStatus.ACTIVE.key,
                    createdAt = now,
                    updatedAt = now
                )
            )

            val defaultCategories = listOf(
                ExpenseCategoryEntity(UUID.randomUUID().toString(), associationId, "Administration", "#102A43", true, now),
                ExpenseCategoryEntity(UUID.randomUUID().toString(), associationId, "Événements", "#164E78", true, now),
                ExpenseCategoryEntity(UUID.randomUUID().toString(), associationId, "Action sociale", "#16A36A", true, now),
                ExpenseCategoryEntity(UUID.randomUUID().toString(), associationId, "Logistique", "#E5B93F", true, now),
                ExpenseCategoryEntity(UUID.randomUUID().toString(), associationId, "Communication", "#D97706", true, now)
            )
            financeDao.insertCategories(defaultCategories)

            auditLogDao.insert(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = associationId,
                    actorProfileId = profileId,
                    actorName = "$cleanFirst $cleanLast",
                    action = "ASSOCIATION_CREATED",
                    entityType = "ASSOCIATION",
                    entityId = associationId,
                    details = "Création de l'association $cleanAssocName ($assocCode).",
                    createdAt = now
                )
            )
        }

        val expiresAt = now + if (rememberMe) SESSION_REMEMBER_MS else SESSION_STANDARD_MS
        val context = buildSessionContext(profileId, associationId, expiresAt)
            ?: throw IllegalStateException("Impossible d'ouvrir la session.")
        preferences.saveSession(
            StoredSession(
                profileId = profileId,
                associationId = associationId,
                token = PasswordHasher.generateSessionToken(),
                expiresAt = expiresAt,
                rememberMe = rememberMe
            )
        )
        _session.value = context
        context
    }

    suspend fun registerJoiningAssociation(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String,
        associationCode: String,
        rememberMe: Boolean
    ): Result<SessionContext> = runCatching {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanEmail = email.trim().lowercase()
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        val cleanCode = associationCode.trim().uppercase()

        require(cleanFirst.length >= 2) { "Le prénom est requis." }
        require(cleanLast.length >= 2) { "Le nom est requis." }
        require(InputValidator.isValidEmail(cleanEmail)) { "Adresse e-mail invalide." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Numéro sénégalais (+221) invalide." }
        InputValidator.validatePassword(password)?.let { throw IllegalArgumentException(it) }
        require(cleanCode.isNotBlank()) { "Le code de l'association est requis." }

        val association = associationDao.getByCode(cleanCode)
            ?: throw IllegalArgumentException("Aucune association trouvée avec ce code.")
        val existing = profileDao.getByEmail(cleanEmail)
        require(existing == null) { "Un compte existe déjà avec cet e-mail." }

        val now = System.currentTimeMillis()
        val profileId = UUID.randomUUID().toString()
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password.toCharArray(), salt)

        database.withTransaction {
            profileDao.insert(
                ProfileEntity(
                    id = profileId,
                    email = cleanEmail,
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    phone = normalizedPhone,
                    passwordHash = hash,
                    passwordSalt = salt,
                    createdAt = now,
                    updatedAt = now
                )
            )

            membershipDao.insert(
                MembershipEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = association.id,
                    profileId = profileId,
                    role = UserRole.MEMBER.key,
                    status = RecordStatus.ACTIVE.key,
                    createdAt = now,
                    updatedAt = now
                )
            )

            val nextNumber = memberDao.countByAssociation(association.id) + 1
            memberDao.insert(
                AssociationMemberEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = association.id,
                    profileId = profileId,
                    memberNumber = "MBR-${nextNumber.toString().padStart(4, '0')}",
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    phone = normalizedPhone,
                    email = cleanEmail,
                    joinedAt = now,
                    status = RecordStatus.ACTIVE.key,
                    createdAt = now,
                    updatedAt = now
                )
            )

            auditLogDao.insert(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = association.id,
                    actorProfileId = profileId,
                    actorName = "$cleanFirst $cleanLast",
                    action = "MEMBER_JOINED",
                    entityType = "MEMBERSHIP",
                    entityId = profileId,
                    details = "Adhésion du membre $cleanFirst $cleanLast via code $cleanCode.",
                    createdAt = now
                )
            )
        }

        val expiresAt = now + if (rememberMe) SESSION_REMEMBER_MS else SESSION_STANDARD_MS
        val context = buildSessionContext(profileId, association.id, expiresAt)
            ?: throw IllegalStateException("Impossible d'ouvrir la session.")
        preferences.saveSession(
            StoredSession(
                profileId = profileId,
                associationId = association.id,
                token = PasswordHasher.generateSessionToken(),
                expiresAt = expiresAt,
                rememberMe = rememberMe
            )
        )
        _session.value = context
        context
    }

    suspend fun login(email: String, password: String, rememberMe: Boolean): Result<SessionContext> = runCatching {
        val cleanEmail = email.trim().lowercase()
        require(InputValidator.isValidEmail(cleanEmail)) { "Adresse e-mail invalide." }
        require(password.isNotEmpty()) { "Veuillez saisir votre mot de passe." }

        val profile = profileDao.getByEmail(cleanEmail)
            ?: throw IllegalArgumentException("Identifiants incorrects.")
        require(profile.isActive) { "Ce compte a été désactivé." }

        val valid = PasswordHasher.verifyPassword(password.toCharArray(), profile.passwordSalt, profile.passwordHash)
        require(valid) { "Identifiants incorrects." }

        val membership = membershipDao.getPrimaryMembership(profile.id)
            ?: throw IllegalStateException("Aucune association active associée à ce compte.")

        val now = System.currentTimeMillis()
        val expiresAt = now + if (rememberMe) SESSION_REMEMBER_MS else SESSION_STANDARD_MS
        val context = buildSessionContext(profile.id, membership.associationId, expiresAt)
            ?: throw IllegalStateException("Session indisponible.")

        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                associationId = context.associationId,
                actorProfileId = context.profileId,
                actorName = context.fullName,
                action = "USER_LOGIN",
                entityType = "SESSION",
                entityId = context.profileId,
                details = "Connexion réussie (${context.role.key}).",
                createdAt = now
            )
        )

        preferences.saveSession(
            StoredSession(
                profileId = profile.id,
                associationId = membership.associationId,
                token = PasswordHasher.generateSessionToken(),
                expiresAt = expiresAt,
                rememberMe = rememberMe
            )
        )
        _session.value = context
        context
    }

    suspend fun logout() {
        val current = _session.value
        if (current != null) {
            runCatching {
                auditLogDao.insert(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        associationId = current.associationId,
                        actorProfileId = current.profileId,
                        actorName = current.fullName,
                        action = "USER_LOGOUT",
                        entityType = "SESSION",
                        entityId = current.profileId,
                        details = "Déconnexion de la session.",
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }
        preferences.clearSession()
        _session.value = null
    }

    suspend fun verifyAccountForReset(email: String, phone: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        require(InputValidator.isValidEmail(cleanEmail)) { "Adresse e-mail invalide." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Numéro +221 invalide." }

        val profile = profileDao.getByEmail(cleanEmail)
            ?: throw IllegalArgumentException("Aucun compte trouvé pour ces informations.")
        require(profile.phone == normalizedPhone) { "Le numéro de téléphone ne correspond pas au compte." }
        profile.id
    }

    suspend fun resetPassword(profileId: String, newPassword: String): Result<Unit> = runCatching {
        InputValidator.validatePassword(newPassword)?.let { throw IllegalArgumentException(it) }
        val profile = profileDao.getById(profileId)
            ?: throw IllegalArgumentException("Compte introuvable.")
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword.toCharArray(), salt)
        profileDao.update(
            profile.copy(
                passwordHash = hash,
                passwordSalt = salt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateProfile(
        firstName: String,
        lastName: String,
        phone: String,
        avatarUri: String?
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireSession(_session.value)
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        require(firstName.trim().length >= 2) { "Prénom invalide." }
        require(lastName.trim().length >= 2) { "Nom invalide." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Numéro +221 invalide." }

        val profile = profileDao.getById(active.profileId) ?: throw IllegalStateException("Profil introuvable.")
        profileDao.update(
            profile.copy(
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                phone = normalizedPhone,
                avatarUri = avatarUri ?: profile.avatarUri,
                updatedAt = System.currentTimeMillis()
            )
        )
        refreshSession()
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = runCatching {
        val active = PermissionGuard.requireSession(_session.value)
        InputValidator.validatePassword(newPassword)?.let { throw IllegalArgumentException(it) }
        val profile = profileDao.getById(active.profileId) ?: throw IllegalStateException("Profil introuvable.")
        val valid = PasswordHasher.verifyPassword(
            currentPassword.toCharArray(),
            profile.passwordSalt,
            profile.passwordHash
        )
        require(valid) { "Mot de passe actuel incorrect." }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword.toCharArray(), salt)
        profileDao.update(
            profile.copy(
                passwordHash = hash,
                passwordSalt = salt,
                updatedAt = System.currentTimeMillis()
            )
        )
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                associationId = active.associationId,
                actorProfileId = active.profileId,
                actorName = active.fullName,
                action = "PASSWORD_CHANGED",
                entityType = "PROFILE",
                entityId = active.profileId,
                details = "Mot de passe modifié par l'utilisateur.",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    fun observeAssociation(associationId: String): Flow<AssociationEntity?> =
        associationDao.observeById(associationId)

    suspend fun updateAssociation(
        name: String,
        description: String,
        phone: String,
        email: String,
        address: String,
        logoUri: String?,
        currency: String
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(_session.value, setOf(UserRole.ADMIN))
        require(name.trim().length >= 3) { "Nom d'association requis." }
        if (phone.isNotBlank()) {
            require(InputValidator.isValidSenegalPhone(phone)) { "Numéro +221 invalide." }
        }
        if (email.isNotBlank()) {
            require(InputValidator.isValidEmail(email)) { "Adresse e-mail invalide." }
        }
        val current = associationDao.getById(active.associationId)
            ?: throw IllegalStateException("Association introuvable.")
        associationDao.update(
            current.copy(
                name = name.trim(),
                description = description.trim(),
                phone = if (phone.isNotBlank()) InputValidator.normalizeSenegalPhone(phone) else "",
                email = email.trim(),
                address = address.trim(),
                logoUri = logoUri ?: current.logoUri,
                currency = currency.ifBlank { "XOF" },
                updatedAt = System.currentTimeMillis()
            )
        )
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                associationId = active.associationId,
                actorProfileId = active.profileId,
                actorName = active.fullName,
                action = "ASSOCIATION_UPDATED",
                entityType = "ASSOCIATION",
                entityId = active.associationId,
                details = "Informations de l'association mises à jour.",
                createdAt = System.currentTimeMillis()
            )
        )
        refreshSession()
    }

    fun observeAssociationUsers(associationId: String): Flow<List<AssociationUserAccess>> {
        return combine(
            membershipDao.observeByAssociation(associationId),
            memberDao.observeByAssociation(associationId)
        ) { memberships, _ ->
            memberships.mapNotNull { m ->
                val profile = profileDao.getById(m.profileId) ?: return@mapNotNull null
                AssociationUserAccess(
                    membershipId = m.id,
                    profileId = profile.id,
                    fullName = "${profile.firstName} ${profile.lastName}".trim(),
                    email = profile.email,
                    phone = profile.phone,
                    role = UserRole.fromKey(m.role),
                    status = RecordStatus.fromKey(m.status)
                )
            }
        }
    }

    suspend fun updateUserRole(membershipId: String, newRole: UserRole): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(_session.value, setOf(UserRole.ADMIN))
        val target = membershipDao.getById(membershipId)
            ?: throw IllegalArgumentException("Utilisateur introuvable.")
        PermissionGuard.requireAssociation(active, target.associationId)
        require(!(target.profileId == active.profileId && newRole != UserRole.ADMIN)) {
            "Vous ne pouvez pas retirer vos propres droits administrateur."
        }
        membershipDao.update(
            target.copy(role = newRole.key, updatedAt = System.currentTimeMillis())
        )
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                associationId = active.associationId,
                actorProfileId = active.profileId,
                actorName = active.fullName,
                action = "ROLE_UPDATED",
                entityType = "MEMBERSHIP",
                entityId = membershipId,
                details = "Nouveau rôle attribué : ${newRole.key}.",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun createUserAccess(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        tempPassword: String,
        role: UserRole
    ): Result<Unit> = runCatching {
        val active = PermissionGuard.requireRole(_session.value, setOf(UserRole.ADMIN))
        val cleanEmail = email.trim().lowercase()
        val normalizedPhone = InputValidator.normalizeSenegalPhone(phone)
        require(firstName.trim().length >= 2) { "Prénom requis." }
        require(lastName.trim().length >= 2) { "Nom requis." }
        require(InputValidator.isValidEmail(cleanEmail)) { "E-mail invalide." }
        require(InputValidator.isValidSenegalPhone(normalizedPhone)) { "Téléphone +221 invalide." }
        InputValidator.validatePassword(tempPassword)?.let { throw IllegalArgumentException(it) }
        require(profileDao.getByEmail(cleanEmail) == null) { "Cet e-mail est déjà utilisé." }

        val now = System.currentTimeMillis()
        val profileId = UUID.randomUUID().toString()
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(tempPassword.toCharArray(), salt)

        database.withTransaction {
            profileDao.insert(
                ProfileEntity(
                    id = profileId,
                    email = cleanEmail,
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    phone = normalizedPhone,
                    passwordHash = hash,
                    passwordSalt = salt,
                    createdAt = now,
                    updatedAt = now
                )
            )
            membershipDao.insert(
                MembershipEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = active.associationId,
                    profileId = profileId,
                    role = role.key,
                    status = RecordStatus.ACTIVE.key,
                    createdAt = now,
                    updatedAt = now
                )
            )
            val nextNumber = memberDao.countByAssociation(active.associationId) + 1
            memberDao.insert(
                AssociationMemberEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = active.associationId,
                    profileId = profileId,
                    memberNumber = "MBR-${nextNumber.toString().padStart(4, '0')}",
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    phone = normalizedPhone,
                    email = cleanEmail,
                    joinedAt = now,
                    status = RecordStatus.ACTIVE.key,
                    createdAt = now,
                    updatedAt = now
                )
            )
            auditLogDao.insert(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    associationId = active.associationId,
                    actorProfileId = active.profileId,
                    actorName = active.fullName,
                    action = "USER_ACCESS_CREATED",
                    entityType = "MEMBERSHIP",
                    entityId = profileId,
                    details = "Accès créé pour ${firstName.trim()} ${lastName.trim()} (${role.key}).",
                    createdAt = now
                )
            )
        }
    }

    fun observeHasAnyAccount(): Flow<Boolean> = associationDao.observeAllActive().map { it.isNotEmpty() }

    private fun generateAssociationCode(name: String): String {
        val letters = name.uppercase().filter { it.isLetter() }.take(3).padEnd(3, 'J')
        val suffix = UUID.randomUUID().toString().replace("-", "").take(4).uppercase()
        return "$letters-$suffix"
    }
}
