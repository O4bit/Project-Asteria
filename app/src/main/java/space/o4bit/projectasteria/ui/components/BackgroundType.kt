package space.o4bit.projectasteria.ui.components

import androidx.annotation.StringRes
import space.o4bit.projectasteria.R

enum class BackgroundType(@param:StringRes val labelRes: Int) {
    CIRCLES(R.string.background_circles),
    RINGS(R.string.background_rings),
    MESH(R.string.background_mesh),
    SPACE(R.string.background_space),
    SHAPES(R.string.background_shapes),
    SNOW(R.string.background_snow),
    GRID(R.string.background_grid),
    PARTICLES(R.string.background_particles),
    LAVA(R.string.background_lava),
    MATRIX(R.string.background_matrix),
    HALLOWEEN(R.string.background_halloween),
    FIREWORKS(R.string.background_fireworks),
    NONE(R.string.background_none),
    RANDOM(R.string.background_random);

    companion object {
        val DEFAULT = CIRCLES
        private val regularChoices = entries.filter { it != MATRIX && it != HALLOWEEN && it != FIREWORKS }
        private val unlockedChoices = entries.filter { it != HALLOWEEN && it != FIREWORKS }

        fun selectable(matrixUnlocked: Boolean): List<BackgroundType> =
            if (matrixUnlocked) unlockedChoices else regularChoices

        fun fromName(name: String): BackgroundType = when (name) {
            "STARRY" -> SPACE
            "NEBULA_FLOW" -> LAVA
            "SIGNAL_RAIN" -> MATRIX
            else -> entries.find { it.name == name } ?: DEFAULT
        }
    }
}

enum class RandomInterval(@param:StringRes val labelRes: Int) {
    ON_LAUNCH(R.string.background_interval_launch),
    DAILY(R.string.background_interval_daily),
    EVERY_3_DAYS(R.string.background_interval_three_days);

    companion object {
        fun fromString(value: String?): RandomInterval = entries.find { it.name == value } ?: ON_LAUNCH
    }
}
