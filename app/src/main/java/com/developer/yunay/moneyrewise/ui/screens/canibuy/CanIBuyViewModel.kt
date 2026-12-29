package com.developer.yunay.moneyrewise.ui.screens.canibuy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.remote.CanIBuyDto
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.data.repository.rupees
import com.developer.yunay.moneyrewise.util.parseAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PurchaseVerdict { GO_AHEAD, WAIT, NOT_NOW }

data class PurchaseResult(
    val safeToSpend: Long,
    val afterPurchase: Long,
    val upcomingBills: Long,
    val verdict: PurchaseVerdict,
)

data class CanIBuyUiState(
    val itemName: String = "",
    val itemCost: String = "",
    val result: PurchaseResult? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val canCheck: Boolean get() = itemName.isNotBlank() && itemCost.parseAmount() > 0 && !isBusy
}

/** Figma "13 Can I Buy": POST /simulator/can-i-buy checks the purchase against this month's money and upcoming bills. */
class CanIBuyViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CanIBuyUiState())
    val uiState: StateFlow<CanIBuyUiState> = _uiState.asStateFlow()

    fun onItemName(v: String) = _uiState.update { it.copy(itemName = v, result = null) }
    fun onItemCost(v: String) = _uiState.update { it.copy(itemCost = v.filter(Char::isDigit).take(10), result = null) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    fun check() {
        val state = _uiState.value
        if (!state.canCheck) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                val dto = repository.canIBuy(state.itemName.trim(), state.itemCost.parseAmount())
                _uiState.update { it.copy(isBusy = false, result = dto.toResult()) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}

internal fun CanIBuyDto.toResult() = PurchaseResult(
    safeToSpend = safeToSpend.rupees(),
    afterPurchase = afterPurchase.rupees(),
    upcomingBills = upcomingBills.rupees(),
    verdict = when (verdict) {
        "wait" -> PurchaseVerdict.WAIT
        "not_now" -> PurchaseVerdict.NOT_NOW
        else -> PurchaseVerdict.GO_AHEAD
    },
)
