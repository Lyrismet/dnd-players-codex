package com.lyrismet.incadent.core.change

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

private data class Fresh(
    val value: Set<Int>?,
    val added: Set<Int>,
) : CircuitUiState

// the items that joined the list since its previous value, as a screen would light them up
private class FreshPresenter(
    private val source: MutableStateFlow<Set<Int>?>,
) : Presenter<Fresh> {
    @Composable
    override fun present(): Fresh {
        val value by source.collectAsState()
        val added =
            rememberFreshChange(value, emptySet(), 2.seconds) { before, after ->
                if (before == null) emptySet() else after - before
            }
        return Fresh(value, added)
    }
}

class FreshChangeTest {
    @Test
    fun `the first load stays dark and a later change lights up once`() =
        runTest {
            val source = MutableStateFlow<Set<Int>?>(null)
            FreshPresenter(source).test {
                suspend fun until(check: (Fresh) -> Boolean): Fresh {
                    var item = awaitItem()
                    while (!check(item)) item = awaitItem()
                    return item
                }
                source.value = setOf(1, 2)
                assertEquals(emptySet(), until { it.value == setOf(1, 2) }.added)

                source.value = setOf(1, 2, 3)
                assertEquals(setOf(3), until { it.value == setOf(1, 2, 3) }.added)
                // a load that adds nothing leaves the change playing
                source.value = setOf(1, 3)
                assertEquals(setOf(3), until { it.value == setOf(1, 3) }.added)
                // the window runs out and the change is spent
                until { it.added.isEmpty() }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
