---
title: FinalEconomy - config.yml e placeholders
nav: Config e placeholders
summary: Todas as opções com o padrão de cada uma, os placeholders, e como mudar as mensagens.
keywords: [config.yml, opções, configuração, placeholder, placeholderapi, papi, "%finaleconomy_money%", holograma, scoreboard, formato do número, moneyFormatLocale, idioma, traduzir, mensagens]
related: [commands, troubleshooting]
---
O arquivo é `plugins/FinalEconomy/config.yml`. Depois de mudar, rode `/eco reload`{copy}.

## Como os números são escritos

Escolha entre `1,000.5` e `1.000,5`.

```yaml
Settings:
  moneyFormatLocale: pt-BR
```

| Valor | 1000.5 vira |
|---|---|
| `en-US` | `1,000.5` |
| `pt-BR` | `1.000,5` |

Escreva com **hífen**. Com sublinhado, como em `pt_BR`, o plugin ignora o valor e escreve como em inglês. O arquivo vem com `en_US`, que fica igual a `en-US`.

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
| `maxPages` | `-1` | Quantas páginas existem. `-1` é sem limite |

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

Troque o `3` por qualquer lugar. O ranking é calculado de novo a cada 5 segundos:

```yaml
Settings:
  Placeholders:
    topTimeCache: 5
```

Use um número maior se você tem muitos jogadores. Deixe pelo menos `1`.

## Plugins que mudam dinheiro fora da thread principal

Ligue isto só se o console mostrar um erro sobre `EconomyUpdateEvent` quando outro plugin dá ou tira dinheiro. Existe no Minecraft 1.13 e mais novos.

```yaml
Settings:
  allowAsyncEconomyChanges: false
```

O padrão é `false`. O erro some, mas o conserto certo é no outro plugin: avise o autor dele.

## Idioma e mensagens

Mude o plugin para português com um comando do EverNifeCore:

```
/eclocale set FinalEconomy PT_BR
```

A permissão é `evernifecore.command.fclocale`{copy}. `EN_US` volta para o inglês.

Para escrever as suas mensagens, escolha um nome novo:

```
/eclocale set FinalEconomy MINE
```

Isso cria `plugins/FinalEconomy/localization/lang_MINE.yml`, em inglês. Edite esse arquivo e rode `/eco reload`{copy}. Não edite `lang_EN_US.yml` nem `lang_PT_BR.yml`: o plugin os escreve de volta.
