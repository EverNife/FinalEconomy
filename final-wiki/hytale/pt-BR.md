---
title: FinalEconomy - Hytale
nav: Hytale
summary: Instale o FinalEconomy num servidor de Hytale e veja o que muda lá.
keywords: [hytale, pasta mods, EverNife_FinalEconomy, VaultUnlocked, placeholderapi]
related: [installation, commands, config]
icon: cube
---
## Instalar no Hytale

1. Coloque o jar de Hytale do [EverNifeCore 3](https://github.com/EverNife/EverNifeCore/releases/tag/v3.0.1-alpha.72), `EverNifeCore-3.0.1-alpha.72-Hytale.jar`, em `mods/`.
2. Coloque o `FinalEconomy-2.0.2-Hytale.jar` em `mods/`. Ele está na [página de releases](https://github.com/EverNife/FinalEconomy/releases).
3. Ligue o servidor e rode `/money`{copy}.

Os comandos, as permissões e o `config.yml` são os mesmos do Minecraft.

## Plugins opcionais

| Plugin | O que acrescenta |
|---|---|
| VaultUnlocked | O mesmo dinheiro para os outros plugins que cobram ou pagam |
| PlaceholderAPI para Hytale | Os [placeholders](wiki:config#placeholders) |

Sem o VaultUnlocked, só os plugins feitos sobre o EverNifeCore veem o dinheiro. O console diz `VaultUnlocked was not found - only EverNifeCore plugins can reach this economy.`

## Onde ficam os arquivos

A pasta do plugin é `mods/EverNife_FinalEconomy/`, com o `config.yml` e a `localization/`. Onde esta wiki diz `plugins/FinalEconomy/`, use essa pasta.

Os saldos são guardados pelo EverNifeCore. Veja onde em [EverNifeCore no Hytale](wiki:evernifecore/hytale#onde-ficam-os-arquivos).

## A mesma pessoa nos dois jogos

Um jogador de Minecraft e um de Hytale têm dois saldos. Vincule os dois no EverNifeCore e eles passam a dividir um, com o dinheiro dos dois. Veja [Contas vinculadas](wiki:evernifecore/accounts).
