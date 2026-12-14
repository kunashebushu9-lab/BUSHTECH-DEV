package com.example

import com.example.builder.Asn1DerSigner
import com.example.builder.BinaryResourcePatcher
import com.example.builder.PackageNameUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class ApkBuilderEngineTest {

  @Test
  fun `package name validation and suggestion work properly`() {
    assertTrue(PackageNameUtils.isValidPackageName("com.bushbot.myapp"))
    assertTrue(PackageNameUtils.isValidPackageName("org.kunashebushu.web_app2"))
    assertFalse(PackageNameUtils.isValidPackageName("invalid"))
    assertFalse(PackageNameUtils.isValidPackageName("com.123bad.app"))
    assertFalse(PackageNameUtils.isValidPackageName("com.class.app"))
    assertEquals("com.bushbot.mycoolsite", PackageNameUtils.suggestFromAppName("My Cool Site!"))
  }

  @Test
  fun `patch and sign template_webapp apk produces valid APK passing apksigner and aapt2`() {
    val templateFile = listOf(
      File("src/main/assets/template_webapp.apk"),
      File("app/src/main/assets/template_webapp.apk")
    ).firstOrNull { it.exists() } ?: error("template_webapp.apk not found")

    val entries = LinkedHashMap<String, ByteArray>()
    ZipInputStream(templateFile.inputStream()).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (!entry.isDirectory && !entry.name.startsWith("META-INF/")) {
          entries[entry.name] = zis.readBytes()
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }

    entries["AndroidManifest.xml"] = BinaryResourcePatcher.patchManifest(
      manifestBytes = entries.getValue("AndroidManifest.xml"),
      oldPackageName = "com.bushbot.shell.templateapp",
      newPackageName = "org.bushtech.offlinetool",
      oldVersionName = "1.0.0",
      newVersionName = "2.1.4",
      newVersionCode = 7
    )

    entries["resources.arsc"] = BinaryResourcePatcher.patchResourcesArsc(
      arscBytes = entries.getValue("resources.arsc"),
      oldAppName = "BushBot Shell App",
      newAppName = "My Offline Tool"
    )

    entries["assets/www/index.html"] = "<html><body><h1>Hello Bushtech!</h1></body></html>"
      .toByteArray(StandardCharsets.UTF_8)

    val tempDir = java.nio.file.Files.createTempDirectory("bushbot_test").toFile()
    try {
      val identity = Asn1DerSigner.loadOrCreateIdentity(File(tempDir, "keystore"))
      val outApk = File(tempDir, "output_test.apk")
      Asn1DerSigner.packageAlignedAndSignApk(entries, identity, outApk)

      assertTrue(outApk.exists())
      assertTrue(outApk.length() > 20_000L)

      val sdkRoot = System.getenv("ANDROID_SDK_ROOT") ?: "/opt/android/sdk"
      val apksigner = File("$sdkRoot/build-tools/36.0.0/apksigner")
      val aapt2 = File("$sdkRoot/build-tools/36.0.0/aapt2")

      if (apksigner.exists()) {
        val verifyProc = ProcessBuilder(apksigner.absolutePath, "verify", "--verbose", outApk.absolutePath)
          .redirectErrorStream(true)
          .start()
        val verifyOut = verifyProc.inputStream.bufferedReader().readText()
        val verifyCode = verifyProc.waitFor()
        assertEquals("apksigner verify failed:\n$verifyOut", 0, verifyCode)
      }

      if (aapt2.exists()) {
        val dumpProc = ProcessBuilder(aapt2.absolutePath, "dump", "badging", outApk.absolutePath)
          .redirectErrorStream(true)
          .start()
        val dumpOut = dumpProc.inputStream.bufferedReader().readText()
        val dumpCode = dumpProc.waitFor()
        assertEquals("aapt2 dump badging failed:\n$dumpOut", 0, dumpCode)
        assertTrue("Expected patched package name in:\n$dumpOut", dumpOut.contains("name='org.bushtech.offlinetool'"))
        assertTrue("Expected patched versionCode in:\n$dumpOut", dumpOut.contains("versionCode='7'"))
        assertTrue("Expected patched versionName in:\n$dumpOut", dumpOut.contains("versionName='2.1.4'"))
        assertTrue("Expected patched app_name in:\n$dumpOut", dumpOut.contains("application-label:'My Offline Tool'"))
      }
    } finally {
      tempDir.deleteRecursively()
    }
  }
}
