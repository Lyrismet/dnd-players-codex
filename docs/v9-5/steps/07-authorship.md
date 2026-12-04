# Шаг 7: Авторство, правки и свежие чернила

**Цель:** Авторы заметок в ленте комнаты, правка чужих по разрешению, "правка: Имя" и возврат прежней версии, свежие чернила вместо жёлтой заливки во всех кампаниях.

**Читать (только это):** `DEV.md`: эпик F (F.1-F.3). Холст: раунд 5, раунд 6 (подсветка "свежие чернила"). `docs/CORE_COMPONENTS.md`.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/detail/ (SessionDetailFeed.kt, SessionDetailEntries.kt, SessionDetailPresenter.kt)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/codex/presentation/summary/ (EntitySummary*, карточки)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/component/ (общий модификатор чернил)`
- `docs/RULES.md (строка про правки других игроков)`

**Миграция и тесты:** `commonTest`: возврат прежней версии (правка, Undo), кто может править и удалять.

**Не трогать:** анимации появления и правки от других (шаг 8).

**Приёмка:**
- В комнате имя автора под временем там, где автор сменился, колонка 56.
- Закрытая заметка: пунктирное "Изменить" с замком и тост.
- "правка: Имя", шит "Последняя правка", "Вернуть прежнюю версию" с Undo, то же в кодексе.
- Своя правка в обычной кампании подсвечивается чернилами, а не заливкой.

**Строки и словарь:** `session_edit_*`, `codex_edit_*`. "правка: Имя" без рода.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
