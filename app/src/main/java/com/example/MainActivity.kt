package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.AfkPreferencesStore
import com.example.data.CalibrationStore
import com.example.data.CustomPathStore
import com.example.data.MacroRepository
import com.example.engine.MacroEngine
import com.example.model.MacroCatalog
import com.example.model.MacroProfile
import com.example.model.MacroStatus
import com.example.service.HoneyMacroAccessibilityService
import com.example.service.RuntimeAlertNotifier
import com.example.ui.MacroViewModel
import com.example.ui.UiState
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.FloatingMacroTabOverlay
import com.example.ui.screens.AutomationStudioScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.CommandCentreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntelligenceScreen
import com.example.ui.screens.ScriptingScreen
import com.example.ui.screens.SetupDiagnosticsScreen
import com.example.ui.screens.SessionTimelineScreen
import com.example.ui.screens.FieldMapperScreen
import com.example.ui.screens.RecoveryCentreScreen
import com.example.ui.screens.ToolkitScreen
import com.example.ui.screens.WorldScreen
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzeOutlineBrush
import com.example.ui.theme.BronzePrimary
import com.example.ui.theme.BronzeSubtleBg
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoCard
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.EspressoElevated
import com.example.ui.theme.EspressoObsidian
import com.example.ui.theme.EspressoSurface
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyMacroTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_WORLD = "world"
const val ROUTE_AUTOMATION = "automation"
const val ROUTE_SCRIPTING = "scripting"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_CALIBRATION = "calibration"
const val ROUTE_INTELLIGENCE = "intelligence"
const val ROUTE_COMMAND = "command"
const val ROUTE_TOOLKIT = "toolkit"
const val ROUTE_STUDIO = "studio"
const val ROUTE_SETUP = "setup"
const val ROUTE_TIMELINE = "timeline"
const val ROUTE_FIELD_MAPPER = "field_mapper"
const val ROUTE_RECOVERY = "recovery"

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val macroNavTabs = listOf(
    NavTab(ROUTE_HOME, "Home", Icons.Rounded.Home, "nav_home"),
    NavTab(ROUTE_WORLD, "World", Icons.Rounded.Public, "nav_world"),
    NavTab(ROUTE_AUTOMATION, "Config", Icons.Rounded.Tune, "nav_automation"),
    NavTab(ROUTE_COMMAND, "Command", Icons.Rounded.Dashboard, "nav_command"),
    NavTab(ROUTE_TOOLKIT, "Toolkit", Icons.Rounded.AutoAwesome, "nav_toolkit")
)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            setContent {
                HoneyMacroTheme {
                    AppNavigation()
                }
            }
        } catch (e: Exception) {
            setContent {
                HoneyMacroTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = EspressoObsidian
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Honey Macro Startup Notice",
                                style = MaterialTheme.typography.titleLarge,
                                color = HoneyGlow
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = e.localizedMessage ?: "Initializing services...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CreamSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            MacroEngine.syncAccessibilityStatus(HoneyMacroAccessibilityService.isConnected())
        } catch (_: Exception) {}
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember {
        mutableStateOf(try { auth.currentUser } catch (_: Exception) { null })
    }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        try {
            auth.addAuthStateListener(listener)
        } catch (_: Exception) {}
        onDispose {
            try {
                auth.removeAuthStateListener(listener)
            } catch (_: Exception) {}
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {
            currentUser = try { auth.currentUser } catch (_: Exception) { null }
        })
    } else {
        key(user.uid) {
            HoneyMacroMainShell(currentUserId = user.uid)
        }
    }
}

