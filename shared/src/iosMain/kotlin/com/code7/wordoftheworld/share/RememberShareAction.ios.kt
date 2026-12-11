package com.code7.wordoftheworld.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.platform.AppLog
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.app_name
import com.code7.wordoftheworld.resources.share_card_from_fmt
import com.code7.wordoftheworld.resources.share_card_language_country_fmt
import com.code7.wordoftheworld.resources.share_card_sources
import com.code7.wordoftheworld.resources.share_text_fmt
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberShareAction(): (Word) -> Unit {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        val action: (Word) -> Unit = { word ->
            scope.launch {
                try {
                    shareWord(word)
                } catch (e: CancellationException) {
                    throw e
                } catch (expected: Exception) {
                    AppLog.w("ShareCard", "Could not share ${word.id}", expected)
                }
            }
        }
        action
    }
}

private suspend fun shareWord(word: Word) {
    val strings =
        IosShareCardStrings(
            appName = getString(Res.string.app_name),
            sources = getString(Res.string.share_card_sources),
            from = { getString(Res.string.share_card_from_fmt, it) },
            languageCountry = {
                language,
                country,
                ->
                getString(Res.string.share_card_language_country_fmt, language, country)
            },
        )
    val lines = strings.resolve(word)
    val text = getString(Res.string.share_text_fmt, word.word, word.meaning, word.language.name)
    val png = withContext(Dispatchers.Default) { IosShareCardRenderer.renderPng(word, lines) }
    withContext(Dispatchers.Main) { present(png, text) }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun present(
    png: ByteArray,
    text: String,
) {
    val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
    val image = UIImage.imageWithData(data) ?: return
    val presenter = topViewController() ?: return
    val sheet = UIActivityViewController(activityItems = listOf(image, text), applicationActivities = null)
    // iPad shows the sheet as a popover, which needs an anchor: the middle of the screen, without an arrow.
    sheet.popoverPresentationController?.let { popover ->
        popover.sourceView = presenter.view
        popover.sourceRect = presenter.view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
        popover.permittedArrowDirections = 0uL
    }
    presenter.presentViewController(sheet, animated = true, completion = null)
}

private fun topViewController(): UIViewController? {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val windows = scene?.windows.orEmpty().filterIsInstance<UIWindow>()
    var controller = (windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull())?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}
