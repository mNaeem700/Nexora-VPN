package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VpnServer
import com.example.ui.ConnectionState
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun MainDashboard(
    connectionState: ConnectionState,
    selectedServer: VpnServer?,
    downloadSpeed: Double,
    uploadSpeed: Double,
    sessionDurationSeconds: Long,
    activeProtocol: String,
    onToggleConnection: () -> Unit,
    onNavigateToServers: () -> Unit,
    onNavigateToPremium: () -> Unit
) {
    // Dynamic background grid/sine wave representing traffic signal packets
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepMidnight)
    ) {
        // Futuristic abstract world map or vector lines
        WorldMapSilhouette(modifier = Modifier.fillMaxSize().alpha(0.08f))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper Header Options bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // System Name Logo
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "NEXORA VPN",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                    )
                }

                // Premium Badge icon launcher
                IconButton(
                    onClick = { onNavigateToPremium() },
                    modifier = Modifier
                        .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Go Premium Upgrade",
                        tint = PremiumGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // State Title Banner Status
            Text(
                text = when (connectionState) {
                    ConnectionState.DISCONNECTED -> "PROTECTION DISABLED"
                    ConnectionState.CONNECTING -> "AUTHENTICATING SECURE TUNNEL..."
                    ConnectionState.CONNECTED -> "SECURED CLIENT CONNECTION"
                    ConnectionState.RECONNECTING -> "SWITCHING ROUTING PATHS..."
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = when (connectionState) {
                        ConnectionState.CONNECTED -> ConnectedGreen
                        ConnectionState.CONNECTING -> PremiumGold
                        ConnectionState.RECONNECTING -> PremiumGold
                        ConnectionState.DISCONNECTED -> ErrorRed
                    },
                    letterSpacing = 2.sp
                )
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Pulse Connect Ring Orb Main UI
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                PulseOrbRings(connectionState)

                // Actual central Interactive Orb Button
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = when (connectionState) {
                                    ConnectionState.CONNECTED -> listOf(ConnectedGreen.copy(alpha = 0.9f), DeepMidnight)
                                    ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> listOf(PremiumGold.copy(alpha = 0.9f), DeepMidnight)
                                    ConnectionState.DISCONNECTED -> listOf(SurfaceCarbon, DeepMidnight)
                                }
                            ),
                            shape = CircleShape
                        )
                        .border(
                            2.dp,
                            when (connectionState) {
                                ConnectionState.CONNECTED -> ConnectedGreen
                                ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> PremiumGold
                                ConnectionState.DISCONNECTED -> BorderGray
                            },
                            shape = CircleShape
                        )
                        .clickable { onToggleConnection() }
                        .testTag("vpn_connect_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = when (connectionState) {
                                ConnectionState.CONNECTED -> Icons.Default.PowerSettingsNew
                                else -> Icons.Default.PowerSettingsNew
                            },
                            contentDescription = "Tunnel Toggle Trigger",
                            tint = when (connectionState) {
                                ConnectionState.CONNECTED -> Color.White
                                ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> PremiumGold
                                ConnectionState.DISCONNECTED -> TextSecondary
                            },
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (connectionState) {
                                ConnectionState.DISCONNECTED -> "CONNECT"
                                ConnectionState.CONNECTING -> "CONNECTING"
                                ConnectionState.CONNECTED -> "DISCONNECT"
                                ConnectionState.RECONNECTING -> "SWITCHING"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                }
            }

            // Realtime Connection Timers (Shows HH:mm:ss styled monospaced)
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (connectionState == ConnectionState.CONNECTED) ConnectedGreen else BorderGray,
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTimer(sessionDurationSeconds),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "•  $activeProtocol",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Speed dashboard meters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Download Card
                MetricCard(
                    title = "DOWNLOAD SPEED",
                    metricValue = String.format("%.1f", downloadSpeed),
                    unit = "MB/s",
                    icon = Icons.Default.ArrowDownward,
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )

                // Upload Card
                MetricCard(
                    title = "UPLOAD SPEED",
                    metricValue = String.format("%.1f", uploadSpeed),
                    unit = "MB/s",
                    icon = Icons.Default.ArrowUpward,
                    color = AccentBlue,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Main Active Selected Server Component (Pill layout)
            ServerPickerPill(
                server = selectedServer,
                onClick = onNavigateToServers
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun ServerPickerPill(
    server: VpnServer?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(18.dp)
            .testTag("selected_server_pill"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Native crisp emoji Flag circle avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(DeepMidnight, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = server?.flagEmoji ?: "🌍",
                    fontSize = 22.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = server?.countryName ?: "Choose VPN Node Server",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = server?.let { "${it.city} • Latency: ${it.latencyMs}ms" } ?: "Fastest latency lookup auto route",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (server?.isPremium == true) {
                Box(
                    modifier = Modifier
                        .background(PremiumGold.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "VIP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = PremiumGold
                        )
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    metricValue: String,
    unit: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(SurfaceCarbon, shape = RoundedCornerShape(18.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 1.sp
                )
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = metricValue,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                ),
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
fun PulseOrbRings(state: ConnectionState) {
    val infiniteTransition = rememberInfiniteTransition()

    // Setup multiple pulsing halos that expand based on transition state variables
    val scalePulse1 by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val alphaPulse1 by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val scalePulse2 by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, delayMillis = 400, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val alphaPulse2 by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, delayMillis = 400, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val colorAccent = when (state) {
        ConnectionState.CONNECTED -> ConnectedGreen
        ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> PremiumGold
        ConnectionState.DISCONNECTED -> BorderGray
    }

    Box(contentAlignment = Alignment.Center) {
        if (state != ConnectionState.DISCONNECTED) {
            // Ring 1
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .scale(scalePulse1)
                    .alpha(alphaPulse1)
                    .border(3.dp, colorAccent, shape = CircleShape)
            )
            // Ring 2
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .scale(scalePulse2)
                    .alpha(alphaPulse2)
                    .border(1.5.dp, colorAccent.copy(alpha = 0.7f), shape = CircleShape)
            )
        } else {
            // Stationary idle subtle breathing ring color indicator
            val breathingAlpha by infiniteTransition.animateFloat(
                initialValue = 0.1f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = EaseInOutExpo),
                    repeatMode = RepeatMode.Reverse
                )
            )
            Box(
                modifier = Modifier
                    .size(175.dp)
                    .alpha(breathingAlpha)
                    .background(Color.White, shape = CircleShape)
            )
        }
    }
}

@Composable
fun WorldMapSilhouette(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // Simple abstract connection nodes network drawing representing fiber links
        val points = listOf(
            Offset(width * 0.15f, height * 0.25f),
            Offset(width * 0.35f, height * 0.55f),
            Offset(width * 0.55f, height * 0.35f),
            Offset(width * 0.75f, height * 0.65f),
            Offset(width * 0.85f, height * 0.22f),
            Offset(width * 0.22f, height * 0.75f)
        )

        // Draw node points
        points.forEach {
            drawCircle(color = PrimaryTeal, radius = 6f, center = it)
        }

        // Connect nodes
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            quadraticTo(points[0].x + 100f, points[0].y + 50f, points[1].x, points[1].y)
            quadraticTo(points[1].x - 80f, points[1].y + 120f, points[5].x, points[5].y)
            moveTo(points[1].x, points[1].y)
            quadraticTo(points[1].x + 120f, points[1].y - 80f, points[2].x, points[2].y)
            quadraticTo(points[2].x + 150f, points[2].y + 160f, points[3].x, points[3].y)
            quadraticTo(points[3].x + 50f, points[3].y - 120f, points[4].x, points[4].y)
        }

        drawPath(
            path = path,
            color = AccentBlue.copy(alpha = 0.4f),
            style = Stroke(width = 2f)
        )
    }
}

fun formatTimer(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format("%02d:%02d:%02d", hrs, mins, secs)
}
