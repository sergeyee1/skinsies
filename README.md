# Skinsies

Клиентский мод для Fabric (Minecraft 1.21.11): свои скины и плащи в современном полупрозрачном «стеклянном» меню поверх размытого фона игры. Фиолетовая тема по умолчанию, темы переключаются цветными точками в шапке окна.

> Custom skins and capes for Fabric 1.21.11 in a modern blurred-glass menu with 3D preview, favorites, search and color themes.

[![build](https://github.com/sergeyee1/skinsies/actions/workflows/build.yml/badge.svg)](https://github.com/sergeyee1/skinsies/actions/workflows/build.yml)

**Скачать:** [последний релиз](https://github.com/sergeyee1/skinsies/releases/latest) → `skinsies-1.1.0.jar`

## Возможности

- **Скины и плащи из папок** — все `.png` из `config/skinsies/skins/` и `config/skinsies/capes/` автоматически попадают в меню
- **3D-превью** — вращение модели мышью, зум колёсиком, сброс камеры, поддержка HD-текстур
- **Стеклянное меню (F7)** — тёмное полупрозрачное окно поверх размытого мира, сглаженные скругления и векторные иконки, сообщения всплывающими тостами
- **Темы** — `violet` (по умолчанию), `blue`, `green`, `pink`, `orange`; переключаются капсулой с точками слева сверху или кнопкой-луной на рейке и сохраняются в конфиге
- **Избранное и поиск** — звёздочка у файла в списке, вкладка избранного, поиск по имени
- **Модель slim / wide** — переключается бейджем во вьюпорте и сохраняется
- **Навигация с клавиатуры** — стрелки, `Enter` — применить, `Tab` — вкладка, `/` — поиск, `Esc` — закрыть
- **Команды** — `/skin set <файл> [slim|wide]`, `/skin reset`, `/cape set <файл>`, `/cape reset`

## Установка

1. Установить [Fabric Loader](https://fabricmc.net/use/) `>= 0.20.1` для Minecraft `1.21.11` и [Fabric API](https://modrinth.com/mod/fabric-api).
2. Скачать `skinsies-1.1.0.jar` из [релизов](https://github.com/sergeyee1/skinsies/releases/latest).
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
  "theme": "violet",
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

Готовый jar: `build/libs/skinsies-1.1.0.jar`.

## Релизы

Релизы собираются автоматически на GitHub Actions. Чтобы выпустить новую версию:

1. Подними `version` в `gradle.properties`.
2. Допиши раздел в `CHANGELOG.md`.
3. Поставь тег и запушь его:

```bash
git tag -a v1.1.0 -m "Skinsies 1.1.0"
git push origin v1.1.0
```

Workflow `.github/workflows/release.yml` соберёт мод и приложит `skinsies-*.jar` к релизу.

Публикация на CurseForge (опционально): скрипт `tools/publish-curseforge.ps1`, инструкция в `curseforge/PUBLISHING.md`.

## Лицензия

MIT