@Composable
fun HoneyMacroMainShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MacroViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MacroViewModel(
                    repository = MacroRepository(db),
                    preferencesStore = AfkPreferencesStore(app),
                    calibrationStore = CalibrationStore(app),
                    customPathStore = CustomPathStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val scriptsState by viewModel.scriptsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
    val worldState by viewModel.worldState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val calibration by viewModel.calibration.collectAsStateWithLifecycle()
    val customRoutes by viewModel.customRoutes.collectAsStateWithLifecycle()
    val afkPreferences by viewModel.afkPreferences.collectAsStateWithLifecycle()
    val floatingTabState by viewModel.floatingTab.collectAsStateWithLifecycle()
    val selectedScriptId by viewModel.selectedScriptId.collectAsStateWithLifecycle()
    val liveCalibrationOverlayActive by viewModel.liveCalibrationOverlayActive.collectAsStateWithLifecycle()
    val systemOverlayActive by viewModel.systemOverlayActive.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    LaunchedEffect(
        runtimeState.thermalPaused,
        runtimeState.batteryPercent <= 15,
        runtimeState.stuckSeconds >= 30,
        visionState.screenFrozenDetected
    ) {
        if (runtimeState.thermalPaused) {
            RuntimeAlertNotifier.show(context, "thermal", "Honey Macro paused for device temperature", "Thermal protection is active. Let the device cool before resuming.")
        }
        if (runtimeState.batteryPercent in 1..15) {
            RuntimeAlertNotifier.show(context, "low_battery", "Honey Macro: low battery", "Battery is at ${runtimeState.batteryPercent}%. Check power before continuing.")
        }
        if (runtimeState.stuckSeconds >= 30) {
            RuntimeAlertNotifier.show(context, "movement_stall", "Honey Macro: movement may be stuck", "The movement watchdog has not detected expected progress. Check the game screen and calibration.")
        }
        if (visionState.screenFrozenDetected) {
            RuntimeAlertNotifier.show(context, "screen_frozen", "Honey Macro: screen vision stalled", "The captured screen appears frozen. Check Roblox and screen-capture permission.")
        }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            viewModel.startVisionProjection(context, result.resultCode, data)
        } else {
            viewModel.showBanner("Screen capture permission declined — Vision OCR stays in standby")
        }
    }

    val toggleScreenVision: () -> Unit = {
        if (runtimeState.visionProjectionActive) {
            viewModel.stopVisionProjection(context)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!viewModel.startAccessibilityVision()) {
                viewModel.showBanner("Enable Honey Macro in Accessibility Settings once so Screen OCR can always see your screen with no popup")
            }
        } else {
            try {
                val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
            } catch (_: Throwable) {
                viewModel.showBanner("Could not start Screen Vision on this device")
            }
        }
    }

    val profiles = (profilesState as? UiState.Success)?.data ?: emptyList()
    val scripts = (scriptsState as? UiState.Success)?.data ?: emptyList()
    val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()

    val activeProfile = profiles.firstOrNull { it.active }
        ?: profiles.firstOrNull()
        ?: MacroProfile(userId = currentUserId)
    val selectedScript = scripts.firstOrNull { it.id == selectedScriptId }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val snackbarHostState = remember { SnackbarHostState() }
    var showNewProfileDialog by remember { mutableStateOf(false) }

    // Keep screen awake during active macro if enabled in QoL settings
    val keepAwake = afkPreferences.stayAwakeDuringMacro && runtimeState.status != MacroStatus.IDLE
    DisposableEffect(keepAwake) {
        val window = (context as? Activity)?.window
        if (keepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        val needsAccessibilityAction = msg.contains("Accessibility", ignoreCase = true)
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (needsAccessibilityAction) "Settings" else null,
            duration = if (needsAccessibilityAction) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && needsAccessibilityAction) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
            }
        }
        viewModel.clearBanner()
    }

    val navigateToTab: (String) -> Unit = { route ->
        try {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } catch (_: Exception) {
        }
    }

    val pendingOpenRoute by MacroEngine.pendingOpenRoute.collectAsStateWithLifecycle()
    LaunchedEffect(pendingOpenRoute) {
        val route = pendingOpenRoute ?: return@LaunchedEffect
        MacroEngine.pendingOpenRoute.value = null
        if (route == ROUTE_CALIBRATION) {
            try {
                navController.navigate(ROUTE_CALIBRATION) { launchSingleTop = true }
            } catch (_: Exception) {
            }
        } else {
            navigateToTab(route)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoObsidian)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = EspressoObsidian,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = EspressoElevated,
                        contentColor = HoneyGlow,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .border(1.dp, BronzeOutlineBrush, RoundedCornerShape(14.dp))
                    )
                }
            },
            topBar = {
                HoneyMacroTopBar(
                    status = runtimeState.status,
                    activeField = runtimeState.activeField.ifBlank { activeProfile.targetField }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = EspressoSurface,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = BronzeDark.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                        )
                    ) {
                        macroNavTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = HoneyGlow,
                                    selectedTextColor = HoneyGlow,
                                    indicatorColor = BronzeSubtleBg,
                                    unselectedIconColor = CreamMuted,
                                    unselectedTextColor = CreamMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = EspressoSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(1.dp, BronzeDark.copy(alpha = 0.7f))
                    ) {
                        Spacer(Modifier.height(12.dp))
                        macroNavTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = HoneyGlow,
                                    selectedTextColor = HoneyGlow,
                                    indicatorColor = BronzeSubtleBg,
                                    unselectedIconColor = CreamMuted,
                                    unselectedTextColor = CreamMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()

                    if (profilesState is UiState.Loading && profiles.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            CircularProgressIndicator(color = HoneyGold)
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = contentModifier
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    runtimeState = runtimeState,
                                    profiles = profiles,
                                    activeProfile = activeProfile,
                                    floatingTabState = floatingTabState,
                                    afkPreferences = afkPreferences,
                                    bagConvertThresholdPercent = worldState.bagConvertThresholdPercent,
                                    onStartOrTogglePause = {
                                        if (runtimeState.status == MacroStatus.IDLE) {
                                            viewModel.startMacro(context, activeProfile, selectedScript)
                                        } else {
                                            viewModel.togglePauseResume(context)
                                        }
                                    },
                                    onStopMacro = { viewModel.stopMacro(context) },
                                    onJoinBss = {
                                        viewModel.joinBssAndDockFloatingTab(context, activeProfile, selectedScript)
                                    },
                                    onShowFloatingTab = { viewModel.setFloatingTabVisible(true) },
                                    systemOverlayActive = systemOverlayActive,
                                    onToggleSystemOverlay = { viewModel.toggleSystemFloatingOverlay(context) },
                                    onSelectProfile = { chosen ->
                                        viewModel.activateProfile(chosen, profiles)
                                    },
                                    onUpdateProfile = { updated ->
                                        viewModel.saveProfile(updated)
                                    },
                                    onCreateQuickProfile = { showNewProfileDialog = true },
                                    onTriggerMegaBoost = viewModel::triggerMegaBoostRotation,
                                    onResetDrift = { MacroEngine.triggerManualDriftReset() },
                                    onTestReconnect = { MacroEngine.simulateDisconnectAndRecover(context) },
                                    onToggleVision = toggleScreenVision,
                                    onOpenAccessibilitySettings = {
                                        try {
                                            context.startActivity(
                                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        } catch (_: Exception) {
                                            viewModel.showBanner("Open Android Settings -> Accessibility -> Honey Macro")
                                        }
                                    },
                                    onOpenCalibration = { navController.navigate(ROUTE_CALIBRATION) },
                                    onNavigateToAutomation = { navigateToTab(ROUTE_AUTOMATION) },
                                    onNavigateToAnalytics = { navigateToTab(ROUTE_ANALYTICS) },
                                    onClearLogs = viewModel::clearLogs,
                                    onSkipQueuedObjective = viewModel::skipNextQueuedObjective,
                                    onClearQueuedObjectives = viewModel::clearQueuedObjectives,
                                    isCalibrationConfigured = calibration != com.example.model.DeviceCalibration()
                                )
                            }
                            composable(ROUTE_WORLD) {
                                WorldScreen(
                                    runtimeState = runtimeState,
                                    worldState = worldState,
                                    visionState = visionState,
                                    onUpdateWorldSettings = viewModel::updateWorldSettings,
                                    onForceConvertNow = { viewModel.triggerManualConvert(context) },
                                    onTriggerMegaBoost = viewModel::triggerMegaBoostRotation,
                                    onRunMemoryMatch = viewModel::runMemoryMatchNow,
                                    onToggleHotbarItem = viewModel::toggleHotbarItem,
                                    onTriggerHotbarItem = viewModel::triggerHotbarItemNow,
                                    onUpdateHotbarItem = viewModel::updateHotbarItem,
                                    onConfigurePlanter = viewModel::configurePlanter,
                                    onTogglePlanterAuto = viewModel::togglePlanterAuto,
                                    onHarvestPlanterNow = viewModel::harvestPlanterNow,
                                    onToggleDispenserAuto = viewModel::toggleDispenserAutoClaim,
                                    onClaimDispenserNow = viewModel::claimDispenserNow,
                                    onToggleBossAutoHunt = viewModel::toggleBossAutoHunt,
                                    onResetBossTimer = viewModel::resetBossTimer,
                                    onTriggerWindShrine = viewModel::triggerWindShrineNow,
                                    onTriggerStickerStack = viewModel::triggerStickerStackNow,
                                    onTriggerBlender = viewModel::triggerBlenderNow,
                                    onRunAntChallenge = viewModel::runAntChallengeNow,
                                    onToggleBeesmasTimer = viewModel::toggleBeesmasTimer,
                                    onClaimBeesmasNow = viewModel::claimBeesmasNow,
                                    onRebalanceNectars = viewModel::rebalancePlantersForLowestNectar,
                                    onTriggerViciousNightHunt = viewModel::triggerViciousNightHuntNow,
                                    onTriggerWindyChase = viewModel::triggerWindyChaseNow,
                                    onTriggerStickBug = viewModel::triggerStickBugNow,
                                    onTriggerFireflySweep = viewModel::triggerFireflyNightSweepNow,
                                    onTriggerNectarCondenser = viewModel::triggerNectarCondenserNow,
                                    onTriggerRoboChallenge = viewModel::triggerRoboChallengeNow,
                                    onOpenCalibration = { navController.navigate(ROUTE_CALIBRATION) }
                                )
                            }
                            composable(ROUTE_CALIBRATION) {
                                CalibrationScreen(
                                    calibration = calibration,
                                    visionState = visionState,
                                    liveOverlayActive = liveCalibrationOverlayActive,
                                    customRoutes = customRoutes,
                                    onUpdateCalibration = viewModel::updateCalibration,
                                    onApplyPreset = viewModel::applyCalibrationPreset,
                                    onAutoCalibrate = viewModel::autoCalibrateFromScreenVision,
                                    onToggleVisionProjection = toggleScreenVision,
                                    onToggleLiveOverlay = viewModel::toggleLiveCalibrationOverlay,
                                    onTestTarget = viewModel::testCalibrationTarget,
                                    onStartPathRecording = viewModel::startPathRecording,
                                    onClearCustomRoute = viewModel::clearCustomRoute,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_AUTOMATION) {
                                AutomationScreen(
                                    activeProfile = activeProfile,
                                    profiles = profiles,
                                    canDeleteProfile = profiles.size > 1,
                                    runtimeState = runtimeState,
                                    afkPreferences = afkPreferences,
                                    floatingTabState = floatingTabState,
                                    onSaveProfile = { viewModel.saveProfile(it) },
                                    onRestorePreviousProfileVersion = viewModel::restoreLatestProfileVersion,
                                    onDeleteProfile = { viewModel.deleteProfile(it) },
                                    onApplyHivePreset = { preset -> viewModel.applyHivePreset(preset, activeProfile) },
                                    onUpdatePreferences = { viewModel.updatePreferences(it) },
                                    onTestWebhook = viewModel::testDiscordWebhook,
                                    onSelectFloatingCorner = { viewModel.setFloatingCorner(it) },
                                    onExportConfigJson = { viewModel.exportConfigJson(activeProfile) },
                                    onImportConfigJson = { json -> viewModel.importConfigJson(json, activeProfile) },
                                    onCheckForCloudUpdates = viewModel::checkForCloudScriptUpdates,
                                    onTriggerSafeHiveRoll = { viewModel.triggerSafeHiveRoll(activeProfile) },
                                    onTriggerSafeFeedUntilGifted = viewModel::triggerSafeFeedUntilGifted,
                                    onTriggerSafeMutationRoll = { viewModel.triggerSafeMutationRoll(activeProfile) },
                                    systemOverlayActive = systemOverlayActive,
                                    onToggleSystemOverlay = { viewModel.toggleSystemFloatingOverlay(context) },
                                    onSignOut = {
                                        MacroEngine.stop(context, saveSession = false)
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                            composable(ROUTE_SCRIPTING) {
                                ScriptingScreen(
                                    scripts = scripts,
                                    selectedScriptId = selectedScriptId,
                                    validateScript = viewModel::validateScript,
                                    onSelectScript = viewModel::selectScript,
                                    onRunScript = { script ->
                                        viewModel.selectScript(script)
                                        viewModel.startMacro(context, activeProfile, script)
                                        navigateToTab(ROUTE_HOME)
                                    },
                                    onSaveScript = viewModel::saveScript,
                                    onDeleteScript = viewModel::deleteScript
                                )
                            }
                            composable(ROUTE_ANALYTICS) {
                                AnalyticsScreen(
                                    runtimeState = runtimeState,
                                    sessions = sessions,
                                    onSaveSnapshot = viewModel::logCurrentSnapshotNow,
                                    onDeleteSession = viewModel::deleteSession
                                )
                            }
                            composable(ROUTE_COMMAND) {
                                CommandCentreScreen(
                                    runtimeState = runtimeState,
                                    visionState = visionState,
                                    isCalibrationConfigured = calibration != com.example.model.DeviceCalibration(),
                                    onTogglePauseResume = {
                                        if (runtimeState.status == MacroStatus.IDLE) {
                                            viewModel.startMacro(context, activeProfile, selectedScript)
                                        } else {
                                            viewModel.togglePauseResume(context)
                                        }
                                    },
                                    onStop = { viewModel.stopMacro(context) },
                                    onOpenCalibration = { navController.navigate(ROUTE_CALIBRATION) }
                                )
                            }
                            composable(ROUTE_INTELLIGENCE) {
                                IntelligenceScreen(
                                    activeProfile = activeProfile,
                                    runtimeState = runtimeState,
                                    sessions = sessions,
                                    onOpenWorld = { navigateToTab(ROUTE_WORLD) },
                                    onOpenCalibration = { navigateToTab(ROUTE_CALIBRATION) },
                                    onOpenAnalytics = { navigateToTab(ROUTE_ANALYTICS) }
                                )
                            }
                            composable(ROUTE_STUDIO) {
                                AutomationStudioScreen(
                                    userId = currentUserId,
                                    onSaveScript = viewModel::saveScript
                                )
                            }
                            composable(ROUTE_TIMELINE) {
                                SessionTimelineScreen(sessions = sessions)
                            }
                            composable(ROUTE_FIELD_MAPPER) {
                                FieldMapperScreen(
                                    visionState = visionState,
                                    activeField = runtimeState.activeField
                                )
                            }
                            composable(ROUTE_RECOVERY) {
                                RecoveryCentreScreen(
                                    runtimeState = runtimeState,
                                    onTogglePauseResume = { viewModel.togglePauseResume(context) },
                                    onStopSafely = { viewModel.stopMacro(context) },
                                    onOpenDiagnostics = { navigateToTab(ROUTE_SETUP) },
                                    onOpenNotificationSettings = {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            })
                                        } catch (_: Exception) {
                                            viewModel.showBanner("Open Android Settings -> Apps -> Honey Macro -> Notifications")
                                        }
                                    },
                                    onCopyReport = { report ->
                                        try {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Honey Macro recovery report", report))
                                            viewModel.showBanner("Recovery report copied. Review it before sharing.")
                                        } catch (_: Exception) {
                                            viewModel.showBanner("Could not copy recovery report")
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_SETUP) {
                                SetupDiagnosticsScreen(
                                    runtimeState = runtimeState,
                                    calibrationConfigured = calibration != com.example.model.DeviceCalibration(),
                                    profileCount = profiles.size,
                                    scriptCount = scripts.size,
                                    onOpenAccessibilitySettings = {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                        } catch (_: Exception) { viewModel.showBanner("Open Android Settings -> Accessibility -> Honey Macro") }
                                    },
                                    onOpenCalibration = { navigateToTab(ROUTE_CALIBRATION) },
                                    onOpenCommand = { navigateToTab(ROUTE_COMMAND) },
                                    onCopyDiagnostics = { report ->
                                        try {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Honey Macro diagnostics", report))
                                            viewModel.showBanner("Diagnostic report copied. Review it before sharing.")
                                        } catch (_: Exception) { viewModel.showBanner("Could not copy diagnostic report") }
                                    }
                                )
                            }
                            composable(ROUTE_TOOLKIT) {
                                ToolkitScreen(
                                    runtimeState = runtimeState,
                                    afkPreferences = afkPreferences,
                                    onUpdateDashboardPreferences = { updated -> viewModel.updatePreferences { updated } },
                                    calibrationConfigured = calibration != com.example.model.DeviceCalibration(),
                                    profileCount = profiles.size,
                                    sessionCount = sessions.size,
                                    scriptCount = scripts.size,
                                    onOpenCommand = { navigateToTab(ROUTE_COMMAND) },
                                    onOpenCalibration = { navigateToTab(ROUTE_CALIBRATION) },
                                    onOpenWorld = { navigateToTab(ROUTE_WORLD) },
                                    onOpenAutomation = { navigateToTab(ROUTE_AUTOMATION) },
                                    onOpenAnalytics = { navigateToTab(ROUTE_ANALYTICS) },
                                    onOpenScripts = { navigateToTab(ROUTE_SCRIPTING) },
                                    onOpenIntelligence = { navigateToTab(ROUTE_INTELLIGENCE) },
                                    onOpenStudio = { navigateToTab(ROUTE_STUDIO) },
                                    onOpenSetup = { navigateToTab(ROUTE_SETUP) },
                                    onOpenTimeline = { navigateToTab(ROUTE_TIMELINE) },
                                    onOpenFieldMapper = { navigateToTab(ROUTE_FIELD_MAPPER) },
                                    onOpenRecovery = { navigateToTab(ROUTE_RECOVERY) },
                                    onExportBackup = {
                                        try {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Honey Macro profile backup", viewModel.exportConfigJson(activeProfile)))
                                            viewModel.showBanner("Profile backup copied to clipboard. Store it somewhere safe.")
                                        } catch (_: Exception) { viewModel.showBanner("Could not create profile backup") }
                                    },
                                    onImportBackup = { rawBackup ->
                                        viewModel.importConfigJson(rawBackup, activeProfile)
                                    },
                                    onOpenAccessibilitySettings = {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            })
                                        } catch (_: Exception) {
                                            viewModel.showBanner("Open Android Settings -> Accessibility -> Honey Macro")
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Corner-Docked Floating Tab Overlay (fallback in-app only when system Roblox overlay is not active)
                    if (afkPreferences.floatingTapEnabled && !systemOverlayActive) {
                        FloatingMacroTabOverlay(
                            tabState = floatingTabState,
                            runtimeState = runtimeState,
                            activeProfile = activeProfile,
                            afkPreferences = afkPreferences,
                            onTogglePauseResume = {
                                if (runtimeState.status == MacroStatus.IDLE) {
                                    viewModel.startMacro(context, activeProfile, selectedScript)
                                } else {
                                    viewModel.togglePauseResume(context)
                                }
                            },
                            onStopMacro = { viewModel.stopMacro(context) },
                            onToggleExpanded = { viewModel.setFloatingTabExpanded(it) },
                            onSelectCorner = { viewModel.setFloatingCorner(it) },
                            onUpdateProfile = { viewModel.saveProfile(it) },
                            onSelectField = { field ->
                                viewModel.switchTargetFieldQuick(activeProfile, field)
                            },
                            onTriggerMegaBoost = viewModel::triggerMegaBoostRotation,
                            onResetDrift = { MacroEngine.triggerManualDriftReset() },
                            onTestReconnect = { MacroEngine.simulateDisconnectAndRecover(context) },
                            onTriggerConvert = { viewModel.triggerManualConvert(context) },
                            onOpenCalibration = { navController.navigate(ROUTE_CALIBRATION) },
                            onToggleOledDimmer = { enabled ->
                                viewModel.updatePreferences { it.copy(oledNightDimmer = enabled) }
                            },
                            onOpenFullSettings = { navigateToTab(ROUTE_AUTOMATION) },
                            onHideTab = {
                                viewModel.setFloatingTabExpanded(false)
                                viewModel.setFloatingTabVisible(false)
                            },
                            onToggleVision = toggleScreenVision,
                            onToggleMiniMode = { mini ->
                                viewModel.updatePreferences { it.copy(floatingMiniMode = mini) }
                            },
                            onSelectOpacity = { opacity ->
                                viewModel.updatePreferences { it.copy(floatingOpacity = opacity) }
                            },
                            onSkipQueuedObjective = viewModel::skipNextQueuedObjective,
                            onClearQueue = viewModel::clearQueuedObjectives
                        )
                    }
                }
            }
        }

        // OLED Night Dimmer QoL Overlay
        if (afkPreferences.oledNightDimmer) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(EspressoDeepest.copy(alpha = 0.86f))
                    .clickable {
                        viewModel.updatePreferences { it.copy(oledNightDimmer = false) }
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoCard.copy(alpha = 0.65f),
                    border = BorderStroke(1.5.dp, BronzeOutlineBrush)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = "OLED AFK DIMMER ACTIVE",
                            style = MaterialTheme.typography.titleMedium,
                            color = BronzeBright
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${MacroEngine.formatDuration(runtimeState.elapsedSeconds)} • Tap anywhere to brighten",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary
                        )
                    }
                }
            }
        }
    }

    if (showNewProfileDialog) {
        NewProfileDialog(
            userId = currentUserId,
            onDismiss = { showNewProfileDialog = false },
            onCreate = { newProfile ->
                showNewProfileDialog = false
                viewModel.saveProfile(newProfile.copy(active = true))
            }
        )
    }
}

