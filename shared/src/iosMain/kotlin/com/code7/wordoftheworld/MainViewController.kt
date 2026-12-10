package com.code7.wordoftheworld

import androidx.compose.ui.window.ComposeUIViewController
import com.code7.wordoftheworld.platform.StatusBarHostController
import com.code7.wordoftheworld.ui.navigation.StartScreen
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController

/**
 * Entry point for the iOS app: the Xcode project's scene delegate makes this the window's root controller
 * (so it decides the status bar style).
 * `-wotwScreen <spec>` (see [StartScreen]) opens that screen after launch and skips the welcome.
 */
fun MainViewController(): UIViewController {
    IosApp.start()
    val startScreen = StartScreen.parse(launchArgument(LaunchArguments.START_SCREEN))
    if (startScreen != null) IosApp.skipWelcome()
    return StatusBarHostController(ComposeUIViewController { App(startScreen) })
}

private object LaunchArguments {
    const val START_SCREEN = "-wotwScreen"
}

/** The value after [name] in the process arguments, as Xcode schemes and `simctl launch` pass them. */
internal fun launchArgument(name: String): String? {
    val arguments = NSProcessInfo.processInfo.arguments.filterIsInstance<String>()
    val index = arguments.indexOf(name)
    return if (index >= 0) arguments.getOrNull(index + 1) else null
}
