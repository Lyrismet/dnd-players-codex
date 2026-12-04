# Шаг 6: Состояние синхронизации

**Цель:** Значок состояния синхронизации в шапке общей кампании, шит с объяснением и "Повторить", "комната недоступна".

**Читать (только это):** `DEV.md`: эпик E. Холст: раунд 3.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/domain/ (`SyncStatus`)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/list/, detail/ (шапка)`

**Миграция и тесты:** `commonTest`: переходы `SyncStatus` (офлайн, ждут отправки N, ошибка, снова синхронизировано).

**Не трогать:** анимации правок (шаг 8).

**Приёмка:**
- Пять состояний значка, нажатие открывает объяснение.
- Удалённая комната или исключение во время работы - шит "Комната недоступна".

**Строки и словарь:** `sync_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
