package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.BlockShort
import com.example.cloud.CloudRepository
import com.example.cloud.CloudUiState
import com.example.cloud.CommunityMod
import com.example.cloud.CreatorProfile
import com.example.cloud.MediaEncodingUtils
import com.example.cloud.NetworkMonitor
import com.example.cloud.PublicServer
import com.example.cloud.authStateFlow
import com.example.data.local.ModEntity
import com.example.data.local.ServerEntity
import com.example.data.local.SkinEntity
import com.example.data.local.ToolboxConfigEntity
import com.example.data.local.WorldEntity
import com.example.data.repository.BlockBoxRepository
import com.example.mcpe.DiscoveredLanServer
import com.example.mcpe.LanServerManager
import com.example.mcpe.LaunchOutcome
import com.example.mcpe.McpeStatus
import com.example.mcpe.MinecraftDetector
import com.example.mcpe.ModPeJsEngine
import com.example.mcpe.ModSandboxState
import com.example.mcpe.ServerInviteCodec
import com.example.mcpe.ServerPingResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class BlockBoxViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: BlockBoxRepository = BlockBoxRepository(application.applicationContext),
    private val cloudRepository: CloudRepository = CloudRepository(application.applicationContext)
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val jsEngine = ModPeJsEngine(appContext)
    val lanServerManager = LanServerManager(appContext)
    private val networkMonitor = NetworkMonitor(appContext)
    private val auth = Firebase.auth

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val currentUserId: StateFlow<String?> = auth.authStateFlow()
        .map { it?.uid }
        .stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser?.uid)

    val currentUserEmail: StateFlow<String?> = auth.authStateFlow()
        .map { it?.email }
        .stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser?.email)

    val myProfile: StateFlow<CreatorProfile?> = combine(currentUserId, isOnline) { uid, online ->
        uid to online
    }.flatMapLatest { (uid, online) ->
        if (uid.isNullOrBlank() || !online) {
            flowOf(null)
        } else {
            cloudRepository.observeMyProfile(uid).catch { err ->
                val fsErr = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && err is CancellationException) throw err
                emit(null)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val shortsState: StateFlow<CloudUiState<List<BlockShort>>> = combine(currentUserId, isOnline) { uid, online ->
        uid to online
    }.flatMapLatest { (uid, online) ->
        if (uid.isNullOrBlank()) {
            flowOf(CloudUiState.Unauthenticated)
        } else if (!online) {
            flowOf(CloudUiState.Error("Offline — only Toolbox works without internet."))
        } else {
            cloudRepository.observePublicShorts(uid)
                .map<List<BlockShort>, CloudUiState<List<BlockShort>>> { CloudUiState.Success(it) }
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    val root = fsErr ?: err
                    emit(CloudUiState.Error(root.message ?: "Failed to load BlockShorts feed"))
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val communityModsState: StateFlow<CloudUiState<List<CommunityMod>>> = combine(currentUserId, isOnline) { uid, online ->
        uid to online
    }.flatMapLatest { (uid, online) ->
        if (uid.isNullOrBlank()) {
            flowOf(CloudUiState.Unauthenticated)
        } else if (!online) {
            flowOf(CloudUiState.Error("Offline — only Toolbox works without internet."))
        } else {
            cloudRepository.observeCommunityMods(uid)
                .map<List<CommunityMod>, CloudUiState<List<CommunityMod>>> { CloudUiState.Success(it) }
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    val root = fsErr ?: err
                    emit(CloudUiState.Error(root.message ?: "Failed to load Community Mods"))
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val publicServersState: StateFlow<CloudUiState<List<PublicServer>>> = combine(currentUserId, isOnline) { uid, online ->
        uid to online
    }.flatMapLatest { (uid, online) ->
        if (uid.isNullOrBlank()) {
            flowOf(CloudUiState.Unauthenticated)
        } else if (!online) {
            flowOf(CloudUiState.Error("Offline — only Toolbox works without internet."))
        } else {
            cloudRepository.observePublicServers(uid)
                .map<List<PublicServer>, CloudUiState<List<PublicServer>>> { CloudUiState.Success(it) }
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    val root = fsErr ?: err
                    emit(CloudUiState.Error(root.message ?: "Failed to load Public Servers"))
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val likedShortIds: StateFlow<Set<String>> = combine(currentUserId, isOnline) { uid, online ->
        uid to online
    }.flatMapLatest { (uid, online) ->
        if (uid.isNullOrBlank() || !online) flowOf(emptySet())
        else cloudRepository.observeLikedShortIds(uid).catch { err ->
            val fsErr = generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            emit(emptySet())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val subscribedCreatorIds: StateFlow<Set<String>> = combine(currentUserId, isOnline) { uid, online ->
        uid to online
    }.flatMapLatest { (uid, online) ->
        if (uid.isNullOrBlank() || !online) flowOf(emptySet())
        else cloudRepository.observeSubscribedCreatorIds(uid).catch { err ->
            val fsErr = generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            emit(emptySet())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val mods: StateFlow<List<ModEntity>> = repository.mods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val skins: StateFlow<List<SkinEntity>> = repository.skins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val worlds: StateFlow<List<WorldEntity>> = repository.worlds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val servers: StateFlow<List<ServerEntity>> = repository.servers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lanServers: StateFlow<List<DiscoveredLanServer>> = lanServerManager.lanServers

    val toolboxConfig: StateFlow<ToolboxConfigEntity> = repository.toolboxConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ToolboxConfigEntity())

    val sandboxState: StateFlow<ModSandboxState> = jsEngine.state

    private val _mcpeStatus = MutableStateFlow<McpeStatus>(MinecraftDetector.detect(appContext))
    val mcpeStatus: StateFlow<McpeStatus> = _mcpeStatus.asStateFlow()

    private val _launchError = MutableStateFlow<LaunchOutcome.Error?>(null)
    val launchError: StateFlow<LaunchOutcome.Error?> = _launchError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _publicIp = MutableStateFlow<String?>(null)
    val publicIp: StateFlow<String?> = _publicIp.asStateFlow()

    private val _serverPings = MutableStateFlow<Map<Int, ServerPingResult>>(emptyMap())
    val serverPings: StateFlow<Map<Int, ServerPingResult>> = _serverPings.asStateFlow()

    private val _publicServerPings = MutableStateFlow<Map<String, ServerPingResult>>(emptyMap())
    val publicServerPings: StateFlow<Map<String, ServerPingResult>> = _publicServerPings.asStateFlow()

    private val _isBusyCloudAction = MutableStateFlow(false)
    val isBusyCloudAction: StateFlow<Boolean> = _isBusyCloudAction.asStateFlow()

    private var didAutoLaunchCheck = false

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshMcpeStatus()
            if (isOnline.value) {
                lanServerManager.startDiscovery()
                _publicIp.value = lanServerManager.detectPublicIp()
            }
        }
        viewModelScope.launch {
            currentUserId.collect { uid ->
                if (!uid.isNullOrBlank() && isOnline.value) {
                    cloudRepository.ensureUserProfile()
                }
            }
        }
        viewModelScope.launch {
            toolboxConfig.collect { cfg ->
                if (!didAutoLaunchCheck && cfg.autoLaunchMcpe) {
                    didAutoLaunchCheck = true
                    if (MinecraftDetector.detect(appContext) is McpeStatus.Supported) {
                        launchMinecraft()
                    }
                }
            }
        }
    }

    fun refreshNetworkStatus() {
        val online = networkMonitor.refresh()
        if (online) {
            lanServerManager.startDiscovery()
            refreshPublicIp()
            if (!currentUserId.value.isNullOrBlank()) {
                viewModelScope.launch { cloudRepository.ensureUserProfile() }
            }
            _statusBanner.value = "Internet connected — all BlockBox features unlocked."
        } else {
            _statusBanner.value = "No internet connection — Offline Toolbox Mode active."
        }
    }

    fun refreshMcpeStatus() {
        _mcpeStatus.value = MinecraftDetector.detect(appContext)
    }

    fun onSignedInSuccess() {
        viewModelScope.launch {
            cloudRepository.ensureUserProfile()
            _statusBanner.value = "Signed in with Google (${auth.currentUser?.email ?: "Account Ready"})."
        }
    }

    fun showStatusMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun updateUserProfile(displayName: String, avatarUri: Uri?) {
        viewModelScope.launch {
            _isBusyCloudAction.value = true
            try {
                val avatarBase64 = if (avatarUri != null) {
                    runCatching { MediaEncodingUtils.encodeAvatarBase64(appContext, avatarUri) }
                        .onFailure { err ->
                            _statusBanner.value = "Failed to process image: ${err.localizedMessage}"
                            return@launch
                        }
                        .getOrNull()
                } else null

                val res = cloudRepository.updateProfile(displayName, avatarBase64)
                res.onSuccess {
                    updateToolboxConfig { it.copy(playerName = displayName.trim().ifBlank { it.playerName }) }
                    _statusBanner.value = "Profile saved!"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save profile."
                }
            } finally {
                _isBusyCloudAction.value = false
            }
        }
    }

    fun publishShort(
        title: String,
        description: String,
        videoUrl: String,
        pickedVideoUri: Uri?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusyCloudAction.value = true
            try {
                var preparedThumb: String? = null
                var preparedBase64: String? = null
                if (pickedVideoUri != null) {
                    val prepared = runCatching { MediaEncodingUtils.prepareShortVideo(appContext, pickedVideoUri) }
                        .onFailure { err ->
                            _statusBanner.value = "Failed to load selected video: ${err.localizedMessage}"
                            return@launch
                        }
                        .getOrNull() ?: return@launch

                    preparedThumb = prepared.thumbnailBase64
                    preparedBase64 = prepared.videoBase64
                    if (prepared.exceededInlineLimit && videoUrl.isBlank()) {
                        _statusBanner.value =
                            "Clip is ${(prepared.sizeBytes / 1024)}KB (max 520KB for direct file upload). Use a shorter clip or paste a video link."
                        return@launch
                    }
                }

                val profile = myProfile.value
                val authorName = profile?.displayName
                    ?: auth.currentUser?.displayName
                    ?: toolboxConfig.value.playerName
                val res = cloudRepository.publishShort(
                    title = title,
                    description = description,
                    videoUrl = videoUrl,
                    videoBase64 = preparedBase64,
                    thumbnailBase64 = preparedThumb,
                    authorName = authorName,
                    authorAvatarBase64 = profile?.avatarBase64
                )
                res.onSuccess {
                    _statusBanner.value = "Video published to BlockShorts — visible to everyone!"
                    onDone()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not publish video."
                }
            } finally {
                _isBusyCloudAction.value = false
            }
        }
    }

    fun toggleLikeShort(short: BlockShort) {
        if (currentUserId.value.isNullOrBlank()) {
            _statusBanner.value = "Sign in at the top-right to like BlockShorts."
            return
        }
        viewModelScope.launch {
            val liked = short.id in likedShortIds.value
            cloudRepository.toggleLikeShort(short.id, liked).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update like."
            }
        }
    }

    fun toggleSubscribeCreator(creatorId: String, creatorName: String) {
        val uid = currentUserId.value
        if (uid.isNullOrBlank()) {
            _statusBanner.value = "Sign in at the top-right to subscribe."
            return
        }
        if (creatorId == uid) {
            _statusBanner.value = "This is your own channel."
            return
        }
        viewModelScope.launch {
            val subscribed = creatorId in subscribedCreatorIds.value
            cloudRepository.toggleSubscribeCreator(creatorId, creatorName, subscribed)
                .onSuccess {
                    _statusBanner.value = if (subscribed) "Unsubscribed from $creatorName" else "Subscribed to $creatorName!"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update subscription."
                }
        }
    }

    fun deleteShort(shortId: String) {
        viewModelScope.launch {
            cloudRepository.deleteShort(shortId)
                .onSuccess { _statusBanner.value = "Video deleted from BlockShorts." }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Delete failed." }
        }
    }

    fun publishModToCloud(mod: ModEntity) {
        if (currentUserId.value.isNullOrBlank()) {
            _statusBanner.value = "Sign in at the top-right to publish mods."
            return
        }
        viewModelScope.launch {
            _isBusyCloudAction.value = true
            try {
                val authorName = myProfile.value?.displayName
                    ?: auth.currentUser?.displayName
                    ?: toolboxConfig.value.playerName
                cloudRepository.publishCommunityMod(
                    name = mod.name,
                    targetVersion = mod.targetVersion,
                    description = mod.description,
                    jsCode = mod.jsCode,
                    authorName = authorName
                ).onSuccess {
                    _statusBanner.value = "'${mod.name}' published to Community Mods!"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to publish mod."
                }
            } finally {
                _isBusyCloudAction.value = false
            }
        }
    }

    fun installCommunityMod(communityMod: CommunityMod) {
        viewModelScope.launch {
            repository.saveMod(
                ModEntity(
                    name = communityMod.name,
                    author = communityMod.authorName,
                    targetVersion = communityMod.targetVersion,
                    description = communityMod.description,
                    jsCode = communityMod.jsCode,
                    isEnabled = true,
                    isBuiltIn = false
                )
            )
            cloudRepository.incrementModDownload(communityMod.id)
            _statusBanner.value = "Installed & enabled '${communityMod.name}'!"
        }
    }

    fun testCommunityMod(communityMod: CommunityMod) {
        jsEngine.runModsBundle(listOf(communityMod.name to communityMod.jsCode))
        _statusBanner.value = "Running '${communityMod.name}' in 0.14.3 JS sandbox."
    }

    fun deleteCommunityMod(modId: String) {
        viewModelScope.launch {
            cloudRepository.deleteCommunityMod(modId)
                .onSuccess { _statusBanner.value = "Removed mod from Community Hub." }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Delete failed." }
        }
    }

    fun updateToolboxConfig(transform: (ToolboxConfigEntity) -> ToolboxConfigEntity) {
        viewModelScope.launch {
            val updated = transform(toolboxConfig.value)
            repository.updateToolboxConfig(updated)
        }
    }

    fun compiledToolboxScript(): String = repository.compileToolboxScript(toolboxConfig.value)

    fun launchMinecraft() {
        val status = MinecraftDetector.detect(appContext)
        _mcpeStatus.value = status
        val enabledMods = mods.value.filter { it.isEnabled }
        val activeSkin = skins.value.firstOrNull { it.isActive }
        val outcome = MinecraftDetector.prepareAndLaunchMinecraft(
            context = appContext,
            toolboxConfig = toolboxConfig.value,
            toolboxScript = compiledToolboxScript(),
            enabledMods = enabledMods,
            activeSkin = activeSkin
        )
        when (outcome) {
            is LaunchOutcome.Launched -> {
                _statusBanner.value = "MCPE ${outcome.versionName} launched (${enabledMods.size} mods + skin ready)."
            }
            is LaunchOutcome.Error -> {
                _launchError.value = outcome
            }
        }
    }

    fun applySkinAndLaunch(skin: SkinEntity) {
        viewModelScope.launch {
            repository.activateSkin(skin.id)
            val status = MinecraftDetector.detect(appContext)
            _mcpeStatus.value = status
            val enabledMods = mods.value.filter { it.isEnabled }
            val outcome = MinecraftDetector.prepareAndLaunchMinecraft(
                context = appContext,
                toolboxConfig = toolboxConfig.value,
                toolboxScript = compiledToolboxScript(),
                enabledMods = enabledMods,
                activeSkin = skin
            )
            when (outcome) {
                is LaunchOutcome.Launched -> {
                    _statusBanner.value = "'${skin.name}' applied — opening MCPE ${outcome.versionName}!"
                }
                is LaunchOutcome.Error -> {
                    _launchError.value = outcome
                }
            }
        }
    }

    fun dismissLaunchError() {
        _launchError.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun toggleMod(mod: ModEntity) {
        viewModelScope.launch {
            repository.toggleMod(mod.id, !mod.isEnabled)
        }
    }

    fun saveMod(mod: ModEntity) {
        viewModelScope.launch {
            repository.saveMod(mod)
            _statusBanner.value = "Mod saved: ${mod.name}"
        }
    }

    fun deleteMod(mod: ModEntity) {
        viewModelScope.launch {
            repository.deleteMod(mod.id)
            _statusBanner.value = "Mod deleted: ${mod.name}"
        }
    }

    fun runEnabledModsInSandbox() {
        val enabled = mods.value.filter { it.isEnabled }
        val scripts = mutableListOf<Pair<String, String>>()
        scripts.add("Toolbox 0.14.3" to compiledToolboxScript())
        enabled.forEach { scripts.add(it.name to it.jsCode) }
        jsEngine.runModsBundle(scripts)
    }

    fun runSingleModInSandbox(mod: ModEntity) {
        jsEngine.runModsBundle(listOf(mod.name to mod.jsCode))
    }

    fun importJsMod(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveDisplayName(uri) ?: "custom_mod.js"
                    val content = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read file.")
                    if (content.isBlank()) error("JS file appears to be empty.")

                    val cleanTitle = fileName.substringBeforeLast('.').replace('_', ' ')
                    ModEntity(
                        name = cleanTitle,
                        author = "Local Import",
                        targetVersion = "0.14.3",
                        description = "Imported ModPE JS script ($fileName)",
                        jsCode = content,
                        isEnabled = true,
                        isBuiltIn = false
                    )
                }
            }
            result.onSuccess { entity ->
                repository.saveMod(entity)
                _statusBanner.value = "'${entity.name}' imported and enabled."
            }.onFailure { err ->
                _statusBanner.value = "Failed to import JS mod: ${err.localizedMessage}"
            }
        }
    }

    fun activateSkin(skin: SkinEntity) {
        viewModelScope.launch {
            repository.activateSkin(skin.id)
            _statusBanner.value = "Selected skin: ${skin.name}"
        }
    }

    fun deleteSkin(skin: SkinEntity) {
        viewModelScope.launch {
            repository.deleteSkin(skin)
            _statusBanner.value = "Skin deleted: ${skin.name}"
        }
    }

    fun importSkinFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val rawName = resolveDisplayName(uri) ?: "custom_skin.png"
                    val bmp = appContext.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    } ?: error("Could not open image file.")

                    val isClassic64x32 = bmp.width == 64 && bmp.height == 32
                    val isModern64x64 = bmp.width == 64 && bmp.height == 64
                    val targetHeight = if (bmp.width > bmp.height * 1.5f) 32 else 64

                    val finalBmp = if (isClassic64x32 || isModern64x64) {
                        bmp
                    } else {
                        Bitmap.createScaledBitmap(bmp, 64, targetHeight, false).also {
                            bmp.recycle()
                        }
                    }

                    val skinsDir = File(appContext.filesDir, "skins").apply { mkdirs() }
                    val outFile = File(skinsDir, "user_skin_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { out ->
                        finalBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    finalBmp.recycle()

                    val formatLabel = if (targetHeight == 32) "64x32" else "64x64"
                    SkinEntity(
                        name = rawName.substringBeforeLast('.').ifBlank { "Custom Skin" },
                        author = "User",
                        format = formatLabel,
                        supportedVersions = "0.14.3 & 0.15.10",
                        filePath = outFile.absolutePath,
                        isActive = false,
                        isBuiltIn = false,
                        accentHex = 0xFF22D3EE
                    )
                }
            }
            result.onSuccess { skin ->
                val newId = repository.addSkin(skin).toInt()
                repository.activateSkin(newId)
                _statusBanner.value = "'${skin.name}' (${skin.format}) added and selected."
            }.onFailure { err ->
                _statusBanner.value = "Failed to import skin: ${err.localizedMessage}"
            }
        }
    }

    fun localIpAddress(): String = lanServerManager.getLocalIpAddress()

    fun refreshPublicIp() {
        viewModelScope.launch {
            val ip = lanServerManager.detectPublicIp()
            _publicIp.value = ip
            _statusBanner.value = if (ip != null) "Remote Public IP: $ip" else "Could not detect public IP (check internet)."
        }
    }

    fun pingServer(server: ServerEntity) {
        viewModelScope.launch {
            val res = lanServerManager.pingMcpeServer(server.hostIp, server.port)
            _serverPings.value = _serverPings.value + (server.id to res)
            _statusBanner.value = if (res.reachable) {
                "Online (${res.latencyMs}ms)${if (res.playersOnline.isNotBlank()) " • Players: ${res.playersOnline}" else ""}"
            } else {
                "No RakNet response on ${server.hostIp}:${server.port} (ensure host MCPE world/server & port ${server.port} are open)"
            }
        }
    }

    fun addRemoteServer(name: String, hostIp: String, port: Int, mcpeVersion: String) {
        val cleanIp = hostIp.trim()
        if (cleanIp.isBlank()) return
        viewModelScope.launch {
            val entity = ServerEntity(
                name = name.ifBlank { "Remote Server" },
                hostName = "Remote Host",
                hostIp = cleanIp,
                port = port.coerceIn(1, 65535),
                mcpeVersion = mcpeVersion,
                worldName = "Remote World",
                isHosting = false
            )
            repository.saveServer(entity)
            _statusBanner.value = "Added remote server: ${entity.name} ($cleanIp:${entity.port})"
        }
    }

    fun createWorld(name: String, seed: String, gameMode: Int, mcpeVersion: String) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "My World" }
            val zipFile = repository.buildWorldZipArchive(
                worldName = cleanName,
                seed = seed,
                gameMode = gameMode,
                mcpeVersion = mcpeVersion
            )
            val world = WorldEntity(
                name = cleanName,
                seed = seed.trim(),
                gameMode = gameMode,
                mcpeVersion = mcpeVersion,
                filePath = zipFile.absolutePath,
                isImported = false
            )
            repository.addWorld(world)
            _statusBanner.value = "Created world .zip: ${zipFile.name}"
        }
    }

    fun importWorldFromUri(uri: Uri, mcpeVersion: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveDisplayName(uri) ?: "imported_world.zip"
                    val worldsDir = File(appContext.filesDir, "worlds").apply { mkdirs() }
                    val outFile = File(worldsDir, "world_${System.currentTimeMillis()}_$fileName")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    } ?: error("Could not read .zip world file.")

                    var detectedName = fileName.substringBeforeLast('.').replace('_', ' ')
                    runCatching {
                        ZipInputStream(outFile.inputStream()).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                if (entry.name.endsWith("levelname.txt", ignoreCase = true)) {
                                    val txt = zis.bufferedReader().readText().trim()
                                    if (txt.isNotBlank()) {
                                        detectedName = txt
                                        break
                                    }
                                }
                                entry = zis.nextEntry
                            }
                        }
                    }

                    WorldEntity(
                        name = detectedName.ifBlank { "Imported World" },
                        seed = "ZIP",
                        gameMode = 0,
                        mcpeVersion = mcpeVersion,
                        filePath = outFile.absolutePath,
                        isImported = true
                    )
                }
            }
            result.onSuccess { world ->
                repository.addWorld(world)
                _statusBanner.value = "Imported .zip world: ${world.name}"
            }.onFailure { err ->
                _statusBanner.value = "Failed to import .zip world: ${err.localizedMessage}"
            }
        }
    }

    fun deleteWorld(world: WorldEntity) {
        viewModelScope.launch {
            repository.deleteWorld(world.id)
            if (world.filePath.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    runCatching { File(world.filePath).delete() }
                }
            }
        }
    }

    fun createAndOpenServer(
        serverName: String,
        hostName: String,
        hostIp: String,
        port: Int,
        mcpeVersion: String,
        world: WorldEntity,
        attachedMods: List<ModEntity>
    ) {
        viewModelScope.launch {
            val bundleJs = attachedMods.joinToString("\n\n") { mod ->
                "// === SHARED MOD: ${mod.name} (${mod.targetVersion}) ===\n${mod.jsCode}"
            }
            val modNames = attachedMods.joinToString(", ") { it.name }
            val resolvedIp = hostIp.ifBlank { _publicIp.value ?: localIpAddress() }
            val entity = ServerEntity(
                name = serverName.ifBlank { "${world.name} Server" },
                hostName = hostName.ifBlank { toolboxConfig.value.playerName },
                hostIp = resolvedIp,
                port = 19132,
                mcpeVersion = mcpeVersion,
                worldName = world.name,
                jsModNames = modNames,
                jsBundleCode = bundleJs,
                isHosting = true
            )
            val newId = repository.saveServer(entity).toInt()
            val saved = entity.copy(id = newId)
            lanServerManager.broadcastServer(saved)

            if (!currentUserId.value.isNullOrBlank() && isOnline.value) {
                val authorName = myProfile.value?.displayName
                    ?: auth.currentUser?.displayName
                    ?: toolboxConfig.value.playerName
                cloudRepository.publishPublicServer(
                    name = saved.name,
                    hostIp = saved.hostIp,
                    mcpeVersion = saved.mcpeVersion,
                    worldName = saved.worldName,
                    jsModNames = saved.jsModNames,
                    jsBundleCode = saved.jsBundleCode,
                    authorName = authorName
                ).onSuccess {
                    _statusBanner.value = "Server published PUBLIC (${saved.hostIp}:19132) for MCPE $mcpeVersion!"
                }.onFailure { err ->
                    _statusBanner.value = "Opened locally (${saved.hostIp}:19132); cloud publish failed: ${err.localizedMessage}"
                }
            } else {
                _statusBanner.value = "Server opened locally (${saved.hostIp}:19132). Sign in to publish Public!"
            }
        }
    }

    fun publishPublicServerQuick(
        serverName: String,
        mcpeVersion: String,
        onDone: () -> Unit = {}
    ) {
        if (currentUserId.value.isNullOrBlank()) {
            _statusBanner.value = "Sign in with Gmail first to publish a Public server."
            return
        }
        viewModelScope.launch {
            _isBusyCloudAction.value = true
            try {
                val resolvedIp = _publicIp.value ?: lanServerManager.detectPublicIp().also { _publicIp.value = it }
                    ?: localIpAddress()
                val enabledMods = mods.value.filter { it.isEnabled }
                val modNames = enabledMods.joinToString(", ") { it.name }
                val bundleJs = enabledMods.joinToString("\n\n") { mod ->
                    "// === SHARED MOD: ${mod.name} (${mod.targetVersion}) ===\n${mod.jsCode}"
                }
                val authorName = myProfile.value?.displayName
                    ?: auth.currentUser?.displayName
                    ?: toolboxConfig.value.playerName
                val cleanName = serverName.trim().ifBlank { "$authorName's Server" }

                cloudRepository.publishPublicServer(
                    name = cleanName,
                    hostIp = resolvedIp,
                    mcpeVersion = mcpeVersion,
                    worldName = "Public World",
                    jsModNames = modNames,
                    jsBundleCode = bundleJs,
                    authorName = authorName
                ).onSuccess {
                    val localCopy = ServerEntity(
                        name = cleanName,
                        hostName = authorName,
                        hostIp = resolvedIp,
                        port = 19132,
                        mcpeVersion = mcpeVersion,
                        worldName = "Public World",
                        jsModNames = modNames,
                        jsBundleCode = bundleJs,
                        isHosting = true
                    )
                    repository.saveServer(localCopy)
                    lanServerManager.broadcastServer(localCopy)
                    _statusBanner.value = "Server '$cleanName' is now PUBLIC ($resolvedIp:19132)!"
                    onDone()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to publish server."
                }
            } finally {
                _isBusyCloudAction.value = false
            }
        }
    }

    fun pingPublicServer(server: PublicServer) {
        viewModelScope.launch {
            val res = lanServerManager.pingMcpeServer(server.hostIp, server.port.toInt())
            _publicServerPings.value = _publicServerPings.value + (server.id to res)
            _statusBanner.value = if (res.reachable) {
                "Online (${res.latencyMs}ms)${if (res.playersOnline.isNotBlank()) " • Players: ${res.playersOnline}" else ""}"
            } else {
                "No RakNet response on ${server.hostIp}:${server.port} (launching MCPE anyway works if host is active)"
            }
        }
    }

    fun installPublicServerJsBundle(server: PublicServer) {
        if (server.jsBundleCode.isBlank()) {
            _statusBanner.value = "No JS mods attached to '${server.name}'."
            return
        }
        viewModelScope.launch {
            repository.saveMod(
                ModEntity(
                    name = "${server.name} JS Pack",
                    author = server.authorName,
                    targetVersion = server.mcpeVersion,
                    description = "Installed from Public server '${server.name}': ${server.jsModNames}",
                    jsCode = server.jsBundleCode,
                    isEnabled = true,
                    isBuiltIn = false
                )
            )
            _statusBanner.value = "Installed & enabled JS mods from '${server.name}'."
        }
    }

    fun deletePublicServer(serverId: String) {
        viewModelScope.launch {
            cloudRepository.deletePublicServer(serverId)
                .onSuccess { _statusBanner.value = "Public server removed." }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Delete failed." }
        }
    }

    fun joinPublicServerAndLaunchMcpe(server: PublicServer) {
        val asEntity = ServerEntity(
            name = server.name,
            hostName = server.authorName,
            hostIp = server.hostIp,
            port = server.port.toInt().coerceIn(1, 65535),
            mcpeVersion = server.mcpeVersion,
            worldName = server.worldName,
            jsModNames = server.jsModNames,
            jsBundleCode = server.jsBundleCode
        )
        joinServerAndLaunchMcpe(asEntity)
    }

    fun toggleServerHosting(server: ServerEntity) {
        viewModelScope.launch {
            val next = !server.isHosting
            repository.setServerHosting(server.id, next)
            if (next) {
                lanServerManager.broadcastServer(server.copy(isHosting = true))
                _statusBanner.value = "Server '${server.name}' is now broadcasting on LAN."
            } else {
                lanServerManager.stopBroadcast()
                _statusBanner.value = "Server '${server.name}' stopped broadcasting."
            }
        }
    }

    fun deleteServer(server: ServerEntity) {
        viewModelScope.launch {
            if (server.isHosting) lanServerManager.stopBroadcast()
            repository.deleteServer(server.id)
        }
    }

    fun importServerInvite(rawInvite: String) {
        val decoded = ServerInviteCodec.decode(rawInvite)
        if (decoded == null) {
            _statusBanner.value = "Invalid server invite code."
            return
        }
        viewModelScope.launch {
            repository.saveServer(decoded)
            if (decoded.jsBundleCode.isNotBlank()) {
                repository.saveMod(
                    ModEntity(
                        name = "${decoded.name} Pack",
                        author = decoded.hostName,
                        targetVersion = decoded.mcpeVersion,
                        description = "Shared JS pack from server '${decoded.name}' (${decoded.jsModNames})",
                        jsCode = decoded.jsBundleCode,
                        isEnabled = true,
                        isBuiltIn = false
                    )
                )
            }
            _statusBanner.value = "Imported server '${decoded.name}' (${decoded.mcpeVersion})."
        }
    }

    fun installServerJsBundle(server: ServerEntity) {
        if (server.jsBundleCode.isBlank()) {
            _statusBanner.value = "No JS mods attached to '${server.name}'."
            return
        }
        viewModelScope.launch {
            repository.saveMod(
                ModEntity(
                    name = "${server.name} JS Pack",
                    author = server.hostName,
                    targetVersion = server.mcpeVersion,
                    description = "Installed from server '${server.name}': ${server.jsModNames}",
                    jsCode = server.jsBundleCode,
                    isEnabled = true,
                    isBuiltIn = false
                )
            )
            _statusBanner.value = "Installed & enabled JS mods from '${server.name}'."
        }
    }

    fun joinServerAndLaunchMcpe(server: ServerEntity) {
        val status = MinecraftDetector.detect(appContext)
        _mcpeStatus.value = status
        val enabledMods = mods.value.filter { it.isEnabled }
        val activeSkin = skins.value.firstOrNull { it.isActive }
        val outcome = MinecraftDetector.prepareAndJoinServer(
            context = appContext,
            serverName = server.name,
            hostIp = server.hostIp,
            port = server.port,
            requiredVersion = server.mcpeVersion,
            toolboxScript = compiledToolboxScript(),
            enabledMods = enabledMods,
            serverExtraJs = server.jsBundleCode,
            activeSkin = activeSkin
        )
        when (outcome) {
            is LaunchOutcome.Launched -> {
                _statusBanner.value = "Opening MCPE ${outcome.versionName} -> ${server.name} (${server.hostIp}:${server.port})"
            }
            is LaunchOutcome.Error -> {
                _launchError.value = outcome
            }
        }
    }

    fun joinDiscoveredLanServer(lan: DiscoveredLanServer) {
        val asServer = ServerEntity(
            name = lan.serverName,
            hostName = lan.hostName,
            hostIp = lan.hostIp,
            port = lan.port,
            mcpeVersion = lan.mcpeVersion,
            worldName = lan.worldName,
            jsModNames = lan.jsModNames
        )
        joinServerAndLaunchMcpe(asServer)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    override fun onCleared() {
        super.onCleared()
        jsEngine.destroy()
        lanServerManager.destroy()
        networkMonitor.destroy()
    }
}
