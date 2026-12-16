/*
 * Dot Notification
 * Text.kt: Small helpers for translated text.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.ui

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
