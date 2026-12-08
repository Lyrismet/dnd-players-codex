package com.lyrismet.incadent

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.ext.list.withParentNamed
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

// the code rules of CLAUDE.md that an import scan (ArchitectureTest) cannot see
class KonsistRulesTest {
    private val app = Konsist.scopeFromDirectory("shared/src/commonMain/kotlin")
    private val tests =
        Konsist.scopeFromDirectory("shared/src/commonTest/kotlin") +
            Konsist.scopeFromDirectory("shared/src/androidHostTest/kotlin")

    @Test
    fun `a screen state ends with its event sink`() =
        app.classes().withParentNamed("CircuitUiState").assertTrue { state ->
            state.primaryConstructor
                ?.parameters
                ?.lastOrNull()
                ?.name == "eventSink"
        }

    @Test
    fun `a screen state holds no repository or navigator`() =
        app.classes().withParentNamed("CircuitUiState").assertFalse { state ->
            state.primaryConstructor?.parameters.orEmpty().any {
                it.type.name.endsWith("Repository") || it.type.name.endsWith("Navigator")
            }
        }

    @Test
    fun `a repository implementation is bound into the graph`() =
        app.classes().withNameEndingWith("RepositoryImpl").assertTrue { impl ->
            listOf("Inject", "SingleIn", "ContributesBinding").all(impl::hasAnnotationWithName)
        }

    @Test
    fun `a presenter takes interfaces and never an implementation`() =
        app.classes().withNameEndingWith("Presenter").assertFalse { presenter ->
            presenter.primaryConstructor
                ?.parameters
                .orEmpty()
                .any { it.type.name.endsWith("Impl") }
        }

    @Test
    fun `a ui file never touches a repository or a navigator`() =
        app.files
            .filter { it.name.endsWith("Ui") && it.packagee?.name?.contains(".presentation") == true }
            .assertFalse { file ->
                file.imports.any {
                    it.name.contains(".domain.repository.") || it.name == "com.slack.circuit.runtime.Navigator"
                }
            }

    // Kotlin/Native rejects such names, so the iOS test build breaks while Android still passes
    @Test
    fun `a test name has no comma or dot`() =
        tests.functions().filter { it.hasAnnotationWithName("Test") }.assertFalse { test ->
            test.name.contains(',') || test.name.contains('.')
        }
}
