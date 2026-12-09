---
title: FinalEconomy - Instalação
nav: Instalação
summary: Coloque três jars no servidor, reinicie, e o dinheiro está pronto.
keywords: [instalar, baixar, requisitos, vault, evernifecore, dependência, jar, java, essentials, placeholderapi]
related: [commands, config, troubleshooting]
---
## Instalar

1. Coloque o [Vault](https://www.spigotmc.org/resources/vault.34315/) em `plugins/`.
2. Coloque o [EverNifeCore 2.0.4](https://github.com/EverNife/EverNifeCore/releases/tag/v2.0.4.4) em `plugins/`.
3. Coloque o `FinalEconomy-1.0.9.jar` em `plugins/`.
4. Reinicie o servidor e rode `/money`{copy}. Ele responde com o seu saldo.

Ele roda no Bukkit, no Spigot e nos servidores feitos a partir deles, como o Paper, com Java 8 ou mais novo.

> [!WARNING]
> O EverNifeCore 3 não funciona com esta versão. Use um que comece com 2.0.4.

## Plugin opcional

Com o PlaceholderAPI no servidor, o FinalEconomy cria os [placeholders](wiki:config#placeholders) dele sozinho.

## Se você já usa outra economia

O FinalEconomy passa a ser a economia que os outros plugins veem pelo Vault. Ele não copia os saldos do plugin antigo: **todo mundo começa com 0**.

Para trazer os valores antigos, rode `/eco set <Player> <Amount>` para cada jogador. Você pode manter o EssentialsX para o resto: só os comandos de dinheiro dele são substituídos.

## Onde ficam os dados

| Arquivo | O que é |
|---|---|
| `plugins/FinalEconomy/config.yml` | As [opções](wiki:config) |
| `plugins/FinalEconomy/localization/` | As [mensagens](wiki:config#idioma-e-mensagens) |
| `plugins/EverNifeCore/PlayerData/` | O saldo de cada jogador. **Faça backup desta pasta** |
