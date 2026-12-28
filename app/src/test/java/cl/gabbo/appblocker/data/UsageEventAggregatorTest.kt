package cl.gabbo.appblocker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageEventAggregatorTest {
    private val base = 1_700_000_000_000L
    private val blockA = "com.example.a"
    private val blockB = "com.example.b"

    private fun event(
        packageName: String,
        type: UsageEventType,
        offsetSeconds: Long,
    ) = UsageEvent(
        packageName = packageName,
        type = type,
        timestampMillis = base + offsetSeconds * 1000L,
    )

    @Test
    fun `suma multiples sesiones por paquete`() {
        val events = listOf(
            event(blockA, UsageEventType.RESUMED, 0),
            event(blockA, UsageEventType.PAUSED, 30),
            event(blockA, UsageEventType.RESUMED, 60),
            event(blockA, UsageEventType.PAUSED, 90),
            event(blockB, UsageEventType.RESUMED, 20),
            event(blockB, UsageEventType.PAUSED, 40),
        )

        val result = UsageEventAggregator.secondsByPackage(
            events = events,
            startMillis = base,
            endMillis = base + 120_000L,
        )

        assertEquals(mapOf(blockA to 60L, blockB to 20L), result)
    }

    @Test
    fun `ignora pausa sin reanudacion y cierra sesion abierta al final`() {
        val events = listOf(
            event(blockA, UsageEventType.PAUSED, 5),
            event(blockA, UsageEventType.RESUMED, 10),
        )

        val result = UsageEventAggregator.secondsByPackage(
            events = events,
            startMillis = base,
            endMillis = base + 50_000L,
        )

        assertEquals(mapOf(blockA to 40L), result)
    }

    @Test
    fun `recorta sesion que empezo antes del inicio del dia`() {
        val events = listOf(
            event(blockA, UsageEventType.RESUMED, -30),
            event(blockA, UsageEventType.PAUSED, 15),
        )

        val result = UsageEventAggregator.secondsByPackage(
            events = events,
            startMillis = base,
            endMillis = base + 60_000L,
        )

        assertEquals(mapOf(blockA to 15L), result)
    }

    @Test
    fun `ignora eventos posteriores al fin del rango`() {
        val events = listOf(
            event(blockA, UsageEventType.RESUMED, 0),
            event(blockA, UsageEventType.PAUSED, 120),
        )

        val result = UsageEventAggregator.secondsByPackage(
            events = events,
            startMillis = base,
            endMillis = base + 60_000L,
        )

        assertEquals(mapOf(blockA to 60L), result)
    }

    @Test
    fun `no cuenta intervalos nulos o paquetes vacios`() {
        val events = listOf(
            event("", UsageEventType.RESUMED, 0),
            event("", UsageEventType.PAUSED, 30),
            event(blockA, UsageEventType.RESUMED, 20),
            event(blockA, UsageEventType.PAUSED, 20),
        )

        val result = UsageEventAggregator.secondsByPackage(
            events = events,
            startMillis = base,
            endMillis = base + 60_000L,
        )

        assertTrue(result.isEmpty())
    }
}
