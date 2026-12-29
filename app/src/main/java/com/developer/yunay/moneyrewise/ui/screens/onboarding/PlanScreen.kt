package com.developer.yunay.moneyrewise.ui.screens.onboarding

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.border
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.SubtleSurface
import com.developer.yunay.moneyrewise.ui.theme.PlanBuffer
import com.developer.yunay.moneyrewise.ui.theme.PlanEssentials
import com.developer.yunay.moneyrewise.ui.theme.PlanSave
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.SecondaryTextButton
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.ChartGoals
import com.developer.yunay.moneyrewise.ui.theme.MoneyRewiseTheme
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

private data class Allocation(val percent: String, val title: String, val detail: String, val color: Color)

private val allocations = listOf(
    Allocation("40%", "SAVE & GROW", "FD • SIP • Investments • Emergency fund", PlanSave),
    Allocation("30%", "ESSENTIALS", "Rent • Bills • Groceries • Travel", PlanEssentials),
    Allocation("30%", "YOUR BUFFER", "Outings • Shopping • Sudden plans", PlanBuffer),
)

/** Figma "06 40-30-30 Plan". */
@Composable
fun PlanScreen(onContinue: () -> Unit, onCreateOwn: () -> Unit) {
    FormScreenLayout(
        horizontalPadding = 28.dp,
        bottomAction = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PrimaryButton(text = "Continue", onClick = onContinue)
                Spacer(Modifier.height(8.dp))
                SecondaryTextButton(text = "I’ll create mine", onClick = onCreateOwn)
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 0.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Give your salary a simple plan", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("A beginner-friendly starting point. You can always customize it.", fontSize = 15.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(100.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { allocations.forEach { AllocationCard(it) } }
    }
}

@Composable
private fun AllocationCard(item: Allocation) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .background(SubtleSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, BorderLight, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(item.percent, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = item.color, maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                Text(item.detail, fontSize = 13.sp, color = TextSecondary)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PlanPreview() = MoneyRewiseTheme { PlanScreen({}, {}) }
