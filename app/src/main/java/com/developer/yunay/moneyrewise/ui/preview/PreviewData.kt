package com.developer.yunay.moneyrewise.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.developer.yunay.moneyrewise.data.model.AppNotification
import com.developer.yunay.moneyrewise.data.model.Bill
import com.developer.yunay.moneyrewise.data.model.Goal
import com.developer.yunay.moneyrewise.data.model.HomeInsight
import com.developer.yunay.moneyrewise.data.model.Spend
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import com.developer.yunay.moneyrewise.data.model.SpendTrend
import com.developer.yunay.moneyrewise.ui.theme.MoneyRewiseTheme

/** Full-screen preview at the Figma frame size (390 × 844). */
@Preview(name = "Phone", showBackground = true, backgroundColor = 0xFFF4F7FB, widthDp = 390, heightDp = 844)
annotation class PhonePreview

/** Small preview for a single component. */
@Preview(name = "Component", showBackground = true, backgroundColor = 0xFFF4F7FB, widthDp = 390)
annotation class ComponentPreview

/** Wraps preview content in the app theme. */
@Composable
fun PreviewTheme(content: @Composable () -> Unit) = MoneyRewiseTheme(content = content)

/** Sample data taken from the Figma screens, used only by @Preview functions. */
object PreviewData {
    val categories = listOf(
        SpendCategory("Food", 2_500, SpendTrend.UP, 500, 1, "↑ ₹500", listOf(Spend("22 Dec", "Swiggy dinner", 1_200), Spend("18 Dec", "Lunch with team", 1_300))),
        SpendCategory("Shopping", 4_200, SpendTrend.UP, 800, 2, "↑ ₹800"),
        SpendCategory("Transport", 2_100, SpendTrend.NORMAL, 0, 3, "→ Normal"),
        SpendCategory("House Rent", 8_000, SpendTrend.NORMAL, 0, 4, "→ Normal"),
        SpendCategory("Bills", 8_000, SpendTrend.DOWN, 300, 5, "↓ ₹300", listOf(Spend("1 Dec", "Electricity bill", 1_000))),
    )

    val bills = listOf(
        Bill("Oct 10", "Rent", 18_000),
        Bill("Oct 12", "Electricity", 2_400),
        Bill("Oct 15", "Internet", 999),
        Bill("Oct 20", "Credit card", 6_500),
    )

    val goals = listOf(
        Goal("Emergency Fund", 75_000, 1_50_000),
        Goal("New Laptop", 25_000, 80_000),
        Goal("Vacation", 18_000, 50_000),
    )

    val notifications = (1..7).map { AppNotification(it, "Notification $it", isRead = it > 2) }

    val insight = HomeInsight(
        categoryId = 1,
        title = "Food spending is higher",
        message = "You spent ₹2,500 — ₹500 more than usual.",
        impact = "If this continues: ~₹6,000 extra in a year.",
        action = "Set ₹2,000 food limit →",
        suggestedLimit = 2_000,
    )
}
