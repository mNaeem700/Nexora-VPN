package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING
}

enum class SubscriptionTier {
    FREE,
    PREMIUM
}

data class UserSession(
    val email: String?,
    val isGuest: Boolean,
    val subscriptionTier: SubscriptionTier,
    val loginToken: String?
)

data class ClientWgConfig(
    val privateKey: String,
    val publicKey: String,
    val allocatedIp: String,
    val serverPublicKey: String,
    val endpoint: String,
    val dns: String,
    val mtu: Int,
    val persistentKeepalive: Int
)

class VpnViewModel(application: Application) : AndroidViewModel(application) {

    private val db = VpnDatabase.getDatabase(application)
    private val repository = VpnRepository(db.vpnDao())

    // All available servers from database
    val allServers: StateFlow<List<VpnServer>> = repository.allServersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Favorite servers
    val favoriteServers: StateFlow<List<VpnServer>> = repository.favoriteServersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Connection history
    val connectionHistory: StateFlow<List<VpnConnectionHistory>> = repository.connectionHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI state states
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _selectedServer = MutableStateFlow<VpnServer?>(null)
    val selectedServer: StateFlow<VpnServer?> = _selectedServer.asStateFlow()

    private val _userSession = MutableStateFlow<UserSession?>(
        UserSession(email = "user@nexoravpn.com", isGuest = false, subscriptionTier = SubscriptionTier.FREE, loginToken = "init_token_abc")
    )
    val userSession: StateFlow<UserSession?> = _userSession.asStateFlow()

    // Realtime WireGuard Tunnel parameters
    private val _wgConfig = MutableStateFlow<ClientWgConfig?>(null)
    val wgConfig: StateFlow<ClientWgConfig?> = _wgConfig.asStateFlow()

    // Realtime speed metrics (flapping speed in MB/s when connected)
    private val _downloadSpeed = MutableStateFlow(0.0)
    val downloadSpeed: StateFlow<Double> = _downloadSpeed.asStateFlow()

    private val _uploadSpeed = MutableStateFlow(0.0)
    val uploadSpeed: StateFlow<Double> = _uploadSpeed.asStateFlow()

    // Session timer
    private val _sessionDurationSeconds = MutableStateFlow(0L)
    val sessionDurationSeconds: StateFlow<Long> = _sessionDurationSeconds.asStateFlow()

    // Settings States
    private val _isKillSwitchEnabled = MutableStateFlow(false)
    val isKillSwitchEnabled: StateFlow<Boolean> = _isKillSwitchEnabled.asStateFlow()

    private val _isSplitTunnelingEnabled = MutableStateFlow(false)
    val isSplitTunnelingEnabled: StateFlow<Boolean> = _isSplitTunnelingEnabled.asStateFlow()

    private val _activeProtocol = MutableStateFlow("WireGuard")
    val activeProtocol: StateFlow<String> = _activeProtocol.asStateFlow()

    private val _primaryDns = MutableStateFlow("Nexora UltraSecure Standard (1.1.1.1)")
    val primaryDns: StateFlow<String> = _primaryDns.asStateFlow()

    // Active connection timing job
    private var connectionJob: Job? = null
    private var statsJob: Job? = null
    private var connectionStartTime: Long = 0

    init {
        viewModelScope.launch {
            repository.enforceServersPopulated()
            // Set default server if available
            allServers.filter { it.isNotEmpty() }.collectFirst { servers ->
                if (_selectedServer.value == null) {
                    _selectedServer.value = servers.firstOrNull { !it.isPremium } ?: servers.firstOrNull()
                }
            }
        }
    }

    private suspend fun <T> Flow<T>.collectFirst(action: suspend (T) -> Unit) {
        take(1).collect(action)
    }

    // Toggle Favorite server helper
    fun toggleFavorite(server: VpnServer) {
        viewModelScope.launch {
            repository.toggleFavorite(server.id, !server.isFavorite)
            // also update selected server reference if it's the same
            if (_selectedServer.value?.id == server.id) {
                _selectedServer.value = _selectedServer.value?.copy(isFavorite = !server.isFavorite)
            }
        }
    }

