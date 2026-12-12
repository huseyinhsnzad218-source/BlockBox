package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cloud.attemptAutoSignIn
import com.example.mcpe.McpeStatus
import com.example.ui.BlockBoxViewModel
import com.example.ui.components.AccountProfileDialog
import com.example.ui.components.BlockBoxTopBar
import com.example.ui.components.OfflineToolboxOnlyPanel
import com.example.ui.components.TrollmanIntroOverlay
import com.example.ui.screens.BlockShortsScreen
import com.example.ui.screens.ModsScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SkinsScreen
import com.example.ui.screens.ToolboxScreen
import com.example.ui.theme.BlockBoxTheme

object Routes {
    const val TOOLBOX = "toolbox"
    const val MODS = "mods"
    const val SERVERS = "servers"
    const val SHORTS = "block_shorts"
    const val SKINS = "skins"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val appDestinations = listOf(
    NavDestination(Routes.TOOLBOX, R.string.nav_toolbox, Icons.Filled.Build, Icons.Outlined.Build, "nav_toolbox"),
    NavDestination(Routes.MODS, R.string.nav_mods, Icons.Filled.Code, Icons.Outlined.Code, "nav_mods"),
    NavDestination(Routes.SERVERS, R.string.nav_servers, Icons.Filled.Dns, Icons.Outlined.Dns, "nav_servers"),
    NavDestination(Routes.SHORTS, R.string.nav_shorts, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_shorts"),
    NavDestination(Routes.SKINS, R.string.nav_skins, Icons.Filled.Face, Icons.Outlined.Face, "nav_skins")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BlockBoxTheme(darkTheme = true) {
                BlockBoxApp()
            }
        }
    }
}

