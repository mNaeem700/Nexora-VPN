package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VpnServer
import com.example.ui.theme.*

@Composable
fun ServerSelectionScreen(
    servers: List<VpnServer>,
    favoriteServers: List<VpnServer>,
    selectedServer: VpnServer?,
    onSelectServer: (VpnServer) -> Unit,
    onToggleFavorite: (VpnServer) -> Unit,
    onNavigateBack: () -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0 = All, 1 = Favorites
    val expandedCountries = remember { mutableStateMapOf<String, Boolean>() }

    // Group servers dynamically by Country
    val rawServers = if (selectedTab == 0) servers else favoriteServers
    val filteredServers = rawServers.filter {
        it.countryName.contains(searchText, ignoreCase = true) ||
        it.city.contains(searchText, ignoreCase = true)
    }

    val groupedServers = filteredServers.groupBy { it.countryName }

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
            // Screen Header title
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
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Return",
                        tint = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Node Locations",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }

            // Quick Instant Search box
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_search_input"),
                leadingIcon = { Icon(Icons.Default.Search, null, tint = TextSecondary) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { searchText = "" }) {
                            Icon(Icons.Default.Clear, null, tint = TextSecondary)
                        }
                    }
                },
                placeholder = { Text("Filter country or city node...", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderGray,
                    focusedContainerColor = SurfaceCarbon,
                    unfocusedContainerColor = SurfaceCarbon
                ),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Tab bar switcher (All Servers vs Favorites)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                listOf("All Nodes", "Favorites (${favoriteServers.size})").forEachIndexed { index, title ->
                    val active = selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = if (active) PrimaryTeal else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) DeepMidnight else TextSecondary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Main server listings (collapsible country items)
            if (groupedServers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Default.StarOutline else Icons.Default.Dns,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (selectedTab == 1) "No Favorite Servers saved" else "No matching servers found",
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary, fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedTab == 1) "Tap stars next to locations to save favorites." else "Verify search query spelling",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    groupedServers.forEach { (countryName, cityServers) ->
                        val firstServer = cityServers.firstOrNull() ?: return@forEach
                        val isExpanded = expandedCountries[countryName] ?: false

                        item(key = countryName) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SurfaceCarbon, shape = RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(16.dp))
                            ) {
                                // Country parent node
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedCountries[countryName] = !isExpanded }
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = firstServer.flagEmoji,
                                            fontSize = 24.sp
                                        )

                                        Spacer(modifier = Modifier.width(16.dp))

                                        Column {
                                            Text(
                                                text = countryName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${cityServers.size} Nodes available",
                                                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand collapsible list",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                // Collapsible child City nodes list
                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column {
                                        Divider(color = Color.White.copy(alpha = 0.05f))
                                        cityServers.forEach { server ->
                                            val isCurrent = selectedServer?.id == server.id
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (isCurrent) PrimaryTeal.copy(alpha = 0.05f) else Color.Transparent
                                                    )
                                                    .clickable { onSelectServer(server) }
                                                    .padding(horizontal = 24.dp, vertical = 14.dp)
                                                    .testTag("city_server_item_${server.id}"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = server.city,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isCurrent) PrimaryTeal else Color.White
                                                            )
                                                        )
                                                        if (server.isPremium) {
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Box(
                                                                modifier = Modifier
                                                                    .background(PremiumGold.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp))
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            ) {
                                                                Text(
                                                                    text = "VIP",
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = PremiumGold,
                                                                        fontSize = 8.sp
                                                                    )
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        // Load scale indicator bar
                                                        Box(
                                                            modifier = Modifier
                                                                .height(4.dp)
                                                                .width(60.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.1f))
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxHeight()
                                                                    .fillMaxWidth(server.loadPercent / 100f)
                                                                    .background(
                                                                        if (server.loadPercent < 65) ConnectedGreen else if (server.loadPercent < 85) PremiumGold else ErrorRed
                                                                    )
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Text(
                                                            text = "Load: ${server.loadPercent}%",
                                                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                                        )
                                                    }
                                                }

                                                // Latency + Favorite Heart Clicker layout
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    // Latency Status Dot
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(
                                                                color = if (server.latencyMs < 30) ConnectedGreen else if (server.latencyMs < 100) PremiumGold else ErrorRed,
                                                                shape = CircleShape
                                                            )
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "${server.latencyMs}ms",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = TextSecondary
                                                        )
                                                    )

                                                    Spacer(modifier = Modifier.width(16.dp))

                                                    // Favorite toggle Click target
                                                    IconButton(onClick = { onToggleFavorite(server) }) {
                                                        Icon(
                                                            imageVector = if (server.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                                                            contentDescription = "Save favorite toggle icon status",
                                                            tint = if (server.isFavorite) PremiumGold else TextSecondary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
