package com.example.ui.navigation

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ads.AdMobManager
import com.example.core.detection.CalibrationState
import com.example.core.detection.SignalSourceType
import com.example.ui.components.FuturisticBackground
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.DeviceConnectionScreen
import com.example.ui.screens.DeviceProfilesScreen
import com.example.ui.screens.ExternalDeviceDetectionScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MetalAnalysisScreen
import com.example.ui.screens.MeteoriteGuideScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PhoneDetectionScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SpaceSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val PHONE_DETECTION = "phone_detection"
    const val EXTERNAL_DETECTION = "external_detection"
    const val DEVICE_CONNECTION = "device_connection"
    const val DEVICE_PROFILES = "device_profiles"
    const val METAL_ANALYSIS = "metal_analysis"
    const val METEORITE_GUIDE = "meteorite_guide"
    const val HISTORY = "history"
    const val CALIBRATION = "calibration"
    const val SETTINGS = "settings"
    const val AUTH = "auth"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
}

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetalDetectorAppRoot(
    viewModel: MainViewModel,
    adMobManager: AdMobManager
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val activity = context as? Activity

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isDetecting by viewModel.isDetecting.collectAsStateWithLifecycle()
    val activeSource by viewModel.activeSource.collectAsStateWithLifecycle()
    val processedSignal by viewModel.processedSignal.collectAsStateWithLifecycle()
    val waveformHistory by viewModel.waveformHistory.collectAsStateWithLifecycle()
    val magnetometerAvailable by viewModel.phoneMagnetometerAvailable.collectAsStateWithLifecycle()
    val sensorName by viewModel.phoneSensorName.collectAsStateWithLifecycle()
    val calibrations by viewModel.calibrationsMap.collectAsStateWithLifecycle()
    val deviceProfiles by viewModel.deviceProfiles.collectAsStateWithLifecycle()
    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val historyList by viewModel.historyList.collectAsStateWithLifecycle()
    val meteoriteNotes by viewModel.meteoriteNotes.collectAsStateWithLifecycle()
    val audioDevices by viewModel.audioDevices.collectAsStateWithLifecycle()
    val usbDevices by viewModel.usbDevices.collectAsStateWithLifecycle()
    val btDevices by viewModel.btDevices.collectAsStateWithLifecycle()
    val audioStatus by viewModel.audioStatus.collectAsStateWithLifecycle()
    val usbStatus by viewModel.usbStatus.collectAsStateWithLifecycle()
    val btStatus by viewModel.btStatus.collectAsStateWithLifecycle()
    val audioNote by viewModel.audioDiagnosticNote.collectAsStateWithLifecycle()
    val usbNote by viewModel.usbDiagnosticNote.collectAsStateWithLifecycle()
    val btNote by viewModel.btDiagnosticNote.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnosticsReports.collectAsStateWithLifecycle()
    val isCalibrating by viewModel.calibrationInProgress.collectAsStateWithLifecycle()
    val authMessageKey by viewModel.authMessageKey.collectAsStateWithLifecycle()
    val canRequestAds by adMobManager.canRequestAds.collectAsStateWithLifecycle()
    val privacyOptionsRequired by adMobManager.privacyOptionsRequired.collectAsStateWithLifecycle()

    val topLevelTabs = listOf(
        TopLevelTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
        TopLevelTab(Routes.PHONE_DETECTION, R.string.nav_phone_detect, Icons.Filled.Radar),
        TopLevelTab(Routes.EXTERNAL_DETECTION, R.string.nav_external_detect, Icons.Filled.Cable),
        TopLevelTab(Routes.METEORITE_GUIDE, R.string.nav_meteorites, Icons.Filled.Science),
        TopLevelTab(Routes.HISTORY, R.string.nav_history, Icons.Filled.History)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChrome = currentRoute != Routes.SPLASH && currentRoute != Routes.ONBOARDING
    val isTopLevel = topLevelTabs.any { it.route == currentRoute }

    fun navigateWithAdCheck(route: String) {
        if (activity != null && route in setOf(Routes.HISTORY, Routes.METEORITE_GUIDE, Routes.ABOUT)) {
            adMobManager.maybeShowInterstitial(activity, isDetecting)
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        FuturisticBackground {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = SpaceSlate.copy(alpha = 0.92f),
                        contentColor = ElectricCyan
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        if (showChrome && !isTopLevel) {
                            TopAppBar(
                                title = { Text(stringResource(R.string.app_name), color = ElectricCyan) },
                                navigationIcon = {
                                    IconButton(
                                        onClick = { navController.popBackStack() },
                                        modifier = Modifier.testTag("topbar_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = TextPrimary
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepBlack.copy(alpha = 0.72f))
                            )
                        }
                    },
                    bottomBar = {
                        if (showChrome && !useRail) {
                            NavigationBar(
                                containerColor = SpaceSlate.copy(alpha = 0.94f),
                                contentColor = ElectricCyan
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                        label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = DeepBlack,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = ElectricCyan,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.SPLASH
                        ) {
                            composable(Routes.SPLASH) {
                                SplashScreen(
                                    onboardingCompleted = preferences.onboardingCompleted,
                                    onNavigateToOnboarding = {
                                        navController.navigate(Routes.ONBOARDING) {
                                            popUpTo(Routes.SPLASH) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateToHome = {
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.SPLASH) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable(Routes.ONBOARDING) {
                                OnboardingScreen(
                                    onComplete = {
                                        viewModel.completeOnboarding()
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.HOME) {
                                HomeScreen(
                                    magnetometerAvailable = magnetometerAvailable,
                                    sensorName = sensorName,
                                    activeProfile = selectedProfile,
                                    activeUsername = preferences.activeUsername,
                                    canRequestAds = canRequestAds,
                                    onOpenPhoneDetection = { navigateWithAdCheck(Routes.PHONE_DETECTION) },
                                    onOpenExternalDetection = { navigateWithAdCheck(Routes.EXTERNAL_DETECTION) },
                                    onOpenConnection = { navigateWithAdCheck(Routes.DEVICE_CONNECTION) },
                                    onOpenProfiles = { navigateWithAdCheck(Routes.DEVICE_PROFILES) },
                                    onOpenAnalysis = { navigateWithAdCheck(Routes.METAL_ANALYSIS) },
                                    onOpenMeteorites = { navigateWithAdCheck(Routes.METEORITE_GUIDE) },
                                    onOpenCalibration = { navigateWithAdCheck(Routes.CALIBRATION) },
                                    onOpenHistory = { navigateWithAdCheck(Routes.HISTORY) },
                                    onOpenSettings = { navigateWithAdCheck(Routes.SETTINGS) },
                                    onOpenAuth = { navigateWithAdCheck(Routes.AUTH) },
                                    onOpenAbout = { navigateWithAdCheck(Routes.ABOUT) },
                                    onOpenPrivacy = { navigateWithAdCheck(Routes.PRIVACY) }
                                )
                            }

                            composable(Routes.PHONE_DETECTION) {
                                val phoneCal = calibrations[SignalSourceType.PHONE_MAGNETOMETER]
                                    ?: CalibrationState(SignalSourceType.PHONE_MAGNETOMETER, baseline = 45f)
                                PhoneDetectionScreen(
                                    magnetometerAvailable = magnetometerAvailable,
                                    isDetecting = isDetecting && activeSource == SignalSourceType.PHONE_MAGNETOMETER,
                                    isCalibrating = isCalibrating,
                                    processedSignal = processedSignal,
                                    waveformHistory = waveformHistory,
                                    calibration = phoneCal,
                                    onStart = { viewModel.startPhoneDetection() },
                                    onStop = { viewModel.stopDetectionAndSave() },
                                    onCalibrate = { viewModel.calibrateSource(SignalSourceType.PHONE_MAGNETOMETER) },
                                    onSensitivityChange = { viewModel.setSensitivity(SignalSourceType.PHONE_MAGNETOMETER, it) },
                                    onSwitchToExternal = { navigateWithAdCheck(Routes.EXTERNAL_DETECTION) },
                                    onOpenAnalysis = { navigateWithAdCheck(Routes.METAL_ANALYSIS) }
                                )
                            }

                            composable(Routes.EXTERNAL_DETECTION) {
                                val audioCal = calibrations[SignalSourceType.AUDIO_INPUT]
                                    ?: CalibrationState(SignalSourceType.AUDIO_INPUT)
                                ExternalDeviceDetectionScreen(
                                    isDetecting = isDetecting && activeSource != SignalSourceType.PHONE_MAGNETOMETER,
                                    activeSource = activeSource,
                                    selectedProfile = selectedProfile,
                                    processedSignal = processedSignal,
                                    waveformHistory = waveformHistory,
                                    calibration = audioCal,
                                    audioDiagnostic = "$audioNote\n$btNote\n$usbNote",
                                    onStartAudio = { viewModel.startAudioDetection() },
                                    onStop = { viewModel.stopDetectionAndSave() },
                                    onCalibrate = { viewModel.calibrateSource(SignalSourceType.AUDIO_INPUT) },
                                    onSensitivityChange = { viewModel.setSensitivity(SignalSourceType.AUDIO_INPUT, it) },
                                    onOpenConnections = { navigateWithAdCheck(Routes.DEVICE_CONNECTION) },
                                    onOpenProfiles = { navigateWithAdCheck(Routes.DEVICE_PROFILES) },
                                    onOpenAnalysis = { navigateWithAdCheck(Routes.METAL_ANALYSIS) }
                                )
                            }

                            composable(Routes.DEVICE_CONNECTION) {
                                DeviceConnectionScreen(
                                    audioDevices = audioDevices,
                                    usbDevices = usbDevices,
                                    btDevices = btDevices,
                                    audioStatus = audioStatus,
                                    usbStatus = usbStatus,
                                    btStatus = btStatus,
                                    audioNote = audioNote,
                                    usbNote = usbNote,
                                    btNote = btNote,
                                    diagnostics = diagnostics,
                                    onRefreshDiscovery = { viewModel.refreshExternalHardware() },
                                    onStartBluetoothScan = { viewModel.startBluetoothScan() },
                                    onConnectUsb = { viewModel.connectUsbDevice(it) },
                                    onConnectBluetooth = {
                                        viewModel.startBluetoothDetection(it)
                                        navController.navigate(Routes.EXTERNAL_DETECTION)
                                    },
                                    onReconnectBluetooth = { viewModel.attemptBluetoothReconnect() },
                                    onDisconnectAll = { viewModel.disconnectExternalDevices() }
                                )
                            }

                            composable(Routes.DEVICE_PROFILES) {
                                DeviceProfilesScreen(
                                    profiles = deviceProfiles,
                                    selectedProfile = selectedProfile,
                                    onSelectProfile = {
                                        viewModel.selectProfile(it)
                                        navController.popBackStack()
                                    },
                                    onAddCustomProfile = { mfg, mdl, method, notes, freq, tid ->
                                        viewModel.addCustomProfile(mfg, mdl, method, notes, freq, tid)
                                    },
                                    onDeleteCustomProfile = { viewModel.deleteCustomProfile(it) }
                                )
                            }

                            composable(Routes.METAL_ANALYSIS) {
                                MetalAnalysisScreen(
                                    processedSignal = processedSignal,
                                    activeSource = activeSource,
                                    extendedSpectrumUnlocked = preferences.extendedSpectrumUnlocked
                                )
                            }

                            composable(Routes.METEORITE_GUIDE) {
                                MeteoriteGuideScreen(
                                    notes = meteoriteNotes,
                                    onSaveNote = { type, title, note, uri ->
                                        viewModel.saveMeteoriteNote(type, title, note, uri)
                                    },
                                    onDeleteNote = { viewModel.deleteMeteoriteNote(it) }
                                )
                            }

                            composable(Routes.HISTORY) {
                                HistoryScreen(
                                    history = historyList,
                                    canRequestAds = canRequestAds,
                                    onDeleteItem = { viewModel.deleteHistoryItem(it) },
                                    onClearAll = { viewModel.clearHistory() }
                                )
                            }

                            composable(Routes.CALIBRATION) {
                                CalibrationScreen(
                                    calibrations = calibrations,
                                    isCalibrating = isCalibrating,
                                    onCalibrateSource = { viewModel.calibrateSource(it) },
                                    onSensitivityChange = { src, v -> viewModel.setSensitivity(src, v) }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    privacyOptionsRequired = privacyOptionsRequired,
                                    onSoundToggle = { viewModel.setSoundEnabled(it) },
                                    onVibrationToggle = { viewModel.setVibrationEnabled(it) },
                                    onVolumeChange = { viewModel.setAlertVolume(it) },
                                    onPatternChange = { viewModel.setAlertPattern(it) },
                                    onPreviewPattern = { viewModel.previewAlertPattern(it) },
                                    onLanguageChange = { viewModel.setLanguage(it) },
                                    onOpenPrivacyOptions = {
                                        if (activity != null) adMobManager.showPrivacyOptionsForm(activity)
                                    },
                                    onWatchRewardedAd = {
                                        if (activity != null) {
                                            adMobManager.showRewarded(
                                                activity = activity,
                                                onRewardEarned = { viewModel.unlockExtendedSpectrum() },
                                                onUnavailable = { viewModel.unlockExtendedSpectrum() }
                                            )
                                        }
                                    },
                                    onOpenAuth = { navigateWithAdCheck(Routes.AUTH) },
                                    onOpenAbout = { navigateWithAdCheck(Routes.ABOUT) },
                                    onOpenPrivacyPolicy = { navigateWithAdCheck(Routes.PRIVACY) }
                                )
                            }

                            composable(Routes.AUTH) {
                                AuthScreen(
                                    activeUsername = preferences.activeUsername,
                                    authMessageKey = authMessageKey,
                                    onLogin = { u, p -> viewModel.loginLocalUser(u, p) },
                                    onRegister = { u, p -> viewModel.registerLocalUser(u, p) },
                                    onLogout = { viewModel.logoutLocalUser() }
                                )
                            }

                            composable(Routes.ABOUT) { AboutScreen() }
                            composable(Routes.PRIVACY) { PrivacyPolicyScreen() }
                        }
                    }
                }
            }
        }
    }
}
