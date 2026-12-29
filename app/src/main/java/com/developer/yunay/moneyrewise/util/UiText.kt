package com.developer.yunay.moneyrewise.util

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * Text a ViewModel wants to show, kept as a string resource (plus its arguments) instead of a
 * finished String. It is turned into text only when drawn, so it always follows the language the
 * user picked, even after the language changes while the ViewModel is alive.
 * Arguments may themselves be [UiText].
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Plural(@PluralsRes val id: Int, val count: Int, val args: List<Any> = listOf(count)) : UiText
    /** Text that is already readable as is: a server message, a name typed by the user. */
    data class Raw(val text: String) : UiText

    fun asString(context: Context): String = when (this) {
        is Raw -> text
        is Res -> context.getString(id, *resolve(context, args))
        is Plural -> context.resources.getQuantityString(id, count, *resolve(context, args))
    }

    private fun resolve(context: Context, args: List<Any>): Array<Any> =
        args.map { if (it is UiText) it.asString(context) else it }.toTypedArray()
}

fun uiText(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())
fun uiPlural(@PluralsRes id: Int, count: Int, vararg args: Any): UiText =
    UiText.Plural(id, count, if (args.isEmpty()) listOf(count) else args.toList())

@Composable
fun UiText.asString(): String {
    LocalConfiguration.current // re-read when the language changes
    return asString(LocalContext.current)
}
