package com.developer.yunay.moneyrewise.ui.screens.detail

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.ui.components.MessageToast
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.BackButton
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import com.developer.yunay.moneyrewise.data.model.GoalContribution
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import com.developer.yunay.moneyrewise.ui.components.AddMoneyDialog
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap

/** What the detail screen shows, whichever list it was opened from. */
data class ItemDetail(
    val title: String,
    val dateLabel: String,
    val date: String,
    val amountLabel: String,
    val amount: Long,
    val notes: String,
    /** Set only for a goal: how much is saved so far, shown with a progress bar and "Add money". */
    val goal: GoalSavings? = null,
    /** Bills: comes back every month / is past its due date. */
    val monthly: Boolean = false,
    val overdue: Boolean = false,
)

data class GoalSavings(
    val saved: Long,
    val target: Long,
    val progress: Float,
    /** Money added to the goal, newest first; null until it has loaded. */
    val history: List<GoalContribution>? = null,
) {
    val remaining: Long get() = (target - saved).coerceAtLeast(0)
    /** Saved before the goal was added (not a contribution), so the history still adds up to [saved]. */
    val savedAtStart: Long get() = history?.let { h -> (saved - h.sumOf { it.amount }).coerceAtLeast(0) } ?: 0
}

/** Opened from a spend (Spending), a goal (Goals) or a bill (Upcoming Bills); [source] and [id] come from the route. */
@Composable
fun ItemDetailScreen(source: DetailSource, id: Long, onBack: () -> Unit, onEdit: (() -> Unit)? = null) {
    val viewModel: ItemDetailViewModel = viewModel(key = "${source.name}/$id", factory = ItemDetailViewModel.factory(source, id))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    ErrorToast(state.error, viewModel::errorShown)
    MessageToast(state.message, viewModel::messageShown)
    ItemDetailContent(
        state.item,
        onBack,
        isLoading = state.isLoading,
        isAddingMoney = state.isAddingMoney,
        onAddMoney = viewModel::addMoney,
        removingContributionId = state.removingContributionId,
        onRemoveContribution = viewModel::removeContribution,
        onEdit = onEdit,
        onDelete = if (source == DetailSource.Spending) ({ confirmDelete = true }) else null,
        isPaying = state.isDeleting,
        goalPlan = if (source == DetailSource.Goal) ({ open -> com.developer.yunay.moneyrewise.ui.screens.goals.GoalPlanCard(goalId = id, onAddMoney = open) }) else null,
        onMarkPaid = if (source == DetailSource.Bill) ({
            viewModel.payBill {
                Toast.makeText(context, context.getString(R.string.bill_paid_done), Toast.LENGTH_SHORT).show()
                onBack()
            }
        }) else null,
    )
    val item = state.item
    if (confirmDelete && item != null) {
        DeleteSpendDialog(
            item = item,
            isBusy = state.isDeleting,
            onDismiss = { if (!state.isDeleting) confirmDelete = false },
            onConfirm = {
                viewModel.deleteSpend {
                    confirmDelete = false
                    Toast.makeText(context, context.getString(R.string.spend_deleted), Toast.LENGTH_SHORT).show()
                    onBack()
                }
            },
        )
    }
}

