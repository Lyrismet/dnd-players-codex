# Шаг 1: Модель данных синхронизации

**Цель:** Подготовить базу к синхронизации: глобальные ключи на основе `origin_id`, перевод токенов упоминаний, `updated_at`, мягкое удаление, автор и прежняя версия заметки.

**Читать (только это):** `DEV.md`: эпик A (A.1-A.4), "Готовность задачи и сквозные правила". `DESIGN.md`: "Что мешает больше лимитов (справка)". Холст не нужен.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/*/data/*RepositoryImpl.kt (запросы списков и удаление)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/mention/domain/MentionToken.kt, MentionTokenRemap.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/data/file/ (что не едет в файл, `CampaignExporter.kt`)`
- `shared/src/commonMain/sqldelight/com/lyrismet/incadent/db/*.sq`
- `shared/src/androidHostTest/kotlin/com/lyrismet/incadent/persistence/SchemaMigrationTest.kt`

**Миграция и тесты:** `30.sqm`: backfill пустых `origin_id`, `updated_at`, `deleted` (DEFAULT 0) на общих таблицах, у `session_entry` `author_uid`, `edited_by`, `edited_at`, `previous_body`, правка записей кодекса, `updated_at` на таблицах листа (вкладка "Я") для личной синхронизации (шаг 10). Тест миграции `28 → 29`. `commonTest`: перевод токенов туда и обратно, токен с ещё не пришедшей записью, фильтр удалённых.

**Не трогать:** Firebase и сеть (шаги 2-3), экраны.

**Приёмка:**
- Старая база открывается, данные на месте, у каждой строки непустой уникальный `origin_id`.
- Удаление записи теперь мягкое: списки её не показывают, Undo возвращает.
- Экспорт и импорт кампании работают как раньше, новые поля в файл не едут, причина в `docs/FEATURES.md`.
- Итог исследования ключа записан в `DEV.md`, "A.1, итог".

**Строки и словарь:** новых строк нет.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
