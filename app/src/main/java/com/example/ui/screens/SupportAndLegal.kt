package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun SupportCenterScreen(
    onNavigateBack: () -> Unit
) {
    var ticketSubject by remember { mutableStateOf("") }
    var ticketBody by remember { mutableStateOf("") }
    var showConfirmation by remember { mutableStateOf(false) }

    val faqs = listOf(
        FaqItem(
            "Is Nexora VPN actually fully safe & un-logged?",
            "Yes! Nexora utilizes diskless RAM-only cluster nodes located in Zurich, Switzerland. Under Swiss Federal Jurisdiction, we are legally exempt from storing IP addresses, session keys, bandwidth volumes, or routing requests. Your identity is perfectly masked."
        ),
        FaqItem(
            "Which protocol provides the absolute fastest data transfer bandwidth speeds?",
            "For general streaming, gaming, and surfing, WireGuard® is recommended. It features incredibly small packets overhead, processing cryptography directly within the Linux kernel to exceed legacy OpenVPN bandwidth by up to 2.5 times."
        ),
        FaqItem(
            "Can I use my premium subscription on multiple active devices?",
            "Yes! With Nexora Premium, you can connect up to 6 devices simultaneously including Android handsets, iPhones, iPad targets, macOS laptops, Windows workstations, and Android TV streaming terminals."
        )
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
                    text = "Nexora Support Hub",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Submitter form title
            Text(
                text = "SUBMIT HELP TICKET",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Describe Your Trouble",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = TextPrimary)
                )

                OutlinedTextField(
                    value = ticketSubject,
                    onValueChange = { ticketSubject = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Topic: e.g. Billing upgrade question", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = BorderGray,
                        focusedContainerColor = DeepMidnight,
                        unfocusedContainerColor = DeepMidnight
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = ticketBody,
                    onValueChange = { ticketBody = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    placeholder = { Text("Describe details of the issue you are facing...", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = BorderGray,
                        focusedContainerColor = DeepMidnight,
                        unfocusedContainerColor = DeepMidnight
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = {
                        if (ticketSubject.isNotBlank() && ticketBody.isNotBlank()) {
                            showConfirmation = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_ticket_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Send, null, tint = DeepMidnight)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Support Request", color = DeepMidnight, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // FAQs expanding list
            Text(
                text = "FREQUENTLY ASKED QUESTIONS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                faqs.forEach { faq ->
                    var isExpanded by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceCarbon, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(16.dp))
                            .clickable { isExpanded = !isExpanded }
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = faq.question,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary, lineHeight = 20.sp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        if (showConfirmation) {
            AlertDialog(
                onDismissRequest = { showConfirmation = false },
                title = { Text("Ticket Dispatched Successfully!", color = Color.White) },
                text = {
                    Text(
                        "Thank you for contacting Nexora. A Customer Support engineer is investigating ticket topic: \"$ticketSubject\" and will reply to your inbox within the next 2 hours average response window.",
                        color = TextPrimary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            ticketSubject = ""
                            ticketBody = ""
                            showConfirmation = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
                    ) {
                        Text("Awesome", color = DeepMidnight, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = SurfaceCarbon
            )
        }
    }
}

data class FaqItem(
    val question: String,
    val answer: String
)

@Composable
fun LegalScreen(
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
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .background(SurfaceCarbon, shape = RoundedCornerShape(12.dp))
                        .size(40.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, "Return", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Legal & Policies Reader",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(SurfaceCarbon, shape = RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.04f), shape = RoundedCornerShape(20.dp))
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "PRIVACY & NO-LOGS POLICY",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = PrimaryTeal, letterSpacing = 1.sp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Nexora VPN is strictly incorporated, managed, and registered within Switzerland under Federal Data Protections Mandates (DPA). " +
                            "By routing tunnels through our network, you enter an absolute zero logs contract.\n\n" +
                            "We DO NOT capture, inspect, map, timestamp, transmit, or log:\n" +
                            "• Real incoming user IP Addresses\n" +
                            "• Outgoing destination IP Addresses or domain names lookup\n" +
                            "• Encryption keys or tunnel handshakes payload\n" +
                            "• Any bandwidth volumes transferred through the Swiss nodes.\n\n" +
                            "Our database stores strictly necessary account info (Email addresses, subscription tier, billing expiration). Personal identifiers are fully hashed and obfuscated immediately using SHA-512 standards.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, lineHeight = 20.sp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "TERMS OF USE SERVICE",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = AccentBlue, letterSpacing = 1.sp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "By accessing Nexora VPN, you agree to comply with all domestic and international legal guidelines. " +
                            "You are strictly prohibited from utilizing Nexora encryptions tunnels for illegal acts, cyber-bullying, spam distribution, port-scanning exploits, copyright material distributions or system intrusions attempts.\n\n" +
                            "Any identified network abuse originating from our client endpoints will result in dynamic IP bans or instant user account terminations and deletion without refunds.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, lineHeight = 20.sp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "30-DAY REFUND & SUBSCRIPTIONS POLICY",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = PremiumGold, letterSpacing = 1.sp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "If you are not thoroughly satisfied with the connection speeds or stability of Nexora Premium nodes, you have an absolute right " +
                            "to file for a refund within 30 days of purchase. Support processing times take up to 48 hours. " +
                            "Subscriptions auto-recurring can be canceled at any time inside your platform app store profile panel configurations.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, lineHeight = 20.sp)
                )

                Spacer(modifier = Modifier.height(32.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
