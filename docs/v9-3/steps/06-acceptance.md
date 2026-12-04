# Шаг 6: Итоговая приёмка и версия 0.9.3

**Цель:** Пройти сквозную приёмку и поднять номер версии до 0.9.3.0.

**Читать (только это):** `DEV.md`: "Приложение. Сквозная приёмка 0.9.3".

**Код (где работать):** пути от корня репозитория.
- `androidApp/build.gradle.kts` (`versionName`), `iosApp/Configuration/Config.xcconfig`
- `docs/FEATURES.md`

**Миграция и тесты:** все тесты зелёные, включая `:shared:iosSimulatorArm64Test`.

**Не трогать:** код фич, кроме найденных ошибок (каждая в отчёт).

**Приёмка:**
- Пункты приложения пройдены или вынесены в отчёт.
- Android 0.9.3.0, iOS `MARKETING_VERSION` 0.9.3.

**Строки и словарь:** нет.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
