package com.code7.wordoftheworld.ui.res

import androidx.compose.runtime.Composable
import com.code7.wordoftheworld.platform.PlatformLocale
import com.code7.wordoftheworld.platform.currentLocale
import com.code7.wordoftheworld.platform.formatInteger
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource as composePluralStringResource
import org.jetbrains.compose.resources.stringResource as composeStringResource

/*
 * Compose Multiplatform substitutes `%1$d` with `toString()`, while Android's `stringResource` formats it
 * with the UI locale (Arabic-Indic digits under Arabic, for example). These wrappers keep Android's
 * behaviour on every platform; the UI imports them instead of the Compose ones.
 */

@Composable
fun stringResource(resource: StringResource): String = composeStringResource(resource)

@Composable
fun stringResource(
    resource: StringResource,
    vararg formatArgs: Any,
): String = formatTemplate(composeStringResource(resource), formatArgs, currentLocale())

@Composable
fun pluralStringResource(
    resource: PluralStringResource,
    quantity: Int,
): String = composePluralStringResource(resource, quantity)

@Composable
fun pluralStringResource(
    resource: PluralStringResource,
    quantity: Int,
    vararg formatArgs: Any,
): String = formatTemplate(composePluralStringResource(resource, quantity), formatArgs, currentLocale())

private val placeholder = Regex("""%(\d+)\$([ds])""")

/** Replaces `%N$s` with the argument's text and `%N$d` with the integer in [locale]'s digits. */
internal fun formatTemplate(
    template: String,
    args: Array<out Any>,
    locale: PlatformLocale,
): String =
    placeholder.replace(template) { match ->
        val arg = args.getOrNull(match.groupValues[1].toInt() - 1) ?: return@replace match.value
        when {
            match.groupValues[2] == "d" && arg is Int -> formatInteger(arg.toLong(), locale)
            match.groupValues[2] == "d" && arg is Long -> formatInteger(arg, locale)
            else -> arg.toString()
        }
    }