@Composable
fun BlockBoxApp(viewModel: BlockBoxViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.TOOLBOX

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val currentUserEmail by viewModel.currentUserEmail.collectAsStateWithLifecycle()
    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val shortsState by viewModel.shortsState.collectAsStateWithLifecycle()
    val communityModsState by viewModel.communityModsState.collectAsStateWithLifecycle()
    val publicServersState by viewModel.publicServersState.collectAsStateWithLifecycle()
    val likedShortIds by viewModel.likedShortIds.collectAsStateWithLifecycle()
    val subscribedCreatorIds by viewModel.subscribedCreatorIds.collectAsStateWithLifecycle()
    val isBusyCloud by viewModel.isBusyCloudAction.collectAsStateWithLifecycle()

    val mcpeStatus by viewModel.mcpeStatus.collectAsStateWithLifecycle()
    val mods by viewModel.mods.collectAsStateWithLifecycle()
    val skins by viewModel.skins.collectAsStateWithLifecycle()
    val worlds by viewModel.worlds.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val lanServers by viewModel.lanServers.collectAsStateWithLifecycle()
    val publicIp by viewModel.publicIp.collectAsStateWithLifecycle()
    val serverPings by viewModel.serverPings.collectAsStateWithLifecycle()
    val publicServerPings by viewModel.publicServerPings.collectAsStateWithLifecycle()
    val toolboxConfig by viewModel.toolboxConfig.collectAsStateWithLifecycle()
    val sandboxState by viewModel.sandboxState.collectAsStateWithLifecycle()
    val launchError by viewModel.launchError.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var showIntro by rememberSaveable { mutableStateOf(true) }
    var showAccountDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Silent auto sign-in when online and credential already authorized
    LaunchedEffect(isOnline) {
        if (isOnline && currentUserId == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { viewModel.onSignedInSuccess() },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (!isOnline && route != Routes.TOOLBOX) {
            viewModel.showStatusMessage("Offline — only Toolbox is available without internet.")
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.size(12.dp))
                        appDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val lockedOffline = !isOnline && dest.route != Routes.TOOLBOX
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        tint = if (lockedOffline) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        BlockBoxTopBar(
                            isOnline = isOnline,
                            isSignedIn = currentUserId != null,
                            displayName = myProfile?.displayName ?: currentUserEmail?.substringBefore('@'),
                            avatarBase64 = myProfile?.avatarBase64,
                            onOpenAccount = { showAccountDialog = true },
                            onRefreshNetwork = viewModel::refreshNetworkStatus
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                appDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val lockedOffline = !isOnline && dest.route != Routes.TOOLBOX
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = if (lockedOffline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            selectedTextColor = if (lockedOffline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = if (lockedOffline) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = if (lockedOffline) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = if (currentRoute == Routes.SHORTS) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        }

                        NavHost(
                            navController = navController,
                            startDestination = Routes.TOOLBOX,
                            modifier = contentModifier
                        ) {
                            composable(Routes.TOOLBOX) {
                                ToolboxScreen(
                                    mcpeStatus = mcpeStatus,
                                    toolboxConfig = toolboxConfig,
                                    enabledModsCount = mods.count { it.isEnabled },
                                    activeSkin = skins.firstOrNull { it.isActive },
                                    compiledScript = viewModel.compiledToolboxScript(),
                                    onRefreshStatus = viewModel::refreshMcpeStatus,
                                    onLaunchMinecraft = viewModel::launchMinecraft,
                                    onUpdateConfig = viewModel::updateToolboxConfig,
                                    onTestInSandbox = {
                                        if (isOnline) {
                                            viewModel.runEnabledModsInSandbox()
                                            navigateToTab(Routes.MODS)
                                        } else {
                                            viewModel.showStatusMessage("Offline — sandbox runner requires internet mode.")
                                        }
                                    }
                                )
                            }
                            composable(Routes.MODS) {
                                if (!isOnline) {
                                    OfflineToolboxOnlyPanel(
                                        sectionName = "Mods & Community Hub",
                                        onRetryNetwork = viewModel::refreshNetworkStatus,
                                        onOpenToolbox = { navigateToTab(Routes.TOOLBOX) }
                                    )
                                } else {
                                    ModsScreen(
                                        mods = mods,
                                        communityModsState = communityModsState,
                                        currentUserId = currentUserId,
                                        sandboxState = sandboxState,
                                        isPublishingMod = isBusyCloud,
                                        onSignedIn = {
                                            viewModel.onSignedInSuccess()
                                            showAccountDialog = true
                                        },
                                        onAuthError = viewModel::showStatusMessage,
                                        onImportJsUri = viewModel::importJsMod,
                                        onToggleMod = viewModel::toggleMod,
                                        onSaveMod = viewModel::saveMod,
                                        onDeleteMod = viewModel::deleteMod,
                                        onPublishModToCloud = viewModel::publishModToCloud,
                                        onInstallCommunityMod = viewModel::installCommunityMod,
                                        onTestCommunityMod = viewModel::testCommunityMod,
                                        onDeleteCommunityMod = viewModel::deleteCommunityMod,
                                        onRunEnabledMods = viewModel::runEnabledModsInSandbox,
                                        onRunSingleMod = viewModel::runSingleModInSandbox,
                                        onSendCommand = viewModel.jsEngine::dispatchProcCmd,
                                        onTriggerUseItem = { viewModel.jsEngine.dispatchUseItem() },
                                        onTriggerModTick = { viewModel.jsEngine.dispatchModTick() },
                                        onClearLogs = viewModel.jsEngine::clearLogs,
                                        onLaunchMinecraft = viewModel::launchMinecraft
                                    )
                                }
                            }
                            composable(Routes.SERVERS) {
                                if (!isOnline) {
                                    OfflineToolboxOnlyPanel(
                                        sectionName = "Multiplayer Servers",
                                        onRetryNetwork = viewModel::refreshNetworkStatus,
                                        onOpenToolbox = { navigateToTab(Routes.TOOLBOX) }
                                    )
                                } else {
                                    ServersScreen(
                                        mcpeStatus = mcpeStatus,
                                        playerName = toolboxConfig.playerName,
                                        localIp = remember { viewModel.localIpAddress() },
                                        publicIp = publicIp,
                                        currentUserId = currentUserId,
                                        publicServersState = publicServersState,
                                        publicServerPings = publicServerPings,
                                        isPublishingServer = isBusyCloud,
                                        worlds = worlds,
                                        mods = mods,
                                        servers = servers,
                                        lanServers = lanServers,
                                        serverPings = serverPings,
                                        onSignedIn = {
                                            viewModel.onSignedInSuccess()
                                            showAccountDialog = true
                                        },
                                        onAuthError = viewModel::showStatusMessage,
                                        onUpdatePlayerName = { newName ->
                                            viewModel.updateToolboxConfig { it.copy(playerName = newName) }
                                        },
                                        onRefreshPublicIp = viewModel::refreshPublicIp,
                                        onPingServer = viewModel::pingServer,
                                        onPingPublicServer = viewModel::pingPublicServer,
                                        onCreateWorld = viewModel::createWorld,
                                        onImportWorldUri = viewModel::importWorldFromUri,
                                        onDeleteWorld = viewModel::deleteWorld,
                                        onCreateAndOpenServer = viewModel::createAndOpenServer,
                                        onPublishPublicServerQuick = viewModel::publishPublicServerQuick,
                                        onDeletePublicServer = viewModel::deletePublicServer,
                                        onPlayPublicServer = viewModel::joinPublicServerAndLaunchMcpe,
                                        onInstallPublicServerJs = viewModel::installPublicServerJsBundle,
                                        onToggleServerHosting = viewModel::toggleServerHosting,
                                        onDeleteServer = viewModel::deleteServer,
                                        onPlayServer = viewModel::joinServerAndLaunchMcpe,
                                        onPlayLanServer = viewModel::joinDiscoveredLanServer,
                                        onInstallServerJs = viewModel::installServerJsBundle,
                                        onImportInvite = viewModel::importServerInvite
                                    )
                                }
                            }
                            composable(Routes.SHORTS) {
                                if (!isOnline) {
                                    OfflineToolboxOnlyPanel(
                                        sectionName = "BlockShorts",
                                        onRetryNetwork = viewModel::refreshNetworkStatus,
                                        onOpenToolbox = { navigateToTab(Routes.TOOLBOX) }
                                    )
                                } else {
                                    BlockShortsScreen(
                                        shortsState = shortsState,
                                        currentUserId = currentUserId,
                                        likedShortIds = likedShortIds,
                                        subscribedCreatorIds = subscribedCreatorIds,
                                        isPublishing = isBusyCloud,
                                        onSignedIn = {
                                            viewModel.onSignedInSuccess()
                                            showAccountDialog = true
                                        },
                                        onAuthError = viewModel::showStatusMessage,
                                        onPublishShort = viewModel::publishShort,
                                        onToggleLike = viewModel::toggleLikeShort,
                                        onToggleSubscribe = viewModel::toggleSubscribeCreator,
                                        onDeleteShort = viewModel::deleteShort
                                    )
                                }
                            }
                            composable(Routes.SKINS) {
                                if (!isOnline) {
                                    OfflineToolboxOnlyPanel(
                                        sectionName = "Skins Gallery",
                                        onRetryNetwork = viewModel::refreshNetworkStatus,
                                        onOpenToolbox = { navigateToTab(Routes.TOOLBOX) }
                                    )
                                } else {
                                    SkinsScreen(
                                        skins = skins,
                                        mcpeStatus = mcpeStatus,
                                        onSelectSkin = viewModel::activateSkin,
                                        onApplyAndLaunch = viewModel::applySkinAndLaunch,
                                        onImportSkinUri = viewModel::importSkinFromUri,
                                        onDeleteSkin = viewModel::deleteSkin
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Animated "By Trollman_YT" Splash / Entry Overlay when entering Toolbox
        AnimatedVisibility(
            visible = showIntro,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            TrollmanIntroOverlay(
                onEnterToolbox = { showIntro = false }
            )
        }
    }

    if (showAccountDialog) {
        AccountProfileDialog(
            isOnline = isOnline,
            currentUserId = currentUserId,
            currentEmail = currentUserEmail,
            profile = myProfile,
            fallbackPlayerName = toolboxConfig.playerName,
            isSaving = isBusyCloud,
            onDismiss = { showAccountDialog = false },
            onAuthSuccess = viewModel::onSignedInSuccess,
            onAuthError = viewModel::showStatusMessage,
            onSaveProfile = viewModel::updateUserProfile,
            onSignedOut = {
                viewModel.showStatusMessage("Signed out.")
            }
        )
    }

    // Strict 0.14.3 / 0.15.10 Version Gate Error Dialog
    launchError?.let { error ->
        val message = when (val st = error.status) {
            McpeStatus.NotInstalled -> stringResource(R.string.mcpe_error_not_installed)
            is McpeStatus.Unsupported -> stringResource(R.string.mcpe_error_wrong_version, st.installedVersion)
            is McpeStatus.Supported -> error.detail ?: "Could not launch Minecraft PE."
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissLaunchError,
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.mcpe_error_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::dismissLaunchError,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("mcpe_error_ok_btn")
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}
