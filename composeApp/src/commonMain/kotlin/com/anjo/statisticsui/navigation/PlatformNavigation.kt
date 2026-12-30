package com.anjo.statisticsui.navigation

import androidx.navigation.NavController
import com.anjo.statisticsui.ui.common.LeaveGuard

class PlatformNavigation(
    val leaveGuard: LeaveGuard = LeaveGuard(),
    val takeRequestedRoute: () -> String? = { null },
    val followHistory: suspend (NavController) -> Unit = {},
)
