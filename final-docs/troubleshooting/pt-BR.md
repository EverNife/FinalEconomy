---
title: FinalEconomy - Solução de problemas
nav: Solução de problemas
summary: Ache o que está acontecendo, e como resolver.
keywords: [erro, não funciona, não carrega, requires the plugin, saldo zerado, formato errado, essentials, perguntas]
related: [installation, commands, config]
---
## "FinalEconomy Requires the plugin 'EverNifeCore' to work!"

Falta o EverNifeCore em `plugins/`. Coloque lá a [versão 2.0.4](https://github.com/EverNife/EverNifeCore/releases/tag/v2.0.4.4) e reinicie.

## O console mostra um erro com NoClassDefFoundError

Você está com o EverNifeCore 3. Esta versão do FinalEconomy precisa do EverNifeCore 2.0.4.

## Todo mundo está com 0 de dinheiro

O FinalEconomy não copia os saldos do plugin que você usava antes. Veja [como trazê-los](wiki:installation#se-voce-ja-usa-outra-economia).

## O /money mostra o meu saldo e não o do outro jogador

O nome está errado, ou esse jogador nunca entrou no servidor. O `/money` mostra o seu próprio saldo quando não acha o nome.

## Os números continuam escritos como 1,000.5

Escreva `pt-BR` com hífen em `moneyFormatLocale`, e não `pt_BR`. Veja [Como os números são escritos](wiki:config#como-os-numeros-sao-escritos).

## "Você não tem a permissão [...] para fazer isto."

Dê ao jogador a permissão que está entre os colchetes. A lista está em [Comandos e permissões](wiki:commands).

## O placeholder mostra o próprio texto

Falta o PlaceholderAPI, ou ele foi instalado com o servidor ligado. Coloque-o em `plugins/` e reinicie.

## O placeholder mostra "[Cannot get Top-...]"

O seu servidor tem menos jogadores que o lugar que você pediu. Some quando mais jogadores entrarem.

## As minhas mudanças nas mensagens sumiram

Você editou o `lang_EN_US.yml` ou o `lang_PT_BR.yml`. O plugin escreve esses dois de volta. Crie [o seu próprio arquivo](wiki:config#idioma-e-mensagens).
