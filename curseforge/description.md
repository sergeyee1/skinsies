# Skinsies

**Свои скины и плащи в аккуратном терминальном меню для Fabric 1.21.11.**

Skinsies добавляет клиентское меню (клавиша **F7**), в котором можно быстро выбирать скины и плащи из своих папок, крутить 3D-превью и применять выбранное одной кнопкой. Интерфейс — плоский тёмный терминал с оранжевыми акцентами в духе Claude Code: без CRT-эффектов, без долгой загрузки, тот же знакомый шрифт Minecraft.

> **English:** Skinsies is a client-side Fabric mod for Minecraft 1.21.11 that lets you browse, preview and apply custom skins and capes from your config folders. Press **F7** to open a clean terminal-style menu with an orange accent (theme is switchable), 3D preview, favorites, search and slim/wide model toggle. Custom skins and capes are visible only to you.

## Возможности

- **Меню скинов и плащей (F7)** — все `.png` из `config/skinsies/skins/` и `config/skinsies/capes/` подхватываются автоматически
- **3D-вьюпорт** — вращение модели мышью, зум колёсиком, кнопка сброса камеры
- **HD-текстуры** — поддержка текстур больше 64×64, бейдж HD/SD
- **Темы оформления** — `orange` (по умолчанию), `amber`, `green`, `mono`. Переключаются кнопкой `theme:...` в шапке меню и запоминаются
- **Избранное** — звёздочка у выбранного файла и отдельная вкладка
- **Поиск** — мгновенная фильтрация списка по имени файла (клавиша `/`)
- **Модель slim / wide** — переключается бейджем в меню и сохраняется
- **Горячие клавиши** — `F7` открыть меню, стрелки — навигация, `Enter` — применить, `Tab` — переключить вкладку, `Esc` — закрыть
- **Команды** — `/skin set <файл> [slim|wide]`, `/skin reset`, `/cape set <файл>`, `/cape reset`
- **Русский и английский языки** интерфейса

## Установка

1. Установите **Fabric Loader** (0.20.1 или новее) для Minecraft **1.21.11**.
2. Установите **Fabric API**.
3. Положите `skinsies-1.0.0.jar` в папку `mods`.
4. Запустите игру — папки `config/skinsies/skins` и `config/skinsies/capes` создадутся автоматически.

## Как пользоваться

1. Нажмите **F7** в игре.
2. Закиньте свои PNG-скины в `config/skinsies/skins`, плащи — в `config/skinsies/capes`.
3. В меню нажмите **Обновить** (кнопка в сайдбаре), выберите файл и нажмите **Применить**.
4. Хотите другой цвет — нажмите на кнопку `theme:orange` в правом верхнем углу меню.

## Важно

- Мод **клиентский**: твои скин и плащ видишь только ты, другие игроки — нет.
- Нужны **Fabric API** и **Java 21+**.
- Конфиг и избранное хранятся в `config/skinsies/config.json`.

## English

Skinsies is a client-side Fabric mod for Minecraft 1.21.11. Put your skin PNGs into `config/skinsies/skins` and capes into `config/skinsies/capes`, press **F7**, pick a file, rotate the 3D preview and hit **Apply**. Switch the accent theme with the `theme:...` button in the header (orange / amber / green / mono). Skins and capes are visible only to you. Requires Fabric API and Java 21+.
