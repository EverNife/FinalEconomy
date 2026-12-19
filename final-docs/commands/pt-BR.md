---
title: FinalEconomy - Comandos e permissões
nav: Comandos e permissões
summary: Todos os comandos, a permissão de cada um e um exemplo para copiar.
keywords: [lista de comandos, permissão, finaleconomy.command, /money, /bal, /baltop, /pay, /pagar, /eco give, /eco take, /eco set, /eco debug, dar dinheiro, tirar dinheiro]
related: [config, installation]
icon: terminal
---
- `<obrigatório>` e `[opcional]`. O jogador pode estar offline, mas precisa ter entrado no servidor uma vez.
- O menor valor é `0.01`. Escreva os centavos com ponto: `10.50`.
- Jogadores vinculados no EverNifeCore dividem um saldo.

| Comando | O que faz | Permissão |
|---|---|---|
| [/balance](#balance) | Mostra o seu saldo | `finaleconomy.command.balance`{copy} |
| [/balance `[Player]`](#balance) | Mostra o saldo de outro jogador | `finaleconomy.command.balance.other`{copy} |
| [/pay](#pay) | Paga outro jogador | `finaleconomy.command.pay`{copy} |
| [/balancetop](#balancetop) | Mostra os jogadores mais ricos | `finaleconomy.command.balancetop`{copy} |
| [/balancetop all](#balancetop) | Mostra a lista inteira de uma vez | `evernifecore.pageviewer.all`{copy} |
| [/finaleconomy](#finaleconomy) | Dá, tira e define dinheiro | `finaleconomy.command.eco`{copy} |
| [/finaleconomy reload](#finaleconomy-reload) | Lê as opções de novo | `finaleconomy.command.reload`{copy} |
| [/finaleconomy debug](#finaleconomy-debug) | Mostra o modo de rede | `finaleconomy.command.debug`{copy} |

Dê aos jogadores `balance`, `pay` e `balancetop`. As outras permissões são para a equipe.

## /balance

Mostra quanto dinheiro você tem, ou quanto outro jogador tem. Atalhos: `/money`, `/bal`, `/febalance`.

```
/money Steve
```

**Uso:** `/balance [Player]`

Para ver outro jogador você precisa das duas permissões de saldo. O console sempre escreve o nome.

## /pay

Envia dinheiro do seu saldo para outro jogador. Atalhos: `/pagar`, `/fepay`.

```
/pay Steve 150.50
```

**Uso:** `/pay <Player> <Amount>`

Se você não tem o suficiente, nada é enviado. O outro jogador só recebe uma mensagem se estiver online. Você não pode pagar um jogador que divide o seu saldo, como um vinculado a você. Só jogadores usam este comando: pelo console, use `/eco give`.

## /balancetop

Mostra o ranking dos jogadores mais ricos, 10 em cada página. Atalhos: `/baltop`, `/moneytop`, `/febalancetop`.

```
/baltop 2
```

**Uso:** `/balancetop [page|all]`

Clique nas setas no fim para trocar de página. `all` mostra todas as páginas numa mensagem, e precisa de `evernifecore.pageviewer.all`. Quantas páginas existem está nas [opções do ranking](wiki:config#o-ranking).

## /finaleconomy

Dá, tira ou define o dinheiro de um jogador. Atalhos: `/eco`, `/economy`, `/feeco`.

```
/eco give Steve 1000
```

**Uso:** `/finaleconomy <give|take|set|reload|debug>`

| Subcomando | O que faz |
|---|---|
| `give <Player> <Amount>` | Soma ao saldo. Também `add` |
| `take <Player> <Amount>` | Tira do saldo. Também `remove` |
| `set <Player> <Amount>` | Muda o saldo para este valor. Pode ser `0`, nunca menos |

`take` não tira nada quando o jogador tem menos que o valor. O jogador não é avisado, a não ser que você [ligue os avisos](wiki:config#avisar-o-jogador).

O `/eco` sozinho lista os subcomandos que você pode usar.

## /finaleconomy reload

Lê o `config.yml` e as mensagens de novo, sem reiniciar.

```
/eco reload
```

Ele precisa de duas permissões: `finaleconomy.command.eco` e `finaleconomy.command.reload`.

## /finaleconomy debug

Mostra como o dinheiro se comporta numa rede de servidores: o [modo de rede](wiki:config#servidores-que-dividem-os-saldos) em uso e os contadores dele.

```
/eco debug network
```

**Uso:** `/finaleconomy debug network`

Ele precisa de duas permissões: `finaleconomy.command.eco` e `finaleconomy.command.debug`. A resposta é em inglês.
