package com.mehar.jarvis.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mehar.jarvis.browser.BrowserWorkspaceScreen
import com.mehar.jarvis.core.security.InMemoryOwnerSessionManager
import com.mehar.jarvis.core.security.OwnerSessionManager
import com.mehar.jarvis.dashboard.components.AssistantInputBar
import com.mehar.jarvis.dashboard.components.AssistantStatusCard
import com.mehar.jarvis.dashboard.components.BrowserWorkspaceEntry
import com.mehar.jarvis.dashboard.components.DashboardBottomNavigation
import com.mehar.jarvis.dashboard.components.DashboardDrawer
import com.mehar.jarvis.dashboard.components.DashboardNavRail
import com.mehar.jarvis.dashboard.components.DashboardTopBar
import com.mehar.jarvis.dashboard.components.JarvisOrbView
import com.mehar.jarvis.dashboard.components.NotificationPanel
import com.mehar.jarvis.dashboard.components.QuickActionCard
import com.mehar.jarvis.dashboard.components.SystemStatusCard
import com.mehar.jarvis.dashboard.components.VoiceWaveform
import com.mehar.jarvis.dashboard.screens.SecondaryRouteFoundationScreen
import com.mehar.jarvis.dashboard.theme.MeharColors
import com.mehar.jarvis.dashboard.theme.MeharJarvisTheme
import com.mehar.jarvis.dashboard.theme.neonGlassCard
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun JarvisDashboardScreen(
    viewModel: DashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleVoiceInput()
        } else {
            viewModel.notifyMicrophonePermissionDenied()
        }
    }

    LaunchedEffect(uiState.statusNotice) {
        val msg = uiState.statusNotice
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusNotice()
        }
    }

    BackHandler(enabled = uiState.currentRoute != DashboardRoute.DASHBOARD) {
        viewModel.navigateTo(DashboardRoute.DASHBOARD)
    }

    JarvisDashboardContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        ownerSessionManager = viewModel.ownerSessionManager,
        onSelectRoute = viewModel::navigateTo,
        onPromptChange = viewModel::updatePromptText,
        onSendPrompt = viewModel::submitPrompt,
        onMicClick = {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                viewModel.toggleVoiceInput()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onIntegrationStateChanged = viewModel::updateIntegrationState
    )
}

