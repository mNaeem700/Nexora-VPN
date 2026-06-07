package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {
    var scale by remember { mutableStateOf(0.6f) }
    var alpha by remember { mutableStateOf(0.0f) }

    LaunchedEffect(Unit) {
        animate(
            initialValue = 0.6f,
            targetValue = 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        ) { val_value, _ -> scale = val_value }

        animate(
            initialValue = 0.0f,
            targetValue = 1.0f,
            animationSpec = tween(1000)
        ) { val_value, _ -> alpha = val_value }

        delay(1800)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DeepMidnight, Color(0xFF070911))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Futuristic Glowing Rings Background
        Box(
            modifier = Modifier
                .size(300.dp)
                .scale(scale)
                .alpha(alpha * 0.15f)
                .background(PrimaryTeal.copy(alpha = 0.15f), shape = CircleShape)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(scale).alpha(alpha)
        ) {
            // Icon / Logo Symbol Custom Draw
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .background(
                        brush = Brush.linearGradient(colors = listOf(PrimaryTeal, AccentBlue)),
                        shape = RoundedCornerShape(24.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Nexora Shield Logo",
                    modifier = Modifier.size(48.dp),
                    tint = DeepMidnight
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "NEXORA",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp,
                    color = Color.White
                )
            )

            Text(
                text = "NEXT-GEN SECURE TUNNEL",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = PrimaryTeal
                )
            )
        }

        Text(
            text = "SECURE • FAST • ANONYMOUS",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .alpha(alpha * 0.5f),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.sp,
                color = TextSecondary
            )
        )
    }
}

data class OnboardingSlide(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accentColor: Color
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onOnboardingComplete: () -> Unit) {
    val slides = listOf(
        OnboardingSlide(
            title = "Military-Grade Security",
            description = "Protect your digital footprint with next-generation WireGuard® and OpenVPN advanced encryption standard standards.",
            icon = Icons.Default.Shield,
            accentColor = PrimaryTeal
        ),
        OnboardingSlide(
            title = "Incredible Fast Speed",
            description = "High-speed 10Gbps global streaming optimized nodes bypass bandwidth restriction & throttling automatically.",
            icon = Icons.Default.Speed,
            accentColor = AccentBlue
        ),
        OnboardingSlide(
            title = "Absolute No-Logs Policy",
            description = "Fully registered legal structures under Swiss privacy mandates. We never track, inspect, flow or log database sessions.",
            icon = Icons.Default.Lock,
            accentColor = PremiumGold
        )
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepMidnight)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            val slide = slides[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Sphere Gradient Accent
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(slide.accentColor.copy(alpha = 0.3f), Color.Transparent)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = slide.accentColor
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))

                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = TextSecondary,
                        lineHeight = 24.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Indicators & Bottom actions
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 48.dp, start = 32.dp, end = 32.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Spacer/Indicator
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                slides.forEachIndexed { i, _ ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 24.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) PrimaryTeal else BorderGray)
                    )
                }
            }

            // Action Trigger
            Button(
                onClick = {
                    if (pagerState.currentPage < slides.lastIndex) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    } else {
                        onOnboardingComplete()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCarbon),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.testTag("onboarding_next_button")
            ) {
                Text(
                    text = if (pagerState.currentPage == slides.lastIndex) "Get Started" else "Next",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = PrimaryTeal,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Default.ArrowForward,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
