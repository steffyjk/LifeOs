package com.steffy.reclaim.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.steffy.reclaim.R

enum class Screen(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Today(R.string.nav_today, Icons.Filled.CheckCircle),
    Goals(R.string.nav_goals, Icons.Filled.Star),
    Insights(R.string.nav_insights, Icons.Filled.DateRange),
    Me(R.string.nav_me, Icons.Filled.Person),
}
