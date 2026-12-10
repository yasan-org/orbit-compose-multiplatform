package glass.yasan.orbit.catalog

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main(args: Array<String>) {
    if (SMOKE_TEST_ARGUMENT in args) {
        runSmokeTest()
        return
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Orbit Compose Catalog",
        ) {
            App()
        }
    }
}
