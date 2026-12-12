package com.example.mcpe

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.local.ModEntity
import com.example.data.local.SkinEntity
import com.example.data.local.ToolboxConfigEntity
import java.io.File

sealed class McpeStatus {
    data object NotInstalled : McpeStatus()
    data class Supported(
        val versionName: String,
        val versionCode: Long
    ) : McpeStatus()

    data class Unsupported(
        val installedVersion: String
    ) : McpeStatus()
}

sealed class LaunchOutcome {
    data class Launched(val versionName: String, val bundlePath: String) : LaunchOutcome()
    data class Error(val status: McpeStatus, val detail: String? = null) : LaunchOutcome()
}

object MinecraftDetector {

    const val MCPE_PACKAGE = "com.mojang.minecraftpe"
    val SUPPORTED_VERSIONS = listOf("0.14.3", "0.15.10")

    fun isSupportedVersion(versionName: String?): Boolean {
        if (versionName.isNullOrBlank()) return false
        val clean = versionName.trim()
        return SUPPORTED_VERSIONS.any { target ->
            clean == target || clean.startsWith("$target.") || clean.startsWith("$target-")
        }
    }

    fun detect(context: Context): McpeStatus {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(MCPE_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(MCPE_PACKAGE, 0)
            }
            val versionName = info.versionName.orEmpty()
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            if (isSupportedVersion(versionName)) {
                McpeStatus.Supported(versionName = versionName, versionCode = versionCode)
            } else {
                McpeStatus.Unsupported(installedVersion = versionName.ifBlank { "Unknown" })
            }
        } catch (_: PackageManager.NameNotFoundException) {
            McpeStatus.NotInstalled
        } catch (_: Exception) {
            McpeStatus.NotInstalled
        }
    }

    fun exportBridgeAssets(
        context: Context,
        toolboxScript: String,
        enabledMods: List<ModEntity>,
        activeSkin: SkinEntity?
    ): File {
        val bridgeRoot = File(
            context.getExternalFilesDir(null) ?: context.filesDir,
            "games/com.mojang"
        ).apply { mkdirs() }

        val modsOut = File(bridgeRoot, "blockbox_0143_bundle.js")
        val combined = buildString {
            appendLine("// BlockBox MCPE 0.14.3 / 0.15.10 Active Mod Bundle")
            appendLine(toolboxScript)
            enabledMods.forEach { mod ->
                appendLine()
                appendLine("// === MOD: ${mod.name} (${mod.targetVersion}) ===")
                appendLine(mod.jsCode)
            }
        }
        modsOut.writeText(combined)

        if (activeSkin != null && activeSkin.filePath.isNotBlank()) {
            val srcSkin = File(activeSkin.filePath)
            if (srcSkin.exists()) {
                val peDir = File(bridgeRoot, "minecraftpe").apply { mkdirs() }
                srcSkin.copyTo(File(peDir, "custom.png"), overwrite = true)
            }
        }
        return modsOut
    }

    fun prepareAndLaunchMinecraft(
        context: Context,
        toolboxConfig: ToolboxConfigEntity,
        toolboxScript: String,
        enabledMods: List<ModEntity>,
        activeSkin: SkinEntity?
    ): LaunchOutcome {
        val status = detect(context)
        if (status !is McpeStatus.Supported) {
            return LaunchOutcome.Error(status = status)
        }

        val bundleFile = exportBridgeAssets(
            context = context,
            toolboxScript = toolboxScript,
            enabledMods = enabledMods,
            activeSkin = activeSkin
        )

        val launchIntent = context.packageManager.getLaunchIntentForPackage(MCPE_PACKAGE)
            ?: return LaunchOutcome.Error(
                status = status,
                detail = "Could not resolve Minecraft PE launch intent."
            )

        launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(launchIntent)
            LaunchOutcome.Launched(
                versionName = status.versionName,
                bundlePath = bundleFile.absolutePath
            )
        } catch (e: Exception) {
            LaunchOutcome.Error(
                status = status,
                detail = e.localizedMessage
            )
        }
    }

    fun prepareAndJoinServer(
        context: Context,
        serverName: String,
        hostIp: String,
        port: Int,
        requiredVersion: String,
        toolboxScript: String,
        enabledMods: List<ModEntity>,
        serverExtraJs: String,
        activeSkin: SkinEntity?
    ): LaunchOutcome {
        val status = detect(context)
        if (status !is McpeStatus.Supported) {
            return LaunchOutcome.Error(status = status)
        }

        val combinedScript = buildString {
            appendLine(toolboxScript)
            if (serverExtraJs.isNotBlank()) {
                appendLine()
                appendLine("// === SERVER ATTACHED JS BUNDLE ($serverName) ===")
                appendLine(serverExtraJs)
            }
        }
        val bundleFile = exportBridgeAssets(
            context = context,
            toolboxScript = combinedScript,
            enabledMods = enabledMods,
            activeSkin = activeSkin
        )

        val bridgePeDir = File(
            context.getExternalFilesDir(null) ?: context.filesDir,
            "games/com.mojang/minecraftpe"
        ).apply { mkdirs() }
        val serverLine = "1:${serverName.replace(":", " ")}:$hostIp:$port"
        val extServersFile = File(bridgePeDir, "external_servers.txt")
        val existingLines = if (extServersFile.exists()) {
            runCatching { extServersFile.readLines() }.getOrDefault(emptyList())
        } else emptyList()
        val updated = (listOf(serverLine) + existingLines.filterNot { it.contains(":$hostIp:$port") })
            .distinct()
            .joinToString("\n")
        runCatching { extServersFile.writeText(updated) }

        val encodedName = android.net.Uri.encode(serverName)
        val deepLink = android.net.Uri.parse("minecraft://?addExternalServer=$encodedName|$hostIp:$port")
        val deepLinkIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, deepLink).apply {
            setPackage(MCPE_PACKAGE)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launchedDeepLink = runCatching {
            if (deepLinkIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(deepLinkIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (launchedDeepLink) {
            return LaunchOutcome.Launched(
                versionName = status.versionName,
                bundlePath = bundleFile.absolutePath
            )
        }

        val fallbackIntent = context.packageManager.getLaunchIntentForPackage(MCPE_PACKAGE)
            ?: return LaunchOutcome.Error(
                status = status,
                detail = "Could not open Minecraft PE for server ($requiredVersion)."
            )
        fallbackIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(fallbackIntent)
            LaunchOutcome.Launched(
                versionName = status.versionName,
                bundlePath = bundleFile.absolutePath
            )
        } catch (e: Exception) {
            LaunchOutcome.Error(status = status, detail = e.localizedMessage)
        }
    }
}
