package com.financas.app.core.launcher

import com.financas.app.domain.model.AppDesign
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherIconSwitcherTest {
    private val manifest = listOf(File("src/main/AndroidManifest.xml"), File("app/src/main/AndroidManifest.xml")).first { it.exists() }.readText()

    @Test
    fun everyDesign_hasItsOwnLauncherAlias_andOnlyTheDefaultStartsEnabled() {
        val aliases = AppDesign.entries.map { LauncherIconSwitcher.aliasFor(it) }
        assertEquals(AppDesign.entries.size, aliases.toSet().size)
        AppDesign.entries.forEach { design ->
            val name = LauncherIconSwitcher.aliasFor(design).removePrefix("com.financas.app")
            val block = manifest.substringAfter("android:name=\"$name\"", "").substringBefore("</activity-alias>")
            assertTrue(name, block.contains("android.intent.category.LAUNCHER"))
            assertTrue(name, block.contains("android:enabled=\"${design == AppDesign.DEFAULT}\""))
        }
    }

    @Test
    fun unknownKey_fallsBackToDefault() {
        assertEquals(AppDesign.DEFAULT, AppDesign.fromKey("NEON"))
        assertEquals(AppDesign.DEFAULT, AppDesign.fromKey(null))
        assertEquals(AppDesign.LEVEL, AppDesign.fromKey("LEVEL"))
    }
}
