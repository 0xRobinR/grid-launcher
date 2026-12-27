package app.gridlauncher.data

object IconSizes {
    const val MIN = 50
    const val MAX = 160
    const val STEP = 10
    const val DEFAULT = 100

    fun clamp(percent: Int): Int = ((percent.coerceIn(MIN, MAX) + STEP / 2) / STEP * STEP).coerceIn(MIN, MAX)

    fun of(sizes: Map<String, Int>, key: String): Int = sizes[key]?.let(::clamp) ?: DEFAULT

    fun set(sizes: Map<String, Int>, key: String, percent: Int): Map<String, Int> {
        val value = clamp(percent)
        return if (value == DEFAULT) sizes - key else sizes + (key to value)
    }

    fun scaled(baseDp: Float, percent: Int, maxDp: Float = Float.MAX_VALUE): Float =
        (baseDp * clamp(percent) / 100f).coerceAtLeast(baseDp * MIN / 100f).coerceAtMost(maxDp)
}
