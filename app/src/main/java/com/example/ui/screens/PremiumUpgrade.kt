package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun PremiumUpgradeScreen(
    currentTier: String,
    onUpgradeSuccess: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var selectedPlanIndex by remember { mutableStateOf(1) } // Default to Yearly (Best value index)
    val plans = listOf(
        PremiumPlan("Monthly", "$9.99", "/ month", "Cancel anytime", null),
        PremiumPlan("Yearly", "$4.99", "/ month", "Billed $59.88 yearly", "SAVE 50%"),
        PremiumPlan("Lifetime", "$129.99", " once", "All future updates free", "VIP SPECIAL")
    )

    val features = listOf(
        "Unlock 60+ Dynamic Countries & 300+ Cities Nodes",
        "10 Gbps High-Speed Dedicated Uncapped Channels",
        "Stream UHD 4K/8K Media & Bypass Throttling",
        "Custom Built Dedicated DNS Leak Shielding",
        "Bypass Advanced Geographical Location Blockings"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepMidnight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Dismiss button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = { onNavigateBack() },
                    modifier = Modifier.background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Close, "Dismiss screen icon", tint = TextPrimary)
                }
            }

            // Top visual crown badge
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = PremiumGold,
                    modifier = Modifier.size(56.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "NEXORA PREMIA",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 2.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Unshackle your digital connection speed constraints",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Premium Perks listing
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                features.forEach { feature ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Included perk",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Selection options details
            Text(
                text = "Choose Your Security Tier Plan",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                plans.forEachIndexed { index, plan ->
                    val isSelected = selectedPlanIndex == index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (isSelected) PrimaryTeal.copy(alpha = 0.05f) else SurfaceCarbon,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                1.5.dp,
                                if (isSelected) PrimaryTeal else Color.White.copy(alpha = 0.04f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedPlanIndex = index }
                            .padding(18.dp)
                            .testTag("plan_card_$index"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) PrimaryTeal else Color.White
                                    )
                                )
                                if (plan.badge != null) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(PremiumGold.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = plan.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = PremiumGold,
                                                fontSize = 9.sp
                                            )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = plan.description,
                                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                            )
                        }

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = plan.price,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = plan.periodSuffix,
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // CTA Button
            Button(
                onClick = {
                    onUpgradeSuccess(plans[selectedPlanIndex].title)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("premium_upgrade_checkout_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (currentTier == "PREMIUM") BorderGray else PrimaryTeal
                ),
                shape = RoundedCornerShape(16.dp),
                enabled = currentTier != "PREMIUM"
            ) {
                Text(
                    text = if (currentTier == "PREMIUM") "YOU ALREADY HAVE PREMIA" else "Activate Nexora Premium",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (currentTier == "PREMIUM") TextSecondary else DeepMidnight
                    )
                )
            }

            // Restore links footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Restore Purchases",
                    color = AccentBlue,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .clickable { onRestorePurchases() }
                        .padding(8.dp)
                )
            }
        }
    }
}

data class PremiumPlan(
    val title: String,
    val price: String,
    val periodSuffix: String,
    val description: String,
    val badge: String?
)
