package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.cloud.CloudUiState
import com.example.cloud.PublicServer
import com.example.data.local.ModEntity
import com.example.data.local.ServerEntity
import com.example.data.local.WorldEntity
import com.example.mcpe.DiscoveredLanServer
import com.example.mcpe.McpeStatus
import com.example.mcpe.ServerInviteCodec
import com.example.mcpe.ServerPingResult
import com.example.ui.components.GoogleSignInActionButton
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@Composable
fun ServersScreen(
    mcpeStatus: McpeStatus,
    playerName: String,
    localIp: String,
    publicIp: String?,
    currentUserId: String?,
    publicServersState: CloudUiState<List<PublicServer>>,
    publicServerPings: Map<String, ServerPingResult>,
    isPublishingServer: Boolean,
    worlds: List<WorldEntity>,
    mods: List<ModEntity>,
    servers: List<ServerEntity>,
    lanServers: List<DiscoveredLanServer>,
    serverPings: Map<Int, ServerPingResult>,
    onSignedIn: () -> Unit,
    onAuthError: (String) -> Unit,
    onUpdatePlayerName: (String) -> Unit,
    onRefreshPublicIp: () -> Unit,
    onPingServer: (ServerEntity) -> Unit,
    onPingPublicServer: (PublicServer) -> Unit,
    onCreateWorld: (name: String, seed: String, gameMode: Int, mcpeVersion: String) -> Unit,
    onImportWorldUri: (Uri, String) -> Unit,
    onDeleteWorld: (WorldEntity) -> Unit,
    onCreateAndOpenServer: (
        serverName: String,
        hostName: String,
        hostIp: String,
        port: Int,
        mcpeVersion: String,
        world: WorldEntity,
        attachedMods: List<ModEntity>
    ) -> Unit,
    onPublishPublicServerQuick: (serverName: String, mcpeVersion: String, onDone: () -> Unit) -> Unit,
    onDeletePublicServer: (String) -> Unit,
    onPlayPublicServer: (PublicServer) -> Unit,
    onInstallPublicServerJs: (PublicServer) -> Unit,
    onToggleServerHosting: (ServerEntity) -> Unit,
    onDeleteServer: (ServerEntity) -> Unit,
    onPlayServer: (ServerEntity) -> Unit,
    onPlayLanServer: (DiscoveredLanServer) -> Unit,
    onInstallServerJs: (ServerEntity) -> Unit,
    onImportInvite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateServerDialog by remember { mutableStateOf(false) }
    var showCreateWorldDialog by remember { mutableStateOf(false) }
    var showJoinRemoteDialog by remember { mutableStateOf(false) }
    var showPlayerNameDialog by remember { mutableStateOf(false) }
    var importWorldVersion by remember { mutableStateOf("0.14.3") }

    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let { onImportWorldUri(it, importWorldVersion) } }
    )

    val launchZipPicker = {
        importWorldVersion = when (mcpeStatus) {
            is McpeStatus.Supported -> if (mcpeStatus.versionName.startsWith("0.15")) "0.15.10" else "0.14.3"
            else -> "0.14.3"
        }
        zipPickerLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*"))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Remote/Local IP + Action Buttons
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MCPE 0.14.3 & 0.15.10 MULTIPLAYER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.servers_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Player: $playerName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showPlayerNameDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("edit_player_name_btn")
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Profile")
                        }
                    }

                    // Remote & LAN IP box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remote IP: ${publicIp ?: "Detecting..."} • LAN: $localIp",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Share your Remote IP:19132 + Invite Code or .zip world so friends can join from anywhere.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onRefreshPublicIp) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh Public IP")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreateServerDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_server_btn")
                        ) {
                            Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.servers_create), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showJoinRemoteDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_invite_btn")
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Join Remote", maxLines = 1)
                        }
                    }
                }
            }
        }

        // My Worlds (.zip) — No pre-saved worlds; only user-created or .zip-imported
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Worlds (.zip) (${worlds.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = { showCreateWorldDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("create_world_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create .zip")
                    }
                    OutlinedButton(
                        onClick = launchZipPicker,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("import_world_btn")
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import .zip")
                    }
                }
            }
        }

        if (worlds.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No worlds created yet.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tap 'Create .zip' to generate a world archive or 'Import .zip' to load your own world zip.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(worlds, key = { it.id }) { world ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderZip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = world.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${world.mcpeVersion} • ${if (world.gameMode == 1) "Creative" else "Survival"} • .zip",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (world.filePath.isNotBlank()) {
                            IconButton(onClick = { shareWorldZip(context, world) }) {
                                Icon(Icons.Default.Share, contentDescription = "Share World .zip")
                            }
                        }
                        IconButton(onClick = { onDeleteWorld(world) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete World", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Public Servers (Visible to ALL Users in BlockBox)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Public, contentDescription = null, tint = GoldAmber)
                Text(
                    text = "Public Servers (Online)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        when (publicServersState) {
            CloudUiState.Unauthenticated -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Sign in with Gmail to view Public servers and publish yours for everyone!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GoogleSignInActionButton(
                                label = "Sign in with Google",
                                onAuthSuccess = onSignedIn,
                                onAuthError = onAuthError,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            CloudUiState.Loading -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Loading Public servers…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is CloudUiState.Error -> {
                item {
                    Text(
                        text = publicServersState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is CloudUiState.Success -> {
                val publicList = publicServersState.data
                if (publicList.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No Public servers live yet. Tap 'Join Remote -> Public IP' or 'Create Server' to publish yours for everyone!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(publicList, key = { "pub_${it.id}" }) { pubSrv ->
                        PublicServerCardItem(
                            server = pubSrv,
                            mcpeStatus = mcpeStatus,
                            isMine = pubSrv.userId == currentUserId,
                            pingResult = publicServerPings[pubSrv.id],
                            onPing = { onPingPublicServer(pubSrv) },
                            onPlay = {
                                copyServerAddress(context, pubSrv.hostIp, pubSrv.port.toInt())
                                onPlayPublicServer(pubSrv)
                            },
                            onInstallJs = { onInstallPublicServerJs(pubSrv) },
                            onDelete = if (pubSrv.userId == currentUserId) {
                                { onDeletePublicServer(pubSrv.id) }
                            } else null
                        )
                    }
                }
            }
        }

        // My Local / Invited Servers List
        item {
            Text(
                text = "My Servers (${servers.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (servers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No servers yet. Create or import a .zip world above, tap 'Create Server', pick 0.14.3 or 0.15.10, and open it for friends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(servers, key = { it.id }) { srv ->
                ServerCardItem(
                    server = srv,
                    mcpeStatus = mcpeStatus,
                    pingResult = serverPings[srv.id],
                    onPing = { onPingServer(srv) },
                    onPlay = {
                        copyServerAddress(context, srv.hostIp, srv.port)
                        onPlayServer(srv)
                    },
                    onToggleHost = { onToggleServerHosting(srv) },
                    onInstallJs = { onInstallServerJs(srv) },
                    onShareInvite = {
                        val invite = ServerInviteCodec.encode(srv)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Join my MCPE ${srv.mcpeVersion} world '${srv.worldName}' on '${srv.name}' (${srv.hostIp}:${srv.port})!\nBlockBox Invite Code:\n$invite"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Remote Server Invite"))
                    },
                    onDelete = { onDeleteServer(srv) }
                )
            }
        }

        // Nearby Wi-Fi / LAN Servers
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Nearby Wi-Fi / LAN (${lanServers.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (lanServers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Scanning local Wi-Fi/Hotspot… Remote friends outside your Wi-Fi can join using 'Join Remote' with your Remote IP or Invite Code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(lanServers, key = { it.serviceName }) { lan ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lan.serverName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Host: ${lan.hostName} • World: ${lan.worldName} • ${lan.mcpeVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lan.hostIp}:${lan.port}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Button(onClick = { onPlayLanServer(lan) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.servers_play))
                        }
                    }
                }
            }
        }
    }

    if (showCreateServerDialog) {
        CreateServerDialog(
            defaultHostName = playerName,
            localIp = localIp,
            publicIp = publicIp,
            worlds = worlds,
            mods = mods,
            onDismiss = { showCreateServerDialog = false },
            onOpenNewWorld = { showCreateWorldDialog = true },
            onImportZip = launchZipPicker,
            onCreateAndOpen = { name, hostName, ip, port, version, world, attachedMods ->
                onCreateAndOpenServer(name, hostName, ip, port, version, world, attachedMods)
                showCreateServerDialog = false
            }
        )
    }

    if (showCreateWorldDialog) {
        CreateWorldDialog(
            onDismiss = { showCreateWorldDialog = false },
            onCreate = { name, seed, mode, ver ->
                onCreateWorld(name, seed, mode, ver)
                showCreateWorldDialog = false
            }
        )
    }

    if (showJoinRemoteDialog) {
        JoinRemoteServerDialog(
            publicIp = publicIp,
            isSignedIn = currentUserId != null,
            isPublishing = isPublishingServer,
            onRefreshPublicIp = onRefreshPublicIp,
            onDismiss = { showJoinRemoteDialog = false },
            onImportInvite = { code ->
                onImportInvite(code)
                showJoinRemoteDialog = false
            },
            onPublishPublic = { name, version ->
                onPublishPublicServerQuick(name, version) {
                    showJoinRemoteDialog = false
                }
            }
        )
    }

    if (showPlayerNameDialog) {
        var nameInput by remember { mutableStateOf(playerName) }
        AlertDialog(
            onDismissRequest = { showPlayerNameDialog = false },
            title = { Text("Player Profile", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("MCPE Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePlayerName(nameInput.ifBlank { "Player0143" })
                    showPlayerNameDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showPlayerNameDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun ServerCardItem(
    server: ServerEntity,
    mcpeStatus: McpeStatus,
    pingResult: ServerPingResult?,
    onPing: () -> Unit,
    onPlay: () -> Unit,
    onToggleHost: () -> Unit,
    onInstallJs: () -> Unit,
    onShareInvite: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (server.isHosting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (server.isHosting) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = if (server.isHosting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        BadgeChip(text = server.mcpeVersion, highlight = false)
                        if (server.isHosting) {
                            BadgeChip(text = "OPEN", highlight = true)
                        }
                    }
                    Text(
                        text = "World: ${server.worldName} • Host: ${server.hostName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${server.hostIp}:${server.port}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (pingResult != null) {
                Text(
                    text = if (pingResult.reachable) {
                        "Online (${pingResult.latencyMs} ms)${if (pingResult.playersOnline.isNotBlank()) " • Players: ${pingResult.playersOnline}" else ""}"
                    } else {
                        "Offline / Unreachable on UDP ${server.port}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pingResult.reachable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            if (server.jsModNames.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "JS Mods: ${server.jsModNames}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mcpeStatus is McpeStatus.Supported)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("play_server_btn_${server.id}")
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.servers_play))
                }

                FilledTonalButton(onClick = onToggleHost) {
                    Text(if (server.isHosting) "Close" else "Open")
                }

                OutlinedButton(onClick = onPing) {
                    Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ping")
                }

                if (server.jsBundleCode.isNotBlank()) {
                    OutlinedButton(onClick = onInstallJs) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Install JS")
                    }
                }

                IconButton(onClick = onShareInvite) {
                    Icon(Icons.Default.Share, contentDescription = "Share Invite")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Server", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, highlight: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun CreateServerDialog(
    defaultHostName: String,
    localIp: String,
    publicIp: String?,
    worlds: List<WorldEntity>,
    mods: List<ModEntity>,
    onDismiss: () -> Unit,
    onOpenNewWorld: () -> Unit,
    onImportZip: () -> Unit,
    onCreateAndOpen: (
        serverName: String,
        hostName: String,
        hostIp: String,
        port: Int,
        mcpeVersion: String,
        world: WorldEntity,
        attachedMods: List<ModEntity>
    ) -> Unit
) {
    var serverName by remember { mutableStateOf("") }
    var useRemoteIp by remember { mutableStateOf(true) }
    val resolvedIp = if (useRemoteIp) (publicIp ?: localIp) else localIp
    val fixedPort = 19132
    var selectedVersion by remember { mutableStateOf("0.14.3") }
    var selectedWorld by remember(worlds) { mutableStateOf(worlds.firstOrNull()) }
    val selectedModIds = remember {
        mutableStateListOf<Int>().apply {
            mods.filter { it.isEnabled }.forEach { add(it.id) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create & Publish Server", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select MCPE Version", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedVersion == "0.14.3",
                        onClick = { selectedVersion = "0.14.3" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("0.14.3") }
                    SegmentedButton(
                        selected = selectedVersion == "0.15.10",
                        onClick = { selectedVersion = "0.15.10" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("0.15.10") }
                }

                Text("Visibility Mode", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = useRemoteIp,
                        onClick = { useRemoteIp = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Public (Online)") }
                    SegmentedButton(
                        selected = !useRemoteIp,
                        onClick = { useRemoteIp = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Wi-Fi (LAN)") }
                }

                OutlinedTextField(
                    value = serverName,
                    onValueChange = { serverName = it },
                    label = { Text("Server Name") },
                    placeholder = { Text("My Public World") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = resolvedIp,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text(if (useRemoteIp) "Public IP (Auto)" else "LAN IP (Auto)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = fixedPort.toString(),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Port (Locked)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select World (.zip)", style = MaterialTheme.typography.labelLarge)
                    Row {
                        TextButton(onClick = onOpenNewWorld) { Text("+ Create") }
                        TextButton(onClick = onImportZip) { Text("Import .zip") }
                    }
                }

                if (worlds.isEmpty()) {
                    Text(
                        "No worlds yet. Tap '+ Create' or 'Import .zip' above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    worlds.forEach { w ->
                        val isChosen = selectedWorld?.id == w.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isChosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    1.dp,
                                    if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedWorld = w }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${w.mcpeVersion} • ${if (w.gameMode == 1) "Creative" else "Survival"} • .zip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isChosen) {
                                Text("Selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (mods.isNotEmpty()) {
                    Text("Attach Shared JS Mods (${selectedModIds.size})", style = MaterialTheme.typography.labelLarge)
                    mods.forEach { mod ->
                        val checked = mod.id in selectedModIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedModIds.remove(mod.id) else selectedModIds.add(mod.id)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    if (on) {
                                        if (mod.id !in selectedModIds) selectedModIds.add(mod.id)
                                    } else {
                                        selectedModIds.remove(mod.id)
                                    }
                                }
                            )
                            Text(
                                text = "${mod.name} (${mod.targetVersion})",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedWorld != null,
                onClick = {
                    val world = selectedWorld ?: return@Button
                    val attached = mods.filter { it.id in selectedModIds }
                    onCreateAndOpen(
                        serverName.ifBlank { "${world.name} Server" },
                        defaultHostName,
                        resolvedIp,
                        fixedPort,
                        selectedVersion,
                        world,
                        attached
                    )
                },
                modifier = Modifier.testTag("confirm_open_server_btn")
            ) {
                Text(stringResource(R.string.servers_open))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CreateWorldDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, seed: String, gameMode: Int, mcpeVersion: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var seed by remember { mutableStateOf("") }
    var gameMode by remember { mutableStateOf(0) }
    var version by remember { mutableStateOf("0.14.3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create World (.zip)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Creates your own world .zip archive ready to host for friends.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("World Name") },
                    placeholder = { Text("My Survival World") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = seed,
                    onValueChange = { seed = it },
                    label = { Text("Seed (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = gameMode == 0, onClick = { gameMode = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Survival") }
                    SegmentedButton(selected = gameMode == 1, onClick = { gameMode = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Creative") }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = version == "0.14.3", onClick = { version = "0.14.3" }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("0.14.3") }
                    SegmentedButton(selected = version == "0.15.10", onClick = { version = "0.15.10" }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("0.15.10") }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name, seed, gameMode, version) }
            ) {
                Text("Create .zip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun JoinRemoteServerDialog(
    publicIp: String?,
    isSignedIn: Boolean,
    isPublishing: Boolean,
    onRefreshPublicIp: () -> Unit,
    onDismiss: () -> Unit,
    onImportInvite: (String) -> Unit,
    onPublishPublic: (serverName: String, version: String) -> Unit
) {
    var mode by remember { mutableStateOf("INVITE") } // INVITE or PUBLIC_IP
    var inviteText by remember { mutableStateOf("") }
    var serverName by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("0.14.3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join & Publish Remote", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == "INVITE",
                        onClick = { mode = "INVITE" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Friend Code") }
                    SegmentedButton(
                        selected = mode == "PUBLIC_IP",
                        onClick = {
                            mode = "PUBLIC_IP"
                            if (publicIp.isNullOrBlank()) onRefreshPublicIp()
                        },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Public IP") }
                }

                if (mode == "INVITE") {
                    Text(
                        text = "Paste a friend's BBSRV1 invite code to add their remote server & shared JS mods.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inviteText,
                        onValueChange = { inviteText = it },
                        label = { Text("Friend Invite Code (BBSRV1:...)") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Your Public IP is filled automatically and Port 19132 is locked. Enter a server name to publish it to Public Servers for everyone!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = serverName,
                        onValueChange = { serverName = it.take(80) },
                        label = { Text("Server Name") },
                        placeholder = { Text("My Public Survival") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("public_server_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = publicIp ?: "Detecting Public IP…",
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Public IP (Auto)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = "19132",
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Port (Locked)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(selected = version == "0.14.3", onClick = { version = "0.14.3" }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("0.14.3") }
                        SegmentedButton(selected = version == "0.15.10", onClick = { version = "0.15.10" }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("0.15.10") }
                    }
                    if (!isSignedIn) {
                        Text(
                            text = "Note: Sign in with Gmail first so your server can be published publicly.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = if (mode == "INVITE") {
                    inviteText.isNotBlank()
                } else {
                    !isPublishing && isSignedIn && serverName.isNotBlank()
                },
                onClick = {
                    if (mode == "INVITE") {
                        onImportInvite(inviteText)
                    } else {
                        onPublishPublic(serverName, version)
                    }
                },
                modifier = Modifier.testTag("confirm_join_or_publish_btn")
            ) {
                Text(
                    if (mode == "INVITE") "Import"
                    else if (isPublishing) "Publishing…"
                    else "Publish Public"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun PublicServerCardItem(
    server: PublicServer,
    mcpeStatus: McpeStatus,
    isMine: Boolean,
    pingResult: ServerPingResult?,
    onPing: () -> Unit,
    onPlay: () -> Unit,
    onInstallJs: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoldAmber.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldAmber.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = GoldAmber
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        BadgeChip(text = server.mcpeVersion, highlight = false)
                        BadgeChip(text = "PUBLIC", highlight = true)
                    }
                    Text(
                        text = "Host: ${server.authorName}${if (isMine) " (You)" else ""} • World: ${server.worldName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${server.hostIp}:${server.port}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (pingResult != null) {
                Text(
                    text = if (pingResult.reachable) {
                        "Online (${pingResult.latencyMs} ms)${if (pingResult.playersOnline.isNotBlank()) " • Players: ${pingResult.playersOnline}" else ""}"
                    } else {
                        "No UDP ping response (${server.hostIp}:${server.port}) — tap Play to connect directly inside MCPE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pingResult.reachable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (server.jsModNames.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "JS Mods: ${server.jsModNames}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mcpeStatus is McpeStatus.Supported)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("play_public_server_${server.id}")
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.servers_play))
                }

                OutlinedButton(onClick = onPing) {
                    Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ping")
                }

                if (server.jsBundleCode.isNotBlank()) {
                    OutlinedButton(onClick = onInstallJs) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Install JS")
                    }
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Public Server", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun shareWorldZip(context: Context, world: WorldEntity) {
    val file = File(world.filePath)
    if (!file.exists()) return
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share World .zip"))
    }
}

private fun copyServerAddress(context: Context, ip: String, port: Int) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("MCPE Server", "$ip:$port"))
}
