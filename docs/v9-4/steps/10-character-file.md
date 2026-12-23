# Шаг 10: Файл персонажа

**Цель:** Экспорт и загрузка одного героя с листом, магией, ресурсами и вещами, перенос с `sync` без комнат.

**Читать (только это):** `DEV.md`: эпик G. Дифф `git show 54745a2c` на `origin/sync` (PR #126): `CharacterRecords.kt`, `CharacterSelection.kt`, `Export*`, `CampaignExchangeRepository*`, `CharacterFileTest.kt`.

**Код (где работать):** `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/exchange/` (`ExportScreen` с `memberId`), `feature/campaign/data/file/`, `feature/campaign/domain/exchange/`, `feature/campaign/domain/repository/CampaignExchangeRepository.kt`, `feature/me/presentation/` (пункт "Сохранить персонажа в файл" в меню "⋯" на "Я", рядом с другими пунктами меню, открывает `ExportScreen(memberId)`).

**Миграция и тесты:** скорее нет: на `sync` `32.sqm` и правки `Campaign.sq` про комнаты, сюда не идут. Если поля `Item.sq`/`PartyMember.sq` из того же PR нужны файлу героя, это миграция с тестом (`30.sqm`), сказать в отчёте. Тесты: `CharacterFileTest` (круговой обмен), `CampaignExchangeTest`.

**Не трогать:** `RoomCopyScreen`, возвращение в комнату, всё про комнаты.

**Приёмка:**
- Меню "⋯" на "Я": "Сохранить персонажа в файл" открывает экспорт героя.
- Экспорт героя: экран без переключателей, подпись "Имя · лист, магия, ресурсы и вещи", файл по имени героя.
- Загрузка файла в другую кампанию: герой с листом, магией, ресурсами и вещами.

**Строки и словарь:** строки экспорта героя как на `sync`, во всех языках.

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
