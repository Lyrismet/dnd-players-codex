# Шаг 9: Выход, исключение, возвращение

**Цель:** Выход с предложением экспорта персонажа, исключение владельцем и сообщение исключённому, экспорт и импорт своего персонажа, возвращение по новому коду.

**Читать (только это):** `DEV.md`: эпик H. Холст: раунд 8.

**Код (где работать):** пути от корня репозитория.
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/exchange/ExportSaveSheet.kt, ExportUi.kt (вынос шита)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/presentation/sheet/ (новое место шита)`
- `shared/src/commonMain/kotlin/com/lyrismet/incadent/feature/campaign/data/file/SheetTransfer.kt`
- `shared/src/androidHostTest/kotlin/com/lyrismet/incadent/ArchitectureTest.kt (`SHARED_PRESENTATION`)`

**Миграция и тесты:** `androidHostTest`: экспорт и импорт персонажа туда-обратно (лист, магия, ресурсы, вещи).

Шит "Комната недоступна" уже есть (шаг 6, `RoomLostScreen`): общий текст, выбор "Оставить как свою" (кампания
отвязывается от комнаты) или "Удалить с телефона". Этот шаг делит его на "Вас исключили" и "Комнату удалили" (сейчас
приложение их не различает) и добавляет экспорт персонажа перед удалением.

**Не трогать:** шит "Комната" кроме вызова выхода.

**Приёмка:**
- Окно выхода с жёлтой карточкой "Экспорт в файл", "Выйти" активна и без экспорта.
- Исключённый видит шит при запуске, закрытие без сохранения переспрашивается.
- Возвращение: карточка найдена, "Подключить персонажа", "Вернуть без листа", "Создать нового".
- Экспорт кампании работает через вынесенный шит, копии шита нет.

**Строки и словарь:** `room_leave_*`, `character_export_*`. "Вас исключили", "Комнату удалили".

**Готово, когда:** `docs/RULES.md` "Готовность задачи", шаг отмечен `[x]` в `README.md`, пункты `docs/FEATURES.md` отмечены, `./gradlew build -x :shared:linkReleaseFrameworkIosArm64 -x :shared:linkReleaseFrameworkIosSimulatorArm64`, `ktlintFormat`, `detekt` зелёные. Что проверить на устройстве, перечислить в отчёте.
