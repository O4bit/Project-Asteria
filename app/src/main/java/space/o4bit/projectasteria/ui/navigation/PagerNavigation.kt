package space.o4bit.projectasteria.ui.navigation

import androidx.compose.foundation.pager.PagerState
import kotlin.math.abs
import kotlin.math.sign

internal suspend fun PagerState.selectTab(target: Int) {
    val distance = target - currentPage
    if (abs(distance) > 1) {
        scrollToPage(target - distance.sign)
    }
    animateScrollToPage(target)
}
