package space.o4bit.projectasteria.ui.components

enum class BackgroundType(val displayName: String) {
    STARRY("Starry"),
    SPACE("Space"),
    CIRCLES("Circles"),
    RINGS("Rings"),
    MESH("Mesh"),
    NEBULA_FLOW("Nebula Flow"),
    SIGNAL_RAIN("Signal Rain"),
    GRID("Grid"),
    PARTICLES("Particles"),
    SHAPES("Shapes"),
    SNOW("Snow"),
    HALLOWEEN("Halloween"),
    FIREWORKS("Fireworks"),
    RANDOM("Random"),
    NONE("None");

    companion object {
        val DEFAULT = STARRY
        val SEASONAL: Set<BackgroundType> = setOf(SNOW, HALLOWEEN, FIREWORKS)

        val RANDOM_ELIGIBLE: List<BackgroundType> by lazy {
            entries.filter { it != NONE && it != RANDOM && it !in SEASONAL }
        }

        val USER_SELECTABLE: List<BackgroundType> by lazy {
            entries.filter { it !in SEASONAL }
        }

        fun fromName(name: String): BackgroundType {
            return entries.find { it.name == name } ?: DEFAULT
        }
    }
}

enum class RandomInterval(val displayName: String, val durationMs: Long) {
    ON_LAUNCH("Every Launch", 0L),
    DAILY("Every Day", 24 * 60 * 60 * 1000L),
    EVERY_3_DAYS("Every 3 Days", 3 * 24 * 60 * 60 * 1000L);

    companion object {
        fun fromString(value: String?): RandomInterval {
            return entries.find { it.name == value } ?: ON_LAUNCH
        }
    }
}
