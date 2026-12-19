---
title: FinalEconomy - Installation
nav: Installation
summary: Put three jars on the server, restart, and the money is ready.
keywords: [install, download, requirements, vault, vaultunlocked, evernifecore, dependency, jar, update, upgrade, 1.0.9, import balances, essentials, placeholderapi]
related: [commands, config, hytale, troubleshooting]
icon: download
---
## Install

1. Put [Vault](https://www.spigotmc.org/resources/vault.34315/) in `plugins/`.
2. Put [EverNifeCore 3](https://github.com/EverNife/EverNifeCore/releases/tag/v3.0.1-alpha.72) in `plugins/`.
3. Put `FinalEconomy-2.0.2-Minecraft.jar` in `plugins/`. It is on the [releases page](https://github.com/EverNife/FinalEconomy/releases).
4. Restart the server and run `/money`{copy}. It answers with your balance.

It runs on Bukkit, Spigot and the servers made from them, such as Paper. It runs on Minecraft 1.7.10 up to the latest version. For Hytale, see [Hytale](wiki:hytale).

> [!WARNING]
> EverNifeCore 2 does not work with this version. Use one that starts with 3.

## Optional plugins

| Plugin | What it adds |
|---|---|
| PlaceholderAPI | The [placeholders](wiki:config#placeholders) |
| VaultUnlocked | The same money for the plugins that use VaultUnlocked |

## Update from 1.0.9

Version 2 needs EverNifeCore 3, so every plugin that uses EverNifeCore changes together.

1. Stop the server and make a backup of the `plugins/` folder.
2. Delete `FinalEconomy-1.0.9.jar` and the jar of EverNifeCore 2 from `plugins/`.
3. Delete the folder `plugins/FinalEconomy/localization/`. The old files keep the messages of 1.0.9.
4. Put the two new jars in `plugins/` and start the server.

The balances of 1.0.9 are imported once, on the first start. The console says `Imported ... balance(s) from the 2.x files.` Your `config.yml` stays.

How EverNifeCore imports the old files is in [Update from 2.x](wiki:evernifecore/upgrading).

## Before the first start of version 2

- **Keep the folder `plugins/EverNifeCore/PlayerData/`.** The old balances are read from there.
- **Do not give the old balances back by hand.** The import adds them to what the player already has.
- Installed FinalEconomy only on a later start? Its balances are imported on that start.

### What changed in version 2
After the update:

- If you used Portuguese, run `/eclocale set FinalEconomy PT_BR`{copy} again.
- Had your own messages file? Copy your texts to the new one. Write `${amount}`, not `%amount%`.
- `/baltop all` now needs `evernifecore.pageviewer.all`{copy}.
- `allowAsyncEconomyChanges` is no longer read. You can delete it from `config.yml`.

## If you already use another economy

FinalEconomy becomes the economy that the other plugins see through Vault. It does not copy the balances of another plugin: **everybody starts with 0**.

To bring the old values, run `/eco set <Player> <Amount>` for each player. You can keep EssentialsX for the rest: only its money commands are replaced.

## Where the data is

| File | What it is |
|---|---|
| `plugins/FinalEconomy/config.yml` | The [settings](wiki:config) |
| `plugins/FinalEconomy/localization/` | The [messages](wiki:config#language-and-messages) |

The balances are kept by EverNifeCore, in the [storage](wiki:evernifecore/storage) chosen in its `storage.yml`. With files, it is `plugins/EverNifeCore/StorageData/`. **Back up this folder.**
