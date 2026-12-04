# Шаг 13: Картинка итогов боя и сессии

**Цель:** Отправка итогов боя и сессии картинкой: переключатель в шите сессии, кнопка ⇧ у боя, картинка 4:5 и до 9:16.

**Читать (только это):** `DEV.md`: эпик K. Холст: раунд 9.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/session/presentation/text/SessionTextSheet.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/combat/presentation/summary/CombatFeedCard.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/core/ (рендер в картинку и share, `expect`/`actual`)`

**Миграция и тесты:** `commonTest`: сворачивание одинаковых врагов, порядок упоминаний, отбор до шести.

**Не трогать:** текст "Текстом" (как сейчас).

**Приёмка:**
- "Текстом / Картинкой", предпросмотр и "Отправить".
- Бой на 2 и на 18 участников, длинные имена.
- Знак Incadent внизу.

**Строки и словарь:** `share_image_*`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
