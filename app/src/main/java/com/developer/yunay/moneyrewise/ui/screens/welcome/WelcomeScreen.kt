package com.developer.yunay.moneyrewise.ui.screens.welcome

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.ui.components.LanguageButton
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.BrandMark
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenBackground
import com.developer.yunay.moneyrewise.ui.theme.MoneyRewiseTheme

private val benefits = listOf(R.string.welcome_benefit_1, R.string.welcome_benefit_2, R.string.welcome_benefit_3)

/** Figma "02 Welcome". Static content, so no ViewModel is needed. */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    ScreenBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark()
                    Spacer(Modifier.weight(1f))
                    LanguageButton()
                }
                Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(stringResource(R.string.welcome_subtitle), style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            }
            Spacer(Modifier.height(46.dp))
            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.welcome_card_title), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    benefits.forEach { benefit ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(R.drawable.ic_bullet_dot), contentDescription = null, modifier = Modifier.size(8.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(benefit), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PrimaryButton(text = stringResource(R.string.welcome_start), onClick = onStart, showArrow = true, fontSize = 16.sp, height = 51.dp, modifier = Modifier.width(220.dp))
            }
            Spacer(Modifier.height(48.dp))
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun WelcomePreview() = MoneyRewiseTheme { WelcomeScreen {} }
