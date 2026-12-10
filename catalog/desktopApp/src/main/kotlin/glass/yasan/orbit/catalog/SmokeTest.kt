package glass.yasan.orbit.catalog

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.LocalWindowExceptionHandlerFactory
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowExceptionHandlerFactory
import androidx.compose.ui.window.application
import kotlin.concurrent.thread
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.minutes

internal const val SMOKE_TEST_ARGUMENT = "--smoke-test"

private val Timeout = 2.minutes

/**
 * Opens every screen once, then exits with status 0. The first error on the way exits with status 1 instead, as
 * does a run that takes longer than [Timeout].
 *
 * Run on the optimized build, this finds what ProGuard broke: such a class only fails on the screen that first
 * needs it.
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
                App(
                    onSmokeTestPass = {
                        println("Smoke test: passed")
                        exitProcess(0)
                    },
                )
            }
        }
    }
}

private fun failSmokeTest(error: Throwable): Nothing {
    System.err.println("Smoke test: failed")
    error.printStackTrace()
    exitProcess(1)
}
