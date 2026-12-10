package com.code7.wordoftheworld

/** Implemented by the Application so shared composables can reach the container. */
interface AppContainerOwner {
    val container: AppContainer
}
