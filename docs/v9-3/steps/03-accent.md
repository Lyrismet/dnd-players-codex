# Шаг 3: Акцент

**Цель:** Бесплатный выбор акцента (Золото, Серебро, Аметист, Бирюза) через акцент в теме приложения вместо статичного `Gold`.

**Читать (только это):** `DEV.md`: эпик B. Холст: раунд 2, блок `2a`. `docs/CORE_COMPONENTS.md`: строки из раздела "Компоненты" ниже.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/AppPalette.kt, Theme.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/preferences/`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/settings/presentation/`

**Компоненты (не рисовать заново):**
- Раздел "Оформление" - `ListSectionHeader`, строки "Акцент" и "Цвет магии" - `AppListRow` (`value` с названием цвета, кружок цвета в `leading` - `Dot`).
- Шит выбора: `AppBottomSheet` + `AppSheetHeader` (overline "ОФОРМЛЕНИЕ") + `AppSheetColumn`, "Применить" - `FormPrimaryButton`.
- Кружки цветов - `Dot` (выбранный с рамкой `borderColor`), подпись под ним - `AppText.caption`. Один компонент выбора цвета на шаги 3 и 4: положить в `feature/settings/presentation` и использовать в обоих шитах.
- Предпросмотр кнопок - настоящие `AppButton` и `SectionOverline` в новом акценте, не картинка.

**Миграция и тесты:** `commonTest`: сохранение выбора. Ручная проверка контраста каждого акцента (в отчёт).

**Не трогать:** цвет магии (шаг 4), темы (в бэклоге `sync`).

**Приёмка:**
- Раздел "Оформление" и строка "Акцент".
- Меняется только золото, фон и состояния прежние.

**Строки и словарь:** `appearance_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
