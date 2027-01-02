package com.developer.yunay.moneyrewise.ui.screens.report

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.model.MonthReport
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.SafeGreen
import com.developer.yunay.moneyrewise.ui.theme.SubtleSurface
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class ReportUiState(
    val month: YearMonth = YearMonth.now(),
    val report: MonthReport? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
) {
    val canGoForward: Boolean get() = month < YearMonth.now()
    val isCurrentMonth: Boolean get() = month == YearMonth.now()
}

/** Monthly report for the month in the route ("report?month=2026-12"), or this month. */
// @JvmOverloads adds the (SavedStateHandle) constructor viewModel()'s default factory needs;
// without it opening the report crashed the app ("Cannot create an instance of MonthlyReportViewModel").
class MonthlyReportViewModel @JvmOverloads constructor(
    savedState: SavedStateHandle,
    private val repository: FinanceRepository = FinanceRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ReportUiState(month = savedState.get<String>("month")?.let { runCatching { YearMonth.parse(it) }.getOrNull() } ?: YearMonth.now())
    )
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()
    private var job: Job? = null

    init { load() }

    fun previous() { _uiState.update { it.copy(month = it.month.minusMonths(1), report = null) }; load() }
    fun next() { if (_uiState.value.canGoForward) { _uiState.update { it.copy(month = it.month.plusMonths(1), report = null) }; load() } }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    private fun load() {
        job?.cancel()
        val month = _uiState.value.month
        _uiState.update { it.copy(isLoading = true) }
        job = viewModelScope.launch {
            try {
                val r = repository.monthReport(month)
                _uiState.update { it.copy(report = r, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
}

@Composable
fun MonthlyReportScreen(onBack: () -> Unit, viewModel: MonthlyReportViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    val context = LocalContext.current
    MonthlyReportContent(state, onBack, viewModel::previous, viewModel::next, onShare = { r -> share(context, r) })
}

private fun monthName(m: YearMonth): String = m.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))

private fun share(context: Context, r: MonthReport) {
    val text = context.getString(
        R.string.report_share_text, monthName(r.month),
        r.income.toRupees(), r.spent.toRupees(), r.savings.toRupees(), r.leftOver.toRupees(),
    )
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.report_share)))
}

