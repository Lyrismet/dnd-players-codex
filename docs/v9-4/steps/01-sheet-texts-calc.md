# Шаг 1: Лист без "бумаги" и калькулятор в упрощённом бою

**Цель:** Тексты листа без "бумаги", подсказка класса "Например, Воин", калькулятор с "+" в "Уроне" и "Лечении" упрощённого боя.

**Читать (только это):** `DEV.md`: эпик A. Холст `v9.4 Design Discussion.dc.html`: блоки `4a`, `7a`. `docs/CORE_COMPONENTS.md`: `NumberPadSheet`.

**Код (где работать):** пути от `shared/src/commonMain/`.
- `composeResources/values*/strings.xml`: `me_fill_banner_title`, `me_help_skills_body`, `me_fill_class_placeholder` во всех шести языках; проверить, что слов "бумага"/"бумажный" на "Я" и в заполнении листа не осталось (`grep` по ключам `me_*`).
- `kotlin/com/lyrismet/incadent/feature/combat/presentation/simple/SimpleCombatPresenter.kt` (черновик хитов уже держит `CalcExpression`, добавить "+"), `SimpleCombatUi.kt` (`SimpleSheets`).
- `kotlin/com/lyrismet/incadent/feature/combat/presentation/round/RoundPanelTabsUi.kt` (`RoundHpPad`: передать `expr` и `onPlus`, событие "+" в `CombatRoundEvent`), `core/designsystem/component/NumberPadSheet.kt` (сетка уже умеет `onPlus`).

**Компоненты (не рисовать заново):** `NumberPadSheet` с "+" как в калькуляторе подробного боя, `CalcExpression` (`core/calc`).

**Миграция и тесты:** миграции нет. Тест суммы выражения в правке хитов упрощённого боя (presenter под `withAndroidLocals()` или контроллер на фейках): "7 + 4 + 3" даёт 14, "Сохранить" меняет хиты на 14. `StringResourcesTest`. Если меняется вид листа на скриншотах, перезаписать golden и посмотреть.

**Не трогать:** калькулятор подробного боя (`CalcSheetUi`), правку хитов подробного боя без "+", если она там нарочно без него (сверить; "+" появляется только там, где `RoundHpPad` вызывает упрощённый бой).

**Приёмка:**
- Пустой лист на "Я": баннер "Заполните лист персонажа", справка без бумаги.
- Первое заполнение листа: в "Классе" подсказка "Например, Воин".
- Упрощённый бой: "Урон" принимает "7 + 4 + 3", показывает 14, "Сохранить" снимает 14 хитов; "Лечение" так же.

**Строки и словарь:** хиты в предложениях, "HP" у числа; "нажмите" без "тап".

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
