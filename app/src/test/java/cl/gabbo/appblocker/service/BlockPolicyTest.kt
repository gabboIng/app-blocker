package cl.gabbo.appblocker.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockPolicyTest {
    private val own = "cl.gabbo.appblocker"
    private val launcher = "com.google.android.apps.launcher"

    @Test
    fun `bloquea una app marcada`() {
        assertTrue(
            BlockPolicy.shouldBlock(
                foregroundPackage = "com.instagram.android",
                ownPackage = own,
                launcherPackage = launcher,
                blockedPackages = setOf("com.instagram.android"),
            ),
        )
    }

    @Test
    fun `no bloquea una app no marcada`() {
        assertFalse(
            BlockPolicy.shouldBlock(
                foregroundPackage = "com.instagram.android",
                ownPackage = own,
                launcherPackage = launcher,
                blockedPackages = emptySet(),
            ),
        )
    }

    @Test
    fun `nunca bloquea paquetes protegidos aunque estén marcados`() {
        val protected = listOf(own, BlockPolicy.SETTINGS_PACKAGE, BlockPolicy.SYSTEM_UI_PACKAGE, launcher)
        protected.forEach { pkg ->
            assertFalse(
                "no debió bloquear $pkg",
                BlockPolicy.shouldBlock(
                    foregroundPackage = pkg,
                    ownPackage = own,
                    launcherPackage = launcher,
                    blockedPackages = protected.toSet(),
                ),
            )
        }
    }
}
