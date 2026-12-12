package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.cloud.BlockShort
import com.example.cloud.CloudUiState
import com.example.cloud.MediaEncodingUtils
import com.example.ui.components.CreatorAvatarBadge
import com.example.ui.components.GoogleSignInActionButton
import com.example.ui.theme.GoldAmber
import kotlinx.coroutines.launch

@Composable
fun BlockShortsScreen(
    shortsState: CloudUiState<List<BlockShort>>,
    currentUserId: String?,
    likedShortIds: Set<String>,
    subscribedCreatorIds: Set<String>,
    isPublishing: Boolean,
    onSignedIn: () -> Unit,
    onAuthError: (String) -> Unit,
    onPublishShort: (title: String, description: String, videoUrl: String, pickedVideoUri: Uri?, onDone: () -> Unit) -> Unit,
    onToggleLike: (BlockShort) -> Unit,
    onToggleSubscribe: (creatorId: String, creatorName: String) -> Unit,
    onDeleteShort: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPublishDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (shortsState) {
            CloudUiState.Unauthenticated -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = "BlockShorts Community",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sign in with Google (Gmail) at the top-right or below to watch everyone's MCPE clips, upload your own shorts, like, and subscribe.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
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
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is CloudUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortsState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is CloudUiState.Success -> {
                val shorts = shortsState.data
                if (shorts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No BlockShorts Published Yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Be the first creator to post an MCPE video clip! Everyone in BlockBox will see it.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { showPublishDialog = true },
                                    modifier = Modifier.testTag("empty_publish_short_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Publish Video")
                                }
                            }
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { shorts.size })
                    val scope = rememberCoroutineScope()

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val item = shorts[page]
                        val isActivePage = pagerState.currentPage == page
                        val isLiked = item.id in likedShortIds
                        val isSubscribed = item.userId in subscribedCreatorIds
                        val isMine = item.userId == currentUserId

                        ShortFeedPage(
                            short = item,
                            isActivePage = isActivePage,
                            isLiked = isLiked,
                            isSubscribed = isSubscribed,
                            isMine = isMine,
                            onToggleLike = { onToggleLike(item) },
                            onToggleSubscribe = { onToggleSubscribe(item.userId, item.authorName) },
                            onShare = {
                                val text = buildString {
                                    append("Watch '${item.title}' by ${item.authorName} on BlockShorts (BlockBox MCPE)!")
                                    if (!item.videoUrl.isNullOrBlank()) {
                                        append("\n${item.videoUrl}")
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share BlockShort"))
                            },
                            onDelete = if (isMine) {
                                { onDeleteShort(item.id) }
                            } else null,
                            onPrev = if (page > 0) {
                                { scope.launch { pagerState.animateScrollToPage(page - 1) } }
                            } else null,
                            onNext = if (page < shorts.lastIndex) {
                                { scope.launch { pagerState.animateScrollToPage(page + 1) } }
                            } else null
                        )
                    }
                }
            }
        }

        // Top-right Publish Video floating action pill inside BlockShorts
        if (currentUserId != null) {
            Button(
                onClick = { showPublishDialog = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .testTag("publish_short_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Post Short", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showPublishDialog) {
        PublishShortDialog(
            isPublishing = isPublishing,
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, url, uri ->
                onPublishShort(title, desc, url, uri) {
                    showPublishDialog = false
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ShortFeedPage(
    short: BlockShort,
    isActivePage: Boolean,
    isLiked: Boolean,
    isSubscribed: Boolean,
    isMine: Boolean,
    onToggleLike: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onShare: () -> Unit,
    onDelete: (() -> Unit)?,
    onPrev: (() -> Unit)?,
    onNext: (() -> Unit)?
) {
    val context = LocalContext.current
    var playMediaNow by remember(short.id, isActivePage) { mutableStateOf(isActivePage) }

    val localClipUri = remember(short.id, short.videoBase64) {
        short.videoBase64?.let { MediaEncodingUtils.writeBase64VideoToCache(context, short.id, it) }
    }
    val thumbBitmap: Bitmap? = remember(short.thumbnailBase64) {
        MediaEncodingUtils.decodeBitmapOrNull(short.thumbnailBase64)
    }

    val url = short.videoUrl?.trim().orEmpty()
    val isYoutubeLink = url.contains("youtube.com", ignoreCase = true) || url.contains("youtu.be", ignoreCase = true)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F14))
    ) {
        // 1. Media Surface
        when {
            localClipUri != null && playMediaNow -> {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(localClipUri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            url.isNotBlank() && !isYoutubeLink && playMediaNow -> {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(Uri.parse(url))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            isYoutubeLink && playMediaNow -> {
                var webViewRef by remember { mutableStateOf<WebView?>(null) }
                DisposableEffect(short.id) {
                    onDispose {
                        webViewRef?.apply {
                            stopLoading()
                            destroy()
                        }
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                            }
                            loadUrl(url)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            else -> {
                // Crisp thumbnail or dark stage preview
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap.asImageBitmap(),
                        contentDescription = short.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    FilledTonalButton(
                        onClick = { playMediaNow = true },
                        shape = CircleShape,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Video",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // 2. Bottom-left Creator Info, Subscribe, & Video Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 88.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CreatorAvatarBadge(
                    avatarBase64 = short.authorAvatarBase64,
                    fallbackName = short.authorName,
                    sizeDp = 40
                )
                Text(
                    text = "@${short.authorName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!isMine) {
                    Button(
                        onClick = onToggleSubscribe,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSubscribed) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("subscribe_btn_${short.id}")
                    ) {
                        Icon(
                            imageVector = if (isSubscribed) Icons.Default.Check else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GoldAmber.copy(alpha = 0.25f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text("Your Video", style = MaterialTheme.typography.labelSmall, color = GoldAmber)
                    }
                }
            }

            Text(
                text = short.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (short.description.isNotBlank()) {
                Text(
                    text = short.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 3. Right-side Action Column (Like, Share, Delete, Pager arrows)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onPrev != null) {
                IconButton(
                    onClick = onPrev,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous Short", tint = Color.White)
                }
            }
            if (onNext != null) {
                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next Short", tint = Color.White)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .testTag("like_short_btn_${short.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like Video",
                        tint = if (isLiked) Color(0xFFEF4444) else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = short.likesCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share Video", tint = Color.White)
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .testTag("delete_short_btn_${short.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Video", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun PublishShortDialog(
    isPublishing: Boolean,
    onDismiss: () -> Unit,
    onPublish: (title: String, description: String, videoUrl: String, pickedVideoUri: Uri?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var pickedVideoUri by remember { mutableStateOf<Uri?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) pickedVideoUri = uri
        }
    )

    AlertDialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        title = { Text("Publish to BlockShorts", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Everyone using BlockBox will be able to watch, like, and subscribe to your channel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Video Title") },
                    placeholder = { Text("MCPE 0.14.3 Secret Base Mod!") },
                    singleLine = true,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Description (Optional)") },
                    maxLines = 3,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )

                FilledTonalButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isPublishing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_short_video_btn")
                ) {
                    Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (pickedVideoUri != null) "Clip Selected (<=520KB uploads directly)"
                        else "Pick Short Clip from Device Files"
                    )
                }

                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { videoUrl = it.take(1000) },
                    label = { Text("Or Paste Video / Shorts URL") },
                    placeholder = { Text("https://youtube.com/shorts/... or .mp4 link") },
                    singleLine = true,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isPublishing && title.isNotBlank() && (pickedVideoUri != null || videoUrl.isNotBlank()),
                onClick = { onPublish(title, description, videoUrl, pickedVideoUri) },
                modifier = Modifier.testTag("confirm_publish_short_btn")
            ) {
                Text(if (isPublishing) "Publishing..." else "Publish")
            }
        },
        dismissButton = {
            TextButton(enabled = !isPublishing, onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
