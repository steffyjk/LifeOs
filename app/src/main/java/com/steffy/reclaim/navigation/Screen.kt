package com.steffy.reclaim.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.steffy.reclaim.R

enum class Screen(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Home(R.string.nav_home, Icons.Filled.Home),
    Habits(R.string.nav_habits, Icons.Filled.CheckCircle),
    Health(R.string.nav_health, Icons.Filled.Favorite),
    Coach(R.string.nav_coach, Icons.Filled.Star),
    Sleep(R.string.nav_sleep, Icons.Filled.DateRange),
}
