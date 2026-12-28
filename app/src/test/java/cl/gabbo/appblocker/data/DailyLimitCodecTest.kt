package cl.gabbo.appblocker.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyLimitCodecTest {
    @Test
    fun `codifica y decodifica limites validos`() {
        val limits = mapOf(
            "com.instagram.android" to 30,
            "com.example.app" to 120,
        )

        val encoded = DailyLimitCodec.encode(limits)

        assertEquals(
            setOf("com.instagram.android=30", "com.example.app=120"),
            encoded,
        )
        assertEquals(limits, DailyLimitCodec.decode(encoded))
    }

    @Test
    fun `ignora entradas invalidas`() {
        val encoded = setOf(
            "com.valido=45",
            "sin_separador",
            "=20",
            "com.negativo=-1",
            "com.cero=0",
            "com.texto=abc",
            " =10",
        )

        assertEquals(
            mapOf("com.valido" to 45),
            DailyLimitCodec.decode(encoded),
        )
        assertEquals(
            emptySet<String>(),
            DailyLimitCodec.encode(mapOf("com.cero" to 0, " " to 10)),
        )
    }
}