@Composable
fun JarvisDashboardContent(
    uiState: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    ownerSessionManager: OwnerSessionManager,
    onSelectRoute: (DashboardRoute) -> Unit,
    onPromptChange: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onMicClick: () -> Unit,
    onIntegrationStateChanged: (isConfigured: Boolean, isVerified: Boolean) -> Unit = { _, _ -> }
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showNotifications by remember { mutableStateOf(false) }
    var browserFullscreen by remember { mutableStateOf(false) }
    var browserPanelCollapsed by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    // Re-selecting Dashboard restores a minimized side browser; selecting Browser opens the
    // full browser in the center pane. Other routes behave like a normal sidebar selection.
    val navigateToRoute: (DashboardRoute) -> Unit = { route ->
        if (route == DashboardRoute.DASHBOARD) {
            browserPanelCollapsed = false
        }
        onSelectRoute(route)
    }

    BackHandler(enabled = browserFullscreen) {
        browserFullscreen = false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MeharColors.CosmicBg, MeharColors.CosmicBgDeep)
                )
            )
    ) {
        // Layout branch is driven by the physical orientation, never by transient IME height.
        // Opening the keyboard shrinks maxHeight on portrait phones; keying off maxHeight < 480dp
        // used to flip the whole route tree into the landscape branch and discard form state.
        val isTabletWide = maxWidth >= 840.dp
        val isLandscapePhone = !isTabletWide && isLandscape
        val isLandscapeWide = isLandscapePhone && maxWidth >= 600.dp
        val isShort = maxHeight < 520.dp
        val showSideBrowser = !browserPanelCollapsed && uiState.currentRoute != DashboardRoute.BROWSER

        CosmicStarfield(modifier = Modifier.fillMaxSize())

        when {
            isTabletWide -> {
                // 3-Column tablet / wide landscape layout matching dashboard_reference.jpg
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        DashboardTopBar(
                            uiState = uiState,
                            showDrawerButton = false,
                            onOpenDrawer = {},
                            onOpenNotifications = { showNotifications = !showNotifications },
                            onOpenSettings = { navigateToRoute(DashboardRoute.SETTINGS) },
                            onOpenProfile = { navigateToRoute(DashboardRoute.MEMORY) },
                            compact = false,
                            onOpenDiagnostics = { showDiagnostics = true },
                            onOpenAbout = { showAbout = true },
                            onOpenAiBrain = { navigateToRoute(DashboardRoute.INTEGRATIONS) }
                        )
                    }
                ) { innerPadding ->
                    val drawerWidth = (maxWidth * 0.21f).coerceIn(196.dp, 262.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardDrawer(
                            uiState = uiState,
                            onSelectRoute = navigateToRoute,
                            modifier = Modifier
                                .width(drawerWidth)
                                .fillMaxHeight(),
                            compact = isShort,
                            browserPanelActive = showSideBrowser &&
                                uiState.currentRoute == DashboardRoute.DASHBOARD
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            MainRouteArea(
                                uiState = uiState,
                                isCompact = isShort,
                                useWideCoreLayout = true,
                                ownerSessionManager = ownerSessionManager,
                                onSelectRoute = navigateToRoute,
                                onPromptChange = onPromptChange,
                                onSendPrompt = onSendPrompt,
                                onMicClick = onMicClick,
                                onToggleBrowserFullscreen = { browserFullscreen = true },
                                onIntegrationStateChanged = onIntegrationStateChanged
                            )
                        }

                        if (showSideBrowser) {
                            BrowserWorkspaceScreen(
                                modifier = Modifier
                                    .weight(1.05f)
                                    .fillMaxHeight(),
                                isFullscreen = false,
                                onToggleFullscreen = { browserFullscreen = true },
                                onMinimizePanel = { browserPanelCollapsed = true },
                                onClosePanel = { browserPanelCollapsed = true }
                            )
                        }
                    }
                }
            }

            isLandscapePhone -> {
                // Landscape phone: compact labeled sidebar when width allows, icon rail on
                // narrower devices, and a 2-pane AI Core + Browser split when width >= 600dp.
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        DashboardTopBar(
                            uiState = uiState,
                            showDrawerButton = false,
                            onOpenDrawer = {},
                            onOpenNotifications = { showNotifications = !showNotifications },
                            onOpenSettings = { navigateToRoute(DashboardRoute.SETTINGS) },
                            onOpenProfile = { navigateToRoute(DashboardRoute.MEMORY) },
                            compact = false,
                            onOpenDiagnostics = { showDiagnostics = true },
                            onOpenAbout = { showAbout = true },
                            onOpenAiBrain = { navigateToRoute(DashboardRoute.INTEGRATIONS) }
                        )
                    }
                ) { innerPadding ->
                    val useLabeledSidebar = maxWidth >= 600.dp
                    val sidebarWidth = (maxWidth * 0.19f).coerceIn(140.dp, 184.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                    ) {
                        if (useLabeledSidebar) {
                            DashboardDrawer(
                                uiState = uiState,
                                onSelectRoute = navigateToRoute,
                                modifier = Modifier
                                    .padding(start = 8.dp, top = 4.dp, bottom = 6.dp)
                                    .width(sidebarWidth)
                                    .fillMaxHeight(),
                                compact = true,
                                browserPanelActive = showSideBrowser &&
                                    uiState.currentRoute == DashboardRoute.DASHBOARD
                            )
                        } else {
                            DashboardNavRail(
                                currentRoute = uiState.currentRoute,
                                onSelectRoute = navigateToRoute
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(
                                    start = if (useLabeledSidebar) 6.dp else 0.dp,
                                    top = 4.dp,
                                    bottom = 6.dp
                                )
                        ) {
                            MainRouteArea(
                                uiState = uiState,
                                isCompact = true,
                                useWideCoreLayout = true,
                                ownerSessionManager = ownerSessionManager,
                                onSelectRoute = navigateToRoute,
                                onPromptChange = onPromptChange,
                                onSendPrompt = onSendPrompt,
                                onMicClick = onMicClick,
                                onToggleBrowserFullscreen = { browserFullscreen = true },
                                onIntegrationStateChanged = onIntegrationStateChanged
                            )
                        }
                        if (isLandscapeWide && showSideBrowser) {
                            BrowserWorkspaceScreen(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .fillMaxHeight()
                                    .padding(start = 6.dp, top = 4.dp, bottom = 6.dp, end = 8.dp),
                                isFullscreen = false,
                                onToggleFullscreen = { browserFullscreen = true },
                                onMinimizePanel = { browserPanelCollapsed = true },
                                onClosePanel = { browserPanelCollapsed = true }
                            )
                        }
                    }
                }
            }

            else -> {
                // Mobile-first portrait layout (360x640 through 412x915). Regardless of IME
                // visibility this branch stays selected; the drawer, bottom nav and scrollable
                // content remain intact while typing an API key or chat prompt.
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(drawerContainerColor = MeharColors.CosmicBgDeep) {
                            DashboardDrawer(
                                uiState = uiState,
                                onSelectRoute = { route ->
                                    scope.launch { drawerState.close() }
                                    navigateToRoute(route)
                                },
                                modifier = Modifier
                                    .width(292.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                ) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            DashboardTopBar(
                                uiState = uiState,
                                showDrawerButton = true,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenNotifications = { showNotifications = !showNotifications },
                                onOpenSettings = { navigateToRoute(DashboardRoute.SETTINGS) },
                                onOpenProfile = { navigateToRoute(DashboardRoute.MEMORY) },
                                compact = true,
                                onOpenDiagnostics = { showDiagnostics = true },
                                onOpenAbout = { showAbout = true },
                                onOpenAiBrain = { navigateToRoute(DashboardRoute.INTEGRATIONS) }
                            )
                        },
                        bottomBar = {
                            DashboardBottomNavigation(
                                currentRoute = uiState.currentRoute,
                                onSelectRoute = navigateToRoute,
                                onOpenMore = { scope.launch { drawerState.open() } }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .imePadding()
                        ) {
                            MainRouteArea(
                                uiState = uiState,
                                isCompact = true,
                                useWideCoreLayout = false,
                                ownerSessionManager = ownerSessionManager,
                                onSelectRoute = navigateToRoute,
                                onPromptChange = onPromptChange,
                                onSendPrompt = onSendPrompt,
                                onMicClick = onMicClick,
                                onToggleBrowserFullscreen = { browserFullscreen = true },
                                onIntegrationStateChanged = onIntegrationStateChanged
                            )
                        }
                    }
                }
            }
        }

        if (browserFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MeharColors.CosmicBg)
                    .imePadding()
            ) {
                BrowserWorkspaceScreen(
                    modifier = Modifier.fillMaxSize(),
                    isFullscreen = true,
                    onToggleFullscreen = { browserFullscreen = false },
                    onMinimizePanel = { browserFullscreen = false },
                    onClosePanel = { browserFullscreen = false }
                )
            }
        }

        if (showNotifications) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                NotificationPanel(
                    notifications = uiState.notifications,
                    onClose = { showNotifications = false }
                )
            }
        }

        if (showDiagnostics) {
            SystemDiagnosticsDialog(
                uiState = uiState,
                onDismiss = { showDiagnostics = false },
                onOpenIntegrations = {
                    showDiagnostics = false
                    navigateToRoute(DashboardRoute.INTEGRATIONS)
                }
            )
        }

        if (showAbout) {
            AboutDialog(
                uiState = uiState,
                onDismiss = { showAbout = false }
            )
        }
    }
}

