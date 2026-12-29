# Yosip Client 1.1.0

Utility / PvP клиент для Minecraft 1.21.4 (Fabric, Java 21).

Используйте в одиночной игре и на серверах, где читы разрешены (например, свой сервер или анархия).
На других серверах за это банят.

## Установка
1. Установить Java 21 (официальный лаунчер ставит её сам).
2. Установить Fabric Loader 0.16+ для 1.21.4: https://fabricmc.net/use/installer/
3. Скачать Fabric API для 1.21.4: https://modrinth.com/mod/fabric-api
4. Положить `fabric-api-*.jar` и `yosip-client-1.1.0.jar` в папку `.minecraft/mods`.
5. Запустить профиль `fabric-loader-1.21.4`. В мире нажать **Right Shift**.

## Управление
- ЛКМ по модулю: настройки справа. ПКМ или переключатель: включить и выключить.
- СКМ по модулю или кнопка «Клавиша»: назначить бинд (Esc / Delete убирает).
- Выбор Mode: ЛКМ вперёд, ПКМ назад.
- **HUD editor**: ЛКМ перетаскивает, ПКМ скрывает, R сбрасывает.
- **Configs**: профили в `.minecraft/config/yosip/profiles/*.json`.

## Главное меню и аккаунты
Клиент заменяет стандартное главное меню (отключается: ClientSettings → Custom main menu).
Кнопка **Аккаунты**: добавить ник, переключиться, удалить, вернуться к аккаунту лаунчера.
Это офлайн-ники: они работают в одиночной игре и на серверах без проверки лицензии.
Хранятся только имена в `config/yosip/accounts.json`.

## Замечания
- DiscordRPC: создайте приложение на https://discord.com/developers/applications
  и вставьте его Application ID в настройки модуля.
- Обхода античитов нет: Speed, Spider, Reach, Timer и т.п. серверный античит заметит или отменит.

## Сборка
`gradle build` (Gradle 8.12, JDK 21). JAR появится в `build/libs/`.

Шрифт Inter распространяется по SIL Open Font License (см. `assets/yosip/font/LICENSE.txt`).
