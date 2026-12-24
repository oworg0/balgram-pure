# AGENTS.md — balGram Pure

`balGram Pure` — модульный Android-форк Telegram (чистая FOSS-база, коммит `89998d3`).

## 1. Жёсткие правила кода
- **Кодировка:** все новые и изменённые файлы сохранять строго в **UTF-8 БЕЗ BOM**.
- **Изоляция:** весь новый код писать исключительно в пакете `com.balgram.pure.*`. В классы `org.telegram.*` вносить только минимальные точечные хуки (1–10 строк), делегирующие логику в `com.balgram.pure.*`.
- **Обратная совместимость UI:** стандартный интерфейс Telegram (`Classic Design`) остаётся под капотом нетронутым. Любые визуальные правки оборачивать в проверку `BalgramConfig` (`DesignStyle`). При выборе `CLASSIC` приложение должно выглядеть и работать на 100% как стоковый Telegram.
- **Без тяжёлых ассетов в APK:** шрифты (`.ttf`/`.otf`), база скама GiD и веса офлайн-моделей STT/TTS не вшиваются в APK — они докачиваются в `context.filesDir`. Не использовать `DexClassLoader` для подгрузки UI.

## 2. Экономия токенов и работа с кодом
- **Не читать гигантские файлы целиком.** Классы `ChatActivity.java`, `DialogsActivity.java`, `MessagesController.java`, `MessagesStorage.java`, `Theme.java`, `ProfileActivity.java` содержат десятки тысяч строк. Использовать `grep`/поиск и читать только нужные диапазоны строк.
- **Сборка только по запросу.** Не запускать Gradle после каждого мелкого шага, если в промпте явно не указано собрать APK или проверить компиляцию.
- **Не трогать Git-историю** (`reset`, `rebase`, `push`) без прямой команды пользователя.

## 3. Архитектура пакетов (`TMessagesProj/src/main/java/com/balgram/pure/`)
- `config/` — `BalgramConfig.kt` (SharedPreferences, `DesignStyle`, `PureTheme`, флаги модулей, уведомление UI без перезапуска).
- `theme/` — `PureThemePalette.kt`, `PureDrawableFactory.kt`, `PureBadgeDrawable.kt`.
- `ui/` — `BalgramPureSettingsActivity.kt` (многораздельные настройки), хелперы вёрстки `DialogsActivity` / `ChatActivity`, `InputBackdrop`.
- `assets/` — `BalgramAssetManager.kt` (докачка шрифтов, базы GiD и моделей в `filesDir`).
- `network/` — встроенный обход блокировок (`TgWsProxy`).
- `data/` — `AyuGram` (Ghost Mode, локальная БД удалённых/изменённых сообщений), локальные закрепы, фильтры, кэш базы GiD (`@GID_ScamBase`).
- `utils/` — утилиты чата (`>100` выделение, подтверждения, скрытие ботов в ЧС, превью/импорт профиля, функции `exteraGram`).
- `ai/` — HTTP-клиент AI по API, STT (Groq API / локальная модель), локальная TTS.

## 4. Стили и палитры
Режимы `DesignStyle`: `CLASSIC` (сток), `OLD_CLASSIC` (классический до редизайна), `MINIMAL_PILL`.

Палитры `PureTheme` для **Minimal Pill** (плотные матовые поверхности, без блюра и без 1dp-рамок):
- **DARK (монохром):** фон `#0B0B0C`, поверхности `#1A1A1D`, акцент и исходящие пузыри `#FFFFFF` (текст/иконки на акценте `#0B0B0C`).
- **EMERALD:** фон `#0B0F0E`, поверхности `#151D1A`, акцент `#10B981` (текст/иконки `#062018`), исходящие пузыри `#0F3D30` (текст `#FFFFFF`).
- **LIGHT:** фон `#F7F8FA`, поверхности `#EAECEF` (входящие пузыри `#FFFFFF`), акцент и исходящие пузыри `#141416` (текст/иконки `#FFFFFF`).

Ключевые правила вёрстки `Minimal Pill`:
- В `ChatActivity` шапка-пилюля лежит внутри плотного верхнего контейнера цвета фона; `chatListView` начинается строго под ним (текст никогда не заходит под статус-бар).
- Плавающая дата («Сегодня») — компактная пилюля строго по ширине текста, слоем ниже выпадающих меню.
- Панель ввода разделена: слева пилюля ввода, справа отдельно круглая кнопка отправки/микрофона в цвете акцента.

## 5. Порядок разработки (Roadmap)
1. **Сеть:** TgWsProxy.
2. **Данные и перехватчики:** AyuGram, неограниченные локальные закрепы, фильтры постов/сообщений, база GID.
3. **Дизайн и графика:** Classic / Old Classic / Minimal Pill, 3 темы, минималистичные бейджи, разделение чатов, шрифты, Background input, детальный UI, анимации, классы производительности (`SharedConfig`).
4. **Утилиты и exteraGram:** выделение >100, подтверждение действий, скрытие ботов в заблокированных, превью и импорт профиля, основные функции exteraGram.
5. **AI и речь:** встроенный AI по API, STT (Groq / локально), локальная TTS.

## 6. Сборка Debug APK (Windows PowerShell)
Запускать строго с этими переменными окружения и флагами:

```powershell
$env:JAVA_HOME = "D:\JDK Versions\java-25.0.4"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:CMAKE_BUILD_PARALLEL_LEVEL = "2"
.\gradlew.bat :TMessagesProj_App:assembleAfatDebug --no-daemon --console=plain --max-workers=2 "-Dorg.gradle.parallel=false" "-Dorg.gradle.jvmargs=-Xmx4096M -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8 -XX:+UseG1GC" "-Pkotlin.daemon.jvmargs=-Xmx2048M"