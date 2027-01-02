package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyScore
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.ScoreBar
import com.developer.yunay.moneyrewise.ui.components.ScoreDial
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.components.scoreColor
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** "Money score": one number out of 100 and the five things it is made of, with what to do about the weak ones. */
@Composable
fun MoneyScoreScreen(onBack: () -> Unit, viewModel: MoneyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    FormScreenLayout(spacing = 14.dp) {
        ScreenHeader(title = stringResource(R.string.score_title), subtitle = stringResource(R.string.score_subtitle), onBack = onBack)
        val score = state.overview?.score
        if (score == null) {
            Text(stringResource(if (state.isLoading) R.string.loading else R.string.money_load_failed), fontSize = 14.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        ScoreContent(score)
    }
}

@Composable
private fun ScoreContent(score: MoneyScore) {
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScoreDial(score.total, label = stringResource(R.string.score_title))
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(
                    when {
                        score.total >= 75 -> R.string.score_band_good
                        score.total >= 50 -> R.string.score_band_ok
                        else -> R.string.score_band_low
                    }
                ),
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = scoreColor(score.total), textAlign = TextAlign.Center,
            )
        }
    }
    score.parts.forEach { p ->
        AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(p.kind.title()), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                Text("${p.score}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = scoreColor(p.score))
            }
            Spacer(Modifier.height(8.dp))
            ScoreBar(p.score)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(scoreDetail(p), fontSize = 13.sp, lineHeight = 18.sp, color = TextSecondary)
                if (p.score < 75) Text(stringResource(p.kind.tip()), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            }
        }
    }
    Text(stringResource(R.string.score_private), fontSize = 12.sp, lineHeight = 17.sp, color = TextSecondary)
}
