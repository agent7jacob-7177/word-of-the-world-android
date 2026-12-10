package com.code7.wordoftheworld.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ExportObjCClass
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController

/**
 * The status bar content color, driven from Compose: dark content on light themes, light content on dark
 * themes and while a screen with a dark header asks for it ([LightStatusBarIcons]), like on Android.
 */
internal object IosStatusBar {
    private var darkTheme = false
    private var lightRequests = 0
    private var host: StatusBarHostController? = null

    val style: UIStatusBarStyle
        get() = if (darkTheme || lightRequests > 0) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent

    fun setDarkTheme(dark: Boolean) {
        if (darkTheme == dark) return
        darkTheme = dark
        host?.setNeedsStatusBarAppearanceUpdate()
    }

    fun requestLight() {
        lightRequests++
        if (lightRequests == 1) host?.setNeedsStatusBarAppearanceUpdate()
    }

    fun releaseLight() {
        lightRequests = (lightRequests - 1).coerceAtLeast(0)
        if (lightRequests == 0) host?.setNeedsStatusBarAppearanceUpdate()
    }

    fun attach(controller: StatusBarHostController) {
        host = controller
    }
}

/**
 * Hosts the Compose view controller as a child and answers UIKit's status bar style query from
 * [IosStatusBar]; Compose Multiplatform recommends a parent controller for this instead of its deprecated
 * delegate. It must be the window's root controller for UIKit to ask it.
 */
@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
@ExportObjCClass
internal class StatusBarHostController(
    private val content: UIViewController,
) : UIViewController(nibName = null, bundle = null) {
    override fun viewDidLoad() {
        super.viewDidLoad()
        IosStatusBar.attach(this)
        addChildViewController(content)
        content.view.setFrame(view.bounds)
        content.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        view.addSubview(content.view)
        content.didMoveToParentViewController(this)
    }

    override fun preferredStatusBarStyle(): UIStatusBarStyle = IosStatusBar.style
}
