package com.code7.wordoftheworld.platform

import androidx.compose.runtime.Composable

// iOS has no system back action; sheets close with their own controls or a tap outside.
@Composable
actual fun PlatformBackHandler(onBack: () -> Unit) = Unit