@Composable
fun MonthlyReportContent(
    state: ReportUiState,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShare: (MonthReport) -> Unit,
) {
    val r = state.report
    FormScreenLayout(
        spacing = 12.dp,
        bottomAction = if (r != null && r.hasData) ({ PrimaryButton(text = stringResource(R.string.report_share), onClick = { onShare(r) }) }) else null,
    ) {
        ScreenHeader(title = stringResource(R.string.report_title), subtitle = stringResource(R.string.report_subtitle), onBack = onBack)
        MonthSwitcher(state, onPrevious, onNext)
        when {
            r == null -> Text(stringResource(R.string.loading), fontSize = 14.sp, color = TextSecondary)
            !r.hasData -> Text(stringResource(R.string.report_empty, monthName(r.month)), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
            else -> ReportBody(r, state.isCurrentMonth)
        }
    }
}

@Composable
private fun MonthSwitcher(state: ReportUiState, onPrevious: () -> Unit, onNext: () -> Unit) {
    val prevCd = stringResource(R.string.report_prev_month_cd)
    val nextCd = stringResource(R.string.report_next_month_cd)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onPrevious, modifier = Modifier.semantics { contentDescription = prevCd }) {
            Text("‹", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        Text(monthName(state.month), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        TextButton(onClick = onNext, enabled = state.canGoForward, modifier = Modifier.semantics { contentDescription = nextCd }) {
            Text("›", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = if (state.canGoForward) TextPrimary else BorderLight)
        }
    }
}

@Composable
private fun ReportBody(r: MonthReport, inProgress: Boolean) {
    // How the month went
    AppCard(Modifier.fillMaxWidth(), containerColor = SubtleSurface) {
        Text(
            stringResource(if (r.onTrack) R.string.report_on_track else R.string.report_off_track),
            fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (r.onTrack) SafeGreen else DangerRed,
        )
        Spacer(Modifier.height(6.dp))
        val pct = if (r.income > 0) (r.savings * 100 / r.income).toInt() else 0
        Text(stringResource(R.string.report_saved_line, r.savings.toRupees(), pct), fontSize = 14.sp, lineHeight = 20.sp, color = TextPrimary)
        if (inProgress) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.report_in_progress), fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
        }
    }

    // Summary
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.report_summary), fontSize = 13.sp, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        SummaryRow(stringResource(R.string.metric_income), r.income)
        SummaryRow(stringResource(R.string.metric_essentials), r.essentials)
        SummaryRow(stringResource(R.string.spend_type_spending), r.spending)
        SummaryRow(stringResource(R.string.report_saved), r.savings)
        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = BorderLight)
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.report_left_over), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(r.leftOver.toRupees(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (r.leftOver < 0) DangerRed else AccentOrange)
        }
    }

    // Plan vs actual
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.report_plan_vs_actual), fontSize = 13.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Saving: reaching the target is good; spending: staying under it is good
            PlanBar(stringResource(R.string.metric_savings), r.savings, r.saveTarget, goodWhenOver = true)
            PlanBar(stringResource(R.string.metric_essentials), r.essentials, r.essentialsTarget, goodWhenOver = false)
            PlanBar(stringResource(R.string.spend_type_spending), r.spending, r.bufferTarget, goodWhenOver = false)
        }
    }

    // Where most of it went
    if (r.topCategories.isNotEmpty()) {
        AppCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.report_top_categories), fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            val total = r.topCategories.sumOf { it.second }.coerceAtLeast(1)
            val all = (r.spent).coerceAtLeast(total)
            r.topCategories.forEach { (name, amount) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(stringResource(R.string.report_share_of_spent, (amount * 100 / all).toInt()), fontSize = 12.sp, color = TextSecondary)
                    }
                    Text(amount.toRupees(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                }
            }
        }
    }

    // Compared with last month
    val prevSpent = r.previousSpent
    val prevSaved = r.previousSaved
    if (prevSpent != null && prevSaved != null && (prevSpent > 0 || prevSaved > 0)) {
        AppCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.report_vs_last_month), fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            val dSpent = r.spent - prevSpent
            Text(
                when {
                    abs(dSpent) < 100 -> stringResource(R.string.report_spent_same)
                    dSpent > 0 -> stringResource(R.string.report_spent_more, dSpent.toRupees())
                    else -> stringResource(R.string.report_spent_less, (-dSpent).toRupees())
                },
                fontSize = 14.sp, lineHeight = 20.sp, color = if (dSpent > 100) DangerRed else TextPrimary,
            )
            val dSaved = r.savings - prevSaved
            if (abs(dSaved) >= 100) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (dSaved > 0) stringResource(R.string.report_saved_more, dSaved.toRupees()) else stringResource(R.string.report_saved_less, (-dSaved).toRupees()),
                    fontSize = 14.sp, lineHeight = 20.sp, color = if (dSaved > 0) SuccessGreen else TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, amount: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, fontSize = 14.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Text(amount.toRupees(), fontSize = 14.sp, color = TextPrimary)
    }
}

/** "Essentials  ₹18,000 of ₹19,500" with a bar; red when a spending bucket goes over its target. */
@Composable
private fun PlanBar(label: String, actual: Long, target: Long, goodWhenOver: Boolean) {
    val progress = if (target > 0) (actual.toFloat() / target).coerceIn(0f, 1f) else 0f
    val over = target in 1 until actual
    val color: Color = when {
        goodWhenOver && actual >= target && target > 0 -> SuccessGreen
        !goodWhenOver && over -> DangerRed
        else -> BrandOrange
    }
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.goal_progress, actual.toRupees(), target.toRupees()), fontSize = 13.sp, color = if (!goodWhenOver && over) DangerRed else TextSecondary)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = BorderLight,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
        )
    }
}

@PhonePreview
@Composable
private fun MonthlyReportPreview() = PreviewTheme {
    MonthlyReportContent(
        ReportUiState(
            month = YearMonth.of(2026, 11),
            isLoading = false,
            report = MonthReport(
                YearMonth.of(2026, 11), income = 65_000, essentials = 18_200, spending = 21_400, savings = 22_000, leftOver = 3_400,
                onTrack = false, saveTarget = 26_000, essentialsTarget = 19_500, bufferTarget = 19_500,
                topCategories = listOf("House Rent" to 15_000L, "Food" to 8_200L, "Shopping" to 6_100L),
                previousSpent = 36_000, previousSaved = 24_500,
            ),
        ),
        {}, {}, {}, {},
    )
}
