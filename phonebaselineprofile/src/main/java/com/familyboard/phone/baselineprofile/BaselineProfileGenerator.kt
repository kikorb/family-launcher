package com.familyboard.phone.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun coldStartupAndBottomNavNavigation() {
        val ui = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val width = ui.displayWidth
        val height = ui.displayHeight
        val density = InstrumentationRegistry.getInstrumentation().targetContext
            .resources.displayMetrics.density
        baselineProfileRule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true
        ) {
            startActivityAndWait()
            device.waitForIdle()
            val navY = height - 40 * density
            listOf(2, 3, 0).forEach { tab ->
                device.click((width * (tab + 0.5f) / 4f).toInt(), navY.toInt())
                device.waitForIdle()
            }
        }
    }

    companion object {
        private const val PACKAGE_NAME = "com.familyboard.phone"
    }
}