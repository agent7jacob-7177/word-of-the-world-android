package com.code7.wordoftheworld.platform

import androidx.compose.runtime.Composable

/** Calls [onBack] on the system back action (Android back button or gesture); no-op where there is none. */
@Composable
expect fun PlatformBackHandler(onBack: () -> Unit)
