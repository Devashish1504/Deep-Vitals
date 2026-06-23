package com.deepholistics.deepvitals.presentation.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepholistics.deepvitals.presentation.components.PremiumButton
import com.deepholistics.deepvitals.presentation.components.PremiumOutlinedButton
import com.deepholistics.deepvitals.ui.theme.*
import kotlinx.coroutines.launch

data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val description: String
)

val onboardingPages = listOf(
    OnboardingPage(
        title = "AI-Powered\nHealth Intelligence",
        subtitle = "SMART WELLNESS",
        emoji = "🧠",
        description = "Your personal AI health companion that understands your body, tracks your vitals, and provides intelligent preventive healthcare insights."
    ),
    OnboardingPage(
        title = "Track Every\nVital Sign",
        subtitle = "COMPREHENSIVE TRACKING",
        emoji = "📊",
        description = "Monitor steps, nutrition, hydration, sleep, and biomarkers in one unified dashboard. Every metric matters for your health story."
    ),
    OnboardingPage(
        title = "Preventive\nHealthcare Companion",
        subtitle = "YOUR HEALTH FUTURE",
        emoji = "🛡️",
        description = "Move beyond reactive healthcare. DeepVitals AI predicts, prevents, and optimizes your wellbeing before problems arise."
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onNavigateToLogin: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.End
            ) {
                if (pagerState.currentPage < onboardingPages.lastIndex) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = SubtleGray,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                val pageData = onboardingPages[page]
                val isCurrentPage = pagerState.currentPage == page
                val scale by animateFloatAsState(
                    targetValue = if (isCurrentPage) 1f else 0.85f,
                    animationSpec = tween(300),
                    label = "pageScale"
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                        .scale(scale),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Emoji icon
                    Text(
                        text = pageData.emoji,
                        fontSize = 72.sp,
                        modifier = Modifier.padding(bottom = 32.dp)
                    )

                    // Subtitle tag
                    Text(
                        text = pageData.subtitle,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = VitalGreen,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Title
                    Text(
                        text = pageData.title,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = PureWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    // Description
                    Text(
                        text = pageData.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 24.sp
                    )
                }
            }

            // Page indicators
            Row(
                modifier = Modifier.padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(onboardingPages.size) { index ->
                    val isActive = pagerState.currentPage == index
                    val width by animateFloatAsState(
                        targetValue = if (isActive) 24f else 8f,
                        animationSpec = tween(300),
                        label = "dotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width.dp)
                            .clip(CircleShape)
                            .background(if (isActive) PureWhite else MediumGray)
                    )
                }
            }

            // Buttons
            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .padding(bottom = 32.dp)
                    .navigationBarsPadding()
            ) {
                if (pagerState.currentPage == onboardingPages.lastIndex) {
                    PremiumButton(
                        text = "Get Started",
                        onClick = onNavigateToLogin
                    )
                } else {
                    PremiumButton(
                        text = "Next",
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    )
                }
            }
        }
    }
}
