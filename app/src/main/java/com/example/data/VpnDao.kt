package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VpnDao {
    @Query("SELECT * FROM vpn_servers ORDER BY countryName ASC, city ASC")
    fun getAllServersFlow(): Flow<List<VpnServer>>

    @Query("SELECT * FROM vpn_servers")
    suspend fun getAllServers(): List<VpnServer>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServers(servers: List<VpnServer>)

    @Query("UPDATE vpn_servers SET isFavorite = :isFav WHERE id = :serverId")
    suspend fun updateFavoriteStatus(serverId: String, isFav: Boolean)

    @Query("SELECT * FROM vpn_servers WHERE isFavorite = 1")
    fun getFavoriteServersFlow(): Flow<List<VpnServer>>

    @Query("SELECT * FROM vpn_connection_history ORDER BY dateTimestamp DESC")
    fun getConnectionHistoryFlow(): Flow<List<VpnConnectionHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: VpnConnectionHistory)

    @Query("DELETE FROM vpn_connection_history")
    suspend fun clearHistory()
}
