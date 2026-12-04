# Шаг 9: Бой в общей комнате и журнал в настоящем времени

**Цель:** Общий бой: хиты отряда числом, ход у всех, скрытый персонаж, строка последнего действия и журнал боя в настоящем времени во всех кампаниях.

**Читать (только это):** `DEV.md`: эпик G. Холст: раунд 7.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/round/ (RoundRowUi.kt, RoundTexts.kt, CombatRoundPresenter.kt)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/summary/SummaryTexts.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/data/remote/`

**Миграция и тесты:** `commonTest`: фразы журнала по событиям (одна цель, несколько, без источника, одновременные), прочерк "получил" у скрытого. Синхронный тест двух ударов (сумма).

**Не трогать:** калькулятор урона.

**Приёмка:**
- Ход и хиты одинаковы на двух телефонах, "›" у любого.
- Скрытый персонаж выглядит как враг у других.
- Строка последнего действия, в итогах ход боя тем же языком, без рода.

**Строки и словарь:** `combat_log_*` в обоих языках, настоящее время.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
