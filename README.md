# CP2077 Mobile Launcher (оболочка для Winlator и Machlator)

Android-приложение — лаунчер-оболочка в стиле Cyberpunk 2077. Работает с двумя движками:

- **Machlator** ([github.com/K1rAQu/Machlator](https://github.com/K1rAQu/Machlator)) — запускает **macOS ARM64-сборки игр** (в т.ч. официальную Mac-версию Cyberpunk 2077) нативно на Snapdragon, без Wine и эмуляции CPU. Это путь с лучшей производительностью.
- **Winlator** (Wine + Box64) — запускает **Windows-версии** игр через эуляцию. Тяжелее для телефона.

## Какой движок выбрать

| У тебя есть | Движок | Файлы игры |
|---|---|---|
| Mac-версия игры (`.dmg` или папка с `.app`) или аккаунт GOG/Steam/Epic (скачивание прямо в Machlator) | **Machlator** | macOS ARM64 — НЕ Windows |
| Windows-версия игры с ПК | **Winlator** | Windows exe + Wine внутри Winlator |

Файлы Windows в любом случае не нужны и не распространяются: Wine подменяет собой Windows, а Machlator работает с macOS-файлами.

## Требования телефона (для Machlator, как у оригинала)

- Android 12+, arm64, **Snapdragon с Adreno 7xx/8xx** (Mali/Xclipse не работают)
- 12 ГБ ОЗУ проверено; 8 ГБ — только лёгкие игры
- Лаунчер сам предупредит, если телефон не подходит

## Что это и чего в нём НЕТ

Это приложение — **только кнопка запуска и настройки**. В него не входят и не могут входить:

- **файлы игры Cyberpunk 2077** — используй свою лицензионную копию (GOG/Steam на ПК) и перенеси её на телефон самостоятельно;
- **файлы Windows 11 / системные DLL Microsoft** — они собственность Microsoft, распространять их запрещено. Winlator использует встроенный Wine (открытая реализация Windows API), отдельные файлы Windows не нужны.

## Сборка

Проект собирается в Android Studio ( Hedgehog или новее):

1. Открой папку проекта в Android Studio — Gradle-sync подтянет зависимости сам.
2. `Build > Generate Signed APK` или просто `Run` на подключённом телефоне.

Минимальный Android: 8.0 (API 26). Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24.

## Настройка на телефоне

**Путь Machlator (рекомендуется для CP2077):**
1. Установи [Machlator](https://github.com/K1rAQu/Machlator/releases/latest) (APK в Assets).
2. В Machlator: дай «Все файлы», затем либо войди в **GOG/Steam** внутри приложения и скачай Mac-сборку CP2077, либо положи `.dmg`/папку с `.app` в `games/` на телефоне и добавь через «+».
3. В моём лаунчере: НАСТРОЙКИ → Движок `machlator` (или `auto`) → PLAY — лаунчер проверит игру и телефон и откроет Machlator.

**Путь Winlator (Windows-версия игры):**
1. Установи [Winlator](https://www.winlator.org/).
2. Скопируй Windows-версию игры в `games/` (или `Download/games`) — лаунчер найдёт `Cyberpunk2077.exe` сам.
3. В Winlator подключи папку `games` как диск `D:`.
4. В лаунчере: НАСТРОЙКИ → Движок `winlator` → PLAY. Передаются: контейнер, путь к exe, `inputType=virtualGamepad` (тач-управление; имена extras зависят от версии Winlator).

## Структура

```
app/src/main/java/com/cyberpunk/launcher/
  MainActivity.kt      — экран, запуск эмулятора, настройки
  EmulatorDetector.kt  — поиск установленных Winlator-подобных эмуляторов
  Prefs.kt             — SharedPreferences
app/src/main/res/      — layout, тема (чёрный + неон), строки на русском
```

## Важно про производительность

Cyberpunk 2077 — требовательная ПК-игра (DirectX 12). Через эмуляцию на телефоне она **не рассчитана на стабильную работу**: реалистично — слайдшоу или вылеты на большинстве устройств. Лаунчер честно запускает то, что установлено, но железо телефона не заменит ПК.
