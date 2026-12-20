package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.domain.diagnostics.CrashReportManager
import com.example.notification.NotificationHelper
import com.example.ui.awareness.AwarenessScreen
import com.example.ui.awareness.AwarenessViewModel
import com.example.ui.datahub.AllDataHubSheet
import com.example.ui.detail.HabitDetailScreen
import com.example.ui.detail.HabitDetailViewModel
import com.example.ui.insights.InsightsScreen
import com.example.ui.insights.InsightsViewModel
import com.example.ui.motivation.MeScreen
import com.example.ui.motivation.WeeklySummaryScreen
import com.example.ui.navigation.DeepLinkPayload
import com.example.ui.navigation.NavRoutes
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.onboarding.OnboardingViewModel
import com.example.ui.plan.PlanNotesScreen
import com.example.ui.plan.PlanNotesTab
import com.example.ui.plan.PlanNotesViewModel
import com.example.ui.search.GlobalSearchSheet
import com.example.ui.security.AppLockTimeoutPolicy
import com.example.ui.security.AppLoginScreen
import com.example.ui.security.BiometricAuthHelper
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsSectionTab
import com.example.ui.settings.SettingsViewModel
import com.example.ui.showcase.LevelShowcaseScreen
import com.example.ui.theme.KimlikIzTheme
import com.example.ui.today.TodayScreen
import com.example.ui.today.TodayViewModel
import com.example.ui.wizard.HabitWizardScreen
import com.example.ui.wizard.HabitWizardViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class PendingIncomingImport(
    val uri: android.net.Uri?,
    val rawText: String?,
    val displayName: String,
    val nonce: Long = System.nanoTime()
)

class MainActivity : FragmentActivity() {

    private val _deepLinkFlow = MutableStateFlow<DeepLinkPayload?>(null)
    private val _pendingIncomingImportFlow = MutableStateFlow<PendingIncomingImport?>(null)
    private var lastBackgroundedAtMillis: Long = 0L

