package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PixelSkinPreview(
    filePath: String,
    showBack: Boolean = false,
    modifier: Modifier = Modifier
) {
    val skinBitmap: ImageBitmap? = remember(filePath) {
        runCatching {
            val file = File(filePath)
            if (file.exists()) {
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            } else null
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        if (skinBitmap != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val is64x64 = skinBitmap.height >= 64
                // Total character grid: 16px wide (4 arm + 8 torso + 4 arm), 32px tall (8 head + 12 body + 12 leg)
                val unit = minOf(size.width / 16f, size.height / 32f)
                val totalW = unit * 16f
                val totalH = unit * 32f
                val ox = (size.width - totalW) / 2f
                val oy = (size.height - totalH) / 2f

                fun drawPart(sx: Int, sy: Int, sw: Int, sh: Int, dx: Float, dy: Float, dw: Float, dh: Float) {
                    if (sx + sw > skinBitmap.width || sy + sh > skinBitmap.height) return
                    drawImage(
                        image = skinBitmap,
                        srcOffset = IntOffset(sx, sy),
                        srcSize = IntSize(sw, sh),
                        dstOffset = IntOffset((ox + dx * unit).roundToInt(), (oy + dy * unit).roundToInt()),
                        dstSize = IntSize((dw * unit).roundToInt().coerceAtLeast(1), (dh * unit).roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.None
                    )
                }

                if (!showBack) {
                    // Head + Hat front
                    drawPart(8, 8, 8, 8, 4f, 0f, 8f, 8f)
                    drawPart(40, 8, 8, 8, 4f, 0f, 8f, 8f)
                    // Torso front
                    drawPart(20, 20, 8, 12, 4f, 8f, 8f, 12f)
                    // Right Arm
                    drawPart(44, 20, 4, 12, 0f, 8f, 4f, 12f)
                    // Left Arm
                    if (is64x64) {
                        drawPart(36, 52, 4, 12, 12f, 8f, 4f, 12f)
                    } else {
                        drawPart(44, 20, 4, 12, 12f, 8f, 4f, 12f)
                    }
                    // Right Leg
                    drawPart(4, 20, 4, 12, 4f, 20f, 4f, 12f)
                    // Left Leg
                    if (is64x64) {
                        drawPart(20, 52, 4, 12, 8f, 20f, 4f, 12f)
                    } else {
                        drawPart(4, 20, 4, 12, 8f, 20f, 4f, 12f)
                    }
                } else {
                    // Head + Hat back
                    drawPart(24, 8, 8, 8, 4f, 0f, 8f, 8f)
                    drawPart(56, 8, 8, 8, 4f, 0f, 8f, 8f)
                    // Torso back
                    drawPart(32, 20, 8, 12, 4f, 8f, 8f, 12f)
                    // Arms back
                    drawPart(52, 20, 4, 12, 0f, 8f, 4f, 12f)
                    if (is64x64) {
                        drawPart(44, 52, 4, 12, 12f, 8f, 4f, 12f)
                    } else {
                        drawPart(52, 20, 4, 12, 12f, 8f, 4f, 12f)
                    }
                    // Legs back
                    drawPart(12, 20, 4, 12, 4f, 20f, 4f, 12f)
                    if (is64x64) {
                        drawPart(28, 52, 4, 12, 8f, 20f, 4f, 12f)
                    } else {
                        drawPart(12, 20, 4, 12, 8f, 20f, 4f, 12f)
                    }
                }
            }
        }
    }
}

@Composable
fun PixelSkinHeadAvatar(
    filePath: String,
    modifier: Modifier = Modifier
) {
    val skinBitmap: ImageBitmap? = remember(filePath) {
        runCatching {
            val file = File(filePath)
            if (file.exists()) {
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            } else null
        }.getOrNull()
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
    ) {
        if (skinBitmap != null && skinBitmap.width >= 48 && skinBitmap.height >= 16) {
            val dst = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
            drawImage(
                image = skinBitmap,
                srcOffset = IntOffset(8, 8),
                srcSize = IntSize(8, 8),
                dstOffset = IntOffset.Zero,
                dstSize = dst,
                filterQuality = FilterQuality.None
            )
            drawImage(
                image = skinBitmap,
                srcOffset = IntOffset(40, 8),
                srcSize = IntSize(8, 8),
                dstOffset = IntOffset.Zero,
                dstSize = dst,
                filterQuality = FilterQuality.None
            )
        }
    }
}
