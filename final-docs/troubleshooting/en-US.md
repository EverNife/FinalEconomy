---
title: FinalEconomy - Troubleshooting
nav: Troubleshooting
summary: Find what you see happening, and how to fix it.
keywords: [error, not working, does not load, requires the plugin, balance is zero, wrong format, essentials, faq]
related: [installation, commands, config]
---
## "FinalEconomy Requires the plugin 'EverNifeCore' to work!"

EverNifeCore is missing from `plugins/`. Put [version 2.0.4](https://github.com/EverNife/EverNifeCore/releases/tag/v2.0.4.4) there and restart.

## The console shows an error with NoClassDefFoundError

You have EverNifeCore 3. This version of FinalEconomy needs EverNifeCore 2.0.4.

## Everybody has 0 of money

FinalEconomy does not copy the balances of the plugin you used before. See [how to bring them](wiki:installation#if-you-already-use-another-economy).

## /money shows my balance and not the other player's

The name is wrong, or that player never joined the server. `/money` shows your own balance when it does not find the name.

## The numbers are still written as 1,000.5

Write `pt-BR` with a hyphen in `moneyFormatLocale`, not `pt_BR`. See [How numbers are written](wiki:config#how-numbers-are-written).

## "You do not have the permission [...] to do that."

Give the player the permission between the brackets. The list is in [Commands and permissions](wiki:commands).

## The placeholder shows its own text

PlaceholderAPI is missing, or it was installed while the server was running. Put it in `plugins/` and restart.

## The placeholder shows "[Cannot get Top-...]"

Your server has fewer players than the place you asked for. It goes away when more players join.

## My changes to the messages disappeared

You edited `lang_EN_US.yml` or `lang_PT_BR.yml`. The plugin writes these two back. Create [your own file](wiki:config#language-and-messages).
