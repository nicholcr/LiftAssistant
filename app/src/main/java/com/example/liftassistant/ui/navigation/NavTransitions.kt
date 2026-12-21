package com.example.liftassistant.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavGraph

/**
 * Screen transitions, after Material's motion patterns:
 * - Switching tabs: fade through (the old list fades out, the new one fades and scales in).
 * - Going deeper (list to page, page to form) and back: shared X axis, a short slide with a fade.
 * Back uses the pop transitions, which Navigation plays along with the predictive back gesture.
 */
internal object NavTransitions {
    private const val DURATION = 300
    private const val FADE_OUT = 90
    private const val SLIDE_FRACTION = 10 // a tenth of the width, like Material's 30dp shift

    private val tabGraphRoutes = bottomNavItems.map { it.route }.toSet()

    /** The first screen of a bottom-nav tab, e.g. the History list. */
    private fun NavDestination.isTabRoot(): Boolean {
        val graph: NavGraph = parent ?: return false
        return graph.route in tabGraphRoutes && graph.startDestinationRoute == route
    }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
        initialState.destination.isTabRoot() && targetState.destination.isTabRoot()

    private fun fadeThroughIn(): EnterTransition =
        fadeIn(tween(DURATION - FADE_OUT, delayMillis = FADE_OUT, easing = LinearOutSlowInEasing)) +
            scaleIn(tween(DURATION - FADE_OUT, delayMillis = FADE_OUT, easing = LinearOutSlowInEasing), initialScale = 0.92f)

    private fun fadeThroughOut(): ExitTransition =
        fadeOut(tween(FADE_OUT, easing = FastOutLinearInEasing))

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (isTabSwitch()) fadeThroughIn()
        else slideInHorizontally(tween(DURATION)) { it / SLIDE_FRACTION } + fadeIn(tween(DURATION))
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (isTabSwitch()) fadeThroughOut()
        else slideOutHorizontally(tween(DURATION)) { -it / SLIDE_FRACTION } + fadeOut(tween(FADE_OUT))
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (isTabSwitch()) fadeThroughIn()
        else slideInHorizontally(tween(DURATION)) { -it / SLIDE_FRACTION } + fadeIn(tween(DURATION))
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (isTabSwitch()) fadeThroughOut()
        else slideOutHorizontally(tween(DURATION)) { it / SLIDE_FRACTION } + fadeOut(tween(DURATION))
    }
}
