package com.example.data.factory

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import java.io.File
import java.io.FileOutputStream

object SkinFactory {

    data class BuiltInSkinSpec(
        val fileName: String,
        val name: String,
        val author: String,
        val format: String,
        val accentHex: Long,
        val skinTone: Int,
        val hairColor: Int,
        val eyeColor: Int,
        val shirtPrimary: Int,
        val shirtSecondary: Int,
        val pantsColor: Int,
        val shoesColor: Int,
        val hasVisor: Boolean = false
    )

    val builtInSpecs = listOf(
        BuiltInSkinSpec(
            fileName = "skin_emerald_knight.png",
            name = "Emerald Knight",
            author = "BlockBox Studio",
            format = "64x64",
            accentHex = 0xFF22C55E,
            skinTone = Color.rgb(225, 182, 148),
            hairColor = Color.rgb(22, 30, 38),
            eyeColor = Color.rgb(34, 197, 94),
            shirtPrimary = Color.rgb(22, 163, 74),
            shirtSecondary = Color.rgb(15, 23, 42),
            pantsColor = Color.rgb(30, 41, 59),
            shoesColor = Color.rgb(15, 23, 42),
            hasVisor = true
        ),
        BuiltInSkinSpec(
            fileName = "skin_redstone_engineer.png",
            name = "Redstone Engineer",
            author = "CraftLab 0.14",
            format = "64x32",
            accentHex = 0xFFEF4444,
            skinTone = Color.rgb(218, 170, 134),
            hairColor = Color.rgb(68, 38, 22),
            eyeColor = Color.rgb(239, 68, 68),
            shirtPrimary = Color.rgb(185, 28, 28),
            shirtSecondary = Color.rgb(51, 65, 85),
            pantsColor = Color.rgb(42, 46, 57),
            shoesColor = Color.rgb(24, 24, 27),
            hasVisor = false
        ),
        BuiltInSkinSpec(
            fileName = "skin_diamond_pvp.png",
            name = "Diamond PvP Master",
            author = "MCPE Classic",
            format = "64x64",
            accentHex = 0xFF22D3EE,
            skinTone = Color.rgb(236, 194, 162),
            hairColor = Color.rgb(14, 116, 144),
            eyeColor = Color.rgb(34, 211, 238),
            shirtPrimary = Color.rgb(6, 182, 212),
            shirtSecondary = Color.rgb(17, 24, 39),
            pantsColor = Color.rgb(21, 94, 117),
            shoesColor = Color.rgb(12, 74, 110),
            hasVisor = true
        ),
        BuiltInSkinSpec(
            fileName = "skin_obsidian_ninja.png",
            name = "Obsidian Shadow",
            author = "BlockBox Studio",
            format = "64x32",
            accentHex = 0xFFA855F7,
            skinTone = Color.rgb(209, 168, 140),
            hairColor = Color.rgb(17, 17, 24),
            eyeColor = Color.rgb(192, 132, 252),
            shirtPrimary = Color.rgb(39, 39, 52),
            shirtSecondary = Color.rgb(126, 34, 206),
            pantsColor = Color.rgb(24, 24, 32),
            shoesColor = Color.rgb(88, 28, 135),
            hasVisor = true
        ),
        BuiltInSkinSpec(
            fileName = "skin_gold_builder.png",
            name = "Golden Architect",
            author = "Toolbox Legacy",
            format = "64x64",
            accentHex = 0xFFF59E0B,
            skinTone = Color.rgb(230, 185, 145),
            hairColor = Color.rgb(120, 53, 15),
            eyeColor = Color.rgb(245, 158, 11),
            shirtPrimary = Color.rgb(217, 119, 6),
            shirtSecondary = Color.rgb(254, 243, 199),
            pantsColor = Color.rgb(55, 65, 81),
            shoesColor = Color.rgb(69, 26, 3),
            hasVisor = false
        )
    )

