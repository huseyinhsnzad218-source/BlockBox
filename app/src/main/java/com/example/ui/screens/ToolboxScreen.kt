package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SkinEntity
import com.example.data.local.ToolboxConfigEntity
import com.example.mcpe.McpeStatus
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun ToolboxScreen(
    mcpeStatus: McpeStatus,
    toolboxConfig: ToolboxConfigEntity,
    enabledModsCount: Int,
    activeSkin: SkinEntity?,
    compiledScript: String,
    onRefreshStatus: () -> Unit,
    onLaunchMinecraft: () -> Unit,
    onUpdateConfig: ((ToolboxConfigEntity) -> ToolboxConfigEntity) -> Unit,
    onTestInSandbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCompiledJs by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner + MCPE 0.14.3 / 0.15.10 Detector Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_toolbox_banner_1797070134475),
                            contentDescription = "BlockBox Toolbox Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "BLOCKBOX TOOLBOX",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF261802).copy(alpha = 0.85f))
                                            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "By Trollman_YT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }
                                }
                                Text(
                                    text = "MCPE 0.14.3 & 0.15.10",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$enabledModsCount active JS mods • Skin: ${activeSkin?.name ?: "None"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onRefreshStatus,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                                    .testTag("refresh_mcpe_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.refresh_status),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        McpeStatusBannerRow(mcpeStatus = mcpeStatus)

                        Button(
                            onClick = onLaunchMinecraft,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (mcpeStatus is McpeStatus.Supported)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.error,
                                contentColor = if (mcpeStatus is McpeStatus.Supported)
                                    MaterialTheme.colorScheme.onPrimary
                                else
                                    MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("launch_minecraft_btn")
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.launch_minecraft),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // World & Time Controls
        item {
            Text(
                text = stringResource(R.string.toolbox_world_controls),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Game Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = toolboxConfig.gameMode == 0,
                            onClick = { onUpdateConfig { it.copy(gameMode = 0) } },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("gamemode_survival_btn")
                        ) {
                            Text("Survival (0)")
                        }
                        SegmentedButton(
                            selected = toolboxConfig.gameMode == 1,
                            onClick = { onUpdateConfig { it.copy(gameMode = 1) } },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("gamemode_creative_btn")
                        ) {
                            Text("Creative (1)")
                        }
                    }

                    Text(
                        text = "World Time",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "MORNING" to "Morning",
                            "NOON" to "Noon",
                            "SUNSET" to "Sunset",
                            "NIGHT" to "Night"
                        ).forEach { (key, label) ->
                            val selected = toolboxConfig.timePreset == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateConfig { it.copy(timePreset = key) } }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    ToolboxSwitchRow(
                        icon = Icons.Default.WaterDrop,
                        title = "Rain / Storm",
                        subtitle = "Level.setRainLevel(1.0)",
                        checked = toolboxConfig.weatherRain,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(weatherRain = v) } }
                    )
                }
            }
        }

        // Player & Movement Mods
        item {
            Text(
                text = stringResource(R.string.toolbox_player_mods),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolboxSwitchRow(
                        icon = Icons.Default.FlightTakeoff,
                        title = "Survival Flight (Fly)",
                        subtitle = "Player.setCanFly(${toolboxConfig.flyEnabled})",
                        checked = toolboxConfig.flyEnabled,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(flyEnabled = v) } }
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Game Speed", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = String.format(Locale.US, "%.1fx", toolboxConfig.speedMultiplier),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = toolboxConfig.speedMultiplier,
                            onValueChange = { v -> onUpdateConfig { it.copy(speedMultiplier = v) } },
                            valueRange = 0.5f..3.0f,
                            steps = 4
                        )
                    }

                    ToolboxSwitchRow(
                        icon = Icons.Default.WbSunny,
                        title = "High Jump Boost",
                        subtitle = "Jump Boost Effect (ID 8)",
                        checked = toolboxConfig.jumpBoost,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(jumpBoost = v) } }
                    )

                    ToolboxSwitchRow(
                        icon = Icons.Default.Visibility,
                        title = "Night Vision",
                        subtitle = "Night Vision Effect (ID 16)",
                        checked = toolboxConfig.nightVision,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(nightVision = v) } }
                    )
                }
            }
        }

        // Render & Helper Mods
        item {
            Text(
                text = stringResource(R.string.toolbox_render_mods),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolboxSwitchRow(
                        icon = Icons.Default.Explore,
                        title = "Coordinates HUD (X / Y / Z)",
                        subtitle = "ModPE.showTipMessage inside modTick",
                        checked = toolboxConfig.showCoordsHud,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showCoordsHud = v) } }
                    )
                    ToolboxSwitchRow(
                        icon = Icons.Default.BrightnessHigh,
                        title = "Fullbright",
                        subtitle = "Maximum visibility inside dark caves",
                        checked = toolboxConfig.fullBright,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(fullBright = v) } }
                    )
                    ToolboxSwitchRow(
                        icon = Icons.Default.Code,
                        title = "X-Ray Ore Vision",
                        subtitle = "0.14.3 block transparency filter",
                        checked = toolboxConfig.xRayMode,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(xRayMode = v) } }
                    )
                    ToolboxSwitchRow(
                        icon = Icons.Default.RocketLaunch,
                        title = "Auto-Launch MCPE on Startup",
                        subtitle = "Open Minecraft 0.14.3 / 0.15.10 directly when BlockBox starts",
                        checked = toolboxConfig.autoLaunchMcpe,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(autoLaunchMcpe = v) } }
                    )
                }
            }
        }

        // Generated Toolbox JS Preview & Sandbox Run
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.toolbox_script_preview),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { showCompiledJs = !showCompiledJs }) {
                                Text(if (showCompiledJs) "Hide" else "View Code")
                            }
                            FilledTonalButton(
                                onClick = onTestInSandbox,
                                modifier = Modifier.testTag("test_toolbox_js_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Test JS")
                            }
                        }
                    }

                    AnimatedVisibility(visible = showCompiledJs) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = compiledScript,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun McpeStatusBannerRow(mcpeStatus: McpeStatus) {
    val (bgColor, borderColor, icon, title, subtitle) = when (mcpeStatus) {
        is McpeStatus.Supported -> listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.primary,
            Icons.Default.CheckCircle,
            "Minecraft PE ${mcpeStatus.versionName} Detected",
            "0.14.3 / 0.15.10 compatible — ready to launch with mods & skin."
        )
        is McpeStatus.Unsupported -> listOf(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.error,
            Icons.Default.Warning,
            "Unsupported Version: ${mcpeStatus.installedVersion}",
            "Only 0.14.3 and 0.15.10 are supported. Launching will show an error."
        )
        McpeStatus.NotInstalled -> listOf(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
            MaterialTheme.colorScheme.error,
            Icons.Default.Warning,
            "Minecraft PE Not Found",
            "Version 0.14.3 or 0.15.10 is not installed on this device."
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor as Color)
            .border(1.dp, borderColor as Color, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon as ImageVector,
            contentDescription = null,
            tint = borderColor,
            modifier = Modifier.size(26.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title as String,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle as String,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ToolboxSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (checked) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
