# Шаг 1: Защита цели в калькуляторе урона

**Цель:** Защита цели на плашках частей удара: меню защиты у каждой части с типом, кнопка "½" на весь удар.

**Читать (только это):** `DEV.md`: эпик A. Холст: раунд 1, блок `1c` (четыре кадра). `docs/CORE_COMPONENTS.md`: строки из раздела "Компоненты" ниже.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/round/CalcTargetsUi.kt, CalcSheetUi.kt, CalcBuilder.kt, CalcHandler.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/domain/damage/Damage.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/component/AppDamageShield.kt`

**Компоненты (не рисовать заново):**
- Строка "УДАР ПО ЦЕЛИ" - нынешний `PartsLine` (`CalcTargetsUi.kt`), расширенный: плашки вместо текста, не новый блок рядом. Надзаголовок - `SectionOverline` (`OverlineStyle.Field`).
- Плашка части удара: `Modifier.appCard` (`AppShapes.Control`) с нынешним `CalcShieldMark` (на `AppDamageShield`, состояние - `shieldStyle()`); рамка по состоянию из `AppPalette`, без новых hex.
- Меню "ЗАЩИТА · <ТИП>": `AppPopoverPanel`, строки - `AppListRow` с `DamageTypeShield` в `leading` и галочкой (`AppIcons.Check`) в `trailing`; заголовок - `SectionOverline`.
- "½" в конце строки - `SelectablePill` (`PillSize.Small`, `selectedFill = GoldTint`).
- Чипы целей - нынешние `TargetChips`, щит на чипе - `CalcShieldMark`.
- Нынешний переключатель (`SegmentedControl` с ×1 / ½ / 0 / ×2) уходит, новый не делать.

**Миграция и тесты:** Скорее без миграции (события урона уже по термам); если нужна колонка, то `.sqm` с тестом. Тесты из эпика A.

**Не трогать:** запоминание защиты врага (`VulnerabilityLearner.kt`).

**Приёмка:**
- Строка "УДАР ПО ЦЕЛИ · <цель>" с плашками частей, нажатие на плашку открывает меню из четырёх значений со словами.
- 6 огня + 6 холода, "½" у огня: итог 9, запомнено сопротивление только к огню.
- Без типа плашка без щита и меню, "½" есть; с "½" тот же удар даёт 4.
- Лист калькулятора помещается на малом экране.

**Строки и словарь:** `calc_defense_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
