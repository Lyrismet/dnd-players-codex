# Шаг 4: Свежие чернила

**Цель:** Чернила вместо золотой плиты после правки своей заметки и перехода к ней, перенос с `sync` без чужих правок.

**Читать (только это):** `DEV.md`: эпик E. Дифф `git show accd5c53` и `git show 354a576e` на `origin/sync`: только `FreshInk.kt`, `ReduceMotion*.kt` и места в ленте сессии.

**Код (где работать):** `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/component/` (`FreshInk.kt`, `ReduceMotion.kt` и `actual` в `androidMain`/`iosMain`), `feature/session/presentation/detail/SessionDetailEntries.kt` (`focusFlash` уходит), запись в `docs/CORE_COMPONENTS.md`.

**Миграция и тесты:** миграции нет. Скриншот ленты с чернилами на заметке (кадр в середине), golden посмотреть.

**Не трогать:** `inkOutline`, `FreshChange`, авторов и правки заметок, всё из синхронизации.

**Приёмка:**
- Правка своей заметки и переход из "Связанных заметок": текст золотеет и остывает за 2 с, слева тонкая черта, золотой плиты нет.
- С "Убрать анимацию" чернила держатся 2 с без перехода.

**Строки и словарь:** новых строк нет.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
