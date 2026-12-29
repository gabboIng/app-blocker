package cl.gabbo.appblocker.data

import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleCodecTest {
    @Test
    fun `encode y decode conservan un horario valido`() {
        val schedule = Schedule(
            id = "abc-123",
            packageName = "com.instagram.android",
            start = LocalTime.of(22, 30),
            end = LocalTime.of(2, 15),
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY),
        )

        val encoded = ScheduleCodec.encode(listOf(schedule))

        assertEquals(setOf("abc-123|com.instagram.android|1350|135|33"), encoded)
        assertEquals(listOf(schedule), ScheduleCodec.decode(encoded))
    }

    @Test
    fun `encode omite horarios invalidos`() {
        val invalid = Schedule(
            id = "id",
            packageName = "com.example",
            start = LocalTime.of(9, 0),
            end = LocalTime.of(9, 0),
            days = setOf(DayOfWeek.MONDAY),
        )

        assertTrue(ScheduleCodec.encode(listOf(invalid)).isEmpty())
    }

    @Test
    fun `decode ignora entradas corruptas`() {
        val encoded = setOf(
            "incompleta|com.example",
            "id|com.example|no-numero|60|1",
            "id|com.example|1440|60|1",
            "id|com.example|60|-1|1",
            "id|com.example|60|120|0",
            "|com.example|60|120|1",
            "id||60|120|1",
            "id|com.example|60|60|1",
            "id|com.example|60|120|1",
            "id|com.example|60|120|1",
        )

        val decoded = ScheduleCodec.decode(encoded)

        assertEquals(1, decoded.size)
        assertEquals("id|com.example|60|120|1", ScheduleCodec.encode(decoded).first())
    }

    @Test
    fun `decode ordena por paquete y hora de inicio`() {
        val late = Schedule(
            id = "b",
            packageName = "com.zeta",
            start = LocalTime.of(20, 0),
            end = LocalTime.of(22, 0),
            days = setOf(DayOfWeek.FRIDAY),
        )
        val early = Schedule(
            id = "a",
            packageName = "com.alfa",
            start = LocalTime.of(8, 0),
            end = LocalTime.of(9, 0),
            days = setOf(DayOfWeek.MONDAY),
        )
        val samePackageLater = early.copy(id = "c", start = LocalTime.of(12, 0), end = LocalTime.of(13, 0))

        val decoded = ScheduleCodec.decode(ScheduleCodec.encode(listOf(late, samePackageLater, early)))

        assertEquals(listOf("a", "c", "b"), decoded.map { it.id })
    }

    @Test
    fun `todos los dias se codifican y decodifican`() {
        val allDays = DayOfWeek.entries.toSet()
        val schedule = Schedule(
            id = "all",
            packageName = "com.example",
            start = LocalTime.MIDNIGHT,
            end = LocalTime.of(23, 59),
            days = allDays,
        )

        val encoded = ScheduleCodec.encode(listOf(schedule))

        assertEquals(setOf("all|com.example|0|1439|127"), encoded)
        assertEquals(allDays, ScheduleCodec.decode(encoded).single().days)
    }
}
