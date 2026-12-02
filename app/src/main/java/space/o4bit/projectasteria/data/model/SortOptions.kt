package space.o4bit.projectasteria.data.model

import androidx.annotation.StringRes
import space.o4bit.projectasteria.R

enum class SortDirection {
    ASCENDING,
    DESCENDING;
    fun toggle(): SortDirection = if (this == ASCENDING) DESCENDING else ASCENDING
}
enum class AsteroidSortBy(@param:StringRes val labelRes: Int) {
    DISTANCE(R.string.ui_sort_miss_distance),
    SPEED(R.string.ui_sort_relative_speed),
    SIZE(R.string.ui_sort_estimated_size),
    NAME(R.string.ui_sort_asteroid_name)
}
enum class LaunchSortBy(@param:StringRes val labelRes: Int) {
    DATE(R.string.ui_sort_launch_date),
    NAME(R.string.ui_sort_mission_name)
}
