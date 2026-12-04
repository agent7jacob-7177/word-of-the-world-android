package com.code7.wordoftheworld.testing

import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit

/**
 * Owns the ViewModels a test creates and clears them (cancelling `viewModelScope`, calling `onCleared`) when
 * the test finishes, then waits until their coroutines have completed. Cancelling alone is not enough: work
 * running on another thread (a Room query, a DataStore read) still resumes its parent on `Dispatchers.Main`
 * when it ends, and that must not overlap the next `setMain`/`resetMain`.
 *
 * Wrap every ViewModel a test builds in [track]. Tests that close a database or DataStore in `@After` should
 * call [clearViewModels] first, so collectors stop before their source goes away.
 */
open class ViewModelClearingRule : TestWatcher() {
    private val store = ViewModelStore()
    private val jobs = mutableListOf<Job>()
    private var count = 0

    fun <T : ViewModel> track(viewModel: T): T {
        jobs += viewModel.viewModelScope.coroutineContext.job
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = viewModel as VM
            }
        ViewModelProvider(store, factory)["tracked-${count++}", viewModel.javaClass]
        return viewModel
    }

    /** Clears every tracked ViewModel and waits for its coroutines to finish. Safe to call more than once. */
    fun clearViewModels() {
        store.clear()
        val deadline = System.nanoTime() + DRAIN_TIMEOUT_NANOS
        while (jobs.any { !it.isCompleted }) {
            check(System.nanoTime() < deadline) { "Cleared ViewModels still have running coroutines" }
            drainMain()
            Thread.sleep(1)
        }
        jobs.clear()
    }

    /** Runs whatever the cancelled coroutines queued on Main. Defaults to Robolectric's main looper. */
    protected open fun drainMain() = shadowOf(Looper.getMainLooper()).idle()

    override fun finished(description: Description) = clearViewModels()

    private companion object {
        val DRAIN_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(5)
    }
}

/**
 * Sets [dispatcher] as `Dispatchers.Main` before each test and resets it afterwards, clearing the tracked
 * ViewModels first. Use this instead of calling `Dispatchers.setMain`/`resetMain` by hand.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : ViewModelClearingRule() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun drainMain() = dispatcher.scheduler.advanceUntilIdle()

    override fun finished(description: Description) {
        try {
            clearViewModels()
        } finally {
            Dispatchers.resetMain()
        }
    }
}
