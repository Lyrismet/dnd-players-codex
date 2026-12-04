# Шаг 16: Летопись и лист персонажа в PDF

**Цель:** Летопись кампании и лист персонажа в PDF, собранные на телефоне.

**Читать (только это):** `DEV.md`: эпик N. Холст: раунд 13.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/exchange/ExportUi.kt, ExportPresenter.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/me/presentation/MeHeader.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/pdf/ (новый, раскладка), androidMain и iosMain (отрисовка)`

**Миграция и тесты:** `commonTest`: раскладка (число страниц, содержание, пустые разделы не входят).

**Не трогать:** файл кампании ("Для себя", "Для друга").

**Приёмка:**
- "Летопись" в экспорте: разделы, сборка с процентом, готово, ошибка.
- Страницы светлые, упоминания жирным с точкой.
- "Лист в PDF" из меню "Я".

**Строки и словарь:** `chronicle_*`, `sheet_pdf_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
