package com.developer.yunay.moneyrewise.ui.screens.detail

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
fun ItemDetailScreen(source: DetailSource, id: Long, onBack: () -> Unit) {
    val viewModel: ItemDetailViewModel = viewModel(key = "${source.name}/$id", factory = ItemDetailViewModel.factory(source, id))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    ErrorToast(state.message, viewModel::messageShown)
    ItemDetailContent(
        state.item,
        onBack,
        isLoading = state.isLoading,
        isAddingMoney = state.isAddingMoney,
        onAddMoney = viewModel::addMoney,
        removingContributionId = state.removingContributionId,
        onRemoveContribution = viewModel::removeContribution,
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
) {
    var addMoneyOpen by remember { mutableStateOf(false) }
    // The contribution the "Remove?" confirmation is open for
    var toRemove by remember { mutableStateOf<GoalContribution?>(null) }
    val goal = item?.goal
    FormScreenLayout(
        spacing = 0.dp,
        bottomAction = if (goal != null) {
            { PrimaryButton(text = "Add money", onClick = { addMoneyOpen = true }) }
        } else null,
    ) {
        // Figma puts the arrow 8dp left of the cards' edge
        BackButton(onClick = onBack)
        Spacer(Modifier.height(20.dp))
        if (item == null) {
            Text(if (isLoading) "Loading…" else "This item no longer exists.", fontSize = 14.sp, color = TextSecondary)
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
            Text(item.date, fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            Text(item.amount.toRupeesSpaced(), fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
        }
        if (goal != null) {
            Spacer(Modifier.height(8.dp))
            GoalSavingsCard(goal)
            Spacer(Modifier.height(8.dp))
            ContributionHistoryCard(goal, onRemove = { toRemove = it })
        }
        Spacer(Modifier.height(8.dp))
        AppCard(Modifier.fillMaxWidth().heightIn(min = 237.dp), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 20.dp, top = 16.dp, bottom = 16.dp)) {
            Text("Detail Notes", fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            if (item.notes.isBlank()) Text("No notes added.", fontSize = 18.sp, lineHeight = 24.sp, color = TextSecondary)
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
        title = { Text("Remove ${contribution.amount.toRupees()}?", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Text(
                "This removes the ${contribution.amount.toRupees()} added on ${contribution.date} and lowers what's saved for $goalName. This can't be undone.",
                fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text(if (isBusy) "Removing…" else "Remove", fontWeight = FontWeight.Bold, color = if (isBusy) TextSecondary else DangerRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel", color = TextSecondary) }
        },
    )
}

/** "Saved so far": saved amount, a progress bar, percent and what is left to reach the target. */
@Composable
private fun GoalSavingsCard(goal: GoalSavings) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 18.dp)) {
        Text("Saved so far", fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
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
            if (goal.remaining == 0L) "Goal reached. Well done!" else "${goal.remaining.toRupees()} left to reach ${goal.target.toRupees()}",
            fontSize = 13.sp, lineHeight = 16.sp, color = TextSecondary,
        )
    }
}

/** "Contribution history": each "Add money" with its date, newest first. */
@Composable
private fun ContributionHistoryCard(goal: GoalSavings, onRemove: (GoalContribution) -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 16.dp)) {
        Text("Contribution history", fontSize = 14.sp, lineHeight = 18.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        val history = goal.history
        when {
            history == null -> Text("Loading…", fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 6.dp))
            history.isEmpty() && goal.savedAtStart == 0L ->
                Text("No money added yet. Tap Add money to start.", fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 6.dp))
            else -> {
                history.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider(color = BorderLight)
                    ContributionRow(c.date, "+${c.amount.toRupees()}", onRemove = { onRemove(c) })
                }
                if (goal.savedAtStart > 0) {
                    if (history.isNotEmpty()) HorizontalDivider(color = BorderLight)
                    ContributionRow("Saved when the goal was added", goal.savedAtStart.toRupees())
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
                Icon(painterResource(R.drawable.ic_delete), contentDescription = "Remove $amount from $label", tint = TextSecondary, modifier = Modifier.size(20.dp))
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
