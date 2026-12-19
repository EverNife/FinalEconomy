---
title: FinalEconomy - Instalação
nav: Instalação
summary: Coloque três jars no servidor, reinicie, e o dinheiro está pronto.
keywords: [instalar, baixar, requisitos, vault, vaultunlocked, evernifecore, dependência, jar, atualizar, 1.0.9, importar saldos, essentials, placeholderapi]
related: [commands, config, hytale, troubleshooting]
icon: download
---
## Instalar

1. Coloque o [Vault](https://www.spigotmc.org/resources/vault.34315/) em `plugins/`.
2. Coloque o [EverNifeCore 3](https://github.com/EverNife/EverNifeCore/releases/tag/v3.0.1-alpha.72) em `plugins/`.
3. Coloque o `FinalEconomy-2.0.2-Minecraft.jar` em `plugins/`. Ele está na [página de releases](https://github.com/EverNife/FinalEconomy/releases).
4. Reinicie o servidor e rode `/money`{copy}. Ele responde com o seu saldo.

Ele roda no Bukkit, no Spigot e nos servidores feitos a partir deles, como o Paper. Roda no Minecraft da 1.7.10 até a versão mais nova. Para o Hytale, veja [Hytale](wiki:hytale).

> [!WARNING]
> O EverNifeCore 2 não funciona com esta versão. Use um que comece com 3.

## Plugins opcionais

| Plugin | O que acrescenta |
|---|---|
| PlaceholderAPI | Os [placeholders](wiki:config#placeholders) |
| VaultUnlocked | O mesmo dinheiro para os plugins que usam o VaultUnlocked |

## Atualizar da 1.0.9

A versão 2 precisa do EverNifeCore 3, então todos os plugins que usam o EverNifeCore mudam juntos.

1. Pare o servidor e faça um backup da pasta `plugins/`.
2. Apague o `FinalEconomy-1.0.9.jar` e o jar do EverNifeCore 2 de `plugins/`.
3. Apague a pasta `plugins/FinalEconomy/localization/`. Os arquivos antigos guardam as mensagens da 1.0.9.
4. Coloque os dois jars novos em `plugins/` e ligue o servidor.

Os saldos da 1.0.9 são importados uma vez, na primeira inicialização. O console diz `Imported ... balance(s) from the 2.x files.` O seu `config.yml` fica.

Como o EverNifeCore importa os arquivos antigos está em [Atualizar da 2.x](wiki:evernifecore/upgrading).

## Antes da primeira inicialização da versão 2

- **Mantenha a pasta `plugins/EverNifeCore/PlayerData/`.** Os saldos antigos são lidos de lá.
- **Não devolva os saldos antigos à mão.** A importação os soma ao que o jogador já tem.
- Instalou o FinalEconomy só numa inicialização depois? Os saldos dele são importados nela.

### O que mudou na versão 2
Depois de atualizar:

- Se você usava português, rode `/eclocale set FinalEconomy PT_BR`{copy} de novo.
- Tinha o seu próprio arquivo de mensagens? Copie os seus textos para o novo. Escreva `${amount}`, e não `%amount%`.
- O `/baltop all` agora precisa de `evernifecore.pageviewer.all`{copy}.
- O `allowAsyncEconomyChanges` não é mais lido. Você pode apagá-lo do `config.yml`.

## Se você já usa outra economia

O FinalEconomy passa a ser a economia que os outros plugins veem pelo Vault. Ele não copia os saldos de outro plugin: **todo mundo começa com 0**.

Para trazer os valores antigos, rode `/eco set <Player> <Amount>` para cada jogador. Você pode manter o EssentialsX para o resto: só os comandos de dinheiro dele são substituídos.

## Onde ficam os dados

| Arquivo | O que é |
|---|---|
| `plugins/FinalEconomy/config.yml` | As [opções](wiki:config) |
| `plugins/FinalEconomy/localization/` | As [mensagens](wiki:config#idioma-e-mensagens) |

Os saldos são guardados pelo EverNifeCore, no [armazenamento](wiki:evernifecore/storage) escolhido no `storage.yml` dele. Com arquivos, é `plugins/EverNifeCore/StorageData/`. **Faça backup desta pasta.**
