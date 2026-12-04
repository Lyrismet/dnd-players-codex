# Шаг 5: Новые языки интерфейса

**Цель:** Испанский, португальский, немецкий и польский интерфейс.

**Читать (только это):** `DEV.md`: эпик C. `CLAUDE.md`: Localization.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/composeResources/values-es, values-pt, values-de, values-pl (новые)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/language/`
- `shared/src/androidHostTest/kotlin/com/lyrismet/incadent/StringResourcesTest.kt`

**Компоненты (не рисовать заново):**
- Выбор языка - нынешний `LanguageSheet` (`core/language`) и строка `AppIconListRow` в настройках; новые языки - только новые пункты списка.

**Миграция и тесты:** `StringResourcesTest` на новые папки.

**Не трогать:** русский и английский тексты.

**Приёмка:**
- Выбор языка показывает четыре новых.
- Длинные строки не ломают экраны (список проверенных в отчёт).

**Строки и словарь:** Словарь терминов на каждый язык в отчёте.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
