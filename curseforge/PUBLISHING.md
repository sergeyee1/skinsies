# Публикация на CurseForge

## Что уже готово

- `build/libs/skinsies-1.0.0.jar` — собранный мод с исправленной UTF-8 локализацией в `fabric.mod.json`
- `CHANGELOG.md` — текст для загрузки (changelogType: markdown)
- `curseforge/description.md` — описание страницы проекта (RU + EN)
- `curseforge/avatar-400.png` — аватар 400×400 для страницы проекта
- `tools/publish-curseforge.ps1` — скрипт сборки и загрузки файла через CurseForge Upload API

## Что нужно от тебя (один раз)

1. Создай проект на CurseForge: <https://authors.curseforge.com/> → **Create Project** → категория **Minecraft → Mods**.
   - Игра: Minecraft (Java Edition)
   - Название: `Skinsies`
   - Slug/URL: `skinsies` (если занят — любой другой)
   - Аватар: загрузи `curseforge/avatar-400.png`
   - Описание: вставь содержимое `curseforge/description.md`
   - Версии: `1.21.11`, загрузчик `Fabric`
2. Открой страницу проекта и скопируй **Project ID** (число в URL или в настройках проекта).
3. Создай API-токен: <https://www.curseforge.com/account/api-tokens> → **Create Token**.
4. Положи оба значения в `tools/curseforge.local.json` (файл в `.gitignore`, в репозиторий не попадёт):

```json
{
  "projectId": "1234567",
  "apiToken": "ВАШ_ТОКЕН"
}
```

## Загрузка

```powershell
.\tools\publish-curseforge.ps1
```

Если Windows блокирует запуск скриптов (`running scripts is disabled on this system`), запусти так:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\publish-curseforge.ps1
```

Скрипт сам пересоберёт jar (`gradlew clean build`), сформирует `build/curseforge-metadata.json` из `CHANGELOG.md`, отправит файл на CurseForge и выведет ID созданного файла.

Полезные флаги:

```powershell
.\tools\publish-curseforge.ps1 -DryRun            # только собрать и показать metadata, без загрузки
.\tools\publish-curseforge.ps1 -SkipBuild         # не пересобирать jar
.\tools\publish-curseforge.ps1 -ReleaseType beta  # beta / alpha / release
```

Вместо файла можно передать параметры напрямую или через переменные окружения:

```powershell
.\tools\publish-curseforge.ps1 -ProjectId 1234567 -ApiToken "ВАШ_ТОКЕН"
# или
$env:CURSEFORGE_PROJECT_ID = "1234567"
$env:CURSEFORGE_API_KEY = "ВАШ_ТОКЕН"
```