@Composable
private fun HoneyMacroTopBar(
    status: MacroStatus,
    activeField: String
) {
    val dotColor = when (status) {
        MacroStatus.RUNNING -> EmeraldSafe
        MacroStatus.WALKING_TO_FIELD -> CyanDrift
        MacroStatus.CONVERTING -> HoneyGlow
        MacroStatus.PAUSED -> HoneyGold
        MacroStatus.RECALIBRATING -> CyanDrift
        MacroStatus.MICRO_BREAK -> BronzeBright
        MacroStatus.RECONNECTING -> CoralAlert
        MacroStatus.IDLE -> CreamMuted
    }

    val isActiveRun = status != MacroStatus.IDLE && status != MacroStatus.PAUSED
    val pulseTransition = rememberInfiniteTransition(label = "topbar_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "topbar_pulse_alpha"
    )

    Surface(
        color = EspressoSurface,
        border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(BronzeSubtleBg)
                        .border(1.5.dp, BronzeOutlineBrush, RoundedCornerShape(11.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.app_icon_honey_macro),
                        contentDescription = "Honey Macro emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamPrimary
                    )
                    Text(
                        text = activeField,
                        style = MaterialTheme.typography.bodySmall,
                        color = BronzeBright
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(EspressoDeepest)
                    .border(1.25.dp, BronzePrimary.copy(alpha = 0.8f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .alpha(if (isActiveRun) pulseAlpha else 1f)
                        .background(dotColor)
                )
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = dotColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewProfileDialog(
    userId: String,
    onDismiss: () -> Unit,
    onCreate: (MacroProfile) -> Unit
) {
    var name by remember { mutableStateOf("Stump AFK") }
    var selectedField by remember { mutableStateOf(MacroCatalog.fields.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(
                text = "Create Macro Profile",
                style = MaterialTheme.typography.titleLarge,
                color = HoneyGlow
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HoneyGold,
                        unfocusedBorderColor = BronzePrimary,
                        focusedTextColor = CreamPrimary,
                        unfocusedTextColor = CreamPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Target Field",
                    style = MaterialTheme.typography.labelMedium,
                    color = BronzeBright
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MacroCatalog.fields.forEach { field ->
                        val isSelected = selectedField == field
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) BronzeSubtleBg else EspressoDeepest,
                            border = BorderStroke(1.dp, if (isSelected) HoneyGold else BronzeDark.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedField = field }
                        ) {
                            Text(
                                text = field,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) HoneyGlow else CreamSecondary,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            BronzeAccentButton(
                onClick = {
                    onCreate(
                        MacroProfile(
                            userId = userId,
                            name = name.ifBlank { "Custom Profile" },
                            targetField = selectedField,
                            active = false
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            BronzeOutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
