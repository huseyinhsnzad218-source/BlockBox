package com.example

import com.example.mcpe.MinecraftDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockBoxUnitTest {

    @Test
    fun supportedVersions_accepts0143And01510Only() {
        assertTrue(MinecraftDetector.isSupportedVersion("0.14.3"))
        assertTrue(MinecraftDetector.isSupportedVersion("0.14.3.0"))
        assertTrue(MinecraftDetector.isSupportedVersion("0.15.10"))
        assertTrue(MinecraftDetector.isSupportedVersion("0.15.10.0"))

        assertFalse(MinecraftDetector.isSupportedVersion("0.14.0"))
        assertFalse(MinecraftDetector.isSupportedVersion("0.15.0"))
        assertFalse(MinecraftDetector.isSupportedVersion("0.15.1"))
        assertFalse(MinecraftDetector.isSupportedVersion("1.20.81"))
        assertFalse(MinecraftDetector.isSupportedVersion(""))
        assertFalse(MinecraftDetector.isSupportedVersion(null))
    }
}
