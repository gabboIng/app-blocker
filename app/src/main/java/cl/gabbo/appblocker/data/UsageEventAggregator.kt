package cl.gabbo.appblocker.data

enum class UsageEventType { RESUMED, PAUSED }

data class UsageEvent(
    val packageName: String,
    val type: UsageEventType,
    val timestampMillis: Long,
)

/**
 * Calcula segundos en primer plano por paquete a partir de eventos RESUMED/PAUSED.
 * Acepta eventos anteriores a [startMillis] para no perder una sesión que cruza
 * la medianoche; todos los intervalos se recortan al rango pedido.
 */
object UsageEventAggregator {
    fun secondsByPackage(
        events: List<UsageEvent>,
        startMillis: Long,
        endMillis: Long,
    ): Map<String, Long> {
        if (endMillis <= startMillis) return emptyMap()

        val openSince = mutableMapOf<String, Long>()
        val totalsMillis = mutableMapOf<String, Long>()

        fun accumulate(packageName: String, from: Long, to: Long) {
            val clampedFrom = maxOf(from, startMillis)
            val clampedTo = minOf(to, endMillis)
            if (clampedTo > clampedFrom) {
                totalsMillis[packageName] =
                    (totalsMillis[packageName] ?: 0L) + (clampedTo - clampedFrom)
            }
        }

        events.asSequence()
            .filter { it.packageName.isNotBlank() && it.timestampMillis <= endMillis }
            .sortedBy { it.timestampMillis }
            .forEach { event ->
                when (event.type) {
                    UsageEventType.RESUMED -> {
                        if (event.packageName !in openSince) {
                            openSince[event.packageName] = event.timestampMillis
                        }
                    }

                    UsageEventType.PAUSED -> {
                        val started = openSince.remove(event.packageName) ?: return@forEach
                        accumulate(event.packageName, started, event.timestampMillis)
                    }
                }
            }

        openSince.forEach { (packageName, started) ->
            accumulate(packageName, started, endMillis)
        }

        return totalsMillis
            .mapValues { (_, millis) -> millis / 1_000L }
            .filterValues { it > 0L }
    }
}
