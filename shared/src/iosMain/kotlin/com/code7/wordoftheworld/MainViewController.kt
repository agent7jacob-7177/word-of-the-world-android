package com.code7.wordoftheworld

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Entry point for the iOS app: the Xcode project's SwiftUI/UIKit shell hosts this controller. */
fun MainViewController(): UIViewController {
    IosApp.start()
    return ComposeUIViewController { App() }
}
