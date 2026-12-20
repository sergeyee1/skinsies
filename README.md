# Skinsies

Клиентский мод для Fabric (Minecraft 1.21.1): свои скины и плащи через команды. Графического меню нет — файлы лежат в `config/skinsies`, управление из чата.

> Client-side Fabric mod for Minecraft 1.21.1: custom skins and capes via commands. No GUI — files live in `config/skinsies`, everything is managed from chat.

[![build](https://github.com/sergeyee1/skinsies/actions/workflows/build.yml/badge.svg)](https://github.com/sergeyee1/skinsies/actions/workflows/build.yml)

**Скачать:** [последний релиз](https://github.com/sergeyee1/skinsies/releases/latest) → `skinsies-1.1.0.jar`

## Возможности

- **Скины и плащи из папок** — все `.png` из `config/skinsies/skins/` и `config/skinsies/capes/`
- **HD-текстуры** — обычные 64×64 / 64×32 и увеличенные HD-скины и плащи (рендерятся в исходном разрешении)
- **Модель slim / wide** — выбирается при установке скина и сохраняется в конфиге
- **Только команды** — `/skin` и `/cape` с автодополнением имён файлов по Tab
- **Сохранение выбора** — скин и плащ применяются автоматически при входе в мир
- **RU / EN** — сообщения команд на русском и английском
- **Клиентский мод** — скин и плащ видит только сам игрок

## Установка

1. Установить [Fabric Loader](https://fabricmc.net/use/) `>= 0.20.1` для Minecraft `1.21.1` и [Fabric API](https://modrinth.com/mod/fabric-api).
2. Скачать `skinsies-1.1.0.jar` из [релизов](https://github.com/sergeyee1/skinsies/releases/latest).
3. Положить jar в папку `.minecraft/mods`.
4. Запустить игру — папки `config/skinsies/skins` и `config/skinsies/capes` создадутся сами.

## Использование

1. Закинь PNG-скины в `config/skinsies/skins`, плащи — в `config/skinsies/capes`.
2. В игре:
   - `/skin list` — список доступных скинов;
   - `/skin set "my_skin.png"` — установить скин (широкая модель);
   - `/skin set "my_skin.png" slim` — установить скин с тонкой моделью;
   - `/skin set "my_skin.png" wide` — установить скин с широкой моделью;
   - `/skin reset` — вернуть стандартный скин;
   - `/cape list` — список доступных плащей;
   - `/cape set "my_cape.png"` — установить плащ;
   - `/cape reset` — убрать плащ.
3. Имена файлов можно не помнить: команды подсказывают их по Tab.

Скин и плащ видны только тебе — это клиентский мод.

## Конфиг

`config/skinsies/config.json`:

```json
{
  "skin": "my_skin.png",
  "skinModel": "slim",
  "cape": "my_cape.png"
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
