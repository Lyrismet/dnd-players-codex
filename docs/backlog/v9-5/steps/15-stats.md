# Шаг 15: Подробная статистика

**Цель:** Экран статистики персонажа и кампании с графиками из событий боя и замком Pro.

**Читать (только это):** `DEV.md`: эпик M. Холст: раунд 12. Скилл графиков не нужен, правила цвета в эпике.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/me/presentation/MeHeader.kt (пункт меню)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/stats/ (новый)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/domain/ (подсчёт)`

**Миграция и тесты:** `commonTest`: урон и лечение по сессиям, хиты в конце боя, падения, по месяцам.

**Не трогать:** итоги кампании (шаг 14), их подсчёты переиспользовать.

**Приёмка:**
- "Статистика" в меню "Я", без Pro метка и размытый экран.
- Подсказка по нажатию на столбец.
- Мало данных: заглушка.

**Строки и словарь:** `stats_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
