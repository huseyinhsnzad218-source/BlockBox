package com.example.mcpe

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ModConsoleLog(
    val id: Long = System.nanoTime(),
    val level: LogLevel,
    val message: String
) {
    enum class LogLevel { CHAT, SYSTEM, ACTION, ERROR }
}

data class ModSandboxState(
    val isReady: Boolean = false,
    val loadedScriptCount: Int = 0,
    val playerX: Double = 128.0,
    val playerY: Double = 68.0,
    val playerZ: Double = -44.0,
    val health: Int = 20,
    val gameMode: Int = 0,
    val canFly: Boolean = false,
    val worldTime: Int = 1000,
    val gameSpeed: Int = 20,
    val tipMessage: String = "",
    val inventorySummary: List<String> = emptyList(),
    val logs: List<ModConsoleLog> = emptyList()
)

class ModPeJsEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(ModSandboxState(isReady = true))
    val state: StateFlow<ModSandboxState> = _state.asStateFlow()

    private var webView: WebView? = null
    private var isPageLoaded = false
    private val pendingScripts = mutableListOf<String>()

    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureWebView(): WebView {
        webView?.let { return it }
        val wv = WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            addJavascriptInterface(ModPeBridge(), "AndroidModPE")
            webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    isPageLoaded = true
                    val queued = pendingScripts.toList()
                    pendingScripts.clear()
                    queued.forEach { script ->
                        view?.evaluateJavascript(script, null)
                    }
                }
            }
            loadDataWithBaseURL("https://modpe.local/", "<html><body></body></html>", "text/html", "UTF-8", null)
        }
        webView = wv
        return wv
    }

    private fun evaluateWhenReady(js: String) {
        val wv = ensureWebView()
        if (isPageLoaded) {
            wv.evaluateJavascript(js, null)
        } else {
            pendingScripts.add(js)
        }
    }

    fun runModsBundle(scripts: List<Pair<String, String>>) {
        mainHandler.post {
            _state.update {
                it.copy(
                    loadedScriptCount = scripts.size,
                    logs = listOf(
                        ModConsoleLog(
                            level = ModConsoleLog.LogLevel.SYSTEM,
                            message = "Starting ModPE 0.14.3 JS engine (${scripts.size} scripts)..."
                        )
                    ),
                    inventorySummary = emptyList()
                )
            }

            val fullJs = buildString {
                appendLine(MODPE_SHIM_JS)
                scripts.forEach { (name, code) ->
                    appendLine("try {")
                    appendLine(code)
                    appendLine("  AndroidModPE.logSystem('Loaded: ' + ${quoteJs(name)});")
                    appendLine("} catch (err) {")
                    appendLine("  AndroidModPE.logError(${quoteJs(name)} + ': ' + err.message);")
                    appendLine("}")
                }
                appendLine("if (typeof newLevel === 'function') { try { newLevel(); } catch(e) { AndroidModPE.logError('newLevel: ' + e.message); } }")
            }

            evaluateWhenReady(fullJs)
        }
    }

    fun dispatchProcCmd(rawCommand: String) {
        val cleanCmd = rawCommand.trim().removePrefix("/")
        if (cleanCmd.isBlank()) return
        mainHandler.post {
            appendLog(ModConsoleLog.LogLevel.SYSTEM, "Command -> /$cleanCmd")
            val js = """
                if (typeof procCmd === 'function') {
                    try { procCmd(${quoteJs(cleanCmd)}); }
                    catch(e) { AndroidModPE.logError('procCmd: ' + e.message); }
                } else {
                    AndroidModPE.logError('No procCmd() handler defined in active mods.');
                }
            """.trimIndent()
            evaluateWhenReady(js)
        }
    }

    fun dispatchUseItem(x: Int = 129, y: Int = 67, z: Int = -44, itemId: Int = 278, blockId: Int = 1, side: Int = 1) {
        mainHandler.post {
            appendLog(ModConsoleLog.LogLevel.ACTION, "useItem($x, $y, $z, item=$itemId, block=$blockId)")
            val js = """
                if (typeof useItem === 'function') {
                    try { useItem($x, $y, $z, $itemId, $blockId, $side); }
                    catch(e) { AndroidModPE.logError('useItem: ' + e.message); }
                } else {
                    AndroidModPE.logSystem('No useItem() hook found.');
                }
            """.trimIndent()
            evaluateWhenReady(js)
        }
    }

    fun dispatchModTick() {
        mainHandler.post {
            val js = """
                if (typeof modTick === 'function') {
                    try { modTick(); }
                    catch(e) { AndroidModPE.logError('modTick: ' + e.message); }
                } else {
                    AndroidModPE.logSystem('No modTick() hook found.');
                }
            """.trimIndent()
            evaluateWhenReady(js)
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }

    fun destroy() {
        mainHandler.post {
            pendingScripts.clear()
            isPageLoaded = false
            webView?.destroy()
            webView = null
        }
    }

    private fun appendLog(level: ModConsoleLog.LogLevel, message: String) {
        val clean = message.replace(Regex("§[0-9a-fklmnor]"), "")
        _state.update { current ->
            val updated = (current.logs + ModConsoleLog(level = level, message = clean)).takeLast(80)
            current.copy(logs = updated)
        }
    }

    private fun quoteJs(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "\\n")
            .replace("\r", "")
        return "'$escaped'"
    }

    inner class ModPeBridge {
        @JavascriptInterface
        fun clientMessage(msg: String) {
            appendLog(ModConsoleLog.LogLevel.CHAT, msg)
        }

        @JavascriptInterface
        fun logSystem(msg: String) {
            appendLog(ModConsoleLog.LogLevel.SYSTEM, msg)
        }

        @JavascriptInterface
        fun logAction(msg: String) {
            appendLog(ModConsoleLog.LogLevel.ACTION, msg)
        }

        @JavascriptInterface
        fun logError(msg: String) {
            appendLog(ModConsoleLog.LogLevel.ERROR, msg)
        }

        @JavascriptInterface
        fun addItemInventory(id: Int, count: Int, damage: Int) {
            _state.update { cur ->
                val itemEntry = "ID:$id x$count (data:$damage)"
                cur.copy(inventorySummary = (cur.inventorySummary + itemEntry).takeLast(12))
            }
            appendLog(ModConsoleLog.LogLevel.ACTION, "Added to inventory: ID $id x$count")
        }

        @JavascriptInterface
        fun setPosition(x: Double, y: Double, z: Double) {
            _state.update { it.copy(playerX = x, playerY = y, playerZ = z) }
            appendLog(ModConsoleLog.LogLevel.ACTION, "Position updated: ${x.toInt()}, ${y.toInt()}, ${z.toInt()}")
        }

        @JavascriptInterface
        fun setHealth(hp: Int) {
            _state.update { it.copy(health = hp.coerceIn(0, 20)) }
        }

        @JavascriptInterface
        fun setCanFly(canFly: Boolean) {
            _state.update { it.copy(canFly = canFly) }
        }

        @JavascriptInterface
        fun setGameMode(mode: Int) {
            _state.update { it.copy(gameMode = mode) }
        }

        @JavascriptInterface
        fun setTime(time: Int) {
            _state.update { it.copy(worldTime = time) }
        }

        @JavascriptInterface
        fun setGameSpeed(ticks: Int) {
            _state.update { it.copy(gameSpeed = ticks) }
        }

        @JavascriptInterface
        fun showTipMessage(msg: String) {
            _state.update { it.copy(tipMessage = msg.replace(Regex("§[0-9a-fklmnor]"), "")) }
        }
    }

    companion object {
        private val MODPE_SHIM_JS = """
            var _px = 128.0, _py = 68.0, _pz = -44.0;
            var _hp = 20, _gm = 0, _fly = false, _time = 1000;
            var _tiles = {};
            function clientMessage(m) { AndroidModPE.clientMessage(String(m)); }
            function print(m) { AndroidModPE.logSystem(String(m)); }
            function preventDefault() { AndroidModPE.logAction('preventDefault()'); }
            function getPlayerEnt() { return 1; }
            function getPlayerX() { return _px; }
            function getPlayerY() { return _py; }
            function getPlayerZ() { return _pz; }
            function setPosition(ent, x, y, z) { _px = x; _py = y; _pz = z; AndroidModPE.setPosition(x, y, z); }
            function addItemInventory(id, count, dmg) { AndroidModPE.addItemInventory(id|0, count|0, (dmg||0)|0); }
            function getTile(x, y, z) { return _tiles[x+','+y+','+z] || 1; }
            function setTile(x, y, z, id, d) { _tiles[x+','+y+','+z] = id; AndroidModPE.logAction('Block set ('+x+','+y+','+z+') -> ID:'+id); }
            function explode(x, y, z, r) { AndroidModPE.logAction('Explosion @ ('+x+','+y+','+z+') radius=' + r); }

            var ModPE = {
              setItem: function(id, tex, off, name, stack) { AndroidModPE.logAction('Custom Item: ' + name + ' (ID:' + id + ')'); },
              setFoodItem: function(id, tex, off, halfHearts, name, stack) { AndroidModPE.logAction('Custom Food: ' + name); },
              overrideTexture: function(f, u) { AndroidModPE.logAction('Texture overridden: ' + f); },
              setGameSpeed: function(t) { AndroidModPE.setGameSpeed(t|0); },
              setFov: function(f) { AndroidModPE.logAction('FOV: ' + f); },
              showTipMessage: function(m) { AndroidModPE.showTipMessage(String(m)); },
              langEdit: function(k, v) { AndroidModPE.logAction('Lang: ' + k + '=' + v); }
            };
            var Level = {
              setTile: function(x,y,z,id,d) { setTile(x,y,z,id,d); },
              getTile: function(x,y,z) { return getTile(x,y,z); },
              getData: function(x,y,z) { return 0; },
              setTime: function(t) { _time = t|0; AndroidModPE.setTime(_time); },
              getTime: function() { return _time; },
              setGameMode: function(m) { _gm = m|0; AndroidModPE.setGameMode(_gm); },
              setRainLevel: function(r) { AndroidModPE.logAction('Rain level: ' + r); },
              spawnMob: function(x,y,z,id,tex) { AndroidModPE.logAction('Mob spawned ID:' + id + ' @ ' + x + ',' + y + ',' + z); return 99; },
              dropItem: function(x,y,z,r,id,cnt,d) { AndroidModPE.logAction('Dropped item ID:' + id + ' x' + (cnt||1)); },
              explode: function(x,y,z,r) { explode(x,y,z,r); },
              playSound: function(x,y,z,s,v,p) { AndroidModPE.logAction('Sound: ' + s); }
            };
            var Player = {
              getEntity: function() { return 1; },
              getX: function() { return _px; },
              getY: function() { return _py; },
              getZ: function() { return _pz; },
              setHealth: function(h) { _hp = h|0; AndroidModPE.setHealth(_hp); },
              getHealth: function() { return _hp; },
              setCanFly: function(b) { _fly = !!b; AndroidModPE.setCanFly(_fly); },
              canFly: function() { return _fly; },
              isFlying: function() { return _fly; },
              getCarriedItem: function() { return 278; },
              getCarriedItemCount: function() { return 1; },
              addItemCreativeInv: function(id,cnt,d) { AndroidModPE.logAction('Creative inv +ID:' + id); }
            };
            var Entity = {
              spawnMob: function(x,y,z,id,tex) { return Level.spawnMob(x,y,z,id,tex); },
              setPosition: function(e,x,y,z) { setPosition(e,x,y,z); },
              setHealth: function(e,h) { if(e===1) Player.setHealth(h); },
              addEffect: function(e,id,dur,amp,amb,par) { AndroidModPE.logAction('Effect applied ID:' + id + ' Amp:' + amp); },
              removeAllEffects: function(e) { AndroidModPE.logAction('All effects cleared'); }
            };
            var Item = {
              addCraftRecipe: function(id,cnt,dmg,ing) { AndroidModPE.logAction('Craft recipe added ID:' + id); },
              addShapedRecipe: function(id,cnt,dmg,shape,ing) { AndroidModPE.logAction('Shaped recipe ID:' + id); },
              addFurnaceRecipe: function(inId,outId,dmg) { AndroidModPE.logAction('Furnace recipe: ' + inId + ' -> ' + outId); }
            };
            var Block = {
              defineBlock: function(id,name,tex,mat,opaque,shape) { AndroidModPE.logAction('Custom Block defined: ' + name + ' (ID:' + id + ')'); },
              setDestroyTime: function(id,t) {},
              setLightLevel: function(id,l) {}
            };
            var Server = {
              sendChat: function(m) { clientMessage(m); }
            };
        """.trimIndent()
    }
}
