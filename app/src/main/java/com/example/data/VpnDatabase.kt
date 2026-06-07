package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [VpnServer::class, VpnConnectionHistory::class], version = 1, exportSchema = false)
abstract class VpnDatabase : RoomDatabase() {
    abstract fun vpnDao(): VpnDao

    companion object {
        @Volatile
        private var INSTANCE: VpnDatabase? = null

        fun getDatabase(context: Context): VpnDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VpnDatabase::class.java,
                    "nexora_vpn_database"
                )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Prepopulate in a background coroutine
                        CoroutineScope(Dispatchers.IO).launch {
                            getDatabase(context).vpnDao().insertServers(getPrepopulatedServers())
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        fun getPrepopulatedServers(): List<VpnServer> {
            return listOf(
                VpnServer("de-frk", "DE", "Germany", "Frankfurt", "🇩🇪", false, 12, 45, false, "WireGuard"),
                VpnServer("de-ber", "DE", "Germany", "Berlin", "🇩🇪", false, 18, 62, false, "OpenVPN"),
                val_us_ny,
                val_us_la,
                VpnServer("gb-lon", "GB", "United Kingdom", "London", "🇬🇧", true, 19, 58, false, "WireGuard"),
                VpnServer("jp-tok", "JP", "Japan", "Tokyo", "🇯🇵", false, 82, 38, false, "OpenVPN"),
                VpnServer("au-syd", "AU", "Australia", "Sydney", "🇦🇺", true, 140, 71, false, "WireGuard"),
                VpnServer("sg-sin", "SG", "Singapore", "Singapore", "🇸🇬", false, 65, 40, false, "WireGuard"),
                VpnServer("nl-ams", "NL", "Netherlands", "Amsterdam", "🇳🇱", false, 14, 29, false, "OpenVPN"),
                VpnServer("fr-par", "FR", "France", "Paris", "🇫🇷", false, 16, 52, false, "WireGuard"),
                VpnServer("ch-zrh", "CH", "Switzerland", "Zurich", "🇨🇭", true, 11, 31, false, "WireGuard"),
                VpnServer("ca-tor", "CA", "Canada", "Toronto", "🇨🇦", false, 95, 48, false, "OpenVPN")
            )
        }

        private val val_us_ny = VpnServer("us-nyc", "US", "United States", "New York", "🇺🇸", true, 25, 80, false, "WireGuard")
        private val val_us_la = VpnServer("us-lax", "US", "United States", "Los Angeles", "🇺🇸", true, 30, 75, false, "OpenVPN")
    }
}
