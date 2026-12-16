package com.example.dotnotification.ui

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** A count in words that changes with the number, like "1 app" and "5 apps", in the app's language. */
@Composable
fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String {
    // Reading the configuration redraws this when the language changes in place.
    androidx.compose.ui.platform.LocalConfiguration.current
    return LocalContext.current.resources.getQuantityString(id, count, *args)
}
