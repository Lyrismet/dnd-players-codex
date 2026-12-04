# Шаг 2: Вход Google, Firestore и доступ

**Цель:** Подключить Firebase (Auth с Google, Firestore) в `data/remote`, правила безопасности комнат и личных данных `users/{uid}`, право `entitlements/{uid}`, App Check.

**Читать (только это):** `DEV.md`: эпик B (B.1-B.3, B.5, B.6). `CLAUDE.md`: "Planned: Firebase sharing", "Dependency injection". Холст: раунд 1, блоки `1b` (вход) и `1e` (онбординг), раунд 4, блок `4d` (строка "Аккаунт").

**Код (где работать):** пути от корня репозитория.
- `gradle/libs.versions.toml, shared/build.gradle.kts, androidApp/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/di/DataBindings.kt`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/data/remote/ (новый)`
- `shared/src/androidMain/kotlin/com/lyrismet/incadent/ (Credential Manager)`
- `firebase/firestore.rules (новый)`

**Миграция и тесты:** Миграций нет. Тесты правил на эмуляторе Firestore, если поднимается; иначе список проверок в отчёте. `commonTest`: `AuthRepository` и чтение права на фейках.

**Не трогать:** синхронизацию записей (шаг 3), экраны комнаты (шаг 4).

**Приёмка:**
- Вход через Google и выход работают на Android, iOS собирается (общие кнопки скрыты, если SDK не готов, в отчёт).
- Без флага `sync` создание комнаты в правилах запрещено.
- Клиент не может записать `entitlements/{uid}`, `users/{uid}` читает и пишет только сам владелец (тест или проверка в отчёте).
- App Check с Play Integrity включён; что делать с APK из релизов GitHub, решение владельца из `DEV.md` B.3, иначе в отчёт.
- Строка "Аккаунт" в настройках у вошедших (раунд 16, `16c`).
- Решение по SDK записано в отчёте и в `CLAUDE.md`.

**Строки и словарь:** `auth_*`. Словарь `CLAUDE.md`.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
