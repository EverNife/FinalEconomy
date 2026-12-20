---
title: FinalEconomy - config.yml and placeholders
nav: Config and placeholders
summary: Every setting with its default, the placeholders, and how to change the messages.
keywords: [config.yml, settings, placeholder, placeholderapi, papi, "%finaleconomy_money%", hologram, scoreboard, number format, locale, network, bungeecord, redis, language, translate, messages, server income, fees, taxes, retention]
related: [commands, troubleshooting]
icon: gear
---
The file is `plugins/FinalEconomy/config.yml`. After you change it, run `/eco reload`{copy}.

## How numbers are written

Choose between `1,000.5` and `1.000,5`.

```yaml
Settings:
  Money:
    locale: pt-BR
```

| Value | 1000.5 becomes |
|---|---|
| `en-US` | `1,000.5` |
| `pt-BR` | `1.000,5` |

The default is `en-US`. `pt_BR`, with an underscore, also works. A value the plugin does not know writes as in English, and the console says `No Locale found for [...], using 'en-US' instead!`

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
| `maxPages` | `-1` | How many pages of 10 the ranking keeps. `-1` is no limit |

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

Change the `3` to any place. The ranking is also `finaleconomy:baltop` in the [ranking placeholders of EverNifeCore](wiki:evernifecore/placeholders#rankings).

### How often the ranking is read
`/baltop` and the placeholders read the ranking again at most every 5 seconds:

```yaml
Settings:
  Placeholders:
    topTimeCache: 5
```

Use a bigger number if you have many players. A value below `1` counts as `1`.

## Servers that share the balances

This is for a network whose servers keep the balances in the same database: MariaDB, PostgreSQL or Mongo. It keeps two servers from spending the same money at once.

```yaml
Settings:
  Network:
    mode: auto
    attentionSeconds: 10
    spendBatchSeconds: 1
```

| Setting | Default | What it does |
|---|---|---|
| `mode` | `auto` | `auto` turns it on only when Redis, or the native feed of the database, tells the servers about each change. `on` and `off` force it |
| `attentionSeconds` | `10` | For how long a balance that another server changed is read again before a payment |
| `spendBatchSeconds` | `1` | The first payment is saved at once. The ones right after are saved together, after this time |

With files, H2 or memory, nothing changes: each server is on its own. How to share the database is in [Server network](wiki:evernifecore/network). To see the mode in use, run `/eco debug network`{copy}.

## Money the server collected

Keep a record of the fees and taxes other plugins charge, per day. A tax of the `/sell` of BetterSellHand and the fee of a sale in FinalAuction are two of them. The money is not paid to anyone: the record only counts it.

```yaml
Settings:
  ServerIncome:
    record: true
    flush-interval: 1m
    retention-days: 365
    storage:
      groupedfile:
        path: plugins/FinalEconomy/ServerIncome
        format: json
```

| Setting | Default | What it does |
|---|---|---|
| `record` | `true` | `false` turns the record off. The fees are still charged, and nothing counts them |
| `flush-interval` | `1m` | How often the totals are saved. If the server crashes, at most this much is lost |
| `retention-days` | `365` | How many days are kept, today included. `0` keeps them forever |
| `storage` | the `ServerIncome` folder of the plugin | Where the totals are saved |

Each line saved is one origin, one currency and one day. Swap the `storage` block for a database as in [Storage](wiki:evernifecore/storage). Servers that share one database add up their totals. To read the record, run [/eco income](wiki:commands#eco-income).

## Language and messages

Change the plugin to Portuguese with a command of EverNifeCore:

```
/eclocale set FinalEconomy PT_BR
```

The permission is `evernifecore.command.fclocale`{copy}. `EN_US` goes back to English.

### Write your own messages
To write your own messages, choose a new name:

```
/eclocale set FinalEconomy MINE
```

This creates `plugins/FinalEconomy/localization/lang_MINE.yml`, in English. Edit this file and run `/eco reload`{copy}. Do not edit `lang_EN_US.yml` or `lang_PT_BR.yml`: the plugin writes them back.

The parts that change are written as `${amount}`, `${balance}` or `${player}`. Keep them in your text.
