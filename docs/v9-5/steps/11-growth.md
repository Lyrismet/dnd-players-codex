# Шаг 11: Ссылка на Google Play и запрос оценки

**Цель:** Ссылка на приложение в отправляемых текстах и запрос оценки после хорошего момента.

**Читать (только это):** `DEV.md`: эпик P.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/text/`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/exchange/`
- `shared/src/androidMain/ (In-App Review)`

**Миграция и тесты:** Тест условия показа (не в первый день, не чаще разрешённого) в `commonTest`.

**Не трогать:** языки (0.9.3 в `master`).

**Приёмка:**
- Ссылка в тексте сессии, файле кампании и файле персонажа.
- Запрос оценки после конца сессии или победы.

**Строки и словарь:** `share_link_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
