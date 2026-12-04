# Шаг 14: Итоги кампании

**Цель:** Экран "Итоги кампании" с листаемыми карточками и отправкой картинкой.

**Читать (только это):** `DEV.md`: эпик L. Холст: раунд 10 (`10a`-`10c`).

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/sheet/CampaignCards.kt (кнопка)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/recap/ (новый) или feature/stats/`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/domain/ (подсчёт)`

**Миграция и тесты:** `commonTest`: подсчёт итогов (самый сильный удар по `hit`, ничья, пустые карточки не возвращаются, одна сессия).

**Не трогать:** подробную статистику (шаг 15).

**Приёмка:**
- Кнопка только при сессиях.
- Порядок карточек, "Всю подборку", "Отправить".
- Одна сессия: обложка и "Первая сессия".

**Строки и словарь:** `recap_*`. Без прошедшего времени.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
