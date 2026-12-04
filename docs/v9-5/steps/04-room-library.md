# Шаг 4: Комната в библиотеке: создание и вход по коду

**Цель:** Метка комнаты в списке кампаний, создание комнаты пустой или из своей кампании, вход по коду, шит "Ваш персонаж", онбординг.

**Читать (только это):** `DEV.md`: эпик C. Холст: раунд 1 (`1a`-`1e`). `docs/CORE_COMPONENTS.md`.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/sheet/ (CampaignSheet.kt, CampaignCards.kt, CampaignCreateSheet.kt)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/CampaignLibraryUi.kt, CampaignLibraryPresenter.kt (онбординг)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/data/CampaignRepositoryImpl.kt (копия кампании)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/room/ (новый подпакет)`

**Миграция и тесты:** `androidHostTest`: копия кампании в комнату (новые ключи, упоминания переписаны, исходная без изменений). Тест миграции, если она есть.

**Не трогать:** шит подписки (отложен в `docs/backlog/v9-5`, без права создание скрыто), шит "Комната" (шаг 5).

**Приёмка:**
- Метка комнаты с числом участников на карточке.
- "+ Новая кампания" с "Вместе с отрядом" при праве, кнопка "Создать комнату".
- Вход по коду: ввод, проверка, "не найден или просрочен", "комната заполнена", успех, код из буфера.
- Онбординг с "У меня есть код комнаты".

**Строки и словарь:** `room_*`. Словарь `CLAUDE.md`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
