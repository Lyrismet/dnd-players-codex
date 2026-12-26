# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Kotlin Multiplatform (KMP) app targeting Android and iOS, sharing UI (Compose Multiplatform) and business logic through the `shared` module.

- `androidApp` — thin Android entry point; wires `shared` into an `Activity`. No business logic here.
- `iosApp` — Xcode project, the iOS entry point. `ContentView.swift` calls `MainViewControllerKt.MainViewController()` from `shared`'s compiled `.framework` to get the root `UIViewController`. SwiftUI code (if any) lives here, not in `shared`.
- `shared/src/commonMain` — almost everything, grouped by feature first and layered inside each feature (package root `com.lyrismet.incadent`):
  - `feature/<name>/{domain,data,presentation}` — one folder per product feature: `campaign`, `codex` (party, npcs, quests, places), `session` (list + detail, tags), `mention`, `phrases`, `settings`, `combat`, `me` (the player's own character sheet). `domain` holds the feature's models and repository interfaces (`domain/model`, `domain/repository`, pure logic such as `codex/domain/grouping`), no platform or framework dependencies. `data` holds the SQLDelight-backed `*Impl` classes. `presentation` holds the Circuit screens: `Screen` + `CircuitUiState` + `CircuitUiEvent`, a `Presenter`, a `@Composable` UI and a Circuit factory file that registers them in the Metro graph (see boundary rule below). The pieces other features embed live in named subpackages of the owner: `codex/presentation/{summary,quickedit,style,form}` (entity card, in-place editors, status colours, create/edit form), `campaign/presentation/sheet` (campaign sheets and the switcher pill), `combat/presentation/summary` (the saved fight as a card in a session and the outcome badge), `session/presentation/route` (the navigation keys other screens open); all of `mention/presentation` and `phrases/presentation` are meant to be embedded. The rest of a feature's `presentation` is its own screens and private.
  - `core/` — cross-feature building blocks that know no feature, for example `designsystem/` (palette, type, reusable `@Composable`s), `format`, `portrait`, `undo`, `toast`, `errors`, `logging`, `navigation`, `swipehint`, `selectlist`, `language`, `preferences` (app preferences and language, the settings-backed repositories), `campaign` (`CurrentCampaign`, the open campaign every repository reads). **Before writing any new visual block (a card, a pill, a segmented switch, an icon slot, a divider...) check [`docs/CORE_COMPONENTS.md`](docs/CORE_COMPONENTS.md)** — it catalogs everything already built here with params and file paths. Reuse with different parameters instead of re-deriving `clip`/`background`/`border` by hand; add a new entry there in the same PR if you add a genuinely new primitive.
  - `domain/model` — the shared kernel: only types several features need to talk about (`EntityKind`, `Photo`). Do not put feature models here.
  - `persistence/` — the one place that knows every feature's domain types for the database: `AppDatabase` wiring, column adapters, the platform `DatabaseDriverFactory`.
  - `di/` — the Metro dependency graph (`AppGraph`, `DataBindings`, `CircuitBindings`), see "Dependency injection" below; there is no manual DI container. `App.kt`, `AppTabHost.kt` and the platform entry points stay in the package root (the Swift caller `MainViewControllerKt` depends on that file's name).
- `shared/src/androidMain`, `shared/src/iosMain` — `actual` implementations of `commonMain`'s `expect` declarations (e.g. `Platform`, `DatabaseDriverFactory`). Put platform-only code here, not in `commonMain`.

Stack: Compose Multiplatform (UI), Circuit (navigation/presentation), Metro (DI), SQLDelight (local DB), Multiplatform Settings (prefs), Kermit (logging), kotlinx.serialization/coroutines/datetime. Ktor client backs remote fetches (`feature/codex/data/remote`, the spell import). Firebase (online sharing) is being added in v9.5, see "Firebase sharing (v9.5)".

### Architecture
Clean-architecture layering with unidirectional data flow (MVI-style via Circuit), single `shared` module, package-by-feature at the top and clean-architecture layers inside each feature:
- `feature/<f>/presentation` (Presenter + Ui, Circuit) -> `feature/<f>/domain` (models + repository interfaces) <- `feature/<f>/data` (SQLDelight-backed implementations). Dependencies point inward: `domain` knows nothing about `data`, `presentation` or any framework, `presentation` depends on `domain` interfaces only, never on any `data`.
- A feature may use another feature's `domain` (the codex records are mentioned from the session, for example) and the shared presentation subpackages listed above, nothing else of another feature's `presentation`, never its `data`. `ArchitectureTest` (`shared/src/androidHostTest`) enforces this with a plain scan of the imports, the list of shared subpackages is `SHARED_PRESENTATION` there: extend it in the same PR when a new shared piece is added. A shared subpackage must not import its own feature's screens.
- `core/*` is shared cross-feature logic and the design system; it may depend on the shared-kernel `domain/model`, never on a `feature/*` package.
- State flows down as immutable `CircuitUiState`, user intent flows up as `CircuitUiEvent` through `eventSink`. Repositories expose `Flow` for reads and `suspend` functions for writes.
- The database is the single source of truth for the UI: Presenters observe repository flows, they never hold their own copy of persisted data.
- Mentions in session notes are stored as `@[Name_with_underscores|n:12]` tokens (kind letter `n/p/l/q`, record id), resolved by id, so renames never rewrite notes and records sharing a name stay separate. A deleted record's token stays and reads as a "?" tag, undoing the delete restores the record under its old id.
- **Exchange file follows the data**: a new or changed field of a record (column, domain model field) must be checked against the campaign exchange file (`feature/campaign/data/file`). Either it travels (`FileRecord` with a default, `FILE_VERSION` bump, exporter, importer insert and overwrite, `RecordDiff`/`RecordField` with strings in both locales, `ImportRollback`, `RecordValidator`, campaign copy, a round trip test in `CampaignExchangeTest`) or the reason it stays out is written in `docs/FEATURES.md`. See `docs/RULES.md`, "Готовность задачи", point 8.
- **Schema changes need a migration**: testers use the app with real data, so the database is never recreated or wiped again (no `deleteDatabase`, no destructive reset). Every change to a `.sq` table, column, index or trigger comes with a SQLDelight migration file in `shared/src/commonMain/sqldelight/migrations/`, named by the version it migrates from (`1.sqm` takes version 1 to 2, the schema version is the number of `.sqm` files plus one). The migration must keep existing rows, new columns get a `DEFAULT` or a backfill. The `.sq` files keep describing the latest schema. Add a test next to the repository tests that opens a database at the old version, migrates it and checks the data survived (`verifyMigrations` is on in `shared/build.gradle.kts`, so a migration that doesn't match the `.sq` files fails the build).

### Dependency injection (Metro, no codegen)
Metro, a compile-time KMP DI compiler plugin, without `circuit-codegen`. Why, the fallback and how to view the graph: `docs/ARCHITECTURE_NOTES.md`. **Before bumping Kotlin, AGP or detekt** read its "Tooling versions" and "Why Metro": Metro is tied to the Kotlin compiler version.

Rules for code:
- One `@DependencyGraph` (`di/AppGraph.kt`) per app process, built by `createAppGraph(...)` in `di/AppGraphFactory.kt`. Platform entry points (`IncadentApplication` on Android, which holds the graph so an activity recreate reuses it, and `MainViewController` on iOS) call `createAppGraph` with the platform-only inputs (`DatabaseDriverFactory`, plus `SettingsFactory` which becomes an `ObservableSettings`) and hand the graph to `App()`. Only `App()`, the composition root, reads from the graph; the accessors on `AppGraph` are exactly what it needs. Nothing below `App()` receives the graph or does service-locator style lookups.
- Constructor injection with `@Inject`. Repository implementations are bound to their `feature/<f>/domain/repository` interface with `@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)`. Never inject a concrete `*Impl` into a Presenter.
- Things that cannot carry `@Inject` (the database, `expect` classes like `ImageCompressor`, plain wrappers like `CodexRepositories`, the app `CoroutineScope`, qualified with `@AppCoroutineScope`) are provided in `di/DataBindings.kt`. Standalone `@Provides`/`@IntoSet` functions go in a `@BindingContainer @ContributesTo(AppScope::class) object` - Metro warns on a plain `@ContributesTo` interface.
- Circuit wiring is hand-written per feature, no `circuit-codegen`: each feature's `<Feature>Circuit.kt` holds an `@Inject @ContributesIntoSet(AppScope::class)` `Presenter.Factory` and `Ui.Factory`, plus a binding container that contributes the screen's `CircuitSerializerRegistration` with `@Provides @IntoSet`. `di/CircuitBindings.kt` builds the single `Circuit` from those sets. Presenters stay plain classes with their own constructor; the factory receives the injected repositories and passes them in together with the `Navigator` (and the `Screen` when it carries arguments). Reference files: `feature/settings/presentation/SettingsCircuit.kt` (simple) and `feature/session/presentation/detail/SessionDetailCircuit.kt` (uses the `Screen` argument). A factory with 7 or more constructor parameters needs `@Suppress("LongParameterList")`, as detekt flags it.
- Platform-specific wiring (`DatabaseDriverFactory`, `SettingsFactory`, `ImageCompressor`) stays behind `expect`/`actual` and enters the graph through the factory inputs or `DataBindings`.
- `domain` stays framework-free: no Metro annotations in any `domain` package. Annotations go on `data`, `presentation` and `core` classes.

Adding a feature (checklist):
1. Screen, State, Event, Presenter, Ui as described in the Circuit boundary section.
2. A repository: interface in `feature/<f>/domain/repository`, implementation in `feature/<f>/data` annotated `@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)`.
3. `<Feature>Circuit.kt` with the presenter factory, ui factory and screen registration, copied from a reference file above.
4. Nothing else to register: contributions are collected by the graph. A missing binding is a compile error naming the missing type.

### Firebase sharing (v9.5)
- Local-first: SQLDelight stays the source of truth and the only thing Presenters read, sync writes into the same database. Remote access lives behind its own interfaces in `feature/<f>/data/remote`, never inside an existing `*RepositoryImpl`, and Firebase types never leave `data/remote`.
- New or changed tables keep sync metadata possible (global ids, `updatedAt`, soft delete, owning campaign). Details and open decisions: `docs/ARCHITECTURE_NOTES.md`, "Firebase sharing".

### Engineering & Architecture Principles
- **OOP & Clean Code**: Design modular, maintainable, and loosely coupled components. Encapsulate business logic cleanly.
- **DRY (Don't Repeat Yourself)**: Extract reusable Components, repositories, or extension functions; eliminate duplicated logic.
- **KISS (Keep It Simple, Stupid)**: Favor simple, readable implementations over premature over-engineering.
- **SOLID**: Respect single-responsibility, dependency inversion, and interface segregation, especially in Circuit Presenters and repositories.
- **Occam's Razor**: The simplest solution that accurately satisfies all requirements is the best one.

### UI vs Presenter boundary (Circuit)
Each screen under `feature/<f>/presentation/` is four files — see `feature/session/presentation/list/{SessionListScreen,SessionListPresenter,SessionListUi,SessionListCircuit}.kt` for the reference shape:
- **`<Feature>Screen.kt`** — the `@Serializable` `Screen` (navigation key), the `CircuitUiState` data class (always ends with an `eventSink: (XEvent) -> Unit = {}` field), and the `sealed interface XEvent : CircuitUiEvent`.
- **`<Feature>Presenter.kt`** — a `Presenter<XState>` with `@Composable override fun present(): XState`. Owns all data loading (repository flows via `collectAsState`/`produceState`), async orchestration (`rememberCoroutineScope().launch { ... }`), and navigation (`Navigator.goTo`/`pop`). Builds and returns the `eventSink` `when`-block that reacts to `XEvent`.
- **`<Feature>Ui.kt`** — `@Composable fun XUi(state: XState, modifier: Modifier = Modifier)`. Pure render: reads `state`, dispatches user actions through `state.eventSink(XEvent...)`. Never touches a repository, `Navigator`, or a coroutine scope directly.
- **`<Feature>Circuit.kt`** — the `@Inject @ContributesIntoSet` `Presenter.Factory` and `Ui.Factory` that wire the Presenter and Ui to the Screen, plus the screen's serializer registration. Contributed to the Metro graph, no manual registration (see "Dependency injection").
- A `XUi` composable may own at most one trivial piece of purely visual local state (e.g. `remember { mutableStateOf(false) }` for a transient animation/scroll flag) — anything more (loading, merging, async) belongs in the Presenter, not the Ui.
- Before finishing a new/changed Ui or Presenter, state its responsibility in one sentence without "and" (e.g. "renders the NPC list" / "loads and mutates the NPC list"). If a Ui's sentence needs "and manages X state" — move that into the Presenter.
- Compare footprint to sibling screens under `feature/*/presentation`. If a new Presenter is doing meaningfully more than its siblings, that's a signal to split the screen.
- `CircuitUiState` should expose only what the Ui needs to render and react to (plain values + the single `eventSink`), never a repository reference or a `Navigator` — SOLID's ISP applied concretely.
- When 3+ presenters need identical interactive behavior (e.g. tap a mention chip → show the entity sheet → dismiss/update-status/follow a related note), extract the event handling into a plain class that each presenter constructs and delegates its matching event branches to: in the owning feature's shared presentation subpackage when it works on a feature model (see `EntitySheetInteractions` in `feature/codex/presentation/summary`), in `core/<name>` only when it touches no feature. Don't let the same `when` branches get copy-pasted per presenter.
- Exception: `feature/codex/presentation/CodexScreen.kt` is intentionally one Circuit screen with an internal, Presenter-owned sub-tab switch across 4 related entity types (Отряд/NPC/Квесты/Места), not 4 independent features - the design mock treats it as one screen with tab UI, not 4 screens, so splitting it would fight the source of truth for no benefit.

### Tests
- `commonTest` holds pure logic and presenter-side controllers on fakes (`InMemoryStore`, `Fake*Repository`); `androidHostTest` holds what needs the JVM: repositories on an in-memory SQLite (`TestDatabase`) and `ArchitectureTest`. Run `:shared:testAndroidHostTest` and `:shared:iosSimulatorArm64Test`.
- Controllers and pure mappers get a test next to them. Presenter logic gets a `circuit-test` test in `androidHostTest` under the Robolectric runner, wrapped in `withAndroidLocals()` (`testing/AndroidPresenter.kt`) so `stringResource` and the overlay navigator work, and run with `testOnOneThread` instead of circuit's `test` (database flows race on several threads), see `SettingsPresenterAccentTest`. A `DispatcherProvider` is still not added until a consumer needs it.
- Screens get a Roborazzi screenshot test in `androidHostTest` (see `SettingsScreenshotTest`). A normal test run compares against the goldens in `shared/src/androidHostTest/screenshots/`, `-ProborazziRecord` rewrites them after an intended design change; look at every new golden before staging it.
- Player paths are Maestro flows in `.maestro/` (`MAESTRO_CLI_NO_ANALYTICS=1 maestro test .maestro` against the emulator), never `clearState`. What each step must leave behind: `docs/RULES.md`, "Готовность задачи", point 11.

### Localization
- User-visible text lives in `composeResources/values*/strings.xml` (plurals as `<plurals>`); never build a sentence or a plural form in code. A new or changed string is added or updated in every language folder the app has (`values`, `values-en`, `values-es`, `values-pt`, `values-de`, `values-pl`, one per `AppLanguage`), with the plural forms that language needs; `StringResourcesTest` fails on a missing key or a lost placeholder.
- Dates are formatted with `AppLanguage` (`core/format/DateFormatting.kt`), resolved in composable code with `currentAppLanguage()`. Two keys with the same text are kept apart on purpose when they sit in different screens, so each can be translated on its own.
- Russian vocabulary, one word per concept: заметка (text in a session) vs запись/карточка (codex entry), упоминание for `@` (тег is only a session tag), место (not локация), отряд (not партия), хиты in sentences (a short label next to a number is "HP" in every language, see `docs/RULES.md`), день (inside a session, not встреча), gestures are нажмите/удерживайте/смахните (no тап, касание).

### Kotlin typing rules
- Strict, non-nullable-by-default typing. Avoid `Any`, unchecked `as` casts, and `!!` — prefer `as?` with explicit handling, or remove the need for the cast with a `sealed interface`/`sealed class`.
- Model exhaustive UI/domain states with `sealed interface`/`sealed class` rather than nullable flags or booleans — keeps `when` exhaustive without a defensive `else`.

### Comments
No more than 1 line, concise, and only where the code actually needs explaining (non-obvious logic, a workaround, a hidden constraint) — never restate what the code already says. Formatting: lowercase first letter, a single sentence, no trailing period, no em/en dashes (use a hyphen `-` instead), no `ё`, no colons, no semicolons.

### Static analysis & formatting
- **ktlint** owns formatting/style (official Kotlin code style, applied to `.kt` and `.kts` including Gradle build scripts). Never hand-format against what `./gradlew ktlintFormat` would produce.
- **detekt** owns code-quality rules (complexity, unused code, code smells). Project overrides live in `config/detekt/detekt.yml` (a few justified ones, each with its reason - add new ones there with a reason, `buildUponDefaultConfig = true` is set so unmentioned rules keep detekt's defaults).
- detekt also runs the Compose rules (`io.nlopez.compose.rules`, pinned to the release built against our detekt alpha, bump them together). There is no baseline: every finding is fixed, or silenced at the spot with `@Suppress` and a one-line reason, or turned off in `detekt.yml` with a reason.
- Copy-paste: `./gradlew :shared:cpd` (part of `check`, so `build` runs it, and CI) fails on a repeated block of 100+ tokens. Intentional copies are listed in `shared/cpd-baseline.txt` by the files they span, each under a comment with its reason; extract a new one instead of listing it.
- Code rules an import scan cannot see (a state ends with `eventSink`, no repository or navigator in a state, a `*RepositoryImpl` is bound with `@Inject @SingleIn @ContributesBinding`, a presenter takes no `*Impl`, a `*Ui` file imports no repository or `Navigator`, test names without commas or dots) are Konsist tests in `KonsistRulesTest` (`androidHostTest`), next to `ArchitectureTest`. A new rule of that kind in this file gets a Konsist test in the same PR.
- `@Composable` functions are allowed PascalCase names via `.editorconfig` (`ktlint_function_naming_ignore_when_annotated_with = Composable`). The one non-Composable PascalCase exception, `MainViewController` (name required verbatim by the Swift caller in `iosApp`), uses a targeted `@Suppress("ktlint:standard:function-naming")` instead of loosening `.editorconfig` further.

### Recurring review feedback — check before opening a PR
- A title with a description under it (cards, rows, banners, options, toggles) is `AppTitleDescription` or `AppTitleSubtitle`: one gap (`AppSpacing.TitleDescription`) and one description style (`AppText.description`) for the whole app, never two hand-styled `Text`s with their own padding or line height.
- Before adding a new card/pill/segmented-switch/icon-slot/divider, check [`docs/CORE_COMPONENTS.md`](docs/CORE_COMPONENTS.md) for an existing one to reuse with different parameters.
- Don't copy-paste the same `when`-block across presenters for shared interactive state (e.g. the entity-sheet tap/dismiss/status-update/related-note flow) — extract it once (see the Circuit boundary section for where it lives) and have each presenter delegate to it.
- Logic that maps/queries domain models for reuse across 3+ features doesn't belong inside `designsystem/component`, even if a design-system component renders its output — give it its own `core/<name>`.
- Pre-built scaffolding (domain model + repository interface + SQLDelight schema) for a large feature tracked in docs/FEATURES.md but not started is fine to merge without an `Impl` or a Metro binding.
- Test names in backticks must not contain commas or dots: Kotlin/Native rejects them, so the iOS test build breaks while Android still passes.
- Pure logic added under `core/*` (parsing, formatting, mapping) needs a `commonTest` unit test alongside it.

## Documentation and process

- Как устроен процесс и папка версии целиком: `docs/README.md`.
- `README.md` (корень) и `CLAUDE.md` лежат в корне, все остальные `.md` в `docs/`. Макеты `*.dc.html` в корне, в git не попадают.
- `docs/FEATURES.md` это карта того, что приложение умеет сейчас. `docs/RULES.md` это правила для всех версий (готовность задачи, сквозные правила, очередь шагов). `docs/CORE_COMPONENTS.md` это каталог блоков интерфейса. `docs/ARCHITECTURE_NOTES.md` это редкая справка по архитектуре и версиям инструментов. `docs/backlog/` это всё, что не входит в версию в работе.
- Папка версии `docs/vN/` или `docs/vN-M/` (v9.1 это `docs/v9-1`), образец в `docs/_template`. Версия проходит две фазы. Фаза 1: `DESIGN.md`, один документ со всеми требованиями, задачи для дизайна помечены **[дизайн]** (их рисует сама модель `/brainstorm` на холсте-артефакте `v<версия> Design Discussion`, ссылку на него даёт владелец), внизу пункты только для кода. Фаза 2: после утверждения макета документ переписывается в `DEV.md` (описание для разработчиков, миграции, тесты), рядом появляются брифы `steps/`, а `DESIGN.md` замораживается: дальше живая спека только `DEV.md`. `README.md` версии это карта шагов и входная точка для агентов, а статус дизайна и открытые вопросы лежат вверху `DESIGN.md`. Закрытые версии (`docs/v9`) только читаются.
- Каждое решение записывается в одном месте, без копий в нескольких файлах. Ссылки на документы идут по заголовку раздела, а не по номеру строки.
- Команды: `/brainstorm <тема>` обсуждение (решения записываются в `DESIGN.md` версии сразу, роль не переспрашивается), `/to-dev` переход от дизайна к разработке (сверка с макетом, `DEV.md`, брифы шагов), `/step [N]` выполнение шага разработки.
- Версией в работе считается самая новая папка `docs/vN` по номеру версии (не `_template`), если не названа другая. Когда версия закрывается, её требования переносятся в `docs/FEATURES.md`.

## Git commits
- Never create git commits (`git commit`). Prepare and stage changes, but leave committing to the user.
- Exception: committing is allowed when resolving merge conflicts (e.g. merging master into a feature branch).
- Exception: `/auto-step` commits on its own step branch, pushes it and opens a PR into the step's base branch (`master` or `sync`), see `.claude/commands/auto-step.md`. Never merge a PR and never push to `master` or `sync` directly, only the owner merges.
- No session links or attribution footers in commit messages and PR descriptions.

## Mandatory Post-Edit Verification Workflow
After making any code changes or writing new files, you must automatically and sequentially execute these validation commands in the terminal:
1. Compile: `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64` for everyday feature work (the two release iOS framework links take ~8.5 min each and dominate build time; the iOS store upload is the only thing that needs them). Run the plain `./gradlew build` with those links only when preparing an iOS App Store / release build. Use a narrower task like `./gradlew :shared:compileCommonMainKotlinMetadata` for a quick check while iterating on `commonMain`-only changes.
2. Auto-format: `./gradlew ktlintFormat`
3. Static analysis: `./gradlew detekt`
- If any compile errors, ktlint violations, or detekt findings are reported, fix them immediately before marking the task as complete.
4. Emulator check: after the checks above pass, install the app on the emulator and look at the changed screens. Screens already open on the emulator do not mean someone is using it (the owner or other agents checked something there earlier), so do not hold back for fear of interrupting. Never wipe or reset the app database there.
