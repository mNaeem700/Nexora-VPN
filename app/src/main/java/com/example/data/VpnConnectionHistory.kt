package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_connection_history")
data class VpnConnectionHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serverId: String,
    val countryName: String,
    val city: String,
    val flagEmoji: String,
    val protocol: String,
    val dateTimestamp: Long,
    val durationSeconds: Long,
    val downloadMb: Double,
    val uploadMb: Double
)
