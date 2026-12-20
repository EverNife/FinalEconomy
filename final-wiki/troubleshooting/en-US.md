---
title: FinalEconomy - Troubleshooting
nav: Troubleshooting
summary: Find what you see happening, and how to fix it.
keywords: [error, not working, does not load, dependency, balance is zero, import, wrong format, negative balance, debt, essentials, faq]
related: [installation, commands, config]
icon: help
---
## The plugin does not load

EverNifeCore or Vault is missing, or EverNifeCore is version 2. This version needs [EverNifeCore 3](https://github.com/EverNife/EverNifeCore/releases/tag/v3.0.1-alpha.72) and Vault. On Hytale, Vault is not needed: see [Hytale](wiki:hytale).

## Everybody has 0 of money after the update from 1.0.9

The old balances were not imported. Check that:

- `plugins/EverNifeCore/PlayerData/` still had the old files on the first start.
- The console showed `Imported ... balance(s) from the 2.x files.`
- The console did not show `Could not import the 2.x balances`. If it did, fix the cause and restart: the import tries again.

See [Update from 1.0.9](wiki:installation#update-from-1-0-9).

## Everybody has 0 of money with a new economy

FinalEconomy does not copy the balances of another plugin. See [how to bring them](wiki:installation#if-you-already-use-another-economy).

## "The player [...] does not exist or never joined this server!"

The name is wrong, or that player never joined the server. Check the name and try again.

## "[...] shares your wallet - a payment would not move any money."

The two players are linked in EverNifeCore and have one balance. A payment between them changes nothing, so it is refused.

## A balance is negative

Two servers of a network spent the same money at once. The console says `audited debt on account`. That player cannot spend until the balance is back to zero or more. To avoid it, see [Servers that share the balances](wiki:config#servers-that-share-the-balances).

## The numbers are still written as 1,000.5

Run `/eco reload`{copy} after the change. The value goes in `Settings.Money.locale`: see [How numbers are written](wiki:config#how-numbers-are-written).

## "You do not have the permission [...] to do that."

Give the player the permission between the brackets. The list is in [Commands and permissions](wiki:commands).

## The placeholder shows its own text

PlaceholderAPI is missing, or it was installed while the server was running. Put it in `plugins/` and restart.

## The placeholder shows "[Cannot get Top-...]"

Your server has fewer players than the place you asked for. It goes away when more players join.

## My changes to the messages disappeared

You edited `lang_EN_US.yml` or `lang_PT_BR.yml`. The plugin writes these two back. Create [your own file](wiki:config#language-and-messages).
