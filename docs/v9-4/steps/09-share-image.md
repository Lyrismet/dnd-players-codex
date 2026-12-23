# Шаг 9: Картинка итогов боя и сессии

**Цель:** Картинка итогов боя и сессии со знаком приложения через системное "Поделиться".

**Читать (только это):** `DEV.md`: эпик F. Холст `v9.5 Backlog Design.dc.html`, раунд 9.

**Код (где работать):** `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/text/SessionTextSheet.kt` (переключатель "Текстом / Картинкой"), `feature/combat/presentation/summary/CombatFeedCard.kt` (кнопка ⇧ слева от "Удалить бой"), `core/file/` (`expect`/`actual` отправки PNG), рендер композабла в картинку (`GraphicsLayer`, `toImageBitmap`).

**Миграция и тесты:** миграции нет. `commonTest`: сворачивание одинаковых врагов ("Пират ×6"), порядок и отбор упоминаний до шести. Скриншоты обеих картинок.

**Не трогать:** отправку "Текстом", скрытого персонажа комнаты (v9.5).

**Приёмка:**
- Сессия → "Поделиться" → "Картинкой": предпросмотр, "Отправить" открывает системное окно.
- Карточка боя → ⇧: картинка боя 4:5, больше 8 участников вытягивается до 9:16.

**Строки и словарь:** `share_image_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
