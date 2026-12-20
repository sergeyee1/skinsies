# Skinsies

**Свои скины и плащи через команды для Fabric 1.21.1.**

Skinsies — клиентский мод, который позволяет ставить свои скины и плащи из папок `config/skinsies/skins` и `config/skinsies/capes` командами `/skin` и `/cape`. Графического меню нет: всё управление в чате, с автодополнением имён файлов по Tab. Поддерживаются HD-текстуры (128×128 и больше) и модель slim / wide.

> **English:** Skinsies is a client-side Fabric mod for Minecraft 1.21.1 that lets you apply custom skins and capes from your config folders using the `/skin` and `/cape` commands. No GUI: everything is managed from chat with Tab completion for file names. HD textures and slim/wide models are supported. Custom skins and capes are visible only to you.

## Возможности

- **Скины и плащи из папок** — все `.png` из `config/skinsies/skins/` и `config/skinsies/capes/`
- **HD-текстуры** — обычные 64×64 / 64×32 и увеличенные HD-скины и плащи (рендерятся в исходном разрешении)
- **Модель slim / wide** — выбирается при установке скина и сохраняется в конфиге
- **Только команды** — `/skin set`, `/skin list`, `/skin reset`, `/cape set`, `/cape list`, `/cape reset`
- **Автодополнение** — имена файлов и `slim` / `wide` подсказываются по Tab
- **Сохранение выбора** — скин и плащ автоматически применяются при входе в мир
- **Русский и английский языки** сообщений команд
- **Клиентский мод** — скин и плащ видит только сам игрок

## Установка

1. Установите **Fabric Loader** (0.20.1 или новее) для Minecraft **1.21.1**.
2. Установите **Fabric API** (0.116.x для 1.21.1).
3. Положите `skinsies-1.1.0.jar` в папку `mods`.
4. Запустите игру — папки `config/skinsies/skins` и `config/skinsies/capes` создадутся автоматически.

## Как пользоваться

1. Закиньте PNG-скины в `config/skinsies/skins`, плащи — в `config/skinsies/capes`.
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

## Важно

- Мод **клиентский**: твои скин и плащ видишь только ты, другие игроки — нет.
- Нужны **Fabric API** и **Java 21+**.
- Выбор скина, модели и плаща хранится в `config/skinsies/config.json`.

## English

Skinsies is a client-side Fabric mod for Minecraft 1.21.1. Put your skin PNGs into `config/skinsies/skins` and capes into `config/skinsies/capes`, then use `/skin set <file> [slim|wide]`, `/skin list`, `/skin reset`, `/cape set <file>`, `/cape list`, `/cape reset`. File names are completed with Tab. Skins and capes are visible only to you. Requires Fabric API and Java 21+.