@Composable
private fun MainRouteArea(
    uiState: DashboardUiState,
    isCompact: Boolean,
    useWideCoreLayout: Boolean,
    ownerSessionManager: OwnerSessionManager,
    onSelectRoute: (DashboardRoute) -> Unit,
    onPromptChange: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onMicClick: () -> Unit,
    onToggleBrowserFullscreen: () -> Unit,
    onIntegrationStateChanged: (isConfigured: Boolean, isVerified: Boolean) -> Unit
) {
    when (uiState.currentRoute) {
        DashboardRoute.DASHBOARD -> {
            if (useWideCoreLayout) {
                DashboardAiCoreCard(
                    uiState = uiState,
                    compact = isCompact,
                    onPromptChange = onPromptChange,
                    onSendPrompt = onSendPrompt,
                    onMicClick = onMicClick,
                    onOpenChatHistory = { onSelectRoute(DashboardRoute.MEMORY) },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                DashboardMobileOverview(
                    uiState = uiState,
                    onSelectRoute = onSelectRoute,
                    onPromptChange = onPromptChange,
                    onSendPrompt = onSendPrompt,
                    onMicClick = onMicClick,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        DashboardRoute.BROWSER -> {
            BrowserWorkspaceScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                showHeaderControls = true,
                isFullscreen = false,
                onToggleFullscreen = onToggleBrowserFullscreen,
                onClosePanel = { onSelectRoute(DashboardRoute.DASHBOARD) },
                onMinimizePanel = { onSelectRoute(DashboardRoute.DASHBOARD) }
            )
        }

        else -> {
            SecondaryRouteFoundationScreen(
                route = uiState.currentRoute,
                uiState = uiState,
                ownerSessionManager = ownerSessionManager,
                modifier = Modifier.fillMaxSize(),
                onIntegrationStateChanged = onIntegrationStateChanged
            )
        }
    }
}

/**
 * Reference center panel for tablet and landscape layouts: greeting, large interactive 3D orb
 * that fills the available height, waveform + mic toggle, optional reply and prompt bar.
 */
@Composable
private fun DashboardAiCoreCard(
    uiState: DashboardUiState,
    compact: Boolean,
    onPromptChange: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onMicClick: () -> Unit,
    onOpenChatHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    Column(
        modifier = modifier
            .neonGlassCard(20.dp)
            .padding(
                horizontal = if (compact) 10.dp else 16.dp,
                vertical = if (compact) 8.dp else 12.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (imeVisible) Arrangement.Bottom else Arrangement.Top
    ) {
        // While the keyboard is open on a short landscape screen, hide the greeting, orb and
        // waveform so the reply and input bar always stay visible. The input bar keeps its call
        // site, so typing focus and the on-screen keyboard are never dropped.
        if (!imeVisible) {
            Text(
                text = stringResource(R.string.hero_greeting),
                color = MeharColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 19.sp else 26.sp,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Text(
                text = stringResource(R.string.hero_subtitle),
                color = MeharColors.TextMuted,
                fontSize = if (compact) 11.sp else 13.sp,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = if (compact) 2.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                JarvisOrbView(
                    orbState = uiState.orbState,
                    audioLevel = uiState.audioLevel,
                    onOrbClick = onMicClick,
                    modifier = Modifier.fillMaxSize()
                )
            }

            VoiceWaveform(
                orbState = uiState.orbState,
                audioLevel = uiState.audioLevel,
                onMicClick = onMicClick,
                compact = compact,
                modifier = Modifier.fillMaxWidth()
            )
        }

        ReplyAndThinking(
            uiState = uiState,
            compact = compact,
            modifier = Modifier.padding(top = if (compact) 2.dp else 6.dp)
        )

        AssistantInputBar(
            value = uiState.promptText,
            onValueChange = onPromptChange,
            onOpenChatHistory = onOpenChatHistory,
            onSend = onSendPrompt,
            modifier = Modifier.padding(top = if (compact) 4.dp else 8.dp)
        )
    }
}

/**
 * Portrait mobile dashboard: same real AI core controls plus the quick action grid, browser
 * entry and live telemetry cards in a single IME-safe vertical scroll.
 */
@Composable
private fun DashboardMobileOverview(
    uiState: DashboardUiState,
    onSelectRoute: (DashboardRoute) -> Unit,
    onPromptChange: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.hero_greeting),
            color = MeharColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.hero_subtitle),
            color = MeharColors.TextMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
        ) {
            JarvisOrbView(
                orbState = uiState.orbState,
                audioLevel = uiState.audioLevel,
                onOrbClick = onMicClick,
                modifier = Modifier.fillMaxSize()
            )
        }

        VoiceWaveform(
            orbState = uiState.orbState,
            audioLevel = uiState.audioLevel,
            onMicClick = onMicClick,
            modifier = Modifier.fillMaxWidth()
        )

        AssistantInputBar(
            value = uiState.promptText,
            onValueChange = onPromptChange,
            onOpenChatHistory = { onSelectRoute(DashboardRoute.MEMORY) },
            onSend = onSendPrompt
        )

        ReplyAndThinking(uiState = uiState)

        AssistantStatusCard(
            orbState = uiState.orbState,
            isApiConfigured = uiState.isApiConfigured,
            isVoiceAttached = uiState.isVoiceEngineAttached
        )

        BrowserWorkspaceEntry(
            onOpenBrowser = { onSelectRoute(DashboardRoute.BROWSER) }
        )

        // Quick Action Grid (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionCard(
                title = "Voice Core",
                subtitle = "TTS + STT",
                icon = Icons.Default.Mic,
                onClick = { onSelectRoute(DashboardRoute.VOICE_ASSISTANT) },
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                title = "Live Vision",
                subtitle = "Partial",
                icon = Icons.Default.Visibility,
                onClick = { onSelectRoute(DashboardRoute.LIVE_WORKSPACE) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionCard(
                title = "Agents",
                subtitle = "Backend",
                icon = Icons.Default.Build,
                onClick = { onSelectRoute(DashboardRoute.TOOLS_AND_AGENTS) },
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                title = "Owner Memory",
                subtitle = if (uiState.isOwnerAuthenticated) "Unlocked" else "Locked",
                icon = Icons.Default.Memory,
                onClick = { onSelectRoute(DashboardRoute.MEMORY) },
                modifier = Modifier.weight(1f)
            )
        }

        SystemStatusCard(uiState = uiState)
    }
}

@Composable
private fun ReplyAndThinking(
    uiState: DashboardUiState,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (uiState.isGeneratingReply) {
        Text(
            text = stringResource(R.string.assistant_thinking),
            color = MeharColors.NeonCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier.padding(vertical = 4.dp)
        )
    }
    if (uiState.assistantReply.isNotBlank()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = if (compact) 64.dp else 120.dp)
                .neonGlassCard(14.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.brand_title),
                color = MeharColors.NeonCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Text(
                text = uiState.assistantReply,
                color = MeharColors.TextPrimary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun CosmicStarfield(modifier: Modifier = Modifier) {
    val stars = remember {
        val random = Random(9042)
        List(170) {
            val pick = random.nextInt(12)
            StarSpec(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radius = 0.6f + random.nextFloat() * 1.5f,
                alpha = 0.14f + random.nextFloat() * 0.4f,
                tint = when (pick) {
                    0 -> MeharColors.NeonCyan
                    1 -> Color(0xFFC4B5FD)
                    2 -> MeharColors.NeonMagenta
                    else -> Color.White
                }
            )
        }
    }
    Canvas(modifier = modifier) {
        stars.forEach { star ->
            drawCircle(
                color = star.tint.copy(alpha = star.alpha),
                radius = star.radius,
                center = Offset(star.x * size.width, star.y * size.height)
            )
        }
    }
}

private data class StarSpec(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val tint: Color
)

@Composable
private fun SystemDiagnosticsDialog(
    uiState: DashboardUiState,
    onDismiss: () -> Unit,
    onOpenIntegrations: () -> Unit
) {
    val online = uiState.isNetworkOnline
    val geminiValue = when {
        !uiState.isApiConfigured -> stringResource(R.string.diagnostics_not_configured)
        uiState.isGeminiVerified -> stringResource(R.string.diagnostics_connected_verified)
        else -> stringResource(R.string.diagnostics_key_saved_unverified)
    }
    val geminiColor = when {
        !uiState.isApiConfigured -> MeharColors.AmberWarn
        uiState.isGeminiVerified -> MeharColors.EmeraldOnline
        else -> MeharColors.AmberWarn
    }
    val brainValue = when {
        !uiState.isApiConfigured -> stringResource(R.string.status_brain_unconfigured)
        uiState.isGeminiVerified -> stringResource(R.string.status_brain_hybrid)
        else -> stringResource(R.string.status_brain_key_saved)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MeharColors.CosmicCard,
        title = {
            Text(
                text = stringResource(R.string.diagnostics_title),
                color = MeharColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_system),
                    value = if (online) {
                        stringResource(R.string.status_system_online)
                    } else {
                        stringResource(R.string.status_system_standby)
                    },
                    valueColor = if (online) MeharColors.EmeraldOnline else MeharColors.AmberWarn
                )
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_gemini),
                    value = geminiValue,
                    valueColor = geminiColor
                )
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_brain),
                    value = brainValue,
                    valueColor = if (uiState.isApiConfigured) MeharColors.NeonCyan else MeharColors.AmberWarn
                )
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_ram),
                    value = "${uiState.ramUsagePercent.coerceIn(0, 100)}%"
                )
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_network),
                    value = uiState.networkLabel,
                    valueColor = if (online) MeharColors.EmeraldOnline else MeharColors.CrimsonError
                )
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_voice),
                    value = if (uiState.isVoiceEngineAttached) {
                        stringResource(R.string.diagnostics_value_attached)
                    } else {
                        stringResource(R.string.diagnostics_value_initializing)
                    },
                    valueColor = if (uiState.isVoiceEngineAttached) MeharColors.EmeraldOnline else MeharColors.AmberWarn
                )
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_owner),
                    value = if (uiState.isOwnerAuthenticated) {
                        stringResource(R.string.diagnostics_value_unlocked)
                    } else {
                        stringResource(R.string.diagnostics_value_locked)
                    },
                    valueColor = if (uiState.isOwnerAuthenticated) MeharColors.EmeraldOnline else MeharColors.AmberWarn
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.diagnostics_close), color = MeharColors.NeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                onOpenIntegrations()
            }) {
                Text(stringResource(R.string.nav_integrations), color = MeharColors.NeonMagenta)
            }
        }
    )
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color = MeharColors.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = MeharColors.TextMuted,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
private fun AboutDialog(
    uiState: DashboardUiState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MeharColors.CosmicCard,
        title = {
            Text(
                text = stringResource(R.string.version_dialog_title),
                color = MeharColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.brand_title),
                    color = MeharColors.NeonCyan,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = stringResource(R.string.version_dialog_version_format, uiState.appVersion),
                    color = MeharColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.version_dialog_subtitle),
                    color = MeharColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.diagnostics_close), color = MeharColors.NeonCyan)
            }
        }
    )
}

@Composable
private fun JarvisDashboardResponsivePreview() {
    MeharJarvisTheme {
        JarvisDashboardContent(
            uiState = DashboardUiState(
                ramUsagePercent = 68,
                isNetworkOnline = true,
                networkLabel = "Online (Wi-Fi)",
                isApiConfigured = true,
                isGeminiVerified = true
            ),
            snackbarHostState = remember { SnackbarHostState() },
            ownerSessionManager = remember { InMemoryOwnerSessionManager("1234") },
            onSelectRoute = {},
            onPromptChange = {},
            onSendPrompt = {},
            onMicClick = {}
        )
    }
}
