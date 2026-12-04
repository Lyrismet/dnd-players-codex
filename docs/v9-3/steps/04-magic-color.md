# Шаг 4: Цвет магии

**Цель:** Один цвет магии на всё приложение, выбор в "Оформлении": Аркана, Рубин, Иней, Золото, Серебро.

**Читать (только это):** `DEV.md`: эпик D. Холст: раунд 3, блок `3a`. `docs/CORE_COMPONENTS.md`: строки из раздела "Компоненты" ниже.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/component/AppPips.kt` (`CellTone`, `AppCells`)
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/AppPalette.kt`, `Theme.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/preferences/` (`AppPreferences.kt`, `AppPreferencesRepository.kt`, `AppPreferencesRepositoryImpl.kt`)
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/me/presentation/spells/` (`SpellsBlock`, `SpellCardRefs`, `SpellCardParts`, `SpellCardSheet`, `SpellEditParts`, `SpellRows`, `SpellGrowthPreview`)
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/round/RoundColors.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/settings/presentation/`

**Компоненты (не рисовать заново):**
- Строка "Цвет магии" и шит - те же, что в шаге 3 (`AppListRow`, `AppBottomSheet`, `AppSheetHeader`, `AppSheetColumn`, общий выбор цвета из шага 3, `FormPrimaryButton`).
- Предпросмотр плиток кругов - нынешний `LevelTile` из `SpellsBlock` (`AppCells`, `CellSize.Small`): вынести его в доступ из `me/presentation/spells` (подпакет уже общий в `SHARED_PRESENTATION`), а не рисовать плитки в настройках заново.
- Цвет берётся через тему (как акцент в шаге 3), `CellTone.Arcane` и `AppPalette.Arcane*` читают выбранный цвет; новых компонентов не нужно.

**Миграция и тесты:** без миграции. `commonTest`: сохранение выбора, по умолчанию Аркана, неизвестный тег читается как Аркана.

**Не трогать:** ячейки ресурсов (`CellTone.Gold` в `MeResourcesTab`), акцент.

**Приёмка:**
- Строка "Цвет магии" под "Акцентом", шит с предпросмотром плиток и пятью цветами, "Применить".
- Выбранный цвет заменяет весь фиолетовый магии: ячейки (и потраченные), цифра круга, заговоры, чипы трат, метки "Ритуал" и "бесплатно", надзаголовок карточки, чип заклинания в раунде боя.
- Прямых `AppPalette.Arcane*` вне темы не осталось.
- Без выбора всё как в 0.9.2. Оттенки каждого цвета и проверка контраста в отчёте.

**Строки и словарь:** `appearance_magic_*`, названия цветов в обеих локалях.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
