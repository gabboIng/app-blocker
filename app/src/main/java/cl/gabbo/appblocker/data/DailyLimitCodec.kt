package cl.gabbo.appblocker.data

object DailyLimitCodec {
    fun encode(limits: Map<String, Int>): Set<String> = limits.entries
        .filter { (packageName, minutes) -> packageName.isNotBlank() && minutes > 0 }
        .map { (packageName, minutes) -> "$packageName=$minutes" }
        .toSet()

    fun decode(encoded: Set<String>): Map<String, Int> = buildMap {
        encoded.forEach { entry ->
            val separator = entry.lastIndexOf('=')
            if (separator <= 0) return@forEach
            val packageName = entry.substring(0, separator)
            val minutes = entry.substring(separator + 1).toIntOrNull() ?: return@forEach
            if (packageName.isNotBlank() && minutes > 0) {
                put(packageName, minutes)
            }
        }
    }
}
