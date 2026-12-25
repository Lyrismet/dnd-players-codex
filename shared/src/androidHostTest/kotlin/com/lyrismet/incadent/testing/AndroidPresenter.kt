package com.lyrismet.incadent.testing

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withCompositionLocals
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import app.cash.molecule.RecompositionMode
import app.cash.molecule.moleculeFlow
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/** gives a presenter under test the locals the app root provides, run it with the robolectric runner */
fun <S : CircuitUiState> Presenter<S>.withAndroidLocals(overlay: OverlayNavigator = OverlayNavigator()): Presenter<S> {
    val delegate = this
    val context = ApplicationProvider.getApplicationContext<Context>()
    return object : Presenter<S> {
        @Composable
        override fun present(): S =
            withCompositionLocals(
                LocalContext provides context,
                LocalConfiguration provides context.resources.configuration,
                LocalDensity provides Density(context),
                LocalOverlayNavigator provides overlay,
            ) { delegate.present() }
    }
}

/** like circuit's test but composes on one thread as the app does, several flows of the database race without it */
suspend fun <S : CircuitUiState> Presenter<S>.testOnOneThread(block: suspend ReceiveTurbine<S>.() -> Unit) =
    moleculeFlow(RecompositionMode.Immediate) { present() }
        .flowOn(Dispatchers.Default.limitedParallelism(1))
        .distinctUntilChanged()
        .test(validate = { block() })

/** skips the states of a presenter under test until one passes the [check] */
suspend fun <T> ReceiveTurbine<T>.awaitUntil(check: (T) -> Boolean): T {
    while (true) {
        val state = awaitItem()
        if (check(state)) return state
    }
}
