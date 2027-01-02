package com.developer.yunay.moneyrewise.ui.screens.canibuy

import com.developer.yunay.moneyrewise.data.money.SafeToSpend
import kotlinx.coroutines.flow.first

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
    /** Worked out on the phone from safe to spend (see [resultFor]); false when it came from the server. */
    val onPhone: Boolean = false,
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

/**
 * Figma "13 Can I Buy". The verdict comes from the same "safe to spend" figure as Home, the forecast and the
 * "Effect on your goals" card (worked out on the phone), so the screen never gives two answers. The check is
 * still sent to POST /simulator/can-i-buy for the user's history; its own verdict is only used when the money
 * overview can't be worked out.
 */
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
                val cost = state.itemCost.parseAmount()
                val safe = runCatching { repository.overview.first()?.safe }.getOrNull()
                val result = if (safe != null) {
                    // Saved for the history; a failure here doesn't stop the answer
                    runCatching { repository.canIBuy(state.itemName.trim(), cost) }
                    resultFor(cost, safe)
                } else {
                    repository.canIBuy(state.itemName.trim(), cost).toResult()
                }
                _uiState.update { it.copy(isBusy = false, result = result) }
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

/**
 * The verdict from the on-phone safe-to-spend figure: [SafeToSpend.freeToUse] is what is left until the next income
 * after bills, repeating spends, SIPs, EMIs, this month's goal saving and the cushion.
 * - Go ahead: it fits in that free money, so nothing planned is touched.
 * - Maybe wait: it needs some of the goal saving or the cushion, but every bill is still covered.
 * - Not right now: it would leave too little for the bills, SIPs and EMIs due before the next income.
 */
internal fun resultFor(cost: Long, safe: SafeToSpend): PurchaseResult {
    val free = safe.freeToUse
    val beforeCommitments = free + safe.goalReserve + safe.cushion
    val verdict = when {
        cost <= free -> PurchaseVerdict.GO_AHEAD
        cost <= beforeCommitments -> PurchaseVerdict.WAIT
        else -> PurchaseVerdict.NOT_NOW
    }
    return PurchaseResult(
        safeToSpend = maxOf(0L, free), afterPurchase = free - cost, upcomingBills = safe.committed, verdict = verdict, onPhone = true,
    )
}
