package com.thechance.solarsystem.scorableAreaSample

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.annotation.FrequentlyChangingValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.util.fastRoundToInt

private class ScrollableAreaSampleScrollState(
    initial: Int
) : ScrollableState {

    @get:FrequentlyChangingValue
    var value by mutableIntStateOf(initial)
        private set
    private var accumulator: Float = 0f

    var maxValue: Int
        get() = _maxValueState.intValue
        set(newMax) {
            _maxValueState.intValue = newMax
            Snapshot.withoutReadObservation {
                if (value > newMax) {
                    value = newMax
                }
            }
        }
    private var _maxValueState = mutableIntStateOf(Int.MAX_VALUE)
    private val scrollableState = ScrollableState {
        val absolute = (value + it + accumulator)
        val newValue = absolute.coerceIn(0f, maxValue.toFloat())
        val changed = absolute != newValue
        val consumed = newValue - value
        val consumedInt = consumed.fastRoundToInt()
        value += consumedInt
        accumulator = consumed - consumedInt
        if (changed) consumed else it
    }

    override suspend fun scroll(
        scrollPriority: MutatePriority,
        block: suspend ScrollScope.() -> Unit,
    ): Unit = scrollableState.scroll(scrollPriority, block)

    override fun dispatchRawDelta(delta: Float): Float = scrollableState.dispatchRawDelta(delta)

    override val isScrollInProgress: Boolean
        get() = scrollableState.isScrollInProgress

    override val canScrollBackward: Boolean by derivedStateOf { value > 0 }

    override val lastScrolledForward: Boolean
        get() = scrollableState.lastScrolledForward

    override val lastScrolledBackward: Boolean
        get() = scrollableState.lastScrolledBackward

    companion object {
        val Saver: Saver<ScrollableAreaSampleScrollState, *> =
            Saver(save = { it.value }, restore = { ScrollableAreaSampleScrollState(it) })
    }
}

@Composable
private fun rememberScrollableAreaSampleScrollState(
    initial: Int = 0
): ScrollableAreaSampleScrollState {
    return rememberSaveable(saver = ScrollableAreaSampleScrollState.Saver) {
        ScrollableAreaSampleScrollState(initial = initial)
    }
}