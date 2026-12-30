package com.lyrismet.incadent.feature.campaign.data

import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.file.FileSource
import com.lyrismet.incadent.core.file.LineReaderSource
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.ConflictMode
import com.lyrismet.incadent.feature.campaign.domain.model.ImportRequest
import com.lyrismet.incadent.feature.campaign.domain.model.ImportTarget
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.ExampleCampaignRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import incadent.shared.generated.resources.Res
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.Buffer
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// an empty id tells a declined example from one not offered yet
internal const val NO_EXAMPLE = ""

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ExampleCampaignRepositoryImpl(
    private val campaigns: CampaignRepository,
    private val exchange: CampaignExchangeRepository,
    private val preferences: AppPreferencesRepository,
    private val languages: LanguageRepository,
) : ExampleCampaignRepository {
    private val mutex = Mutex()

    override fun isOffered(): Boolean = preferences.exampleCampaignId() == null

    override fun decline() = preferences.setExampleCampaignId(NO_EXAMPLE)

    override suspend fun open() {
        mutex.withLock {
            val example = campaigns.observeAll().first().firstOrNull { it.isExample }
            if (example == null) {
                install()
            } else {
                if (example.status == CampaignStatus.ARCHIVED) campaigns.resume(example.id)
                campaigns.open(example.id)
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun install() {
        val language = languages.observeLanguage().first()
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val text = Res.readBytes("files/example-${language.tag}.incadent.json").decodeToString().withDaysUpTo(now)
        val request =
            ImportRequest(
                target = ImportTarget.NewCampaign(name = ""),
                conflicts = ConflictMode.SKIP,
                takeAsMine = true,
                takeVitals = true,
            )
        val id = exchange.import(TextOrigin(text), request).campaignId
        // stored before it opens, the screens ask at once whether it is the example
        preferences.setExampleCampaignId(id)
        campaigns.open(id)
    }
}

private class TextOrigin(
    text: String,
) : FileOrigin {
    private val bytes = text.encodeToByteArray()

    override val name = "example.incadent.json"

    override fun open(): FileSource {
        val buffer = Buffer().apply { write(bytes) }
        return LineReaderSource(bytes.size.toLong(), read = { buffer.readAtMostTo(it) })
    }
}
