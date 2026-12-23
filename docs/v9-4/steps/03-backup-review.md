# Шаг 3: Резервная копия и отзыв в сторе

**Цель:** Правила системной резервной копии Android с проверкой восстановления и Play In-App Review после сохранения итогов боя.

**Читать (только это):** `DEV.md`: эпик I.

**Код (где работать):** `androidApp/src/main/AndroidManifest.xml`, `androidApp/src/main/res/xml/` (`data_extraction_rules.xml`, `backup_rules.xml`), `gradle/libs.versions.toml` (Play Review), `shared/src/androidMain` и `iosMain` (`expect`/`actual` запроса отзыва), `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/results/` (момент после "Сохранить в сессию").

**Миграция и тесты:** миграции нет. Условие показа отзыва (после сохранения итогов, не больше одного раза за запуск) на фейке в `commonTest`. Проверка восстановления копии: `adb shell bmgr backupnow` и восстановление на чистой установке эмулятора, результат в отчёт (база и фото на месте). Базу на эмуляторе не стирать: для проверки восстановления ставить отдельную сборку или другой эмулятор.

**Не трогать:** экспорт кампании, напоминаний сделать экспорт нет.

**Приёмка:**
- Кампания и фото возвращаются после восстановления копии.
- После "Сохранить в сессию" в итогах боя может появиться системное окно оценки (в отладочной сборке видно через `FakeReviewManager` или лог).

**Строки и словарь:** новых строк нет.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
