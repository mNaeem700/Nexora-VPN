package com.example.data

import kotlinx.coroutines.flow.Flow

class VpnRepository(private val vpnDao: VpnDao) {

    val allServersFlow: Flow<List<VpnServer>> = vpnDao.getAllServersFlow()
    val favoriteServersFlow: Flow<List<VpnServer>> = vpnDao.getFavoriteServersFlow()
    val connectionHistoryFlow: Flow<List<VpnConnectionHistory>> = vpnDao.getConnectionHistoryFlow()

    suspend fun insertServers(servers: List<VpnServer>) {
        vpnDao.insertServers(servers)
    }

    suspend fun toggleFavorite(serverId: String, isFavorite: Boolean) {
        vpnDao.updateFavoriteStatus(serverId, isFavorite)
    }

    suspend fun insertHistory(history: VpnConnectionHistory) {
        vpnDao.insertHistory(history)
    }

    suspend fun clearHistory() {
        vpnDao.clearHistory()
    }

    // Ensure database population safety
    suspend fun enforceServersPopulated() {
        val existing = vpnDao.getAllServers()
        if (existing.isEmpty()) {
            vpnDao.insertServers(VpnDatabase.getPrepopulatedServers())
        }
    }
}
