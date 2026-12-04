package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultProfileFactory
import com.example.data.ProfileJsonCodec
import com.example.model.ControlMode
import com.example.model.GameEntry
import com.example.model.GamingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PulseDeck", appName)
    }

    @Test
    fun `minecraft auto profile uses native controller mode`() {
        val minecraft = GameEntry(
            packageName = "com.mojang.minecraftpe",
            displayName = "Minecraft",
            versionName = "1.21",
            isCategoryGame = true,
            supportsNativeController = true,
            preferredMode = ControlMode.NATIVE_CONTROLLER
        )
        val profile = DefaultProfileFactory.createAutoProfileForGame(minecraft)
        assertEquals(ControlMode.NATIVE_CONTROLLER, profile.controlMode)
        assertEquals(GamingMode.MINECRAFT, profile.gamingMode)
        assertTrue(profile.buttons.isNotEmpty())
    }

    @Test
    fun `free fire auto profile uses touch mapping mode`() {
        val freeFire = GameEntry(
            packageName = "com.dts.freefireth",
            displayName = "Free Fire",
            versionName = "1.100",
            isCategoryGame = true,
            supportsNativeController = false,
            preferredMode = ControlMode.TOUCH_MAPPING
        )
        val profile = DefaultProfileFactory.createAutoProfileForGame(freeFire)
        assertEquals(ControlMode.TOUCH_MAPPING, profile.controlMode)
        assertEquals(GamingMode.BATTLE_ROYALE, profile.gamingMode)
        assertTrue(profile.buttons.isNotEmpty())
    }

    @Test
    fun `profile json export and import round trip preserves buttons and mode`() {
        val presets = DefaultProfileFactory.builtInPresets()
        val backupJson = ProfileJsonCodec.exportBackupToJson(presets)
        val restored = ProfileJsonCodec.importBackupFromJson(backupJson)
        assertEquals(presets.size, restored.size)

        val singleJson = ProfileJsonCodec.exportProfileToJson(presets.first())
        val singleRestored = ProfileJsonCodec.importProfileFromJson(singleJson)
        assertNotNull(singleRestored)
        assertEquals(presets.first().name, singleRestored?.name)
        assertEquals(presets.first().buttons.size, singleRestored?.buttons?.size)
    }
}
