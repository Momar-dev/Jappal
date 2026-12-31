package com.example.feature.finance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.repository.AssociationDataRepository
import com.example.data.service.MediaStorageHelper
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.ExpenseStatus
import com.example.domain.model.MonthlyRevenuePoint
import com.example.domain.model.PaymentStatus
import com.example.domain.model.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceMovement(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountXof: Long,
    val date: Long,
    val isIncome: Boolean,
    val cancelled: Boolean,
    val justificationUri: String? = null
)

data class FinanceUiState(
    val totalIncomeXof: Long = 0L,
    val totalExpensesXof: Long = 0L,
    val balanceXof: Long = 0L,
    val categories: List<ExpenseCategoryEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val movements: List<FinanceMovement> = emptyList(),
    val monthlySeries: List<MonthlyRevenuePoint> = emptyList(),
    val message: String? = null,
    val isError: Boolean = false
)

class FinanceViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository,
    private val mediaStorageHelper: MediaStorageHelper
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null)
    val message: StateFlow<Pair<String, Boolean>?> = _message.asStateFlow()

    val uiState: StateFlow<FinanceUiState> = combine(
        combine(
            dataRepository.observePaymentDetails(session.associationId),
            dataRepository.observeRawPayments(session.associationId),
            dataRepository.observeExpenses(session.associationId)
        ) { pd, rp, e -> Triple(pd, rp, e) },
        dataRepository.observeExpenseCategories(session.associationId),
        _message
    ) { (detailedPayments, rawPayments, expenses), categories, msg ->
        val catMap = categories.associateBy { it.id }
        val confirmedRaw = rawPayments.filter { it.status == PaymentStatus.CONFIRMED.key }
        val approvedExp = expenses.filter { it.status == ExpenseStatus.APPROVED.key }

        val incomeTotal = confirmedRaw.sumOf { it.amountXof }
        val expenseTotal = approvedExp.sumOf { it.amountXof }

        val incomeMovements = detailedPayments
            .filter { it.status == PaymentStatus.CONFIRMED }
            .map {
                FinanceMovement(
                    id = "in_${it.id}",
                    title = it.memberName,
                    subtitle = "${it.contributionName} • Recette",
                    amountXof = it.amountXof,
                    date = it.paymentDate,
                    isIncome = true,
                    cancelled = false
                )
            }
        val expenseMovements = expenses.map {
            FinanceMovement(
                id = it.id,
                title = it.title,
                subtitle = "${catMap[it.categoryId]?.name ?: "Dépense"}${if (it.beneficiary.isNotBlank()) " • ${it.beneficiary}" else ""}",
                amountXof = it.amountXof,
                date = it.expenseDate,
                isIncome = false,
                cancelled = it.status == ExpenseStatus.CANCELLED.key,
                justificationUri = it.justificationUri
            )
        }

        val movements = (incomeMovements + expenseMovements).sortedByDescending { it.date }
        val monthly = FinanceCalculator.computeMonthlySeries(confirmedRaw, approvedExp)

        FinanceUiState(
            totalIncomeXof = incomeTotal,
            totalExpensesXof = expenseTotal,
            balanceXof = incomeTotal - expenseTotal,
            categories = categories,
            expenses = expenses,
            movements = movements,
            monthlySeries = monthly,
            message = msg?.first,
            isError = msg?.second ?: false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinanceUiState())

    fun clearMessage() {
        _message.value = null
    }

    fun saveJustification(uri: Uri): String? = mediaStorageHelper.copyPickerUriToInternal(uri, "expense")

    fun addExpense(
        categoryId: String,
        title: String,
        description: String,
        beneficiary: String,
        amountXof: Long,
        expenseDate: Long,
        justificationUri: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            dataRepository.addExpense(
                session, categoryId, title, description, beneficiary, amountXof, expenseDate, justificationUri
            ).fold(
                onSuccess = {
                    _message.value = "Dépense enregistrée." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Ajout impossible.") to true
                }
            )
        }
    }

    fun addCategory(name: String, colorHex: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            dataRepository.addExpenseCategory(session, name, colorHex).fold(
                onSuccess = {
                    _message.value = "Catégorie ajoutée." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Impossible d'ajouter la catégorie.") to true
                }
            )
        }
    }

    fun cancelExpense(expenseId: String) {
        viewModelScope.launch {
            dataRepository.cancelExpense(session, expenseId).fold(
                onSuccess = { _message.value = "Dépense annulée." to false },
                onFailure = { _message.value = (it.message ?: "Annulation impossible.") to true }
            )
        }
    }
}
