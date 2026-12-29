package cl.gabbo.appblocker.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockPolicyTest {
    private val own = "cl.gabbo.appblocker"
    private val launcher = "com.google.android.apps.launcher"
    private val instagram = "com.instagram.android"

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
                    limitExhaustedPackages = protected.toSet(),
                ),
            )
            assertNull(
                BlockPolicy.determineBlockReason(
                    foregroundPackage = pkg,
                    ownPackage = own,
                    launcherPackage = launcher,
                    blockedPackages = protected.toSet(),
                    limitExhaustedPackages = protected.toSet(),
                ),
            )
        }
    }

    @Test
    fun `bloquea con motivo de limite diario cuando el paquete esta agotado`() {
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = instagram,
            ownPackage = own,
            launcherPackage = launcher,
            blockedPackages = emptySet(),
            limitExhaustedPackages = setOf(instagram),
        )

        assertEquals(BlockReason.DAILY_LIMIT, reason)
        assertTrue(
            BlockPolicy.shouldBlock(
                foregroundPackage = instagram,
                ownPackage = own,
                launcherPackage = launcher,
                blockedPackages = emptySet(),
                limitExhaustedPackages = setOf(instagram),
            ),
        )
    }

    @Test
    fun `bloqueo manual tiene prioridad sobre limite diario`() {
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = instagram,
            ownPackage = own,
            launcherPackage = launcher,
            blockedPackages = setOf(instagram),
            limitExhaustedPackages = setOf(instagram),
        )

        assertEquals(BlockReason.MANUAL, reason)
    }

    @Test
    fun `bloquea por horario cuando la app esta en una franja activa`() {
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = instagram,
            ownPackage = own,
            launcherPackage = launcher,
            blockedPackages = emptySet(),
            scheduleBlockedPackages = setOf(instagram),
        )

        assertEquals(BlockReason.SCHEDULE, reason)
        assertTrue(
            BlockPolicy.shouldBlock(
                foregroundPackage = instagram,
                ownPackage = own,
                launcherPackage = launcher,
                blockedPackages = emptySet(),
                scheduleBlockedPackages = setOf(instagram),
            ),
        )
    }

    @Test
    fun `limite diario tiene prioridad sobre horario`() {
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = instagram,
            ownPackage = own,
            launcherPackage = launcher,
            blockedPackages = emptySet(),
            limitExhaustedPackages = setOf(instagram),
            scheduleBlockedPackages = setOf(instagram),
        )

        assertEquals(BlockReason.DAILY_LIMIT, reason)
    }

    @Test
    fun `bloqueo manual tiene prioridad sobre horario`() {
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = instagram,
            ownPackage = own,
            launcherPackage = launcher,
            blockedPackages = setOf(instagram),
            scheduleBlockedPackages = setOf(instagram),
        )

        assertEquals(BlockReason.MANUAL, reason)
    }

    @Test
    fun `horario nunca bloquea paquetes protegidos`() {
        val protected = listOf(own, BlockPolicy.SETTINGS_PACKAGE, BlockPolicy.SYSTEM_UI_PACKAGE, launcher)
        protected.forEach { pkg ->
            assertNull(
                BlockPolicy.determineBlockReason(
                    foregroundPackage = pkg,
                    ownPackage = own,
                    launcherPackage = launcher,
                    blockedPackages = emptySet(),
                    scheduleBlockedPackages = protected.toSet(),
                ),
            )
        }
    }
}
