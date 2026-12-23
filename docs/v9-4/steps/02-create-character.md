# Шаг 2: Создать персонажа

**Цель:** Кнопка "Создать персонажа" на экране выбора своего персонажа и строка "Создать персонажа «Имя»" в шите из "Отряда", перенос с `sync` без комнат.

**Читать (только это):** `DEV.md`: эпик B. Холст: блок `7b`. Дифф `git show be0ee442` (ветка `origin/sync`, PR #121) и его описание (`gh pr view 121`).

**Код (где работать):** `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/me/presentation/` (`MePickUi.kt`, `MeScreen.kt`, `MePresenter.kt`, `MeEventHandler.kt`), шит выбора своего персонажа в `feature/codex/presentation` (как на `sync`), строки `me_pick_create`, `me_pick_create_named` во всех языках.

**Миграция и тесты:** миграции нет. Presenter: создание ставит метку "я" и открывает заполнение листа. Скриншоты `me/pick_free.png`, `me/pick_none_free.png` (образцы на `sync`, перезаписать на master и посмотреть).

**Не переносить:** шит выбора с поиском, который на `sync` открывает "Создать персонажа" (`PlayerCharacterPickSheet` с `picker.create`): кнопка сразу открывает ввод имени.

**Не трогать:** `RoomPeople.takenCharacterKeys`, `RoomCopyScreen`, всё про комнату и вход.

**Приёмка:**
- "Я" при пустом отряде: кнопка "Создать персонажа" сразу открывает ввод имени (без шита "Найти персонажа"), после имени сразу заполнение листа, персонаж с меткой "я".
- Шит выбора из "Отряда": "Создать персонажа «Имя»" открывает "Я". Имя не склоняется.

**Строки и словарь:** `me_pick_*`; отряд, не партия.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
