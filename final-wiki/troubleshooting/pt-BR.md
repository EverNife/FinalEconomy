---
title: FinalEconomy - Solução de problemas
nav: Solução de problemas
summary: Ache o que está acontecendo, e como resolver.
keywords: [erro, não funciona, não carrega, dependência, saldo zerado, importação, formato errado, saldo negativo, dívida, essentials, perguntas]
related: [installation, commands, config]
icon: help
---
## O plugin não carrega

Falta o EverNifeCore ou o Vault, ou o EverNifeCore é a versão 2. Esta versão precisa do [EverNifeCore 3](https://github.com/EverNife/EverNifeCore/releases/tag/v3.0.1-alpha.72) e do Vault. No Hytale, o Vault não é preciso: veja [Hytale](wiki:hytale).

## Todo mundo está com 0 de dinheiro depois de atualizar da 1.0.9

Os saldos antigos não foram importados. Confira se:

- `plugins/EverNifeCore/PlayerData/` ainda tinha os arquivos antigos na primeira inicialização.
- O console mostrou `Imported ... balance(s) from the 2.x files.`
- O console não mostrou `Could not import the 2.x balances`. Se mostrou, resolva a causa e reinicie: a importação tenta de novo.

Veja [Atualizar da 1.0.9](wiki:installation#atualizar-da-1-0-9).

## Todo mundo está com 0 de dinheiro com uma economia nova

O FinalEconomy não copia os saldos de outro plugin. Veja [como trazê-los](wiki:installation#se-voce-ja-usa-outra-economia).

## "O Jogador [...] não existe ou nunca entrou nesse servidor!"

O nome está errado, ou esse jogador nunca entrou no servidor. Confira o nome e tente de novo.

## "[...] usa a mesma carteira que você - o pagamento não moveria dinheiro nenhum."

Os dois jogadores estão vinculados no EverNifeCore e têm um saldo só. Um pagamento entre eles não muda nada, então é recusado.

## Um saldo está negativo

Dois servidores de uma rede gastaram o mesmo dinheiro ao mesmo tempo. O console diz `audited debt on account`. Esse jogador não pode gastar até o saldo voltar a zero ou mais. Para evitar, veja [Servidores que dividem os saldos](wiki:config#servidores-que-dividem-os-saldos).

## Os números continuam escritos como 1,000.5

Rode `/eco reload`{copy} depois da mudança. O valor vai em `Settings.Money.locale`: veja [Como os números são escritos](wiki:config#como-os-numeros-sao-escritos).

## "Você não tem a permissão [...] para fazer isto."

Dê ao jogador a permissão que está entre os colchetes. A lista está em [Comandos e permissões](wiki:commands).

## O placeholder mostra o próprio texto

Falta o PlaceholderAPI, ou ele foi instalado com o servidor ligado. Coloque-o em `plugins/` e reinicie.

## O placeholder mostra "[Cannot get Top-...]"

O seu servidor tem menos jogadores que o lugar que você pediu. Some quando mais jogadores entrarem.

## As minhas mudanças nas mensagens sumiram

Você editou o `lang_EN_US.yml` ou o `lang_PT_BR.yml`. O plugin escreve esses dois de volta. Crie [o seu próprio arquivo](wiki:config#idioma-e-mensagens).