/** "Delete this spending?" — removes it from this month's totals; can't be undone. */
@Composable
private fun DeleteSpendDialog(item: ItemDetail, isBusy: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = { Text(stringResource(R.string.delete_spend_title), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Text(stringResource(R.string.delete_spend_message, item.amount.toRupees(), item.title), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text(stringResource(if (isBusy) R.string.action_deleting else R.string.action_delete), fontWeight = FontWeight.Bold, color = if (isBusy) TextSecondary else DangerRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        },
    )
}

/** Figma "Detail Screen" (45:124): back arrow; right-aligned title; a date + amount card; a notes card. */
@Composable
fun ItemDetailContent(
    item: ItemDetail?,
    onBack: () -> Unit,
    isLoading: Boolean = false,
    isAddingMoney: Boolean = false,
    /** Goals only: (amount, onDone) — adds money to the goal, then calls onDone to close the dialog. */
    onAddMoney: (Long, () -> Unit) -> Unit = { _, _ -> },
    removingContributionId: Long? = null,
    /** Goals only: (contribution, onDone) — removes it, then calls onDone to close the confirmation. */
    onRemoveContribution: (GoalContribution, () -> Unit) -> Unit = { _, _ -> },
    /** Opens the Edit form (spends and goals); null hides the pencil. */
    onEdit: (() -> Unit)? = null,
    /** Asks to delete the item (spends); null hides the bin. */
    onDelete: (() -> Unit)? = null,
    /** Bills: "Mark as paid" at the bottom; null hides it. */
    onMarkPaid: (() -> Unit)? = null,
    isPaying: Boolean = false,
    /** Goals only: the goal planner card; it is given a way to open "Add money" with an amount filled in. */
    goalPlan: (@Composable (openAddMoney: (Long) -> Unit) -> Unit)? = null,
) {
    var addMoneyOpen by remember { mutableStateOf(false) }
    var addMoneyPrefill by remember { mutableStateOf(0L) }
    // The contribution the "Remove?" confirmation is open for
    var toRemove by remember { mutableStateOf<GoalContribution?>(null) }
    val goal = item?.goal
    FormScreenLayout(
        spacing = 0.dp,
        bottomAction = when {
            goal != null -> ({ PrimaryButton(text = stringResource(R.string.add_money), onClick = { addMoneyPrefill = 0; addMoneyOpen = true }) })
            item != null && onMarkPaid != null -> ({
                PrimaryButton(text = stringResource(if (isPaying) R.string.bill_marking_paid else R.string.bill_mark_paid), enabled = !isPaying, onClick = onMarkPaid)
            })
            else -> null
        },
    ) {
        // Figma puts the arrow 8dp left of the cards' edge; Edit and Delete sit on the right
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = onBack)
            Spacer(Modifier.weight(1f))
            if (item != null && onEdit != null) HeaderAction(R.drawable.ic_edit, stringResource(R.string.action_edit), TextPrimary, onEdit)
            if (item != null && onDelete != null) HeaderAction(R.drawable.ic_delete, stringResource(R.string.action_delete), DangerRed, onDelete)
        }
        Spacer(Modifier.height(20.dp))
        if (item == null) {
            Text(stringResource(if (isLoading) R.string.loading else R.string.detail_missing), fontSize = 14.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        Text(
            item.title,
            fontSize = 26.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        AppCard(Modifier.fillMaxWidth().heightIn(min = 94.dp), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 19.dp, bottom = 19.dp)) {
            Text(item.date.ifBlank { stringResource(R.string.no_end_date) }, fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            Text(item.amount.toRupeesSpaced(), fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
            if (item.overdue || item.monthly) {
                Spacer(Modifier.height(8.dp))
                Text(
                    listOfNotNull(
                        stringResource(R.string.bill_overdue).takeIf { item.overdue },
                        stringResource(R.string.bill_repeats_monthly).takeIf { item.monthly },
                    ).joinToString(" · "),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (item.overdue) DangerRed else TextSecondary,
                )
            }
        }
        if (goal != null) {
            Spacer(Modifier.height(8.dp))
            GoalSavingsCard(goal)
            goalPlan?.let {
                Spacer(Modifier.height(8.dp))
                it { amount -> addMoneyPrefill = amount; addMoneyOpen = true }
            }
            Spacer(Modifier.height(8.dp))
            ContributionHistoryCard(goal, onRemove = { toRemove = it })
        }
        Spacer(Modifier.height(8.dp))
        AppCard(Modifier.fillMaxWidth().heightIn(min = 237.dp), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 20.dp, top = 16.dp, bottom = 16.dp)) {
            Text(stringResource(R.string.detail_notes), fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            if (item.notes.isBlank()) Text(stringResource(R.string.detail_no_notes), fontSize = 18.sp, lineHeight = 24.sp, color = TextSecondary)
            else Text(item.notes, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }

    if (addMoneyOpen && goal != null) {
        AddMoneyDialog(
            goalName = item?.title.orEmpty(),
            remaining = goal.remaining,
            isBusy = isAddingMoney,
            onDismiss = { if (!isAddingMoney) addMoneyOpen = false },
            onConfirm = { amount -> onAddMoney(amount) { addMoneyOpen = false } },
            initialAmount = addMoneyPrefill,
        )
    }

    toRemove?.let { c ->
        val busy = removingContributionId == c.id
        RemoveContributionDialog(
            contribution = c,
            goalName = item?.title.orEmpty(),
            isBusy = busy,
            onDismiss = { if (!busy) toRemove = null },
            onConfirm = { onRemoveContribution(c) { toRemove = null } },
        )
    }
}

/** A round icon button with a text label under the screen's top bar (Edit / Delete). */
@Composable
private fun HeaderAction(icon: Int, label: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = tint)
    }
}

/** "Remove ₹2,000?" — the removal also lowers the goal's saved total and can't be undone. */
@Composable
private fun RemoveContributionDialog(
    contribution: GoalContribution,
    goalName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = { Text(stringResource(R.string.remove_title, contribution.amount.toRupees()), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Text(
                stringResource(R.string.remove_message, contribution.amount.toRupees(), contribution.date, goalName),
                fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text(stringResource(if (isBusy) R.string.action_removing else R.string.action_remove), fontWeight = FontWeight.Bold, color = if (isBusy) TextSecondary else DangerRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        },
    )
}

/** "Saved so far": saved amount, a progress bar, percent and what is left to reach the target. */
@Composable
private fun GoalSavingsCard(goal: GoalSavings) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 18.dp)) {
        Text(stringResource(R.string.saved_so_far), fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                goal.saved.toRupeesSpaced(),
                fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text("${(goal.progress * 100).toInt()}%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { goal.progress },
            color = BrandOrange,
            trackColor = BorderLight,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (goal.remaining == 0L) stringResource(R.string.goal_reached) else stringResource(R.string.goal_left, goal.remaining.toRupees(), goal.target.toRupees()),
            fontSize = 13.sp, lineHeight = 16.sp, color = TextSecondary,
        )
    }
}

/** "Contribution history": each "Add money" with its date, newest first. */
@Composable
private fun ContributionHistoryCard(goal: GoalSavings, onRemove: (GoalContribution) -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 16.dp)) {
        Text(stringResource(R.string.contribution_history), fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        val history = goal.history
        when {
            history == null -> Text(stringResource(R.string.loading), fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 6.dp))
            history.isEmpty() && goal.savedAtStart == 0L ->
                Text(stringResource(R.string.contribution_empty), fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 6.dp))
            else -> {
                history.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider(color = BorderLight)
                    ContributionRow(c.date, "+${c.amount.toRupees()}", onRemove = { onRemove(c) })
                }
                if (goal.savedAtStart > 0) {
                    if (history.isNotEmpty()) HorizontalDivider(color = BorderLight)
                    ContributionRow(stringResource(R.string.saved_at_start), goal.savedAtStart.toRupees())
                }
            }
        }
    }
}

@Composable
private fun ContributionRow(label: String, amount: String, onRemove: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, color = TextPrimary, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        Text(amount, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
        if (onRemove != null) {
            IconButton(onClick = onRemove, modifier = Modifier.padding(start = 4.dp).size(36.dp)) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.remove_cd, amount, label), tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** "₹ 10,000", with the space the design uses. */
private fun Long.toRupeesSpaced(): String = toRupees().replaceFirst("₹", "₹ ")

@PhonePreview
@Composable
private fun SpendDetailPreview() = PreviewTheme {
    ItemDetailContent(ItemDetail("House Rent", "Date", "25 Dec, 2026", "Amount", 10_000, "This is the Nov rent that need is paid"), {})
}

@PhonePreview
@Composable
private fun GoalDetailPreview() = PreviewTheme {
    ItemDetailContent(
        ItemDetail("Trip to GOA", "End date", "31 Mar, 2027", "Target", 40_000, "", goal = GoalSavings(
            12_000, 40_000, 0.3f,
            listOf(GoalContribution(2, 2_000, "29 Dec, 2026"), GoalContribution(1, 5_000, "15 Dec, 2026")),
        )),
        {},
    )
}
