# Skinsies

Клиентский мод для Fabric (Minecraft 1.21.11): свои скины и плащи в аккуратном терминальном меню в стиле Claude Code. Оранжевая тема по умолчанию, темы переключаются прямо в шапке меню.

> Custom skins and capes for Fabric 1.21.11 with a clean terminal-style UI, 3D preview, favorites, search and selectable color themes.

[![build](https://github.com/sergeyee1/skinsies/actions/workflows/build.yml/badge.svg)](https://github.com/sergeyee1/skinsies/actions/workflows/build.yml)

**Скачать:** [последний релиз](https://github.com/sergeyee1/skinsies/releases/latest) → `skinsies-1.0.0.jar`

## Возможности

- **Скины и плащи из папок** — все `.png` из `config/skinsies/skins/` и `config/skinsies/capes/` автоматически попадают в меню
- **3D-превью** — вращение модели мышью, зум колёсиком, сброс камеры, поддержка HD-текстур
- **Терминальное меню (F7)** — плоский тёмный интерфейс, оранжевые акценты, без CRT-эффектов и долгой загрузки
- **Темы** — `orange` (по умолчанию), `amber`, `green`, `mono`; переключаются кнопкой `theme:...` в шапке и сохраняются в конфиге
- **Избранное и поиск** — звёздочка у выбранного файла, вкладка избранного, поиск по имени
- **Модель slim / wide** — переключается бейджем во вьюпорте и сохраняется
- **Навигация с клавиатуры** — стрелки, `Enter` — применить, `Tab` — вкладка, `/` — поиск, `Esc` — закрыть
- **Команды** — `/skin set <файл> [slim|wide]`, `/skin reset`, `/cape set <файл>`, `/cape reset`

## Установка

1. Установить [Fabric Loader](https://fabricmc.net/use/) `>= 0.20.1` для Minecraft `1.21.11` и [Fabric API](https://modrinth.com/mod/fabric-api).
2. Скачать `skinsies-1.0.0.jar` из [релизов](https://github.com/sergeyee1/skinsies/releases/latest).
3. Положить jar в папку `.minecraft/mods`.
4. Запустить игру — папки `config/skinsies/skins` и `config/skinsies/capes` создадутся сами.

## Использование

- Нажми `F7`, чтобы открыть меню.
- Закинь свои PNG-скины (64×64 / 64×32 или HD) в `config/skinsies/skins`, плащи — в `config/skinsies/capes`.
- Нажми «Обновить» в меню, выбери файл и нажми «Применить» (или `Enter` / двойной клик).
- Скин и плащ видны только тебе — это клиентский мод.

## Конфиг

`config/skinsies/config.json`:

```json
{
  "skin": "my_skin.png",
  "skinModel": "wide",
  "theme": "orange",
  "cape": "my_cape.png",
  "favoriteSkins": [],
  "favoriteCapes": []
}
```

## Сборка

Нужны JDK 21+ и переменная `JAVA_HOME`.

```bash
./gradlew build
```

Готовый jar: `build/libs/skinsies-1.0.0.jar`.

## Релизы

Релизы собираются автоматически на GitHub Actions. Чтобы выпустить новую версию:

1. Подними `version` в `gradle.properties`.
2. Допиши раздел в `CHANGELOG.md`.
3. Поставь тег и запушь его:

```bash
git tag -a v1.0.0 -m "Skinsies 1.0.0"
git push origin v1.0.0
```

Workflow `.github/workflows/release.yml` соберёт мод и приложит `skinsies-*.jar` к релизу.

Публикация на CurseForge (опционально): скрипт `tools/publish-curseforge.ps1`, инструкция в `curseforge/PUBLISHING.md`.

## Лицензия

MIT
