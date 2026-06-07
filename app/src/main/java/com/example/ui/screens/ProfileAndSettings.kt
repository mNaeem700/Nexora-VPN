package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VpnConnectionHistory
import com.example.data.VpnServer
import com.example.ui.UserSession
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileScreen(
    session: UserSession?,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToLegal: () -> Unit,
    onNavigateBack: () -> Unit
) {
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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigateBack() },
                    modifier = Modifier
                        .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                        .size(40.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, "Return", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "My Profile",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // User Profile details Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(PrimaryTeal, AccentBlue)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "User avatar icon placeholder",
                        tint = DeepMidnight,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = session?.email ?: "Guest Client User",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (session?.subscriptionTier?.name == "PREMIUM") PremiumGold.copy(alpha = 0.15f) else BorderGray,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = session?.subscriptionTier?.name ?: "FREE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (session?.subscriptionTier?.name == "PREMIUM") PremiumGold else TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Subscriptions benefits triggers
            if (session?.subscriptionTier?.name != "PREMIUM") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(PremiumGold.copy(alpha = 0.2f), DeepMidnight)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .border(1.dp, PremiumGold.copy(alpha = 0.4f), shape = RoundedCornerShape(16.dp))
                        .clickable { onNavigateToPremium() }
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WorkspacePremium, null, tint = PremiumGold, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Get Unlimited Premium Tunnel Access",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = PremiumGold)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Switch speeds to 10Gbps dedicated server routes without throttling rules.",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Options List menu
            Text(
                text = "Account Integrations & Settings",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(20.dp))
            ) {
                ProfileOptionRow(
                    icon = Icons.Default.History,
                    title = "Connection History Log",
                    onClick = onNavigateToHistory
                )
                Divider(color = Color.White.copy(alpha = 0.04f))
                ProfileOptionRow(
                    icon = Icons.Default.HelpOutline,
                    title = "Support Ticket Center",
                    onClick = onNavigateToSupport
                )
                Divider(color = Color.White.copy(alpha = 0.04f))
                ProfileOptionRow(
                    icon = Icons.Default.Description,
                    title = "Legal terms & policies",
                    onClick = onNavigateToLegal
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Logout & Delete buttons
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("profile_logout_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCarbon),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.ExitToApp, null, tint = ErrorRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out Securely", color = ErrorRed, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))

            TextButton(
                onClick = onDeleteAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_delete_account_button")
            ) {
                Text(
                    text = "Request Account Permanent Deletion",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun ProfileOptionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = TextPrimary))
        }
        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SettingsScreen(
    isKillSwitchEnabled: Boolean,
    isSplitTunnelingEnabled: Boolean,
    activeProtocol: String,
    primaryDns: String,
    onToggleKillSwitch: (Boolean) -> Unit,
    onToggleSplitTunneling: (Boolean) -> Unit,
    onSetProtocol: (String) -> Unit,
    onSetDns: (String) -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val protocols = listOf("WireGuard", "OpenVPN TCP", "OpenVPN UDP", "NexoraStealth")
    val dnsOptions = listOf(
        "Nexora UltraSecure Standard (1.1.1.1)",
        "Google Public Cloud Secure (8.8.8.8)",
        "AdGuard DNS Protection Proxy",
        "Cloudflare Secure 1.1.1.2 Family"
    )

    var showProtocolDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigateBack() },
                    modifier = Modifier
                        .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                        .size(40.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, "Return", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Advanced Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Security Controls Group
            Text(
                text = "SECURITY SHIELD MODULES",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Kill Switch Switch Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Automatic Kill Switch",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Completely blocks internet traffic if VPN connection drops unexpectedly.",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                        )
                    }

                    Switch(
                        checked = isKillSwitchEnabled,
                        onCheckedChange = { onToggleKillSwitch(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepMidnight,
                            checkedTrackColor = PrimaryTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = DeepMidnight
                        ),
                        modifier = Modifier.testTag("kill_switch_toggle")
                    )
                }

                Divider(color = Color.White.copy(alpha = 0.04f))

                // Split Tunneling Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Split Tunnel App Routing",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Exclude selected local apps from encrypted VPN tunnel routes directly.",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                        )
                    }

                    Switch(
                        checked = isSplitTunnelingEnabled,
                        onCheckedChange = { onToggleSplitTunneling(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepMidnight,
                            checkedTrackColor = PrimaryTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = DeepMidnight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Protocols Group
            Text(
                text = "TUNNEL PROTOCOLS & CONFIG",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(20.dp))
            ) {
                // Connection Protocol Row Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showProtocolDialog = true }
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Tunnel Protocol", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = activeProtocol, style = MaterialTheme.typography.labelMedium.copy(color = PrimaryTeal, fontWeight = FontWeight.Bold))
                    }
                    Icon(Icons.Default.Tune, "Config", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }

                Divider(color = Color.White.copy(alpha = 0.04f))

                // Custom DNS row Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDnsDialog = true }
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Secure custom DNS", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = primaryDns, style = MaterialTheme.typography.labelMedium.copy(color = AccentBlue, fontWeight = FontWeight.Bold))
                    }
                    Icon(Icons.Default.Dns, "DNS setup", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Diagnostics and Testing Group
            Text(
                text = "NETWORK INTEGRITY & DESTRUCTION TESTS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToDiagnostics() }
                        .padding(18.dp)
                        .testTag("settings_diagnostics_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Destruction & Validation Suite", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Trigger simulated storms, kills, hijacks, and leak audits.", style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary))
                    }
                    Icon(Icons.Default.Science, "Diagnostics", tint = ErrorRed, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        // Protocol Dialog selection
        if (showProtocolDialog) {
            AlertDialog(
                onDismissRequest = { showProtocolDialog = false },
                title = { Text("Choose Connection Protocol", color = Color.White) },
                text = {
                    Column {
                        protocols.forEach { protocol ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetProtocol(protocol)
                                        showProtocolDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = protocol, color = if (activeProtocol == protocol) PrimaryTeal else TextPrimary)
                                if (activeProtocol == protocol) {
                                    Icon(Icons.Default.Check, null, tint = PrimaryTeal)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                containerColor = SurfaceCarbon
            )
        }

        // DNS Dialog selection
        if (showDnsDialog) {
            AlertDialog(
                onDismissRequest = { showDnsDialog = false },
                title = { Text("Set Secure Primary DNS Server", color = Color.White) },
                text = {
                    Column {
                        dnsOptions.forEach { dns ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetDns(dns)
                                        showDnsDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = dns, color = if (primaryDns == dns) AccentBlue else TextPrimary, fontSize = 13.sp)
                                if (primaryDns == dns) {
                                    Icon(Icons.Default.Check, null, tint = AccentBlue)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                containerColor = SurfaceCarbon
            )
        }
    }
}

@Composable
fun ConnectionHistoryScreen(
    historyList: List<VpnConnectionHistory>,
    onClearHistory: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepMidnight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onNavigateBack() },
                        modifier = Modifier
                            .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, "Return", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Connection History",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                    )
                }

                if (historyList.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.DeleteSweep, "Clear database list", tint = ErrorRed)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Logs
            if (historyList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.History, null, tint = TextSecondary, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No logs saved in offline cache", color = TextSecondary, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Your connections logs will appear here after secure disconnects.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(historyList) { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCarbon, shape = RoundedCornerShape(18.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(18.dp))
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = log.flagEmoji, fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(text = log.countryName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${log.city} • ${log.protocol}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                    )
                                    Text(
                                        text = dateFormat.format(Date(log.dateTimestamp)),
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 10.sp)
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatTimer(log.durationSeconds),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = PrimaryTeal)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row {
                                    Icon(Icons.Default.ArrowDownward, null, tint = PrimaryTeal, modifier = Modifier.size(12.dp))
                                    Text(text = "${log.downloadMb} MB", fontSize = 10.sp, color = TextSecondary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Default.ArrowUpward, null, tint = AccentBlue, modifier = Modifier.size(12.dp))
                                    Text(text = "${log.uploadMb} MB", fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
