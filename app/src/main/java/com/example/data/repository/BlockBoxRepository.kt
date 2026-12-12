package com.example.data.repository

import android.content.Context
import com.example.data.factory.SkinFactory
import com.example.data.local.AppDatabase
import com.example.data.local.ModEntity
import com.example.data.local.ServerEntity
import com.example.data.local.SkinEntity
import com.example.data.local.ToolboxConfigEntity
import com.example.data.local.WorldEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BlockBoxRepository(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context)
) {
    val mods: Flow<List<ModEntity>> = db.modDao().observeMods()
    val skins: Flow<List<SkinEntity>> = db.skinDao().observeSkins()
    val worlds: Flow<List<WorldEntity>> = db.worldDao().observeWorlds()
    val servers: Flow<List<ServerEntity>> = db.serverDao().observeServers()
    val toolboxConfig: Flow<ToolboxConfigEntity> = db.toolboxDao().observeConfig().map {
        it ?: ToolboxConfigEntity()
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (db.modDao().countMods() == 0) {
            db.modDao().insertAll(defaultMods0143())
        }
        if (db.skinDao().countSkins() == 0) {
            val paths = SkinFactory.generateSkinFiles(context)
            val builtIns = SkinFactory.builtInSpecs.mapIndexed { idx, spec ->
                SkinEntity(
                    name = spec.name,
                    author = spec.author,
                    format = spec.format,
                    supportedVersions = "0.14.3 & 0.15.10",
                    filePath = paths[spec.fileName].orEmpty(),
                    isActive = idx == 0,
                    isBuiltIn = true,
                    accentHex = spec.accentHex
                )
            }
            db.skinDao().insertAll(builtIns)
        }
        if (db.toolboxDao().observeConfig().firstOrNull() == null) {
            db.toolboxDao().upsertConfig(ToolboxConfigEntity())
        }
    }

    suspend fun toggleMod(id: Int, enabled: Boolean) = db.modDao().setEnabled(id, enabled)

    suspend fun saveMod(mod: ModEntity) {
        if (mod.id == 0) db.modDao().insertMod(mod) else db.modDao().updateMod(mod)
    }

    suspend fun deleteMod(id: Int) = db.modDao().deleteById(id)

    suspend fun activateSkin(id: Int) = db.skinDao().activateSkin(id)

    suspend fun addSkin(skin: SkinEntity): Long = db.skinDao().insertSkin(skin)

    suspend fun deleteSkin(skin: SkinEntity) {
        db.skinDao().deleteById(skin.id)
        if (!skin.isBuiltIn && skin.filePath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching { File(skin.filePath).delete() }
            }
        }
    }

    suspend fun addWorld(world: WorldEntity): Long = db.worldDao().insertWorld(world)

    suspend fun deleteWorld(id: Int) = db.worldDao().deleteById(id)

    suspend fun saveServer(server: ServerEntity): Long = db.serverDao().insertServer(server)

    suspend fun setServerHosting(id: Int, hosting: Boolean) = db.serverDao().setHosting(id, hosting)

    suspend fun deleteServer(id: Int) = db.serverDao().deleteById(id)

    suspend fun updateToolboxConfig(config: ToolboxConfigEntity) = db.toolboxDao().upsertConfig(config)

    fun compileToolboxScript(config: ToolboxConfigEntity): String {
        val timeVal = when (config.timePreset) {
            "MORNING" -> 1000
            "NOON" -> 6000
            "SUNSET" -> 12500
            "NIGHT" -> 18000
            else -> 1000
        }
        val speedVal = String.format(java.util.Locale.US, "%.1f", config.speedMultiplier)
        return buildString {
            appendLine("// BlockBox 0.14.3 Toolbox Generated ModPE Script")
            appendLine("function newLevel() {")
            appendLine("  Level.setGameMode(${config.gameMode});")
            appendLine("  Level.setTime($timeVal);")
            appendLine("  Level.setRainLevel(${if (config.weatherRain) "1.0" else "0.0"});")
            appendLine("  Player.setCanFly(${config.flyEnabled});")
            appendLine("  ModPE.setGameSpeed(${(20 * config.speedMultiplier).toInt()});")
            if (config.nightVision) {
                appendLine("  Entity.addEffect(Player.getEntity(), 16, 99999, 1, false, false);")
            }
            if (config.jumpBoost) {
                appendLine("  Entity.addEffect(Player.getEntity(), 8, 99999, 2, false, false);")
            }
            appendLine("  clientMessage('§a[BlockBox 0.14.3] §fToolbox settings loaded (Speed: ${speedVal}x)');")
            appendLine("}")
            if (config.showCoordsHud || config.killAura || config.xRayMode || config.fullBright) {
                appendLine("function modTick() {")
                if (config.showCoordsHud) {
                    appendLine("  ModPE.showTipMessage('X:' + Math.floor(Player.getX()) + ' Y:' + Math.floor(Player.getY()) + ' Z:' + Math.floor(Player.getZ()));")
                }
                if (config.killAura) {
                    appendLine("  // KillAura 0.14.3 scan loop active")
                }
                appendLine("}")
            }
        }
    }

    private fun defaultMods0143(): List<ModEntity> = listOf(
        ModEntity(
            name = "Commands & Items Pack (0.14.3)",
            author = "BlockBox Core",
            targetVersion = "0.14.3",
            description = "Quick ModPE 0.14.3 command suite with /give, /tp, /heal, and /fly.",
            isEnabled = true,
            isBuiltIn = true,
            jsCode = """
// ModPE 0.14.3 Command Pack
function newLevel() {
  clientMessage("§a[CommandPack] §f0.14.3 active! Type /help for commands.");
}

function procCmd(cmd) {
  var p = cmd.split(" ");
  if (p[0] == "help") {
    clientMessage("§eCommands: /give <id> <count>, /tp <x> <y> <z>, /heal, /fly");
  } else if (p[0] == "give" && p.length >= 2) {
    var id = parseInt(p[1]);
    var count = p.length >= 3 ? parseInt(p[2]) : 1;
    addItemInventory(id, count, 0);
    clientMessage("§aItem given: ID=" + id + " x" + count);
  } else if (p[0] == "tp" && p.length >= 4) {
    setPosition(getPlayerEnt(), parseFloat(p[1]), parseFloat(p[2]), parseFloat(p[3]));
    clientMessage("§bTeleported to: " + p[1] + ", " + p[2] + ", " + p[3]);
  } else if (p[0] == "heal") {
    Player.setHealth(20);
    clientMessage("§cHealth fully restored!");
  } else if (p[0] == "fly") {
    var canFly = !Player.canFly();
    Player.setCanFly(canFly);
    clientMessage("§aFlight mode: " + (canFly ? "ON" : "OFF"));
  }
}
            """.trimIndent()
        ),
        ModEntity(
            name = "Super Diamond Pickaxe",
            author = "MCPE Modder",
            targetVersion = "0.14.3",
            description = "Instantly breaks tapped blocks with a Diamond Pickaxe (ID 278) and drops a diamond.",
            isEnabled = false,
            isBuiltIn = true,
            jsCode = """
// Super Pickaxe 0.14.3
function useItem(x, y, z, itemId, blockId, side) {
  if (itemId == 278 && blockId != 7) {
    Level.setTile(x, y, z, 0, 0);
    Level.dropItem(x + 0.5, y + 0.5, z + 0.5, 0, 264, 1, 0);
    clientMessage("§b[SuperPick] §fBlock broken, +1 Diamond!");
  }
}
            """.trimIndent()
        ),
        ModEntity(
            name = "TNT Lightning Wand",
            author = "RedstoneLab",
            targetVersion = "0.14.3",
            description = "Triggers an explosion and spawns a Creeper at tapped coordinates using a Stick (ID 280).",
            isEnabled = false,
            isBuiltIn = true,
            jsCode = """
// Lightning & Explosion Wand (0.14.3)
function useItem(x, y, z, itemId, blockId, side) {
  if (itemId == 280) {
    Level.explode(x, y, z, 3.5);
    Level.spawnMob(x, y + 1, z, 33, "mob/creeper.png");
    clientMessage("§c[Wand] §fExplosion triggered! X:" + x + " Y:" + y + " Z:" + z);
  }
}
            """.trimIndent()
        )
    )

    suspend fun buildWorldZipArchive(
        worldName: String,
        seed: String,
        gameMode: Int,
        mcpeVersion: String
    ): File = withContext(Dispatchers.IO) {
        val safeName = worldName.trim().ifBlank { "New_World" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
        val worldsDir = File(context.filesDir, "worlds").apply { mkdirs() }
        val zipFile = File(worldsDir, "${safeName}_${System.currentTimeMillis()}.zip")
        val metaJson = JSONObject().apply {
            put("name", worldName.trim().ifBlank { "New World" })
            put("seed", seed.trim())
            put("gameMode", gameMode)
            put("mcpeVersion", mcpeVersion)
            put("createdAt", System.currentTimeMillis())
        }
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            val folderPrefix = "$safeName/"
            zos.putNextEntry(ZipEntry("${folderPrefix}levelname.txt"))
            zos.write(worldName.trim().ifBlank { "New World" }.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("${folderPrefix}world_manifest.json"))
            zos.write(metaJson.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        zipFile
    }
}
