# Архитектурные заметки

Справка и история решений, которые нужны редко. Правила для каждой задачи в `CLAUDE.md`.

## Why Metro (DI)

Decision: **Metro** (`dev.zacsweers.metro`), a compile-time, KMP-native DI framework implemented as a Kotlin compiler plugin. Circuit's `circuit-codegen` is deliberately **not** used: it is a separate KSP processor, which would add a third build tool (Metro + KSP + codegen) with unverified compatibility with Kotlin 2.4.20 and the `com.android.kotlin.multiplatform.library` AGP plugin. Revisit only if hand-written factories become a real burden.

Why Metro:
- Compile-time graph validation (a missing binding is a build error naming the missing type, not a launch crash), works on Android and iOS/Kotlin Native from `commonMain`. The project is maintained by one developer with Claude and iOS cannot be smoke-tested in the cloud, so build-time errors matter more than brevity.
- Scoping and graph extensions (`@DependencyGraph`, `@GraphExtension`, `@SingleIn`) model the future signed-in-user and active-campaign scopes needed for Firebase (see below).
- Compatibility checked against the Metro compatibility table: Kotlin 2.4.20 is supported from Metro 1.2.0 (latest seen: 1.4.5). Metro is tied to the Kotlin compiler version, so **check https://github.com/ZacSweers/metro/blob/main/docs/compatibility.md before bumping Kotlin** and bump Metro together with it.
- Fallback if Metro cannot be made to build on both platforms: Koin (runtime resolution, errors only at launch). Alternative considered and not chosen: kotlin-inject-anvil (KSP-based, smaller ecosystem).

## Viewing the Metro graph

Viewing the graph: run `./gradlew :shared:generateAndroidMainMetroGraphHtml -PmetroReports --rerun-tasks` and open `shared/build/reports/metro/android/main/html/com-lyrismet-incadent-di-AppGraph.html` in a browser (interactive viewer). A plain-text tree of every binding is in `shared/build/reports/metro/android/main/graph-dump/com/lyrismet/incadent/di/AppGraph.txt`. Reports are off by default (opt-in `-PmetroReports` in `shared/build.gradle.kts`) because they slow compilation, and `--rerun-tasks` is needed because Gradle does not treat the reports folder as an input. Generated per compilation, so the iOS graph is the same one but has to be generated on a Mac.

## Verification status

Verification status: `:shared:compileAndroidMain`, `:androidApp:compileDebugKotlin`, `detekt`, `ktlintFormat`, `:shared:testAndroidHostTest` and `:shared:iosSimulatorArm64Test` pass on a Mac; CI (`pr-checks.yml`) runs the Android compile, ktlint, detekt, cpd, the migration check (`verifySqlDelightMigration`), Android Lint (`:androidApp:lintDebug`, which also scans `shared`), the Android host tests and the Firestore rules tests on the emulator. The iOS app itself (Metro graph at launch, camera and gallery) still has to be smoke-tested on a device or simulator by the owner after Metro or platform changes.

## Firebase sharing

Everything stored locally today (sessions, notes, NPCs, quests, locations, party, tags) will later be shared online through Firebase. Rules so today's code does not block that:
- Keep **local-first**: SQLDelight stays the source of truth and the only thing Presenters read. Remote sync is a separate layer that writes into the same database, so the UI and Presenters do not change when sync is added.
- Repository interfaces in each feature's `domain/repository` stay storage-agnostic. Add remote access behind separate interfaces (for example `RemoteDataSource<T>`, `AuthRepository`, `SyncRepository`) implemented in `feature/<f>/data/remote`, not by adding Firebase calls to the existing `*RepositoryImpl`.
- Firebase is reached through the native Android SDK behind `expect`/`actual` (decided in v9.5 step 2, GitLive was not taken: unchecked with Kotlin 2.4.20 and it needs Firebase linked in Xcode). `RemoteFactory` (`feature/campaign/data/remote`) is built by the platform entry point and handed to `createAppGraph`, its Android actual uses Firebase Auth, Firestore and Credential Manager, the iOS actual returns `UnavailableAuthRepository`, which hides the shared rows. Firebase types live in `data/remote` only; none in `domain` or `presentation`. The Firestore rules and their emulator tests are in `firebase/` (`npm test` there).
- Prepare for sync metadata when adding or changing tables: stable globally unique ids (not local autoincrement ids), `updatedAt`, soft-delete flag instead of hard delete for shared entities, and an owning campaign id. Do not invent these columns ahead of the sync feature, just do not make choices that rule them out (for example id types tied to rowid).
- Sharing implies a campaign/user scope: signed-in user and active campaign are the natural Metro graph extension scopes, so campaign-scoped repositories get the campaign id by injection instead of every Presenter passing it around.
- A deleted room is a 30 day backup (v9.5 step 9): the owner's delete stamps `deletedAt` on the room and `purgeAt` (a timestamp 30 days ahead) on the room and on every document under it, the rules refuse new writes into it, and the Firestore TTL policy deletes each document on its `purgeAt`. TTL is project configuration, not code: after deploying the rules, turn it on once per collection group with `for g in rooms members former notes species places npcs quests party sessions; do gcloud firestore fields ttls update purgeAt --collection-group=$g --enable-ttl --project=<project id>; done`. A new synced kind needs its group added to that list. TTL deletes within about a day after the date, not exactly on it. TTL needs a billing account on the Firebase project and the console only offers collection groups that already hold documents (species, places and quests appear after the first synced record), a policy can be made for a group by name with the gcloud command. Until TTL is on, a deleted room only keeps its `purgeAt` and stays on the server, the policies delete everything already past its date once they are made.
- Decided: Google sign-in only, Firestore. Open decisions (not made yet, ask the user): conflict resolution strategy (last-write-wins vs per-field merge), offline behavior for shared campaigns.

## Tooling versions

- detekt is pinned to `dev.detekt` `2.0.0-alpha.6` because Kotlin 2.4.20 has no stable detekt release yet. Bump the `detekt` version in `gradle/libs.versions.toml` once a stable 2.x build supports this Kotlin version — don't downgrade Kotlin to chase detekt stability instead, that risks breaking compatibility with Compose Multiplatform/Circuit/SQLDelight/Ktor versions that were pinned together.
- `build/generated/**` (SQLDelight, Compose resources) is excluded from ktlint in `shared/build.gradle.kts` via a direct `tasks.withType<BaseKtLintCheckTask> { exclude(...) }` — the ktlint extension's own `filter {}` block does not reliably exclude generated Kotlin-Multiplatform sources on its own (known ktlint-gradle limitation), keep both in place.
- **Do not downgrade AGP** to silence IntelliJ IDEA's "incompatible AGP version" warning (IntelliJ's bundled Android plugin currently caps at AGP 9.0.0). Compose Multiplatform 1.12.1's Android artifacts require AGP 9.1+ — downgrading breaks the real Gradle build (`checkDebugAarMetadata` fails on ~14 dependencies). The warning is IDE-only; ignore it or update IntelliJ instead.
- The browser target `wasmJs` is a spike behind `-PincadentWeb`, no regular build sees it, so a new `expect` needs an `actual` in `wasmJsMain` only when the web is worked on. Findings and how to re-check them after a Compose bump: `docs/v9-5/WEB_REPORT.md`.
