# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Kotlin Multiplatform (KMP) app targeting Android and iOS, sharing UI (Compose Multiplatform) and business logic through the `shared` module.

- `androidApp` — thin Android entry point; wires `shared` into an `Activity`. No business logic here.
- `iosApp` — Xcode project, the iOS entry point. `ContentView.swift` calls `MainViewControllerKt.MainViewController()` from `shared`'s compiled `.framework` to get the root `UIViewController`. SwiftUI code (if any) lives here, not in `shared`.
- `shared/src/commonMain` — almost everything, grouped by feature first and layered inside each feature (package root `com.lyrismet.incadent`):
  - `feature/<name>/{domain,data,presentation}` — one folder per product feature: `campaign`, `codex` (party, npcs, quests, places), `session` (list + detail, tags), `mention`, `phrases`, `settings`, `combat`. `domain` holds the feature's models and repository interfaces (`domain/model`, `domain/repository`, pure logic such as `codex/domain/grouping`), no platform or framework dependencies. `data` holds the SQLDelight-backed `*Impl` classes. `presentation` holds the Circuit screens: `Screen` + `CircuitUiState` + `CircuitUiEvent`, a `Presenter`, a `@Composable` UI and a Circuit factory file that registers them in the Metro graph (see boundary rule below). The pieces other features embed live in named subpackages of the owner: `codex/presentation/{summary,quickedit,style,form}` (entity card, in-place editors, status colours, create/edit form), `campaign/presentation/sheet` (campaign sheets and the switcher pill), `combat/presentation/summary` (the saved fight as a card in a session and the outcome badge), `session/presentation/route` (the navigation keys other screens open); all of `mention/presentation` and `phrases/presentation` are meant to be embedded. The rest of a feature's `presentation` is its own screens and private.
  - `core/` — cross-feature building blocks that know no feature: `designsystem/` (palette, type, reusable `@Composable`s), `format`, `portrait`, `undo`, `toast`, `errors`, `logging`, `navigation`, `swipehint`, `selectlist`, `language`, `preferences` (app preferences and language, the settings-backed repositories), `campaign` (`CurrentCampaign`, the open campaign every repository reads). **Before writing any new visual block (a card, a pill, a segmented switch, an icon slot, a divider...) check [`docs/CORE_COMPONENTS.md`](docs/CORE_COMPONENTS.md)** — it catalogs everything already built here with params and file paths. Reuse with different parameters instead of re-deriving `clip`/`background`/`border` by hand; add a new entry there in the same PR if you add a genuinely new primitive.
  - `domain/model` — the shared kernel: only types several features need to talk about (`EntityKind`, `Photo`). Do not put feature models here.
  - `persistence/` — the one place that knows every feature's domain types for the database: `AppDatabase` wiring, column adapters, the platform `DatabaseDriverFactory`.
  - `di/` — the Metro dependency graph (`AppGraph`, `DataBindings`, `CircuitBindings`), see "Dependency injection" below; there is no manual DI container. `App.kt`, `AppTabHost.kt` and the platform entry points stay in the package root (the Swift caller `MainViewControllerKt` depends on that file's name).
- `shared/src/androidMain`, `shared/src/iosMain` — `actual` implementations of `commonMain`'s `expect` declarations (e.g. `Platform`, `DatabaseDriverFactory`). Put platform-only code here, not in `commonMain`.

Stack: Compose Multiplatform (UI), Circuit (navigation/presentation), Metro (DI), SQLDelight (local DB), Multiplatform Settings (prefs), Kermit (logging), kotlinx.serialization/coroutines/datetime. Ktor is not a dependency yet, add it with the remote data layer. Firebase (online sharing) is planned, see "Planned: Firebase sharing".

### Architecture
Clean-architecture layering with unidirectional data flow (MVI-style via Circuit), single `shared` module, package-by-feature at the top and clean-architecture layers inside each feature:
- `feature/<f>/presentation` (Presenter + Ui, Circuit) -> `feature/<f>/domain` (models + repository interfaces) <- `feature/<f>/data` (SQLDelight-backed implementations). Dependencies point inward: `domain` knows nothing about `data`, `presentation` or any framework, `presentation` depends on `domain` interfaces only, never on any `data`.
- A feature may use another feature's `domain` (the codex records are mentioned from the session, for example) and the shared presentation subpackages listed above, nothing else of another feature's `presentation`, never its `data`. `ArchitectureTest` (`shared/src/androidHostTest`) enforces this with a plain scan of the imports, the list of shared subpackages is `SHARED_PRESENTATION` there: extend it in the same PR when a new shared piece is added. A shared subpackage must not import its own feature's screens.
- `core/*` is shared cross-feature logic and the design system; it may depend on the shared-kernel `domain/model`, never on a `feature/*` package.
- State flows down as immutable `CircuitUiState`, user intent flows up as `CircuitUiEvent` through `eventSink`. Repositories expose `Flow` for reads and `suspend` functions for writes.
- The database is the single source of truth for the UI: Presenters observe repository flows, they never hold their own copy of persisted data.
- Mentions in session notes are stored as `@[Name_with_underscores|n:12]` tokens (kind letter `n/p/l/q`, record id), resolved by id, so renames never rewrite notes and records sharing a name stay separate. A deleted record's token stays and reads as a "?" tag, undoing the delete restores the record under its old id.
- **Exchange file follows the data**: a new or changed field of a record (column, domain model field) must be checked against the campaign exchange file (`feature/campaign/data/file`). Either it travels (`FileRecord` with a default, `FILE_VERSION` bump, exporter, importer insert and overwrite, `RecordDiff`/`RecordField` with strings in both locales, `ImportRollback`, `RecordValidator`, campaign copy, a round trip test in `CampaignExchangeTest`) or the reason it stays out is written in `docs/FEATURES.md`. See `docs/RULES.md`, "Готовность задачи", point 8.
- **Schema changes need a migration**: testers use the app with real data, so the database is never recreated or wiped again (no `deleteDatabase`, no destructive reset). Every change to a `.sq` table, column, index or trigger comes with a SQLDelight migration file in `shared/src/commonMain/sqldelight/migrations/`, named by the version it migrates from (`1.sqm` takes version 1 to 2, the schema version is the number of `.sqm` files plus one). The migration must keep existing rows, new columns get a `DEFAULT` or a backfill. The `.sq` files keep describing the latest schema. Add a test next to the repository tests that opens a database at the old version, migrates it and checks the data survived, and turn on `verifyMigrations` in the `sqldelight` block of `shared/build.gradle.kts` together with the first `.sqm`.

### Dependency injection (Metro, no codegen)
Decision: **Metro** (`dev.zacsweers.metro`), a compile-time, KMP-native DI framework implemented as a Kotlin compiler plugin. Circuit's `circuit-codegen` is deliberately **not** used: it is a separate KSP processor, which would add a third build tool (Metro + KSP + codegen) with unverified compatibility with Kotlin 2.4.20 and the `com.android.kotlin.multiplatform.library` AGP plugin. Revisit only if hand-written factories become a real burden.

Why Metro:
- Compile-time graph validation (a missing binding is a build error naming the missing type, not a launch crash), works on Android and iOS/Kotlin Native from `commonMain`. The project is maintained by one developer with Claude and iOS cannot be smoke-tested in the cloud, so build-time errors matter more than brevity.
- Scoping and graph extensions (`@DependencyGraph`, `@GraphExtension`, `@SingleIn`) model the future signed-in-user and active-campaign scopes needed for Firebase (see below).
- Compatibility checked against the Metro compatibility table: Kotlin 2.4.20 is supported from Metro 1.2.0 (latest seen: 1.4.5). Metro is tied to the Kotlin compiler version, so **check https://github.com/ZacSweers/metro/blob/main/docs/compatibility.md before bumping Kotlin** and bump Metro together with it.
- Fallback if Metro cannot be made to build on both platforms: Koin (runtime resolution, errors only at launch). Alternative considered and not chosen: kotlin-inject-anvil (KSP-based, smaller ecosystem).

Rules for code:
- One `@DependencyGraph` (`di/AppGraph.kt`) per app process, built by `createAppGraph(...)` in `di/AppGraphFactory.kt`. Platform entry points (`IncadentApplication` on Android, which holds the graph so an activity recreate reuses it, and `MainViewController` on iOS) call `createAppGraph` with the platform-only inputs (`DatabaseDriverFactory`, plus `SettingsFactory` which becomes an `ObservableSettings`) and hand the graph to `App()`. Only `App()`, the composition root, reads from the graph; the accessors on `AppGraph` are exactly what it needs. Nothing below `App()` receives the graph or does service-locator style lookups.
- Constructor injection with `@Inject`. Repository implementations are bound to their `feature/<f>/domain/repository` interface with `@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)`. Never inject a concrete `*Impl` into a Presenter.
- Things that cannot carry `@Inject` (the database, `expect` classes like `ImageCompressor`, plain wrappers like `CodexRepositories`, the app `CoroutineScope`, qualified with `@AppCoroutineScope`) are provided in `di/DataBindings.kt`. Standalone `@Provides`/`@IntoSet` functions go in a `@BindingContainer @ContributesTo(AppScope::class) object` - Metro warns on a plain `@ContributesTo` interface.
- Circuit wiring is hand-written per feature, no `circuit-codegen`: each feature's `<Feature>Circuit.kt` holds an `@Inject @ContributesIntoSet(AppScope::class)` `Presenter.Factory` and `Ui.Factory`, plus a binding container that contributes the screen's `CircuitSerializerRegistration` with `@Provides @IntoSet`. `di/CircuitBindings.kt` builds the single `Circuit` from those sets. Presenters stay plain classes with their own constructor; the factory receives the injected repositories and passes them in together with the `Navigator` (and the `Screen` when it carries arguments). Reference files: `feature/settings/presentation/SettingsCircuit.kt` (simple) and `feature/session/presentation/detail/SessionDetailCircuit.kt` (uses the `Screen` argument). A factory with 7 or more constructor parameters needs `@Suppress("LongParameterList")`, as detekt flags it.
- Platform-specific wiring (`DatabaseDriverFactory`, `SettingsFactory`, `ImageCompressor`) stays behind `expect`/`actual` and enters the graph through the factory inputs or `DataBindings`.
- `domain` stays framework-free: no Metro annotations in any `domain` package. Annotations go on `data`, `presentation` and `core` classes.

Viewing the graph: run `./gradlew :shared:generateAndroidMainMetroGraphHtml -PmetroReports --rerun-tasks` and open `shared/build/reports/metro/android/main/html/com-lyrismet-incadent-di-AppGraph.html` in a browser (interactive viewer). A plain-text tree of every binding is in `shared/build/reports/metro/android/main/graph-dump/com/lyrismet/incadent/di/AppGraph.txt`. Reports are off by default (opt-in `-PmetroReports` in `shared/build.gradle.kts`) because they slow compilation, and `--rerun-tasks` is needed because Gradle does not treat the reports folder as an input. Generated per compilation, so the iOS graph is the same one but has to be generated on a Mac.

Adding a feature (checklist):
1. Screen, State, Event, Presenter, Ui as described in the Circuit boundary section.
2. A repository: interface in `feature/<f>/domain/repository`, implementation in `feature/<f>/data` annotated `@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)`.
3. `<Feature>Circuit.kt` with the presenter factory, ui factory and screen registration, copied from a reference file above.
4. Nothing else to register: contributions are collected by the graph. A missing binding is a compile error naming the missing type.

Verification status: `:shared:compileAndroidMain`, `:androidApp:compileDebugKotlin`, `detekt`, `ktlintFormat`, `:shared:testAndroidHostTest` and `:shared:iosSimulatorArm64Test` pass on a Mac; CI (`pr-checks.yml`) runs the Android compile, ktlint, detekt and the Android host tests. The iOS app itself (Metro graph at launch, camera and gallery) still has to be smoke-tested on a device or simulator by the owner after Metro or platform changes.

### Planned: Firebase sharing (online sync of the local data)
Everything stored locally today (sessions, notes, NPCs, quests, locations, party, tags) will later be shared online through Firebase. Rules so today's code does not block that:
- Keep **local-first**: SQLDelight stays the source of truth and the only thing Presenters read. Remote sync is a separate layer that writes into the same database, so the UI and Presenters do not change when sync is added.
- Repository interfaces in each feature's `domain/repository` stay storage-agnostic. Add remote access behind separate interfaces (for example `RemoteDataSource<T>`, `AuthRepository`, `SyncRepository`) implemented in `feature/<f>/data/remote`, not by adding Firebase calls to the existing `*RepositoryImpl`.
- Firebase is reached through a KMP SDK (candidate: GitLive `firebase-kotlin-sdk`, or native SDKs behind `expect`/`actual`) - not decided yet. Whichever is chosen, it lives in `data/remote` only; no Firebase types in `domain` or `presentation`.
- Prepare for sync metadata when adding or changing tables: stable globally unique ids (not local autoincrement ids), `updatedAt`, soft-delete flag instead of hard delete for shared entities, and an owning campaign id. Do not invent these columns ahead of the sync feature, just do not make choices that rule them out (for example id types tied to rowid).
- Sharing implies a campaign/user scope: signed-in user and active campaign are the natural Metro graph extension scopes, so campaign-scoped repositories get the campaign id by injection instead of every Presenter passing it around.
- Open decisions (not made yet, ask the user): conflict resolution strategy (last-write-wins vs per-field merge), auth providers, Firestore vs Realtime Database, offline behavior for shared campaigns.

### Scaffolding ahead of a feature
Laying down a `domain/model`, a repository interface, and a SQLDelight schema for a large feature that's tracked in `docs/FEATURES.md` but not started yet (e.g. the combat model ahead of the Бой screens) is intentional groundwork, not a half-finished implementation — it's fine for it to have no repository `Impl` and no Metro binding yet. "No half-finished implementations" means don't leave a feature you're actively building partially wired; it doesn't mean every interface needs a caller the moment it's typed.

### Engineering & Architecture Principles
- **OOP & Clean Code**: Design modular, maintainable, and loosely coupled components. Encapsulate business logic cleanly.
- **DRY (Don't Repeat Yourself)**: Extract reusable Components, repositories, or extension functions; eliminate duplicated logic.
- **KISS (Keep It Simple, Stupid)**: Favor simple, readable implementations over premature over-engineering.
- **SOLID**: Respect single-responsibility, dependency inversion, and interface segregation, especially in Circuit Presenters and repositories.
- **Occam's Razor**: The simplest solution that accurately satisfies all requirements is the best one.

### UI vs Presenter boundary (Circuit)
Each feature under `presentation/<feature>/` is four files — see `feature/session/presentation/list/{SessionListScreen,SessionListPresenter,SessionListUi,SessionListCircuit}.kt` for the reference shape:
- **`<Feature>Screen.kt`** — the `@Serializable` `Screen` (navigation key), the `CircuitUiState` data class (always ends with an `eventSink: (XEvent) -> Unit = {}` field), and the `sealed interface XEvent : CircuitUiEvent`.
- **`<Feature>Presenter.kt`** — a `Presenter<XState>` with `@Composable override fun present(): XState`. Owns all data loading (repository flows via `collectAsState`/`produceState`), async orchestration (`rememberCoroutineScope().launch { ... }`), and navigation (`Navigator.goTo`/`pop`). Builds and returns the `eventSink` `when`-block that reacts to `XEvent`.
- **`<Feature>Ui.kt`** — `@Composable fun XUi(state: XState, modifier: Modifier = Modifier)`. Pure render: reads `state`, dispatches user actions through `state.eventSink(XEvent...)`. Never touches a repository, `Navigator`, or a coroutine scope directly.
- **`<Feature>Circuit.kt`** — the `@Inject @ContributesIntoSet` `Presenter.Factory` and `Ui.Factory` that wire the Presenter and Ui to the Screen, plus the screen's serializer registration. Contributed to the Metro graph, no manual registration (see "Dependency injection").
- A `XUi` composable may own at most one trivial piece of purely visual local state (e.g. `remember { mutableStateOf(false) }` for a transient animation/scroll flag) — anything more (loading, merging, async) belongs in the Presenter, not the Ui.
- Before finishing a new/changed Ui or Presenter, state its responsibility in one sentence without "and" (e.g. "renders the NPC list" / "loads and mutates the NPC list"). If a Ui's sentence needs "and manages X state" — move that into the Presenter.
- Compare footprint to sibling `presentation/<feature>` folders. If a new Presenter is doing meaningfully more than its siblings, that's a signal to split the screen.
- `CircuitUiState` should expose only what the Ui needs to render and react to (plain values + the single `eventSink`), never a repository reference or a `Navigator` — SOLID's ISP applied concretely.
- When 3+ presenters need identical interactive behavior around a shared `core/<name>` model (e.g. tap a mention chip → show the entity sheet → dismiss/update-status/follow a related note), extract the event handling into a plain class in that `core/<name>` package (see `EntitySheetInteractions` in `feature/codex/presentation/summary`) that each presenter constructs and delegates its matching event branches to — don't let the same `when` branches get copy-pasted per presenter.
- Exception: `feature/codex/presentation/CodexScreen.kt` is intentionally one Circuit screen with an internal, Presenter-owned sub-tab switch across 4 related entity types (Отряд/NPC/Квесты/Места), not 4 independent features - the design mock treats it as one screen with tab UI, not 4 screens, so splitting it would fight the source of truth for no benefit.

### Tests
- `commonTest` holds pure logic and presenter-side controllers on fakes (`InMemoryStore`, `Fake*Repository`); `androidHostTest` holds what needs the JVM: repositories on an in-memory SQLite (`TestDatabase`) and `ArchitectureTest`. Run `:shared:testAndroidHostTest` and `:shared:iosSimulatorArm64Test`.
- Controllers and pure mappers get a test next to them. Presenter logic gets a `circuit-test` test in `androidHostTest` under the Robolectric runner, wrapped in `withAndroidLocals()` (`testing/AndroidPresenter.kt`) so `stringResource` and the overlay navigator work, see `SettingsPresenterAccentTest`. A `DispatcherProvider` is still not added until a consumer needs it.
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
- detekt is pinned to `dev.detekt` `2.0.0-alpha.6` because Kotlin 2.4.20 has no stable detekt release yet. Bump the `detekt` version in `gradle/libs.versions.toml` once a stable 2.x build supports this Kotlin version — don't downgrade Kotlin to chase detekt stability instead, that risks breaking compatibility with Compose Multiplatform/Circuit/SQLDelight/Ktor versions that were pinned together.
- detekt also runs the Compose rules (`io.nlopez.compose.rules`, pinned to the release built against our detekt alpha, bump them together). There is no baseline: every finding is fixed, or silenced at the spot with `@Suppress` and a one-line reason, or turned off in `detekt.yml` with a reason.
- Copy-paste: `./gradlew :shared:cpd` (part of `check`, so `build` runs it, and CI) fails on a repeated block of 100+ tokens. Intentional copies are listed in `shared/cpd-baseline.txt` by the files they span, each under a comment with its reason; extract a new one instead of listing it.
- Code rules an import scan cannot see (a state ends with `eventSink`, no repository or navigator in a state, a `*RepositoryImpl` is bound with `@Inject @SingleIn @ContributesBinding`, a presenter takes no `*Impl`, a `*Ui` file imports no repository or `Navigator`, test names without commas or dots) are Konsist tests in `KonsistRulesTest` (`androidHostTest`), next to `ArchitectureTest`. A new rule of that kind in this file gets a Konsist test in the same PR.
- `build/generated/**` (SQLDelight, Compose resources) is excluded from ktlint in `shared/build.gradle.kts` via a direct `tasks.withType<BaseKtLintCheckTask> { exclude(...) }` — the ktlint extension's own `filter {}` block does not reliably exclude generated Kotlin-Multiplatform sources on its own (known ktlint-gradle limitation), keep both in place.
- `@Composable` functions are allowed PascalCase names via `.editorconfig` (`ktlint_function_naming_ignore_when_annotated_with = Composable`). The one non-Composable PascalCase exception, `MainViewController` (name required verbatim by the Swift caller in `iosApp`), uses a targeted `@Suppress("ktlint:standard:function-naming")` instead of loosening `.editorconfig` further.
- **Do not downgrade AGP** to silence IntelliJ IDEA's "incompatible AGP version" warning (IntelliJ's bundled Android plugin currently caps at AGP 9.0.0). Compose Multiplatform 1.12.1's Android artifacts require AGP 9.1+ — downgrading breaks the real Gradle build (`checkDebugAarMetadata` fails on ~14 dependencies). The warning is IDE-only; ignore it or update IntelliJ instead.

### Recurring review feedback — check before opening a PR
- A title with a description under it (cards, rows, banners, options, toggles) is `AppTitleDescription` or `AppTitleSubtitle`: one gap (`AppSpacing.TitleDescription`) and one description style (`AppText.description`) for the whole app, never two hand-styled `Text`s with their own padding or line height.
- Before adding a new card/pill/segmented-switch/icon-slot/divider, check [`docs/CORE_COMPONENTS.md`](docs/CORE_COMPONENTS.md) for an existing one to reuse with different parameters.
- Don't copy-paste the same `when`-block across presenters for shared interactive state (e.g. the entity-sheet tap/dismiss/status-update/related-note flow) — extract it once into the relevant `core/<name>` package and have each presenter delegate to it.
- Logic that maps/queries domain models for reuse across 3+ features doesn't belong inside `designsystem/component`, even if a design-system component renders its output — give it its own `core/<name>`.
- Pre-built scaffolding (domain model + repository interface + SQLDelight schema) for a large feature tracked in docs/FEATURES.md but not started is fine to merge without an `Impl` or a Metro binding.
- Test names in backticks must not contain commas or dots: Kotlin/Native rejects them, so the iOS test build breaks while Android still passes.
- Pure logic added under `core/*` (parsing, formatting, mapping) needs a `commonTest` unit test alongside it — this repo went 5 PRs with only the generated placeholder tests before anyone noticed.

## Documentation and process

- Как устроен процесс и папка версии целиком: `docs/README.md`.
- `README.md` (корень) и `CLAUDE.md` лежат в корне, все остальные `.md` в `docs/`. Макеты `*.dc.html` в корне, в git не попадают.
- `docs/FEATURES.md` это карта того, что приложение умеет сейчас. `docs/RULES.md` это правила для всех версий (готовность задачи, сквозные правила, очередь шагов). `docs/CORE_COMPONENTS.md` это каталог блоков интерфейса. `docs/backlog/` это всё, что не входит в версию в работе.
- Папка версии `docs/vN/` или `docs/vN-M/` (v9.1 это `docs/v9-1`), образец в `docs/_template`. Версия проходит две фазы. Фаза 1: `DESIGN.md`, один документ со всеми требованиями, задачи для дизайн-модели помечены **[дизайн]** (она не видит репозиторий, задачи ей передаются текстом), внизу пункты только для кода. Фаза 2: после утверждения макета документ переписывается в `DEV.md` (описание для разработчиков, миграции, тесты), рядом появляются брифы `steps/`. `README.md` версии это карта шагов и входная точка для агентов, а статус дизайна и открытые вопросы лежат вверху `DESIGN.md`. Закрытые версии (`docs/v9`) только читаются.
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