    fun generateSkinFiles(context: Context): Map<String, String> {
        val skinsDir = File(context.filesDir, "skins").apply { mkdirs() }
        val result = mutableMapOf<String, String>()
        for (spec in builtInSpecs) {
            val file = File(skinsDir, spec.fileName)
            if (!file.exists()) {
                val height = if (spec.format == "64x32") 32 else 64
                val bmp = createMcpeSkinBitmap(spec, height)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bmp.recycle()
            }
            result[spec.fileName] = file.absolutePath
        }
        return result
    }

    private fun createMcpeSkinBitmap(spec: BuiltInSkinSpec, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(64, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)

        fun fillRect(x: Int, y: Int, w: Int, h: Int, color: Int) {
            for (px in x until (x + w)) {
                for (py in y until (y + h)) {
                    if (px in 0 until 64 && py in 0 until height) {
                        bmp.setPixel(px, py, color)
                    }
                }
            }
        }

        // Head base (front 8,8 8x8; back 24,8 8x8; sides 0,8 & 16,8; top 8,0)
        fillRect(8, 0, 8, 8, spec.hairColor)
        fillRect(0, 8, 32, 8, spec.hairColor)
        fillRect(8, 8, 8, 8, spec.skinTone) // Face
        // Hair fringe
        fillRect(8, 8, 8, 2, spec.hairColor)
        bmp.setPixel(8, 10, spec.hairColor)
        bmp.setPixel(15, 10, spec.hairColor)
        // Eyes
        bmp.setPixel(9, 12, Color.WHITE)
        bmp.setPixel(10, 12, spec.eyeColor)
        bmp.setPixel(13, 12, spec.eyeColor)
        bmp.setPixel(14, 12, Color.WHITE)
        // Mouth / chin detail
        fillRect(10, 14, 4, 1, darken(spec.skinTone, 0.8f))

        // Hat/Visor layer (40,8 8x8)
        if (spec.hasVisor) {
            fillRect(40, 8, 8, 2, spec.shirtSecondary)
            fillRect(41, 11, 6, 2, Color.argb(190, Color.red(spec.eyeColor), Color.green(spec.eyeColor), Color.blue(spec.eyeColor)))
        }

        // Torso (front 20,20 8x12; back 32,20 8x12; sides)
        fillRect(16, 20, 24, 12, spec.shirtPrimary)
        fillRect(20, 16, 8, 4, spec.shirtPrimary)
        // Emblem on chest
        fillRect(22, 22, 4, 4, spec.shirtSecondary)
        fillRect(23, 23, 2, 2, spec.eyeColor)
        // Belt
        fillRect(20, 30, 8, 2, spec.shirtSecondary)

        // Right Arm (44,20 4x12 + sides)
        fillRect(40, 20, 16, 12, spec.shirtPrimary)
        fillRect(40, 28, 16, 4, spec.skinTone)
        fillRect(44, 27, 4, 1, spec.shirtSecondary)

        // Right Leg (4,20 4x12 + sides)
        fillRect(0, 20, 16, 12, spec.pantsColor)
        fillRect(0, 29, 16, 3, spec.shoesColor)

        if (height == 64) {
            // Left Leg (20,52 4x12)
            fillRect(16, 52, 16, 12, spec.pantsColor)
            fillRect(16, 61, 16, 3, spec.shoesColor)
            // Left Arm (36,52 4x12)
            fillRect(32, 52, 16, 12, spec.shirtPrimary)
            fillRect(32, 60, 16, 4, spec.skinTone)
            fillRect(36, 59, 4, 1, spec.shirtSecondary)
        }

        return bmp
    }

    private fun darken(color: Int, factor: Float): Int {
        return Color.rgb(
            (Color.red(color) * factor).toInt().coerceIn(0, 255),
            (Color.green(color) * factor).toInt().coerceIn(0, 255),
            (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        )
    }
}
