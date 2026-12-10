package glass.yasan.orbit.catalog

import androidx.compose.runtime.withFrameNanos
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private val ScreenTime = 500.milliseconds

/**
 * Opens every screen of the graph once. Only what a screen shows when it opens is covered, not what scrolling or
 * a click would bring up.
 */
internal suspend fun NavHostController.openEveryScreen() {
    // The first frame gives the controller its graph.
    withFrameNanos {}
    val start = checkNotNull(graph.startDestinationRoute)

    graph.screenRoutes().forEach { route ->
        popBackStack(route = start, inclusive = false)
        if (route != start) navigate(route)
        delay(ScreenTime)
        withFrameNanos {}
        println("Smoke test: opened $route")
    }
}

/**
 * The route of every screen in the graph, read from the graph so that a new screen is covered without a change
 * here. A route that takes an argument is left out, as there is no value to open it with.
 */
private fun NavGraph.screenRoutes(): List<String> =
    flatMap { destination ->
        if (destination is NavGraph) destination.screenRoutes() else listOfNotNull(destination.route)
    }.filterNot { route -> '{' in route }
