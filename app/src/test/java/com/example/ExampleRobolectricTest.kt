package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `verify app config world zip and mcpe gate`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("BlockBox", appName)
    assertEquals(
      "ai-studio-android-mc0143to-d7f5d09c-e267-4615-9995-0e97cc043ec9",
      context.getString(R.string.firestore_database_id)
    )
    assertEquals(com.example.mcpe.McpeStatus.NotInstalled, com.example.mcpe.MinecraftDetector.detect(context))

    val server = com.example.data.local.ServerEntity(
      name = "Kingdom 0.14.3",
      hostName = "Steve",
      hostIp = "192.168.1.42",
      port = 19132,
      mcpeVersion = "0.14.3",
      worldName = "Survival Kingdom",
      jsModNames = "CommandPack",
      jsBundleCode = "function newLevel(){}"
    )
    val invite = com.example.mcpe.ServerInviteCodec.encode(server)
    val decoded = com.example.mcpe.ServerInviteCodec.decode(invite)
    assertEquals("Kingdom 0.14.3", decoded?.name)
    assertEquals("0.14.3", decoded?.mcpeVersion)
    assertEquals("Survival Kingdom", decoded?.worldName)
    assertEquals("function newLevel(){}", decoded?.jsBundleCode)

    val repo = com.example.data.repository.BlockBoxRepository(context)
    val zipFile = kotlinx.coroutines.runBlocking {
      repo.ensureSeeded()
      repo.buildWorldZipArchive("Remote Base", "777", 0, "0.14.3")
    }
    assertTrue(zipFile.exists() && zipFile.name.endsWith(".zip"))
    val entries = mutableListOf<String>()
    java.util.zip.ZipInputStream(zipFile.inputStream()).use { zis ->
      var e = zis.nextEntry
      while (e != null) {
        entries.add(e.name)
        e = zis.nextEntry
      }
    }
    assertTrue(entries.any { it.endsWith("levelname.txt") })
    assertTrue(entries.any { it.endsWith("world_manifest.json") })
  }
}
