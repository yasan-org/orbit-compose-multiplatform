package glass.yasan.orbit.catalog

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.LocalWindowExceptionHandlerFactory
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowExceptionHandlerFactory
import androidx.compose.ui.window.application
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlin.concurrent.thread
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

internal const val SMOKE_TEST_ARGUMENT = "--smoke-test"

private val ScreenTime = 500.milliseconds
private val Timeout = 2.minutes

/**
 * Opens every screen once, then exits with status 0. The first error on the way exits with status 1 instead, as
 * does a run that takes longer than [Timeout].
 *
 * Run on the optimized build, this finds what ProGuard broke: such a class only fails on the screen that first
 * needs it. Only what a screen shows when it opens is covered, not what scrolling or a click would bring up.
 */
@OptIn(ExperimentalComposeUiApi::class)
internal fun runSmokeTest() {
    Thread.setDefaultUncaughtExceptionHandler { _, error -> failSmokeTest(error) }
    thread(isDaemon = true) {
        Thread.sleep(Timeout.inWholeMilliseconds)
        failSmokeTest(IllegalStateException("The smoke test did not finish within $Timeout"))
    }

    // The default handler shows the error in a dialog and keeps the app open.
    val exitOnError = WindowExceptionHandlerFactory { WindowExceptionHandler(::failSmokeTest) }

    application {
        CompositionLocalProvider(LocalWindowExceptionHandlerFactory provides exitOnError) {
            Window(
                onCloseRequest = {
                    failSmokeTest(IllegalStateException("The window was closed before the smoke test finished"))
                },
                title = "Orbit Compose Catalog smoke test",
            ) {
                val navController = rememberNavController()

                App(navController = navController)

                LaunchedEffect(navController) {
                    navController.openEveryScreen()
                    println("Smoke test: passed")
                    exitProcess(0)
                }
            }
        }
    }
}

private suspend fun NavHostController.openEveryScreen() {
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

private fun failSmokeTest(error: Throwable): Nothing {
    System.err.println("Smoke test: failed")
    error.printStackTrace()
    exitProcess(1)
}
