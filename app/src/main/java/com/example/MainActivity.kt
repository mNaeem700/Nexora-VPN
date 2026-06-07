package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.ConnectionState
import com.example.ui.VpnViewModel
import com.example.ui.UserSession
import com.example.data.VpnServer
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {

    private val viewModel: VpnViewModel by viewModels()
    private var pendingServerToggle: Runnable? = null

    private val vpnPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            pendingServerToggle?.run()
        } else {
            Toast.makeText(this, "VPN Permission is required to tunnel traffic.", Toast.LENGTH_SHORT).show()
        }
        pendingServerToggle = null
    }

    fun prepareVpnAndConnect(onConfirmed: () -> Unit) {
        val intent = android.net.VpnService.prepare(this)
        if (intent != null) {
            pendingServerToggle = Runnable { onConfirmed() }
            vpnPermissionLauncher.launch(intent)
        } else {
            onConfirmed()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexoraVpnTheme {
                MainAppNavigation(viewModel)
            }
        }
    }
}

@Composable
fun MainAppNavigation(viewModel: VpnViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current

    // Observe necessary VM states
    val userSession by viewModel.userSession.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val selectedServer by viewModel.selectedServer.collectAsState()
    val downloadSpeed by viewModel.downloadSpeed.collectAsState()
    val uploadSpeed by viewModel.uploadSpeed.collectAsState()
    val sessionDuration by viewModel.sessionDurationSeconds.collectAsState()
    val favoriteServers by viewModel.favoriteServers.collectAsState()
    val allServers by viewModel.allServers.collectAsState()
    val historyList by viewModel.connectionHistory.collectAsState()

    val isKillSwitchEnabled by viewModel.isKillSwitchEnabled.collectAsState()
    val isSplitTunnelingEnabled by viewModel.isSplitTunnelingEnabled.collectAsState()
    val activeProtocol by viewModel.activeProtocol.collectAsState()
    val primaryDns by viewModel.primaryDns.collectAsState()

    NavHost(
        navController = navController,
        startDestination = "splash",
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. SPLASH SCREEN
        composable("splash") {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate("onboarding") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        // 2. ONBOARDING
        composable("onboarding") {
            OnboardingScreen(
                onOnboardingComplete = {
                    navController.navigate("login") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }

        // 3. AUTH LOGIN
        composable("login") {
            LoginScreen(
                onLoginSuccess = { email, password ->
                    val success = viewModel.login(email, password)
                    if (success) {
                        Toast.makeText(context, "Welcome back to Nexora", Toast.LENGTH_SHORT).show()
                        navController.navigate("main_container") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                    success
                },
                onNavigateToSignup = { navController.navigate("signup") },
                onNavigateToForgot = { navController.navigate("forgot") },
                onContinueAsGuest = {
                    viewModel.continueAsGuest()
                    Toast.makeText(context, "Guest Active & Limited speed limitations", Toast.LENGTH_SHORT).show()
                    navController.navigate("main_container") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        // 4. AUTH SIGNUP
        composable("signup") {
            SignupScreen(
                onSignupSuccess = { email, password ->
                    val success = viewModel.signup(email, password)
                    if (success) {
                        Toast.makeText(context, "Account Registered Successfully", Toast.LENGTH_SHORT).show()
                        navController.navigate("main_container") {
                            popUpTo("signup") { inclusive = true }
                        }
                    }
                    success
                },
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("signup") { inclusive = true }
                    }
                }
            )
        }

        // 5. AUTH FORGOT PASSWORD
        composable("forgot") {
            ForgotPasswordScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 6. MAIN APP SHELL CONTAINER (Houses Home/Servers/Settings/Profile combined tabs)
        composable("main_container") {
            MainContainerShell(
                connectionState = connectionState,
                selectedServer = selectedServer,
                downloadSpeed = downloadSpeed,
                uploadSpeed = uploadSpeed,
                sessionDuration = sessionDuration,
                activeProtocol = activeProtocol,
                primaryDns = primaryDns,
                isKillSwitchEnabled = isKillSwitchEnabled,
                isSplitTunnelingEnabled = isSplitTunnelingEnabled,
                favoriteServers = favoriteServers,
                allServers = allServers,
                userSession = userSession,
                viewModel = viewModel,
                onNavigateToPremium = { navController.navigate("premium") },
                onNavigateToHistory = { navController.navigate("history") },
                onNavigateToSupport = { navController.navigate("support") },
                onNavigateToLegal = { navController.navigate("legal") },
                onNavigateToDiagnostics = { navController.navigate("diagnostics") },
                onLogout = {
                    viewModel.logout()
                    Toast.makeText(context, "Signed Out Securely", Toast.LENGTH_SHORT).show()
                    navController.navigate("login") {
                        popUpTo("main_container") { inclusive = true }
                    }
                }
            )
        }

        // 7. PREMIUM UPGRADE
        composable("premium") {
            PremiumUpgradeScreen(
                currentTier = userSession?.subscriptionTier?.name ?: "FREE",
                onUpgradeSuccess = { plan ->
                    viewModel.upgradeSubscription(plan)
                    Toast.makeText(context, "Sucessfully upgraded to $plan Premium VIP", Toast.LENGTH_LONG).show()
                    navController.popBackStack()
                },
                onRestorePurchases = {
                    viewModel.restorePurchases()
                    Toast.makeText(context, "Purchase orders checked & restored successfully!", Toast.LENGTH_SHORT).show()
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 8. LOG HISTORY
        composable("history") {
            ConnectionHistoryScreen(
                historyList = historyList,
                onClearHistory = {
                    viewModel.clearConnectionHistory()
                    Toast.makeText(context, "Cached logs cleared from memory", Toast.LENGTH_SHORT).show()
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 9. SUPPORT ticket Center
        composable("support") {
            SupportCenterScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 10. LEGAL pages
        composable("legal") {
            LegalScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 11. DIAGNOSTICS SCREEN
        composable("diagnostics") {
            DiagnosticsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun MainContainerShell(
    connectionState: ConnectionState,
    selectedServer: VpnServer?,
    downloadSpeed: Double,
    uploadSpeed: Double,
    sessionDuration: Long,
    activeProtocol: String,
    primaryDns: String,
    isKillSwitchEnabled: Boolean,
    isSplitTunnelingEnabled: Boolean,
    favoriteServers: List<VpnServer>,
    allServers: List<VpnServer>,
    userSession: UserSession?,
    viewModel: VpnViewModel,
    onNavigateToPremium: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToLegal: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    onLogout: () -> Unit
) {
    var activeTab by remember { mutableStateOf(0) }
    val context = LocalContext.current

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceCarbon,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Tab 0: Dashboard (VPN Connect Screen)
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Security, contentDescription = "Security connects Home") },
                    label = { Text("Nexora Core") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = PrimaryTeal,
                        indicatorColor = PrimaryTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )

                // Tab 1: Server Selection
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Dns, contentDescription = "List servers") },
                    label = { Text("Locations") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = PrimaryTeal,
                        indicatorColor = PrimaryTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )

                // Tab 2: Settings
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Advanced Settings panel") },
                    label = { Text("Settings") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = PrimaryTeal,
                        indicatorColor = PrimaryTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )

                // Tab 3: Profile Screen
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "My profile profile") },
                    label = { Text("Profile") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = PrimaryTeal,
                        indicatorColor = PrimaryTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                0 -> {
                    MainDashboard(
                        connectionState = connectionState,
                        selectedServer = selectedServer,
                        downloadSpeed = downloadSpeed,
                        uploadSpeed = uploadSpeed,
                        sessionDurationSeconds = sessionDuration,
                        activeProtocol = activeProtocol,
                        onToggleConnection = {
                            if (selectedServer?.isPremium == true && userSession?.subscriptionTier?.name != "PREMIUM") {
                                Toast.makeText(context, "VIP Country! Access Premium is required.", Toast.LENGTH_LONG).show()
                                onNavigateToPremium()
                            } else {
                                val activity = context as? MainActivity
                                if (activity != null) {
                                    activity.prepareVpnAndConnect {
                                        viewModel.toggleConnection()
                                    }
                                } else {
                                    viewModel.toggleConnection()
                                }
                            }
                        },
                        onNavigateToServers = { activeTab = 1 },
                        onNavigateToPremium = onNavigateToPremium
                    )
                }
                1 -> {
                    ServerSelectionScreen(
                        servers = allServers,
                        favoriteServers = favoriteServers,
                        selectedServer = selectedServer,
                        onSelectServer = { server ->
                            if (server.isPremium && userSession?.subscriptionTier?.name != "PREMIUM") {
                                Toast.makeText(context, "VIP Server route, Upgrade Premium is required", Toast.LENGTH_SHORT).show()
                                onNavigateToPremium()
                            } else {
                                viewModel.selectServer(server)
                                Toast.makeText(context, "Target Node: ${server.city} Selected", Toast.LENGTH_SHORT).show()
                                activeTab = 0
                            }
                        },
                        onToggleFavorite = { server ->
                            viewModel.toggleFavorite(server)
                        },
                        onNavigateBack = { activeTab = 0 }
                    )
                }
                2 -> {
                    SettingsScreen(
                        isKillSwitchEnabled = isKillSwitchEnabled,
                        isSplitTunnelingEnabled = isSplitTunnelingEnabled,
                        activeProtocol = activeProtocol,
                        primaryDns = primaryDns,
                        onToggleKillSwitch = { viewModel.toggleKillSwitch(it) },
                        onToggleSplitTunneling = { viewModel.toggleSplitTunneling(it) },
                        onSetProtocol = { viewModel.updateProtocol(it) },
                        onSetDns = { viewModel.updatePrimaryDns(it) },
                        onNavigateToDiagnostics = onNavigateToDiagnostics,
                        onNavigateBack = { activeTab = 0 }
                    )
                }
                3 -> {
                    ProfileScreen(
                        session = userSession,
                        onLogout = onLogout,
                        onDeleteAccount = {
                            viewModel.deleteAccount()
                            Toast.makeText(context, "Account Permanent Deletion logs filed. Logging out.", Toast.LENGTH_LONG).show()
                            onLogout()
                        },
                        onNavigateToPremium = onNavigateToPremium,
                        onNavigateToHistory = onNavigateToHistory,
                        onNavigateToSupport = onNavigateToSupport,
                        onNavigateToLegal = onNavigateToLegal,
                        onNavigateBack = { activeTab = 0 }
                    )
                }
            }
        }
    }
}
