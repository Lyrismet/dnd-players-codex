package com.lyrismet.incadent.feature.campaign.presentation

import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.feature.campaign.data.SpokenHere
import com.lyrismet.incadent.feature.campaign.domain.repository.ExampleCampaignRepository
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** the first launch: the language, then the example or past it */
@RunWith(RobolectricTestRunner::class)
class CampaignLibraryPresenterTest {
    private val examples = FakeExamples()

    private fun presenter() =
        CampaignLibraryPresenter(NoCampaigns, SpokenHere(AppLanguage.ENGLISH), ImportSource(), examples)
            .withAndroidLocals()

    @Test
    fun `a new device asks for the language and only then offers the example`() =
        runTest {
            presenter().testOnOneThread {
                awaitUntil { it.firstEntry == FirstEntryStep.LANGUAGE }
                    .eventSink(CampaignLibraryEvent.FirstEntryStepRequested(FirstEntryStep.EXAMPLE))
                val offer = awaitUntil { it.firstEntry == FirstEntryStep.EXAMPLE }
                assertFalse(examples.opened.isCompleted)
                offer.eventSink(CampaignLibraryEvent.ExampleRequested)
                examples.opened.await()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `skipping shows the start screen and is remembered`() =
        runTest {
            presenter().testOnOneThread {
                awaitUntil { it.firstEntry != null }.eventSink(CampaignLibraryEvent.ExampleSkipped)
                assertTrue(awaitUntil { it.firstEntry == null }.isOnboarding)
                cancelAndIgnoreRemainingEvents()
            }
            presenter().testOnOneThread {
                assertNull(awaitItem().firstEntry)
                cancelAndIgnoreRemainingEvents()
            }
            assertFalse(examples.opened.isCompleted)
        }
}

private class FakeExamples : ExampleCampaignRepository {
    private var offered = true
    val opened = CompletableDeferred<Unit>()

    override fun isOffered(): Boolean = offered

    override fun decline() {
        offered = false
    }

    override suspend fun open() {
        opened.complete(Unit)
    }
}
