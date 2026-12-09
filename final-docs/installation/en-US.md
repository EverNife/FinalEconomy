---
title: FinalEconomy - Installation
nav: Installation
summary: Put three jars on the server, restart, and the money is ready.
keywords: [install, download, requirements, vault, evernifecore, dependency, jar, java, essentials, placeholderapi]
related: [commands, config, troubleshooting]
---
## Install

1. Put [Vault](https://www.spigotmc.org/resources/vault.34315/) in `plugins/`.
2. Put [EverNifeCore 2.0.4](https://github.com/EverNife/EverNifeCore/releases/tag/v2.0.4.4) in `plugins/`.
3. Put `FinalEconomy-1.0.9.jar` in `plugins/`.
4. Restart the server and run `/money`{copy}. It answers with your balance.

It runs on Bukkit, Spigot and the servers made from them, such as Paper, with Java 8 or newer.

> [!WARNING]
> EverNifeCore 3 does not work with this version. Use one that starts with 2.0.4.

## Optional plugin

With PlaceholderAPI on the server, FinalEconomy creates its [placeholders](wiki:config#placeholders) by itself.

## If you already use another economy

FinalEconomy becomes the economy that the other plugins see through Vault. It does not copy the balances of the old plugin: **everybody starts with 0**.

To bring the old values, run `/eco set <Player> <Amount>` for each player. You can keep EssentialsX for the rest: only its money commands are replaced.

## Where the data is

| File | What it is |
|---|---|
| `plugins/FinalEconomy/config.yml` | The [settings](wiki:config) |
| `plugins/FinalEconomy/localization/` | The [messages](wiki:config#language-and-messages) |
| `plugins/EverNifeCore/PlayerData/` | The balance of each player. **Back up this folder** |
