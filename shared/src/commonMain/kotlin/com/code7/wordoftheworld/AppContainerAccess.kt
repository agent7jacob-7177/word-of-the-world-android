package com.code7.wordoftheworld

import androidx.compose.runtime.Composable

/** The process-wide [AppContainer] (Android: owned by the Application; iOS: created on first use). */
@Composable
expect fun appContainer(): AppContainer

/** Like [appContainer], but null where there is none (Android tests running under a plain Application). */
@Composable
expect fun appContainerOrNull(): AppContainer?
