package com.familyboard.tv.baselineprofile

import android.view.KeyEvent
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun coldStartupAndRemoteNavigation() {
        baselineProfileRule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true
        ) {
            startActivityAndWait()
            device.waitForIdle()
            repeat(8) {
                device.pressKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT)
                device.waitForIdle()
            }
            device.pressKeyCode(KeyEvent.KEYCODE_DPAD_DOWN)
            device.waitForIdle()
        }
    }

    companion object {
        private const val PACKAGE_NAME = "com.familyboard.tv"
    }
}