---
title: FinalEconomy - config.yml and placeholders
nav: Config and placeholders
summary: Every setting with its default, the placeholders, and how to change the messages.
keywords: [config.yml, settings, placeholder, placeholderapi, papi, "%finaleconomy_money%", hologram, scoreboard, number format, moneyFormatLocale, language, translate, messages]
related: [commands, troubleshooting]
---
The file is `plugins/FinalEconomy/config.yml`. After you change it, run `/eco reload`{copy}.

## How numbers are written

Choose between `1,000.5` and `1.000,5`.

```yaml
Settings:
  moneyFormatLocale: pt-BR
```

| Value | 1000.5 becomes |
|---|---|
| `en-US` | `1,000.5` |
| `pt-BR` | `1.000,5` |

Write it with a **hyphen**. With an underscore, as in `pt_BR`, the plugin ignores the value and writes as in English. The file comes with `en_US`, which looks the same as `en-US`.

## The ranking

Choose what `/baltop` shows.

```yaml
Settings:
  Baltop:
    includeTotalUsersCount: true
    includeDayOfToday: true
    maxPages: -1
```

| Setting | Default | What it does |
|---|---|---|
| `includeTotalUsersCount` | `true` | Shows how many players there are in total |
| `includeDayOfToday` | `true` | Shows the date of today |
| `maxPages` | `-1` | How many pages there are. `-1` is no limit |

## Warn the player

Choose if the player gets a message when the staff changes the balance.

```yaml
Settings:
  Notification:
    notifyOnEcoGive: true
    notifyOnEcoTake: false
    notifyOnEcoSet: false
```

| Setting | Default | Warns after |
|---|---|---|
| `notifyOnEcoGive` | `false` | `/eco give` |
| `notifyOnEcoTake` | `false` | `/eco take` |
| `notifyOnEcoSet` | `false` | `/eco set` |

Only online players get the message.

## Placeholders

Show the money and the richest players on a hologram, scoreboard or menu. You need PlaceholderAPI.

| Placeholder | What it shows |
|---|---|
| `%finaleconomy_money%`{copy} | The balance of the player |
| `%finaleconomy_top_position%`{copy} | The place of the player in the ranking |
| `%finaleconomy_magnata_name%`{copy} | The name of the richest player |
| `%finaleconomy_magnata_money%`{copy} | The money of the richest player |
| `%finaleconomy_top_3_name%`{copy} | The name of the player in 3rd place |
| `%finaleconomy_top_3_money%`{copy} | The money of the player in 3rd place |

Change the `3` to any place. The ranking is calculated again every 5 seconds:

```yaml
Settings:
  Placeholders:
    topTimeCache: 5
```

Use a bigger number if you have many players. Keep at least `1`.

## Plugins that change money outside the main thread

Turn this on only if the console shows an error about `EconomyUpdateEvent` when another plugin gives or takes money. It exists on Minecraft 1.13 and newer.

```yaml
Settings:
  allowAsyncEconomyChanges: false
```

The default is `false`. It makes the error go away, but the right fix is in the other plugin: tell its author.

## Language and messages

Change the plugin to Portuguese with a command of EverNifeCore:

```
/eclocale set FinalEconomy PT_BR
```

The permission is `evernifecore.command.fclocale`{copy}. `EN_US` goes back to English.

To write your own messages, choose a new name:

```
/eclocale set FinalEconomy MINE
```

This creates `plugins/FinalEconomy/localization/lang_MINE.yml`, in English. Edit this file and run `/eco reload`{copy}. Do not edit `lang_EN_US.yml` or `lang_PT_BR.yml`: the plugin writes them back.
