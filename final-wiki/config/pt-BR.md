---
title: FinalEconomy - config.yml e placeholders
nav: Config e placeholders
summary: Todas as opções com o padrão de cada uma, os placeholders, e como mudar as mensagens.
keywords: [config.yml, opções, configuração, placeholder, placeholderapi, papi, "%finaleconomy_money%", holograma, scoreboard, formato do número, locale, rede, bungeecord, redis, idioma, traduzir, mensagens, arrecadação, taxas, impostos, retenção]
related: [commands, troubleshooting]
icon: gear
---
O arquivo é `plugins/FinalEconomy/config.yml`. Depois de mudar, rode `/eco reload`{copy}.

## Como os números são escritos

Escolha entre `1,000.5` e `1.000,5`.

```yaml
Settings:
  Money:
    locale: pt-BR
```

| Valor | 1000.5 vira |
|---|---|
| `en-US` | `1,000.5` |
| `pt-BR` | `1.000,5` |

O padrão é `en-US`. `pt_BR`, com sublinhado, também funciona. Um valor que o plugin não conhece escreve como em inglês, e o console diz `No Locale found for [...], using 'en-US' instead!`

## O ranking

Escolha o que o `/baltop` mostra.

```yaml
Settings:
  Baltop:
    includeTotalUsersCount: true
    includeDayOfToday: true
    maxPages: -1
```

| Opção | Padrão | O que faz |
|---|---|---|
| `includeTotalUsersCount` | `true` | Mostra quantos jogadores existem no total |
| `includeDayOfToday` | `true` | Mostra a data de hoje |
| `maxPages` | `-1` | Quantas páginas de 10 o ranking guarda. `-1` é sem limite |

## Avisar o jogador

Escolha se o jogador recebe uma mensagem quando a equipe muda o saldo dele.

```yaml
Settings:
  Notification:
    notifyOnEcoGive: true
    notifyOnEcoTake: false
    notifyOnEcoSet: false
```

| Opção | Padrão | Avisa depois de |
|---|---|---|
| `notifyOnEcoGive` | `false` | `/eco give` |
| `notifyOnEcoTake` | `false` | `/eco take` |
| `notifyOnEcoSet` | `false` | `/eco set` |

Só jogadores online recebem a mensagem.

## Placeholders

Mostre o dinheiro e os mais ricos num holograma, scoreboard ou menu. Você precisa do PlaceholderAPI.

| Placeholder | O que mostra |
|---|---|
| `%finaleconomy_money%`{copy} | O saldo do jogador |
| `%finaleconomy_top_position%`{copy} | O lugar do jogador no ranking |
| `%finaleconomy_magnata_name%`{copy} | O nome do jogador mais rico |
| `%finaleconomy_magnata_money%`{copy} | O dinheiro do jogador mais rico |
| `%finaleconomy_top_3_name%`{copy} | O nome do jogador em 3º lugar |
| `%finaleconomy_top_3_money%`{copy} | O dinheiro do jogador em 3º lugar |

Troque o `3` por qualquer lugar. O ranking também é `finaleconomy:baltop` nos [placeholders de ranking do EverNifeCore](wiki:evernifecore/placeholders#rankings).

### De quanto em quanto tempo o ranking é lido
O `/baltop` e os placeholders leem o ranking de novo no máximo a cada 5 segundos:

```yaml
Settings:
  Placeholders:
    topTimeCache: 5
```

Use um número maior se você tem muitos jogadores. Um valor menor que `1` conta como `1`.

## Servidores que dividem os saldos

Isto é para uma rede cujos servidores guardam os saldos no mesmo banco de dados: MariaDB, PostgreSQL ou Mongo. Impede que dois servidores gastem o mesmo dinheiro ao mesmo tempo.

```yaml
Settings:
  Network:
    mode: auto
    attentionSeconds: 10
    spendBatchSeconds: 1
```

| Opção | Padrão | O que faz |
|---|---|---|
| `mode` | `auto` | `auto` liga só quando o Redis, ou o aviso nativo do banco de dados, conta aos servidores cada mudança. `on` e `off` forçam |
| `attentionSeconds` | `10` | Por quanto tempo um saldo que outro servidor mudou é lido de novo antes de um pagamento |
| `spendBatchSeconds` | `1` | O primeiro pagamento é salvo na hora. Os que vêm logo depois são salvos juntos, depois deste tempo |

Com arquivos, H2 ou memória, nada muda: cada servidor fica sozinho. Como dividir o banco de dados está em [Rede de servidores](wiki:evernifecore/network). Para ver o modo em uso, rode `/eco debug network`{copy}.

## Dinheiro que o servidor arrecadou

Guarde um registro das taxas e impostos que outros plugins cobram, por dia. O imposto do `/sell` do BetterSellHand e a taxa de uma venda no FinalAuction são dois deles. O dinheiro não vai para ninguém: o registro só o conta.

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

| Opção | Padrão | O que faz |
|---|---|---|
| `record` | `true` | `false` desliga o registro. As taxas continuam sendo cobradas, e ninguém as conta |
| `flush-interval` | `1m` | De quanto em quanto tempo os totais são salvos. Se o servidor cair, perde-se no máximo isso |
| `retention-days` | `365` | Quantos dias ficam guardados, contando hoje. `0` guarda para sempre |
| `storage` | a pasta `ServerIncome` do plugin | Onde os totais são salvos |

Cada linha salva é uma origem, uma moeda e um dia. Troque o bloco `storage` por um banco de dados como em [Armazenamento](wiki:evernifecore/storage). Servidores que dividem um banco somam os totais. Para ler o registro, rode [/eco income](wiki:commands#eco-income).

## Idioma e mensagens

Mude o plugin para português com um comando do EverNifeCore:

```
/eclocale set FinalEconomy PT_BR
```

A permissão é `evernifecore.command.fclocale`{copy}. `EN_US` volta para o inglês.

### Escrever as suas mensagens
Para escrever as suas mensagens, escolha um nome novo:

```
/eclocale set FinalEconomy MINE
```

Isso cria `plugins/FinalEconomy/localization/lang_MINE.yml`, em inglês. Edite esse arquivo e rode `/eco reload`{copy}. Não edite `lang_EN_US.yml` nem `lang_PT_BR.yml`: o plugin os escreve de volta.

As partes que mudam são escritas como `${amount}`, `${balance}` ou `${player}`. Mantenha-as no seu texto.