    override fun onStart() {
        super.onStart()
        val container = (application as KimlikIzApplication).container
        lifecycleScope.launch {
            val prefs = container.preferencesStore.preferencesFlow.first()
            val suppress = AppLockTimeoutPolicy.consumeExternalFlowSuppression()
            val shouldLock = AppLockTimeoutPolicy.shouldLockOnResume(
                lockEnabled = prefs.loginEnabled,
                lastBackgroundedAtMillis = lastBackgroundedAtMillis,
                nowMillis = System.currentTimeMillis(),
                suppressNextLockCheck = suppress
            )
            lastBackgroundedAtMillis = 0L
            if (shouldLock) {
                container.preferencesStore.setLoggedIn(false)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundedAtMillis = System.currentTimeMillis()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIncomingIntent(intent)

        val container = (application as KimlikIzApplication).container

        setContent {
            val prefs by container.preferencesStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val pendingDeepLink by _deepLinkFlow.asStateFlow().collectAsStateWithLifecycle()
            val pendingIncomingImport by _pendingIncomingImportFlow.asStateFlow().collectAsStateWithLifecycle()

            // Ekran goruntusu engelleme (FLAG_SECURE) canli guncellenir
            LaunchedEffect(prefs?.screenPrivacyEnabled) {
                if (prefs?.screenPrivacyEnabled == true) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val resolvedPrefs = prefs ?: UserPreferences()
            val needsLogin = resolvedPrefs.loginEnabled && !resolvedPrefs.isLoggedIn
            val scope = rememberCoroutineScope()

            KimlikIzTheme(
                themePreference = resolvedPrefs.themePreference,
                colorPalette = if (resolvedPrefs.advancedFeaturesEnabled) resolvedPrefs.colorPalette else AppColorPalette.GLOBAL_SLATE,
                dynamicColor = resolvedPrefs.advancedFeaturesEnabled && resolvedPrefs.dynamicColorEnabled
            ) {
                if (prefs != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (needsLogin) {
                            LaunchedEffect(Unit) {
                                CrashReportManager.currentScreen = "Kilit"
                            }
                            val biometricAvailable = remember {
                                BiometricAuthHelper.canAuthenticate(this@MainActivity)
                            }
                            var biometricError by remember { mutableStateOf<String?>(null) }
                            val completeLogin: () -> Unit = {
                                scope.launch {
                                    container.preferencesStore.setLoggedIn(true)
                                    if (!resolvedPrefs.onboardingCompleted) {
                                        container.preferencesStore.setOnboardingCompleted(true)
                                    }
                                }
                            }
                            AppLoginScreen(
                                savedUsername = resolvedPrefs.loginUsername,
                                savedPasswordHash = resolvedPrefs.loginPasswordHash,
                                lockPinHash = resolvedPrefs.lockPinHash,
                                isLegacyPasswordLock = resolvedPrefs.isLegacyPasswordLock,
                                onLoginSuccess = completeLogin,
                                onCreateAccountAndLogin = { user, pass ->
                                    scope.launch {
                                        container.preferencesStore.setupLoginAccount(user, pass)
                                        container.preferencesStore.setOnboardingCompleted(true)
                                    }
                                },
                                biometricUnlockEnabled = resolvedPrefs.biometricUnlockEnabled,
                                biometricAvailable = biometricAvailable,
                                biometricErrorMessage = biometricError,
                                onRequestBiometricUnlock = {
                                    biometricError = null
                                    BiometricAuthHelper.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = completeLogin,
                                        onError = { msg -> biometricError = msg }
                                    )
                                }
                            )
                        } else {
                            KimlikIzRootApp(
                                container = container,
                                onboardingCompleted = true,
                                pendingDeepLink = pendingDeepLink,
                                onConsumeDeepLink = { _deepLinkFlow.value = null },
                                pendingIncomingImport = pendingIncomingImport,
                                onConsumeIncomingImport = { _pendingIncomingImportFlow.value = null }
                            )
                        }
                    }
                } else {
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = androidx.compose.material3.MaterialTheme.colorScheme.background
                    ) {}
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIncomingIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun parseIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val dest = intent.getStringExtra(NotificationHelper.EXTRA_DEEP_LINK_DEST)
        if (dest != null) {
            val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L).takeIf { it > 0L }
            _deepLinkFlow.value = DeepLinkPayload(destination = dest, habitId = habitId)
            return
        }
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.data?.let { uri ->
                    _pendingIncomingImportFlow.value = PendingIncomingImport(
                        uri = uri,
                        rawText = null,
                        displayName = resolveDisplayName(uri)
                    )
                }
            }
            Intent.ACTION_SEND -> {
                val streamUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                } ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                if (streamUri != null) {
                    _pendingIncomingImportFlow.value = PendingIncomingImport(
                        uri = streamUri,
                        rawText = null,
                        displayName = resolveDisplayName(streamUri)
                    )
                } else {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        _pendingIncomingImportFlow.value = PendingIncomingImport(
                            uri = null,
                            rawText = sharedText,
                            displayName = "Paylaşılan veri metni"
                        )
                    }
                }
            }
        }
    }

    private fun resolveDisplayName(uri: android.net.Uri): String {
        val queried = runCatching {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
        if (!queried.isNullOrBlank()) return queried
        val segment = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
        return segment?.takeIf { it.isNotBlank() } ?: "Paylaşılan dosya"
    }
}

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun KimlikIzRootApp(
    container: AppContainer,
    onboardingCompleted: Boolean,
    pendingDeepLink: DeepLinkPayload?,
    onConsumeDeepLink: () -> Unit,
    pendingIncomingImport: PendingIncomingImport?,
    onConsumeIncomingImport: () -> Unit
) {
    val navController = rememberNavController()
    val startDestination = remember(onboardingCompleted) {
        if (onboardingCompleted) NavRoutes.TODAY else NavRoutes.ONBOARDING
    }

    val context = LocalContext.current
    var awarenessPrelinkHabitId by remember { mutableStateOf<Long?>(null) }
    var awarenessUrgeContext by remember { mutableStateOf(false) }
    var showAllDataHub by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var openRoutineNonce by remember { mutableStateOf(0) }

    val todayViewModel: TodayViewModel = viewModel(
        factory = TodayViewModel.Factory(
            habitRepository = container.habitRepository,
            preferencesStore = container.preferencesStore,
            awarenessRepository = container.awarenessRepository,
            planAndInsightsRepository = container.planAndInsightsRepository,
            onSeedSampleData = { container.loadSampleData(onlyIfEmpty = false) }
        )
    )
    val awarenessViewModel: AwarenessViewModel = viewModel(
        factory = AwarenessViewModel.Factory(
            awarenessRepository = container.awarenessRepository,
            habitRepository = container.habitRepository,
            reminderRepository = container.reminderRepository,
            reminderScheduler = container.reminderScheduler
        )
    )
    val planNotesViewModel: PlanNotesViewModel = viewModel(
        factory = PlanNotesViewModel.Factory(
            repository = container.planAndInsightsRepository,
            awarenessRepository = container.awarenessRepository
        )
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(container = container)
    )

    val settingsPrefs by settingsViewModel.preferences.collectAsStateWithLifecycle()
    val allHabitLogs by settingsViewModel.allHabitLogs.collectAsStateWithLifecycle()
    val allPersonalNotes by settingsViewModel.allPersonalNotes.collectAsStateWithLifecycle()
    val allReflections by settingsViewModel.allReflections.collectAsStateWithLifecycle()
    val allAwarenessEntries by settingsViewModel.allAwarenessEntries.collectAsStateWithLifecycle()

    // Bildirim Deep Link akisi: Farkindalik -> 3 Soru ekrani, Aliskanlik -> Bugun + vurgulu kart
    LaunchedEffect(pendingDeepLink?.nonce, onboardingCompleted) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        if (!onboardingCompleted) return@LaunchedEffect
        when (link.destination) {
            NotificationHelper.DEST_AWARENESS -> {
                awarenessPrelinkHabitId = link.habitId
                awarenessUrgeContext = link.isUrge
                navController.navigate(NavRoutes.AWARENESS) {
                    launchSingleTop = true
                }
            }
            NotificationHelper.DEST_TODAY -> {
                todayViewModel.highlightHabitFromDeepLink(link.habitId)
                navController.navigate(NavRoutes.TODAY) {
                    launchSingleTop = true
                }
            }
            NotificationHelper.DEST_PROTOCOL -> {
                planNotesViewModel.selectTab(PlanNotesTab.DAILY_PLAN)
                navController.navigate(NavRoutes.PLAN_NOTES) {
                    launchSingleTop = true
                }
            }
            NotificationHelper.DEST_WEEKLY_SUMMARY -> {
                navController.navigate(NavRoutes.WEEKLY_SUMMARY) {
                    launchSingleTop = true
                }
            }
            NotificationHelper.DEST_URGE_BREATH -> {
                navController.navigate(NavRoutes.TODAY) {
                    launchSingleTop = true
                }
                todayViewModel.openGeneralUrgeDelay()
            }
            NotificationHelper.DEST_ROUTINE -> {
                navController.navigate(NavRoutes.TODAY) {
                    launchSingleTop = true
                }
                openRoutineNonce += 1
            }
        }
        onConsumeDeepLink()
    }

    val rootSnackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val settingsStatusMsg by settingsViewModel.statusMessage.collectAsStateWithLifecycle()

    val tabs = remember {
        listOf(
            TopLevelTab(NavRoutes.TODAY, R.string.nav_today, Icons.Rounded.WbSunny, Icons.Outlined.WbSunny, "nav_today"),
            TopLevelTab(NavRoutes.PLAN_NOTES, R.string.nav_plan_notes, Icons.Rounded.EventNote, Icons.Outlined.EventNote, "nav_plan_notes"),
            TopLevelTab(NavRoutes.ME, R.string.nav_me, Icons.Rounded.Person, Icons.Outlined.Person, "nav_me")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Cokme raporunda son aktif ekran adini kaydet
    LaunchedEffect(currentRoute) {
        CrashReportManager.currentScreen = currentRoute ?: "Başlangıç"
    }

    // Bir onceki oturumda cokme raporu olusturulduysa acilista kullaniciya bildir
    LaunchedEffect(Unit) {
        if (CrashReportManager.hasCrashReport(context)) {
            rootSnackbarHostState.showSnackbar(CrashReportManager.STARTUP_SNACKBAR_MESSAGE)
        }
    }

    // Ayarlar disindaki bir ekrandayken disaridan paylasilan dosya ice aktarilirsa sonucu aninda snackbar ile goster
    LaunchedEffect(settingsStatusMsg, currentRoute) {
        val msg = settingsStatusMsg ?: return@LaunchedEffect
        if (currentRoute?.startsWith(NavRoutes.SETTINGS) != true) {
            rootSnackbarHostState.showSnackbar(msg)
            settingsViewModel.consumeStatusMessage()
        }
    }

    val showTopLevelNav = currentRoute in listOf(
        NavRoutes.TODAY,
        NavRoutes.PLAN_NOTES,
        NavRoutes.ME
    )

    // Ana ekranda kazara tek geri basisiyla uygulamadan cikmayi onle
    val rootScope = rememberCoroutineScope()
    var lastBackPressedAtMs by remember { mutableLongStateOf(0L) }
    BackHandler(
        enabled = currentRoute == NavRoutes.TODAY &&
            !showAllDataHub &&
            !showGlobalSearch &&
            pendingIncomingImport == null
    ) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressedAtMs <= 2_000L) {
            (context as? android.app.Activity)?.finish()
        } else {
            lastBackPressedAtMs = now
            rootScope.launch {
                rootSnackbarHostState.currentSnackbarData?.dismiss()
                rootSnackbarHostState.showSnackbar("Çıkmak için tekrar geri basın")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp && showTopLevelNav

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { androidx.compose.material3.SnackbarHost(rootSnackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == NavRoutes.AWARENESS) {
                                        awarenessPrelinkHabitId = null
                                        awarenessUrgeContext = false
                                    }
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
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
                if (useNavigationRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoutes.ONBOARDING) {
                        val onboardingVm: OnboardingViewModel = viewModel(
                            factory = OnboardingViewModel.Factory(
                                habitRepository = container.habitRepository,
                                awarenessRepository = container.awarenessRepository,
                                reminderRepository = container.reminderRepository,
                                preferencesStore = container.preferencesStore
                            )
                        )
                        OnboardingScreen(
                            viewModel = onboardingVm,
                            onCompleted = {
                                navController.navigate(NavRoutes.TODAY) {
                                    popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(NavRoutes.TODAY) {
                        TodayScreen(
                            viewModel = todayViewModel,
                            onOpenHabitWizard = { navController.navigate(NavRoutes.HABIT_WIZARD) },
                            onOpenHabitDetail = { habitId ->
                                navController.navigate(NavRoutes.habitDetail(habitId))
                            },
                            onOpenQuickAwareness = { habitId, isUrge ->
                                awarenessPrelinkHabitId = habitId
                                awarenessUrgeContext = isUrge
                                navController.navigate(NavRoutes.AWARENESS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenWeeklySummary = {
                                navController.navigate(NavRoutes.WEEKLY_SUMMARY) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenGlobalSearch = { showGlobalSearch = true },
                            onOpenInsights = {
                                navController.navigate(NavRoutes.INSIGHTS) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToMe = {
                                navController.navigate(NavRoutes.ME) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenLevelShowcase = {
                                navController.navigate(NavRoutes.LEVEL_SHOWCASE) {
                                    launchSingleTop = true
                                }
                            },
                            externalOpenRoutineTrigger = openRoutineNonce
                        )
                    }

                    composable(NavRoutes.PLAN_NOTES) {
                        PlanNotesScreen(
                            viewModel = planNotesViewModel,
                            advancedFeaturesEnabled = settingsPrefs.advancedFeaturesEnabled,
                            onOpenAwareness = {
                                awarenessPrelinkHabitId = null
                                awarenessUrgeContext = false
                                navController.navigate(NavRoutes.AWARENESS) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(NavRoutes.APPEARANCE) {
                        com.example.ui.settings.AppearanceScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(NavRoutes.ME) {
                        MeScreen(
                            todayViewModel = todayViewModel,
                            onOpenAppearance = {
                                navController.navigate(NavRoutes.APPEARANCE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenSettings = {
                                navController.navigate(NavRoutes.SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenSettingsTab = { tab ->
                                navController.navigate(NavRoutes.settings(tab.name)) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenWeeklySummary = {
                                navController.navigate(NavRoutes.WEEKLY_SUMMARY) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenInsights = {
                                navController.navigate(NavRoutes.INSIGHTS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenAllDataHub = { showAllDataHub = true },
                            onOpenProfile = {
                                navController.navigate(NavRoutes.PROFILE) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(NavRoutes.PROFILE) {
                        MeScreen(
                            todayViewModel = todayViewModel,
                            profileMode = true,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenSettings = {
                                navController.navigate(NavRoutes.SETTINGS) { launchSingleTop = true }
                            },
                            onOpenWeeklySummary = {
                                navController.navigate(NavRoutes.WEEKLY_SUMMARY) { launchSingleTop = true }
                            },
                            onOpenInsights = {
                                navController.navigate(NavRoutes.INSIGHTS) { launchSingleTop = true }
                            },
                            onOpenAllDataHub = { showAllDataHub = true }
                        )
                    }

                    composable(NavRoutes.INSIGHTS) {
                        val insightsVm: InsightsViewModel = viewModel(
                            factory = InsightsViewModel.Factory(
                                repository = container.planAndInsightsRepository
                            )
                        )
                        InsightsScreen(
                            viewModel = insightsVm,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenHabitDetail = { habitId ->
                                navController.navigate(NavRoutes.habitDetail(habitId))
                            },
                            advancedFeaturesEnabled = settingsPrefs.advancedFeaturesEnabled
                        )
                    }

                    composable(
                        route = NavRoutes.HABIT_DETAIL,
                        arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                    ) { entry ->
                        val habitId = entry.arguments?.getLong("habitId") ?: -1L
                        val detailVm: HabitDetailViewModel = viewModel(
                            key = "habit_detail_$habitId",
                            factory = HabitDetailViewModel.Factory(
                                habitId = habitId,
                                habitRepository = container.habitRepository,
                                awarenessRepository = container.awarenessRepository,
                                planAndInsightsRepository = container.planAndInsightsRepository
                            )
                        )
                        HabitDetailScreen(
                            viewModel = detailVm,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenAwarenessForHabit = { hId, isUrge ->
                                awarenessPrelinkHabitId = hId
                                awarenessUrgeContext = isUrge
                                navController.navigate(NavRoutes.AWARENESS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenInsights = {
                                navController.navigate(NavRoutes.INSIGHTS) {
                                    launchSingleTop = true
                                }
                            },
                            personalManifesto = settingsPrefs.personalManifesto,
                            onSavePersonalManifesto = settingsViewModel::setPersonalManifesto,
                            advancedFeaturesEnabled = settingsPrefs.advancedFeaturesEnabled
                        )
                    }

                    composable(NavRoutes.HABIT_WIZARD) {
                        val wizardVm: HabitWizardViewModel = viewModel(
                            factory = HabitWizardViewModel.Factory(container.habitRepository)
                        )
                        HabitWizardScreen(
                            viewModel = wizardVm,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(NavRoutes.AWARENESS) {
                        AwarenessScreen(
                            viewModel = awarenessViewModel,
                            prelinkedHabitId = awarenessPrelinkHabitId,
                            isUrgeContext = awarenessUrgeContext,
                            personalManifesto = settingsPrefs.personalManifesto,
                            onSavePersonalManifesto = settingsViewModel::setPersonalManifesto,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = NavRoutes.SETTINGS_WITH_TAB,
                        arguments = listOf(
                            navArgument("tab") {
                                type = NavType.StringType
                                defaultValue = ""
                            }
                        )
                    ) { entry ->
                        val tabArg = entry.arguments?.getString("tab").orEmpty()
                        val initialTab = runCatching {
                            if (tabArg.isNotBlank()) SettingsSectionTab.valueOf(tabArg) else null
                        }.getOrNull()
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onOpenAllDataHub = { showAllDataHub = true },
                            onOpenInsights = {
                                navController.navigate(NavRoutes.INSIGHTS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenWeeklySummary = {
                                navController.navigate(NavRoutes.WEEKLY_SUMMARY) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenLevelShowcase = {
                                navController.navigate(NavRoutes.LEVEL_SHOWCASE) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateBack = { navController.popBackStack() },
                            initialTab = initialTab,
                            onOpenAppearance = {
                                navController.navigate(NavRoutes.APPEARANCE) { launchSingleTop = true }
                            }
                        )
                    }

                    composable(NavRoutes.LEVEL_SHOWCASE) {
                        val isCurrentlyDark = when (settingsPrefs.themePreference) {
                            ThemePreference.DARK -> true
                            ThemePreference.LIGHT -> false
                            ThemePreference.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                        }
                        LevelShowcaseScreen(
                            onNavigateBack = { navController.popBackStack() },
                            initialPalette = settingsPrefs.colorPalette,
                            initialDarkTheme = isCurrentlyDark,
                            initialVisualStyle = settingsPrefs.habitVisualStyle
                        )
                    }

                    composable(NavRoutes.WEEKLY_SUMMARY) {
                        val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()
                        WeeklySummaryScreen(
                            summary = todayState.weeklySummary,
                            evolution = todayState.evolution,
                            smokingSavings = todayState.smokingSavings,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showAllDataHub) {
        AllDataHubSheet(
            habitLogs = allHabitLogs,
            personalNotes = allPersonalNotes,
            reflections = allReflections,
            awarenessEntries = allAwarenessEntries,
            onExportAllExcel = { settingsViewModel.exportAllDataToExcel(context) },
            onDismiss = { showAllDataHub = false }
        )
    }

    if (showGlobalSearch && settingsPrefs.advancedFeaturesEnabled) {
        val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()
        GlobalSearchSheet(
            activeHabits = todayState.allActiveHabits,
            archivedHabits = todayState.archivedHabits,
            personalNotes = allPersonalNotes,
            reflections = allReflections,
            awarenessEntries = allAwarenessEntries,
            onOpenHabitDetail = { habitId ->
                navController.navigate(NavRoutes.habitDetail(habitId)) {
                    launchSingleTop = true
                }
            },
            onOpenNotesTab = {
                planNotesViewModel.selectTab(PlanNotesTab.NOTES)
                navController.navigate(NavRoutes.PLAN_NOTES) {
                    launchSingleTop = true
                }
            },
            onOpenAwarenessTab = {
                navController.navigate(NavRoutes.AWARENESS) {
                    launchSingleTop = true
                }
            },
            onDismiss = { showGlobalSearch = false }
        )
    }

    // Paylas / Birlikte Ac ile gelen dosya icin giris sonrasi onay diyalogu
    pendingIncomingImport?.let { incoming ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onConsumeIncomingImport,
            title = { Text("Veri İçe Aktarılsın mı?") },
            text = {
                Text("${incoming.displayName} içe aktarılsın mı? Mevcut verilerin silinmez, yeni kayıtlar eklenir.")
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        when {
                            incoming.uri != null -> settingsViewModel.importExcelFromUri(incoming.uri)
                            !incoming.rawText.isNullOrBlank() -> settingsViewModel.importRawPastedText(incoming.rawText)
                        }
                        onConsumeIncomingImport()
                    },
                    modifier = Modifier.testTag("incoming_import_confirm_btn")
                ) {
                    Text("Evet, İçe Aktar")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = onConsumeIncomingImport,
                    modifier = Modifier.testTag("incoming_import_cancel_btn")
                ) {
                    Text("Vazgeç")
                }
            }
        )
    }
}
