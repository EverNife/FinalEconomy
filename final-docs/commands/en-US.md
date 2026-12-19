---
title: FinalEconomy - Commands and permissions
nav: Commands and permissions
summary: Every command, its permission and an example to copy.
keywords: [command list, permission node, finaleconomy.command, /money, /bal, /baltop, /pay, /eco give, /eco take, /eco set, /eco debug, give money, remove money]
related: [config, installation]
icon: terminal
---
- `<required>` and `[optional]`. The player may be offline, but must have joined the server once.
- The smallest amount is `0.01`. Write the cents with a dot: `10.50`.
- Players linked in EverNifeCore share one balance.

| Command | What it does | Permission |
|---|---|---|
| [/balance](#balance) | Shows your balance | `finaleconomy.command.balance`{copy} |
| [/balance `[Player]`](#balance) | Shows the balance of another player | `finaleconomy.command.balance.other`{copy} |
| [/pay](#pay) | Pays another player | `finaleconomy.command.pay`{copy} |
| [/balancetop](#balancetop) | Shows the richest players | `finaleconomy.command.balancetop`{copy} |
| [/balancetop all](#balancetop) | Shows the whole list at once | `evernifecore.pageviewer.all`{copy} |
| [/finaleconomy](#finaleconomy) | Gives, takes and sets money | `finaleconomy.command.eco`{copy} |
| [/finaleconomy reload](#finaleconomy-reload) | Reads the settings again | `finaleconomy.command.reload`{copy} |
| [/finaleconomy debug](#finaleconomy-debug) | Shows the network mode | `finaleconomy.command.debug`{copy} |

Give the players `balance`, `pay` and `balancetop`. The other permissions are for the staff.

## /balance

Shows how much money you have, or how much another player has. Aliases: `/money`, `/bal`, `/febalance`.

```
/money Steve
```

**Usage:** `/balance [Player]`

To see another player you need both balance permissions. The console always writes the name.

## /pay

Sends money from your balance to another player. Aliases: `/pagar`, `/fepay`.

```
/pay Steve 150.50
```

**Usage:** `/pay <Player> <Amount>`

If you do not have enough, nothing is sent. The other player gets a message only if online. You cannot pay a player who shares your balance, like one linked to you. Only players use this command: for the console, use `/eco give`.

## /balancetop

Shows the ranking of the richest players, 10 on each page. Aliases: `/baltop`, `/moneytop`, `/febalancetop`.

```
/baltop 2
```

**Usage:** `/balancetop [page|all]`

Click the arrows at the bottom to change the page. `all` shows every page in one message, and needs `evernifecore.pageviewer.all`. How many pages there are is in [the settings of the ranking](wiki:config#the-ranking).

## /finaleconomy

Gives, takes or sets the money of a player. Aliases: `/eco`, `/economy`, `/feeco`.

```
/eco give Steve 1000
```

**Usage:** `/finaleconomy <give|take|set|reload|debug>`

| Sub-command | What it does |
|---|---|
| `give <Player> <Amount>` | Adds to the balance. Also `add` |
| `take <Player> <Amount>` | Removes from the balance. Also `remove` |
| `set <Player> <Amount>` | Changes the balance to this value. It can be `0`, never less |

`take` removes nothing when the player has less than the amount. The player is not warned, unless you [turn on the warnings](wiki:config#warn-the-player).

`/eco` alone lists the sub-commands you can use.

## /finaleconomy reload

Reads `config.yml` and the messages again, without a restart.

```
/eco reload
```

It needs two permissions: `finaleconomy.command.eco` and `finaleconomy.command.reload`.

## /finaleconomy debug

Shows how the money behaves on a network of servers: the [network mode](wiki:config#servers-that-share-the-balances) in use and its counters.

```
/eco debug network
```

**Usage:** `/finaleconomy debug network`

It needs two permissions: `finaleconomy.command.eco` and `finaleconomy.command.debug`. The answer is in English.
