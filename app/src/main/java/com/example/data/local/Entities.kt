package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mods")
data class ModEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val author: String,
    val targetVersion: String = "0.14.3",
    val description: String,
    val jsCode: String,
    val isEnabled: Boolean = false,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skins")
data class SkinEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val author: String,
    val format: String = "64x64",
    val supportedVersions: String = "0.14.3 & 0.15.10",
    val filePath: String,
    val isActive: Boolean = false,
    val isBuiltIn: Boolean = false,
    val accentHex: Long = 0xFF22C55E,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "toolbox_config")
data class ToolboxConfigEntity(
    @PrimaryKey val id: Int = 1,
    val gameMode: Int = 0, // 0 = Survival, 1 = Creative
    val timePreset: String = "MORNING", // MORNING, NOON, SUNSET, NIGHT
    val weatherRain: Boolean = false,
    val flyEnabled: Boolean = false,
    val speedMultiplier: Float = 1.0f,
    val jumpBoost: Boolean = false,
    val nightVision: Boolean = false,
    val fullBright: Boolean = true,
    val xRayMode: Boolean = false,
    val showCoordsHud: Boolean = true,
    val killAura: Boolean = false,
    val autoLaunchMcpe: Boolean = false,
    val playerName: String = "Player0143"
)

@Entity(tableName = "worlds")
data class WorldEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val seed: String = "",
    val gameMode: Int = 0,
    val mcpeVersion: String = "0.14.3",
    val filePath: String = "",
    val isImported: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val hostName: String,
    val hostIp: String,
    val port: Int = 19132,
    val mcpeVersion: String = "0.14.3",
    val worldName: String,
    val jsModNames: String = "",
    val jsBundleCode: String = "",
    val isHosting: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
