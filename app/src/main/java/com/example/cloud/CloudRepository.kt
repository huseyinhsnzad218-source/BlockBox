package com.example.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    suspend fun ensureUserProfile(): Result<CreatorProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: CreatorProfile(id = uid, userId = uid, displayName = defaultDisplayName())
                Result.success(existing)
            } else {
                val name = defaultDisplayName()
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to name,
                    "subscribersCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    CreatorProfile(
                        id = uid,
                        userId = uid,
                        displayName = name,
                        subscribersCount = 0L
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun defaultDisplayName(): String {
        val user = auth.currentUser
        val fromName = user?.displayName?.trim()?.take(40)
        if (!fromName.isNullOrBlank()) return fromName
        val fromEmail = user?.email?.substringBefore('@')?.trim()?.take(40)
        if (!fromEmail.isNullOrBlank()) return fromEmail
        return "BlockPlayer"
    }

    fun observeMyProfile(userId: String): Flow<CreatorProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicShorts(currentUserId: String): Flow<List<BlockShort>> = flow {
        val path = "shorts"
        emitAll(
            db.collection("shorts")
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockShort::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCommunityMods(currentUserId: String): Flow<List<CommunityMod>> = flow {
        val path = "community_mods"
        emitAll(
            db.collection("community_mods")
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityMod::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedShortIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/liked_shorts"
        emitAll(
            db.collection("users").document(userId).collection("liked_shorts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubscribedCreatorIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/subscriptions"
        emitAll(
            db.collection("users").document(userId).collection("subscriptions")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfile(displayName: String, avatarBase64: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(40)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarBase64.isNullOrBlank()) {
                    require(avatarBase64.length <= 90_000) { "Avatar image too large." }
                    updates["avatarBase64"] = avatarBase64
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "subscribersCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarBase64.isNullOrBlank()) {
                    require(avatarBase64.length <= 90_000) { "Avatar image too large." }
                    payload["avatarBase64"] = avatarBase64
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishShort(
        title: String,
        description: String,
        videoUrl: String?,
        videoBase64: String?,
        thumbnailBase64: String?,
        authorName: String,
        authorAvatarBase64: String?
    ): Result<Unit> {
        var docPath = "shorts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanDesc = description.trim().take(500)
            val cleanName = authorName.trim().ifBlank { defaultDisplayName() }.take(40)
            val cleanUrl = videoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            require(cleanTitle.isNotEmpty()) { "Video title is required." }
            require(!cleanUrl.isNullOrBlank() || !videoBase64.isNullOrBlank()) {
                "Pick a short video clip (<=520KB) or provide a video link."
            }

            // Ensure creator profile exists so others can subscribe to this creator
            ensureUserProfile()

            val docRef = db.collection("shorts").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("authorName", cleanName)
                authorAvatarBase64?.takeIf { it.length <= 90_000 }?.let { put("authorAvatarBase64", it) }
                put("title", cleanTitle)
                cleanDesc.takeIf { it.isNotEmpty() }?.let { put("description", it) }
                cleanUrl?.let { put("videoUrl", it) }
                videoBase64?.takeIf { it.length <= 750_000 }?.let { put("videoBase64", it) }
                thumbnailBase64?.takeIf { it.length <= 120_000 }?.let { put("thumbnailBase64", it) }
                put("likesCount", 0L)
                put("isPublic", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeShort(shortId: String, currentlyLiked: Boolean): Result<Unit> {
        val path = "shorts/$shortId"
        return try {
            val uid = requireUserId()
            require(shortId.isNotBlank()) { "Invalid short ID" }
            val shortRef = db.collection("shorts").document(shortId)
            val likeRef = db.collection("users").document(uid).collection("liked_shorts").document(shortId)

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    shortRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "shortId" to shortId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    shortRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscribeCreator(
        creatorId: String,
        creatorName: String,
        currentlySubscribed: Boolean
    ): Result<Unit> {
        val path = "users/$creatorId"
        return try {
            val uid = requireUserId()
            require(creatorId.isNotBlank() && creatorId != uid) { "Cannot subscribe to yourself." }
            val creatorRef = db.collection("users").document(creatorId)
            val subRef = db.collection("users").document(uid).collection("subscriptions").document(creatorId)

            val batch = db.batch()
            if (currentlySubscribed) {
                batch.delete(subRef)
                batch.update(
                    creatorRef,
                    mapOf(
                        "subscribersCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    subRef,
                    mapOf(
                        "creatorId" to creatorId,
                        "creatorName" to creatorName.trim().ifBlank { "Creator" }.take(40),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    creatorRef,
                    mapOf(
                        "subscribersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShort(shortId: String): Result<Unit> {
        val path = "shorts/$shortId"
        return try {
            requireUserId()
            require(shortId.isNotBlank())
            db.collection("shorts").document(shortId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishCommunityMod(
        name: String,
        targetVersion: String,
        description: String,
        jsCode: String,
        authorName: String
    ): Result<Unit> {
        var docPath = "community_mods"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanDesc = description.trim().ifBlank { "ModPE $targetVersion script" }.take(400)
            val cleanCode = jsCode.trim().take(100_000)
            val cleanAuthor = authorName.trim().ifBlank { defaultDisplayName() }.take(40)
            val validVersion = if (targetVersion == "0.15.10") "0.15.10" else "0.14.3"
            require(cleanName.isNotEmpty() && cleanCode.isNotEmpty()) { "Mod name and JS code are required." }

            val docRef = db.collection("community_mods").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to cleanAuthor,
                "name" to cleanName,
                "targetVersion" to validVersion,
                "description" to cleanDesc,
                "jsCode" to cleanCode,
                "downloadsCount" to 0L,
                "isPublic" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementModDownload(modId: String): Result<Unit> {
        val path = "community_mods/$modId"
        return try {
            requireUserId()
            require(modId.isNotBlank())
            db.collection("community_mods").document(modId)
                .update(
                    mapOf(
                        "downloadsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityMod(modId: String): Result<Unit> {
        val path = "community_mods/$modId"
        return try {
            requireUserId()
            require(modId.isNotBlank())
            db.collection("community_mods").document(modId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePublicServers(currentUserId: String): Flow<List<PublicServer>> = flow {
        val path = "public_servers"
        emitAll(
            db.collection("public_servers")
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicServer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun publishPublicServer(
        name: String,
        hostIp: String,
        mcpeVersion: String,
        worldName: String,
        jsModNames: String,
        jsBundleCode: String,
        authorName: String
    ): Result<Unit> {
        var docPath = "public_servers"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanIp = hostIp.trim().take(64)
            val validVersion = if (mcpeVersion == "0.15.10") "0.15.10" else "0.14.3"
            val cleanWorld = worldName.trim().ifBlank { "Public World" }.take(80)
            val cleanAuthor = authorName.trim().ifBlank { defaultDisplayName() }.take(40)
            require(cleanName.isNotEmpty()) { "Server name is required." }
            require(cleanIp.length >= 3) { "Valid Public IP is required." }

            val docRef = db.collection("public_servers").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("authorName", cleanAuthor)
                put("name", cleanName)
                put("hostIp", cleanIp)
                put("port", 19132L)
                put("mcpeVersion", validVersion)
                put("worldName", cleanWorld)
                jsModNames.trim().take(300).takeIf { it.isNotEmpty() }?.let { put("jsModNames", it) }
                jsBundleCode.trim().take(100_000).takeIf { it.isNotEmpty() }?.let { put("jsBundleCode", it) }
                put("isPublic", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePublicServer(serverId: String): Result<Unit> {
        val path = "public_servers/$serverId"
        return try {
            requireUserId()
            require(serverId.isNotBlank())
            db.collection("public_servers").document(serverId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun extractFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
