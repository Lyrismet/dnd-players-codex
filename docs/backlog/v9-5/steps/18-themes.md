# Шаг 18: Темы оформления

**Цель:** Три темы в Pro: фон, разделитель, рамка портрета, загрузка, значок приложения и фон картинок.

**Читать (только это):** `DEV.md`: эпик O. Холст: раунд 11 (`11b`-`11d`).

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/component/HeaderDivider.kt, PortraitFrame.kt, PortraitBadge.kt, AppLoader.kt, CosmicBackdrop.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/designsystem/component/icons/QuillIcon.kt`
- `androidApp/src/main/AndroidManifest.xml (activity-alias для значка)`

**Миграция и тесты:** Тесты на выбор темы и сброс к "Классике" без Pro.

**Не трогать:** цвета состояний и текст.

**Приёмка:**
- Шит "Тема" с предпросмотром до покупки.
- Звёздный атлас, Гримуар, Морская карта как на холсте.
- Значок приложения меняется.

**Строки и словарь:** `theme_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