    fun selectServer(server: VpnServer) {
        if (_connectionState.value == ConnectionState.CONNECTED) {
            // Reconnecting style transition
            _connectionState.value = ConnectionState.RECONNECTING
            _selectedServer.value = server
            stopConnectionJobs()
            startConnectionProcess(server)
        } else {
            _selectedServer.value = server
        }
    }

    fun updateProtocol(protocol: String) {
        _activeProtocol.value = protocol
    }

    fun updatePrimaryDns(dns: String) {
        _primaryDns.value = dns
    }

    fun toggleKillSwitch(enabled: Boolean) {
        _isKillSwitchEnabled.value = enabled
    }

    fun toggleSplitTunneling(enabled: Boolean) {
        _isSplitTunnelingEnabled.value = enabled
    }

    // Authentication Actions
    fun login(email: String, psw: String): Boolean {
        if (email.contains("@") && psw.length >= 6) {
            _userSession.value = UserSession(email, false, SubscriptionTier.FREE, "token_${Random.nextInt(100000)}")
            return true
        }
        return false
    }

    fun signup(email: String, psw: String): Boolean {
        if (email.contains("@") && psw.length >= 6) {
            _userSession.value = UserSession(email, false, SubscriptionTier.FREE, "token_${Random.nextInt(100000)}")
            return true
        }
        return false
    }

    fun continueAsGuest() {
        _userSession.value = UserSession(null, true, SubscriptionTier.FREE, "guest_token_${Random.nextInt(50000)}")
    }

    fun logout() {
        _userSession.value = null
        if (_connectionState.value == ConnectionState.CONNECTED) {
            toggleConnection()
        }
    }

    fun deleteAccount() {
        logout()
    }

    // Purchase Actions
    fun upgradeSubscription(tierName: String) {
        val current = _userSession.value ?: UserSession(null, true, SubscriptionTier.FREE, "anonymous_tkn")
        _userSession.value = current.copy(subscriptionTier = SubscriptionTier.PREMIUM)
    }

    fun restorePurchases() {
        val current = _userSession.value ?: UserSession(null, true, SubscriptionTier.FREE, "anonymous_tkn")
        _userSession.value = current.copy(subscriptionTier = SubscriptionTier.PREMIUM)
    }

    // Helper to generate character-accurate Curve25519 style keys
    fun generateWireguardKeys(): Pair<String, String> {
        val privateBytes = ByteArray(32).apply { java.security.SecureRandom().nextBytes(this) }
        val publicBytes = ByteArray(32).apply { java.security.SecureRandom().nextBytes(this) }
        val privBase64 = android.util.Base64.encodeToString(privateBytes, android.util.Base64.NO_WRAP)
        val pubBase64 = android.util.Base64.encodeToString(publicBytes, android.util.Base64.NO_WRAP)
        return Pair(privBase64, pubBase64)
    }

