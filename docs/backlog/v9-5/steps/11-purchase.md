# Шаг 11: Покупки: подписка и экран "Pro и синхронизация"

**Цель:** Google Play Billing, флаги права `sync` и `pro`, шит подписки при создании комнаты, экран "Pro и синхронизация", группа "Incadent" в настройках.

**Читать (только это):** `DEV.md`: эпик J. Холст: раунды 4 и 15. Приватно: `docs/private/MONETIZATION.md` (условия пробного, не в код и не в строки).

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/purchase/ (новый: Screen, Presenter, Ui, Circuit)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/settings/presentation/SettingsUi.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/sheet/ (шит подписки)`
- `shared/src/androidMain/ (Billing)`

**Миграция и тесты:** `commonTest`: `EntitlementRepository` на фейках, подсветка карточки по источнику замка.

**Не трогать:** сами платные функции (шаги 15, 16, 18 ставят свои замки).

**Приёмка:**
- Цены из магазина, нигде нет своих чисел.
- Состояния: открываем Google Play, куплено, ошибка, нет сети, восстановление тостом.
- Шит подписки при создании комнаты без права, пробный период в шите комнаты.
- Группа "Incadent" в настройках.

**Строки и словарь:** `purchase_*`. Без давления и таймеров.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
