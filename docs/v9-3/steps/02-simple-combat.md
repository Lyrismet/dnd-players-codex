# Шаг 2: Упрощённый бой

**Цель:** Упрощённый бой на вкладке "Бой" для своего персонажа без подготовки, врагов и итогов; вид боя выбирается в начале, подробный бой остаётся.

**Читать (только это):** `DEV.md`: эпик E. Холст: раунд 4, блоки `4a` (выбор вида, журнал, конец боя) и `4b` (экран боя: обычный, заклинания открыты, реакция потрачена). `docs/CORE_COMPONENTS.md`: строки из раздела "Компоненты" ниже.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/domain/model/Combat.kt` (`CombatMode`, поле в `Combat`)
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/data/CombatRepositoryImpl.kt`, `domain/repository/CombatRepository.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/list/` (`CombatListUi.kt`: `CombatRow`, `CombatFooterBar`)
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/round/` (`CombatRoundUi.kt`: `RoundHeader`, `RoundPanelTabsUi.kt`: `ConditionsTab`, `MarkTag`, `RoundHpPad`)
- новый экран упрощённого боя в `feature/combat/presentation/simple/` (Screen, Presenter, Ui, Circuit по образцу `round/`)
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/me/presentation/` (`MeHeader.kt`: `MeHitPointsCard`, `MeResourcesTab.kt`: `ResourceLine`), `me/presentation/spells/SpellsBlock.kt`
- `shared/src/commonMain/sqldelight/com/lyrismet/incadent/db/Combat.sq`, `shared/src/commonMain/sqldelight/migrations/29.sqm`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/data/file/` (файл обмена)

**Компоненты (не рисовать заново):**
- Шит "Какой бой?": `AppBottomSheet` + `AppSheetHeader` (overline "НОВЫЙ БОЙ") + `AppSheetColumn`. Варианты - `AppIconListRow` (плашка значка, название, подпись, `AppChevron`); неактивный вариант - та же строка без `onClick`, подпись про персонажа.
- Плашка вида боя в журнале и в шите - один компонент: `IconBadge` (34dp, `AppShapes.Control`) со значком. Мечи - глиф `CombatTabIcon`, человечек - `EntityIcons.Me` через `AppEntityIcon`. Если значок нужен в двух местах, вынести в `combat/presentation/summary` (общий подпакет) как `CombatModeBadge`, а не копировать.
- Строка журнала - нынешний `CombatRow`, исход - `OutcomeBadge` (у упрощённого его нет).
- Шапка боя - нынешний `RoundHeader` (сделать `internal` и передать, что показывать), не копия.
- Карточка состояния: `Modifier.appCard`; хиты - `MeHitPointsCard`. Он `internal` в `feature/me/presentation`, а бой не может его импортировать: вынести его (и `ResourceLine` ресурсов) в общий подпакет `feature/me/presentation/vitals`, добавить `"vitals"` в `SHARED_PRESENTATION` в `ArchitectureTest`. Не копировать.
- Чипы состояний и концентрации - `MarkTag` и чип состояния из `RoundPanelTabsUi.kt` (цвета `RoundColors`, текст `chipText`), "+ Состояние" открывает нынешний `ConditionsTab` в `AppBottomSheet`.
- Ячейки и заклинания - `SpellsBlock` целиком. Добавить ему параметры: скрыть плитки "Хар-ка / СЛ / Атака" и кнопки "Изменить" / "+ Заклинание", свернуть список. Свёрнутый список - `AppDisclosure` ("ЗАКЛИНАНИЯ", в `summary` число заклинаний). Плитки кругов - нынешний `LevelTile` с `AppCells`.
- Ресурсы - `ResourceLine` (`AppCells`, `CellTone.Gold`, `CellSize.Medium`) из подпакета `vitals`.
- Панель действий: `AppButton` (`Medium`): "Урон" - `Maroon`/`Tinted`, "Реакция" - `Gold`/`Tinted` (потраченная - `Neutral`/`Ghost` с зачёркиванием), "Раунд N ›" - `Gold`/`Solid`, "‹" - `Neutral`/`Ghost`. Зелёного тона у `AppButton` нет: для "Лечения" добавить тон `Emerald` в `ButtonTone` (одна строка в `CORE_COMPONENTS.md`), не рисовать кнопку руками. Фон панели - как у `CombatFooterBar`.
- "Урон" и "Лечение" открывают `RoundHpPad` (правка хитов участника, она уже пишет и в лист).
- Бар после конца боя - `UndoToast` через `UndoController.show`.

**Миграция и тесты:** `29.sqm`: `combat.mode` (`DEFAULT 'DETAILED'`) и `combat.hp_start`, тест миграции рядом с тестами репозитория. Файл обмена: поля с умолчанием, `FILE_VERSION`, тест туда-обратно. `commonTest`: текст заметки и строки журнала (с ячейками и без), сброс реакции, отмена конца боя.

**Не трогать:** подробный бой (подготовка, очередь, калькулятор, итоги), вкладку "Я" (кроме выноса `MeHitPointsCard` и `ResourceLine` без изменения вида).

**Приёмка:**
- "Начать бой" открывает "Какой бой?" с двумя вариантами и значками; без своего персонажа упрощённый неактивен.
- Экран как `4b`: шапка, карточка состояния, ячейки, свёрнутые заклинания, ресурсы, закреплённая панель, отступ под кнопкой "Я".
- Хиты, ячейки, ресурсы общие с "Я": трата в бою видна на "Я" и обратно.
- Реакция одна на раунд, "Раунд N ›" её возвращает; концентрация со сроком считает раунды.
- "Завершить бой": заметка в сессии, бар с отменой, строка в журнале с человечком и без исхода.
- Старые бои и файлы читаются как подробные.

**Строки и словарь:** `combat_mode_*`, `combat_simple_*`; хиты, заметка, раунд по словарю `CLAUDE.md`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
