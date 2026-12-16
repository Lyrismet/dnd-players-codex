package com.lyrismet.incadent.feature.campaign.presentation.room

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.feature.campaign.domain.model.FileCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.presentation.CampaignLibraryScreenState
import com.lyrismet.incadent.feature.campaign.presentation.CampaignLibraryUi
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignCardItem
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignHeaderPills
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignLibraryState
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSections
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSourceItem
import com.lyrismet.incadent.feature.campaign.presentation.sheet.PlayTogether
import com.lyrismet.incadent.feature.campaign.presentation.sheet.PlayTogetherSection
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomMark
import com.lyrismet.incadent.feature.codex.presentation.CodexState
import com.lyrismet.incadent.feature.codex.presentation.CodexUi
import com.lyrismet.incadent.feature.combat.presentation.round.RoundHeader
import com.lyrismet.incadent.testing.WithEmbeddedScreens
import com.lyrismet.incadent.testing.quietRoomCopy
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.runtime.presenter.Presenter
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

// the sheet bodies, the bottom sheet opens in its own window the capture does not see
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class RoomScreenshotTest {
    private val sources =
        listOf(
            CampaignSourceItem("c1", "Тени Блэквуда", "8 сессий · Мира, колдунья 5 ур."),
            CampaignSourceItem("c2", "Проклятие Сан-Читлана", "8 сессий"),
        )

    @Test
    fun `room sheets in every state`() {
        listOf(
            "create_empty" to RoomSheet.Create(name = "Морской дракон"),
            "create_copy" to RoomSheet.Create(true, "Тени Блэквуда", sources, "c1"),
            "create_offline" to RoomSheet.Create(name = "Морской дракон", error = CreateError.OFFLINE),
            "created" to RoomSheet.Created("Морской дракон", "H7QM2P", 7),
            "join_empty" to RoomSheet.Join(),
            "join_typing" to RoomSheet.Join("H7QM"),
            "join_checking" to RoomSheet.Join("H7QM2P", JoinStatus.CHECKING),
            "join_not_found" to RoomSheet.Join("H7QM2B", JoinStatus.NOT_FOUND),
            "join_full" to RoomSheet.Join("H7QM2P", JoinStatus.FULL),
            "join_offline" to RoomSheet.Join("H7QM2P", JoinStatus.OFFLINE),
            "character" to RoomSheet.Character("Морской дракон", listOf("Аня", "Дима")),
            "character_form" to
                RoomSheet.Character("Морской дракон", emptyList(), CharacterForm("Мира", "Колдунья", "", 3, 21)),
        ).forEach { (tag, sheet) ->
            captureRoboImage("room/sheet_$tag.png") { SheetBody { RoomSheetContent(sheet, onEvent = {}) } }
        }
    }

    @Test
    fun `the room sheet of the owner and of a player`() {
        val members =
            listOf(
                RoomMemberRow("a", "Аня", 0, "Мира · тифлинг, колдунья 7 ур.", isMe = true, isOwner = true),
                RoomMemberRow("d", "Дима", 1, "Торвальд · дварф, жрец 7 ур."),
                RoomMemberRow("l", "Лена", 2, hidden = true),
                RoomMemberRow("o", "Оля", 3, "Брек · полуорк, варвар 7 ур.", left = true),
            )
        val settings = MyRoomSettings(true, true, false, "Аня", "Мира")
        val owner = RoomView(true, 3, InviteView.Code("H7QM2P", 5), members, settings)
        val player = owner.copy(isOwner = false, invite = null)
        listOf(
            "owner" to owner,
            "full" to owner.copy(memberCount = 8, invite = InviteView.Full),
            "expired" to owner.copy(invite = InviteView.Expired("H7QM2P")),
            "player" to player,
        ).forEach { (tag, room) ->
            captureRoboImage("room/room_$tag.png") { SheetBody { RoomContent(RoomState("Морской дракон", room)) } }
        }
    }

    @Test
    fun `the confirmations of the room sheet`() {
        listOf(
            "reset" to RoomDialog.ResetCode("H7QM2P"),
            "delete" to RoomDialog.Delete("Морской"),
            "leave" to RoomDialog.Leave,
            "leave_character" to RoomDialog.Leave,
            "exclude" to RoomDialog.Exclude(RoomMemberRow("d", "Дима", 1, "Торвальд · дварф, жрец 7 ур.")),
        ).forEach { (tag, dialog) ->
            captureRoboImage("room/room_confirm_$tag.png") {
                val character = "Мира".takeIf { tag == "leave_character" }
                SheetBody { RoomConfirmationContent(dialog, RoomState("Морской дракон", myCharacter = character)) }
            }
        }
    }

    @Test
    fun `the header of a shared campaign`() {
        captureRoboImage("room/header.png") {
            SheetBody {
                CampaignHeaderPills("Морской дракон", "", roomMark = RoomMark(5), onEvent = {})
                CampaignHeaderPills(
                    "Очень длинное название кампании про дракона",
                    "",
                    roomMark = RoomMark(5, SyncStatus.Pending(12)),
                    onEvent = {},
                )
                statuses.forEach { CampaignHeaderPills("Морской дракон", "", RoomMark(5, it), onEvent = {}) }
            }
        }
    }

    // the overline takes the whole width, a mark placed after it would be measured to nothing
    @Test
    fun `the room mark stays visible in the codex and fight headers`() {
        captureRoboImage("room/header_codex.png") {
            WithEmbeddedScreens {
                AppTheme {
                    CodexUi(
                        CodexState(roomMark = RoomMark(5, SyncStatus.Synced), isLoading = false),
                    )
                }
            }
        }
        captureRoboImage("room/header_fight.png") {
            CircuitCompositionLocals(
                markCircuit(SyncStatus.Offline),
            ) { SheetBody { RoundHeader(round = 3, onEnd = {}) } }
        }
    }

    @Config(qualifiers = "ru-w360dp-h800dp-xhdpi")
    @Test
    fun `the fight header keeps the time and the mark on a narrow phone`() {
        captureRoboImage("room/header_fight_narrow.png") {
            CircuitCompositionLocals(markCircuit(SyncStatus.Pending(12))) {
                SheetBody {
                    RoundHeader(
                        round = 26,
                        onEnd = {},
                        menu = { AppButton(text = "•••", onClick = {}, height = 36.dp) },
                        trailing = { AppButton(text = "Итоги · 128", onClick = {}, height = 36.dp) },
                    )
                }
            }
        }
    }

    private fun markCircuit(status: SyncStatus): Circuit =
        Circuit
            .Builder()
            .addPresenter<RoomMarkScreen, RoomMarkState> { _, _, _ ->
                object : Presenter<RoomMarkState> {
                    @Composable
                    override fun present() = RoomMarkState(RoomMark(5, status))
                }
            }.addUi<RoomMarkScreen, RoomMarkState> { state, modifier -> RoomMarkUi(state, modifier) }
            .quietRoomCopy()
            .build()

    @Test
    fun `the status line of the room sheet`() {
        statuses.forEach { status ->
            val tag = status::class.simpleName.orEmpty().lowercase()
            captureRoboImage("room/room_sync_$tag.png") {
                SheetBody { RoomContent(RoomState("Морской дракон", playerRoom(), sync = status)) }
            }
        }
    }

    @Test
    fun `the sheets of a lost room`() {
        listOf(
            "excluded" to LostRoom.Excluded("Морской дракон", LostCharacter(7, "Мира")),
            "excluded_bare" to LostRoom.Excluded("Морской дракон", null),
            "deleted" to LostRoom.Deleted("Морской дракон", 14),
        ).forEach { (tag, lost) ->
            captureRoboImage("room/room_lost_$tag.png") {
                SheetBody { RoomLostContent(RoomLostState(lost)) }
            }
        }
    }

    @Test
    fun `the return sheet in every step`() {
        val card = RoomMemberRow("", "Аня", 0, "Мира · тифлинг, колдун 7 ур.", left = true)
        listOf(
            "start" to RoomReturnState("Морской дракон", card, waiting = false),
            "waiting" to RoomReturnState("Морской дракон", card.copy(character = null), ReturnStep.NoFile),
            "no_file" to RoomReturnState("Морской дракон", card, ReturnStep.NoFile, waiting = false),
            "picked" to
                RoomReturnState(
                    "Морской дракон",
                    card,
                    ReturnStep.Picked("Мира.incadent.json", FileCharacter("Мира", "Тифлинг", "Колдун", 7)),
                    waiting = false,
                ),
            "wrong" to
                RoomReturnState(
                    "Морской дракон",
                    card,
                    ReturnStep.Picked("Пепел.incadent.json"),
                    waiting = false,
                    failed = true,
                ),
        ).forEach { (tag, state) ->
            captureRoboImage("room/room_return_$tag.png") {
                SheetBody { RoomReturnContent(state, pick = {}) }
            }
        }
    }

    @Test
    fun `the notice of a deleted room copy`() {
        captureRoboImage("room/room_copy_banner.png") {
            SheetBody { RoomCopyUi(RoomCopyState(daysLeft = 3)) }
        }
    }

    private val statuses =
        listOf(
            SyncStatus.Synced,
            SyncStatus.Syncing,
            SyncStatus.Offline,
            SyncStatus.Pending(3),
            SyncStatus.Failed(refused = true),
            SyncStatus.Unavailable,
        )

    private fun playerRoom() = RoomView(false, 3, null, listOf(RoomMemberRow("a", "Аня", 0, isMe = true)), null)

    // a code a friend sent is on the clipboard, the empty join sheet takes it at once
    @Test
    fun `the join sheet takes a whole code from the clipboard`() {
        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("code", "h7q-m2p"))
        val events = mutableListOf<RoomEvent>()
        captureRoboImage("room/sheet_join_clipboard.png") {
            SheetBody { RoomSheetContent(RoomSheet.Join(), onEvent = { events += it }) }
        }
        assertEquals(listOf<RoomEvent>(RoomEvent.CodeChanged("H7QM2P")), events)
    }

    @Test
    fun `campaign cards with the room mark and the play together buttons`() {
        val library =
            CampaignLibraryState(
                live =
                    listOf(
                        card("1", "Морской дракон", current = true, members = 5),
                        card("2", "Тени Блэквуда"),
                        card("3", "Пепел Арканума", members = 4),
                    ),
                archived = listOf(card("4", "Проклятие Сан-Читлана", archived = true)),
            )
        listOf(PlayTogether.CREATE_AND_JOIN, PlayTogether.JOIN).forEach { play ->
            captureRoboImage("room/library_${play.name.lowercase()}.png") {
                SheetBody {
                    CampaignSections(library, onOpen = {}, onRename = {}, onFinish = {}, onExport = {})
                    PlayTogetherSection(play, onEvent = {})
                }
            }
        }
    }

    @Test
    fun `first launch with the party card and the code button`() {
        captureRoboImage("room/onboarding.png") {
            AppTheme {
                CampaignLibraryUi(
                    CampaignLibraryScreenState(
                        library = CampaignLibraryState(playTogether = PlayTogether.JOIN),
                        isOnboarding = true,
                    ),
                )
            }
        }
    }

    private fun card(
        id: String,
        name: String,
        current: Boolean = false,
        archived: Boolean = false,
        members: Int? = null,
    ) = CampaignCardItem(id, name, "8 сессий · Мира, колдунья 7 ур.", "3 окт", current, archived, members)

    @Composable
    private fun SheetBody(content: @Composable () -> Unit) {
        // the syncing arc turns forever, a capture would wait for it to stop
        CompositionLocalProvider(LocalReduceMotion provides true) {
            AppTheme {
                Column(
                    Modifier.background(AppPalette.Surface).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) { content() }
            }
        }
    }
}
