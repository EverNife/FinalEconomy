---
title: FinalEconomy - Hytale
nav: Hytale
summary: Install FinalEconomy on a Hytale server and see what is different there.
keywords: [hytale, mods folder, EverNife_FinalEconomy, VaultUnlocked, placeholderapi]
related: [installation, commands, config]
icon: cube
---
## Install on Hytale

1. Put the Hytale jar of [EverNifeCore 3](https://github.com/EverNife/EverNifeCore/releases/tag/v3.0.1-alpha.72), `EverNifeCore-3.0.1-alpha.72-Hytale.jar`, in `mods/`.
2. Put `FinalEconomy-2.0.2-Hytale.jar` in `mods/`. It is on the [releases page](https://github.com/EverNife/FinalEconomy/releases).
3. Start the server and run `/money`{copy}.

The commands, the permissions and `config.yml` are the same as on Minecraft.

## Optional plugins

| Plugin | What it adds |
|---|---|
| VaultUnlocked | The same money for the other plugins that charge or pay |
| PlaceholderAPI for Hytale | The [placeholders](wiki:config#placeholders) |

Without VaultUnlocked, only plugins made on EverNifeCore see the money. The console says `VaultUnlocked was not found - only EverNifeCore plugins can reach this economy.`

## Where the files are

The folder of the plugin is `mods/EverNife_FinalEconomy/`, with `config.yml` and `localization/`. Where this wiki says `plugins/FinalEconomy/`, use that folder.

The balances are kept by EverNifeCore. See where in [EverNifeCore on Hytale](wiki:evernifecore/hytale#where-the-files-are).

## The same person in both games

A Minecraft player and a Hytale player have two balances. Link them in EverNifeCore and they share one, with the money of both. See [Linked accounts](wiki:evernifecore/accounts).
