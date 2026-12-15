package xyz.ggorg.easyspot.service

import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.ggorg.easyspot.service.ServiceState.ShizukuState

class ShizukuStateTest {
    private val unexpected: () -> Boolean = { throw AssertionError("signal should not be queried") }

    @Test
    fun liveBinderFromUnknownProviderIsRunning() {
        // e.g. Shizako: the binder arrives, but upstream Shizuku is not installed
        assertEquals(
            ShizukuState.Running,
            ShizukuState.fromSignals(
                binderAlive = true,
                permissionGranted = { true },
                providerInstalled = unexpected,
            ),
        )
    }

    @Test
    fun liveBinderWithoutPermissionNeedsPermission() {
        assertEquals(
            ShizukuState.NoPermission,
            ShizukuState.fromSignals(
                binderAlive = true,
                permissionGranted = { false },
                providerInstalled = unexpected,
            ),
        )
    }

    @Test
    fun deadBinderWithInstalledProviderIsNotRunning() {
        assertEquals(
            ShizukuState.NotRunning,
            ShizukuState.fromSignals(
                binderAlive = false,
                permissionGranted = unexpected,
                providerInstalled = { true },
            ),
        )
    }

    @Test
    fun deadBinderWithoutProviderIsNotInstalled() {
        assertEquals(
            ShizukuState.NotInstalled,
            ShizukuState.fromSignals(
                binderAlive = false,
                permissionGranted = unexpected,
                providerInstalled = { false },
            ),
        )
    }
}
