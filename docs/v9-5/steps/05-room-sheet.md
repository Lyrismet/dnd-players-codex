# Шаг 5: Шит "Комната" и участники

**Цель:** Шит комнаты: участники, приглашение кодом, личные настройки участника, исключение и удаление комнаты владельцем.

**Читать (только это):** `DEV.md`: эпик D. Холст: раунд 2. `docs/CORE_COMPONENTS.md`.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/room/`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/list/SessionListUi.kt (значок комнаты в шапке)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/codex/presentation/party/ (карточка отряда, "персонаж скрыт")`

**Миграция и тесты:** `commonTest`: срок кода ("действует ещё N дней"), видимость полей карточки при скрытом персонаже.

**Не трогать:** выход и исключение с экспортом персонажа (шаг 9): здесь только подтверждения и вызов.

**Приёмка:**
- Список участников с метками "владелец", "вы", "не в комнате", "5 из 8".
- Код, "Скопировать", "Поделиться", "Сбросить код" у владельца, полная комната.
- Три личные настройки работают и видны другим.
- "Удалить комнату" с сильным подтверждением.

**Строки и словарь:** `room_*`. Имена не склоняются.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
