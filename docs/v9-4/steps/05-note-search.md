# Шаг 5: Поиск по заметкам

**Цель:** Поле поиска в списке сессий, найденные заметки группами по сессии и дню, переход к заметке с чернилами.

**Читать (только это):** `DEV.md`: эпик D. Холст: блоки `3a`-`3c`. `docs/CORE_COMPONENTS.md`: `AppSearchField`, `EmptyState`.

**Код (где работать):** `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/list/`, `feature/session/domain` (чистая функция поиска), `feature/session/data` (заметки кампании одним запросом, если нужного ещё нет), `core/format/TextFormatting.kt` (`foldForSearch`), `core/selectlist/SelectList.kt` (подсветка), `feature/session/presentation/route/SessionDetailRoute.kt` (переход к заметке).

**Компоненты (не рисовать заново):** `AppSearchField`, подсветка из `core/selectlist`, `EmptyState`, чернила шага 4. Новый поиск не писать.

**Миграция и тесты:** миграции нет (если запросу нужен индекс, это миграция с тестом, сказать в отчёте). `commonTest`: начало слова, без регистра, ё/е, упоминание по текущему имени записи, группы по сессии и дню. Скриншот результата.

**Не трогать:** поиск кодекса.

**Приёмка:**
- Поле видно, когда сессий больше одной. "трак" находит "трактирщик", "ё" и "е" равны.
- "Гримм" находит заметки с `@Гримм` и до переименования записи.
- Нажатие открывает сессию у заметки, заметка в чернилах.

**Строки и словарь:** `session_search_*`; заметка (в сессии), упоминание.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
