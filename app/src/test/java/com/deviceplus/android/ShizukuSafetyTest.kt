package com.deviceplus.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.deviceplus.android.data.shizuku.ShizukuManager
import com.deviceplus.android.domain.model.ShizukuConnectionStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShizukuSafetyTest {

    @Test
    fun whenShizukuNotInstalled_managerFallsBackSafelyWithoutCrashing() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ShizukuManager(context)
        val state = manager.refreshState()

        assertFalse(state.isInstalled)
        assertFalse(state.isBinderAlive)
        assertFalse(state.hasPermission)
        assertEquals(ShizukuConnectionStatus.NOT_INSTALLED, state.status)

        val forceStopResult = manager.forceStopPackage("com.example.test")
        assertFalse(forceStopResult.succeeded)
    }

    @Test
    fun invalidPackageName_isRejectedBeforeShellExecution() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ShizukuManager(context)
        val res = manager.forceStopPackage("com.bad;rm -rf /")
        assertFalse(res.succeeded)
    }
}