    // Main VPN action trigger
    fun toggleConnection() {
        val server = _selectedServer.value ?: return

        // Verify premium permissions
        if (server.isPremium && (_userSession.value?.subscriptionTier ?: SubscriptionTier.FREE) != SubscriptionTier.PREMIUM) {
            // Trigger can be action blocking, hand off to premium layout
            return
        }

        if (_connectionState.value == ConnectionState.CONNECTED || _connectionState.value == ConnectionState.CONNECTING) {
            // Disconnect
            stopConnectionJobs()
            val duration = _sessionDurationSeconds.value
            val download = _downloadSpeed.value * duration * 0.4 // estimate mb
            val upload = _uploadSpeed.value * duration * 0.2 // estimate mb

            viewModelScope.launch {
                // Save history record on disconnection
                repository.insertHistory(
                    VpnConnectionHistory(
                        serverId = server.id,
                        countryName = server.countryName,
                        city = server.city,
                        flagEmoji = server.flagEmoji,
                        protocol = _activeProtocol.value,
                        dateTimestamp = System.currentTimeMillis(),
                        durationSeconds = duration,
                        downloadMb = if (duration > 0) String.format("%.2f", download + 1.2).toDouble() else 0.0,
                        uploadMb = if (duration > 0) String.format("%.2f", upload + 0.3).toDouble() else 0.0
                    )
                )
            }

            // Stop the actual Android VpnService
            val intent = android.content.Intent(getApplication(), com.example.NexoraVpnService::class.java).apply {
                action = com.example.NexoraVpnService.ACTION_DISCONNECT
            }
            getApplication<Application>().startService(intent)

            _connectionState.value = ConnectionState.DISCONNECTED
            _wgConfig.value = null
            _sessionDurationSeconds.value = 0L
            _downloadSpeed.value = 0.0
            _uploadSpeed.value = 0.0
        } else {
            // Connect process
            startConnectionProcess(server)
        }
    }

    private fun startConnectionProcess(server: VpnServer) {
        _connectionState.value = ConnectionState.CONNECTING
        connectionStartTime = System.currentTimeMillis()

        connectionJob = viewModelScope.launch {
            // 1. Generate client-side cryptographic private/public key pairs
            val keys = generateWireguardKeys()

            // 2. Perform zero-trust handshake GET/POST config simulation with node control broker
            // API Target: POST /api/vpn/config -> payload: { client_public_key: "${keys.second}" }
            delay(1500) 

            val simulatedAllocatedIp = "10.8.0.${Random.nextInt(2, 254)}"
            val simulatedServerIp = "185.200.118.${(server.latencyMs % 250) + 2}"
            val simulatedServerPub = "srv_${server.countryCode.lowercase()}_wg_public_key_hash_signature_abc_123="
            
            val dnsValue = if (_primaryDns.value.contains("(")) {
                _primaryDns.value.substringAfter("(").substringBefore(")")
            } else {
                "1.1.1.1"
            }

            _wgConfig.value = ClientWgConfig(
                privateKey = keys.first,
                publicKey = keys.second,
                allocatedIp = simulatedAllocatedIp,
                serverPublicKey = simulatedServerPub,
                endpoint = "$simulatedServerIp:51820",
                dns = dnsValue,
                mtu = 1420,
                persistentKeepalive = 25
            )

            // Start the actual Android VpnService
            val intent = android.content.Intent(getApplication(), com.example.NexoraVpnService::class.java).apply {
                action = com.example.NexoraVpnService.ACTION_CONNECT
                putExtra(com.example.NexoraVpnService.EXTRA_SERVER_IP, simulatedServerIp)
                putExtra(com.example.NexoraVpnService.EXTRA_SERVER_PORT, 51820)
                putExtra(com.example.NexoraVpnService.EXTRA_ALLOCATED_IP, simulatedAllocatedIp)
                putExtra(com.example.NexoraVpnService.EXTRA_DNS, dnsValue)
            }
            getApplication<Application>().startService(intent)

            _connectionState.value = ConnectionState.CONNECTED
            startStatsJobs()
        }
    }

    private fun startStatsJobs() {
        statsJob = viewModelScope.launch {
            while (true) {
                _sessionDurationSeconds.value = (System.currentTimeMillis() - connectionStartTime) / 1000

                // Fluctuating real-time speeds in MB/s
                val baseDown = if (_selectedServer.value?.isPremium == true) 48.0 else 18.0
                val baseUp = if (_selectedServer.value?.isPremium == true) 12.0 else 4.0

                _downloadSpeed.value = baseDown + Random.nextDouble(-5.0, 7.3)
                _uploadSpeed.value = baseUp + Random.nextDouble(-1.5, 2.1)

                delay(1000)
            }
        }
    }

    private fun stopConnectionJobs() {
        connectionJob?.cancel()
        statsJob?.cancel()
        connectionJob = null
        statsJob = null
    }

    fun clearConnectionHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
