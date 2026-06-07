package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_servers")
data class VpnServer(
    @PrimaryKey val id: String,
    val countryCode: String, // e.g. "DE", "US", "JP"
    val countryName: String, // e.g. "Germany", "United States", "Japan"
    val city: String,        // e.g. "Frankfurt", "New York"
    val flagEmoji: String,   // Native emoji representation e.g. "🇩🇪"
    val isPremium: Boolean,
    val latencyMs: Int,
    val loadPercent: Int,    // 0 to 100
    val isFavorite: Boolean = false,
    val protocol: String = "WireGuard" // WireGuard / OpenVPN
)
