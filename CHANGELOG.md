# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- **Debits are atomic per account**: the balance is a compare-and-set decimal, a withdraw either takes the whole
  amount or nothing, and `/pay` is a transfer that gives the money back when the receiver cannot take it (a transfer
  between two linked identities, which share one wallet, is refused). Two linked identities spending at once on two
  Hytale worlds can no longer overdraw.
- **A write conflict keeps both servers' money**: when two servers of a network write one account at once, the result
  is the stored balance PLUS what this server changed and had not written yet, instead of the stored balance alone.
  It may leave the balance below zero - money spent on two servers at once - which is logged as audited debt; debits
  are refused until it is paid back. `/eco set` still refuses a negative amount.
- **Network mode** (`Settings.Network.mode: auto|on|off`, default `auto`): on a shared network storage with a live
  cache-sync transport, an account another server just wrote stays under attention for `attentionSeconds` (default
  10), where a debit first absorbs that write - at most once per remote notice; the first debit of a burst is written
  at once and the rest grouped into one write after `spendBatchSeconds` (default 1). A shared storage with no
  transport is warned about at boot, with the storage.yml setting that fixes it. `/eco debug network` (permission
  `finaleconomy.command.debug`) shows the resolved mode and its counters.
- **`EconomyUpdateEvent` is gone - listen to EverNifeCore's `BalanceChangeEvent` instead**: every balance change is
  announced once on the `money` currency (`Currencies.money()`), owner `CurrencyOwner.player(accountId)`, with its
  cause; `/pay` also posts one `TransferEvent` with both legs. Migrating a listener: `EconomyUpdateEvent` ->
  `BalanceChangeEvent` filtered by `getCurrency() == Currencies.money()`, `getOwner().getUuid()` is the account id,
  `getBefore()`/`getAfter()` the two balances.
- **`/baltop` and the top placeholders read a core `RankedList`** (`finaleconomy:baltop`, so `/ecpage` and the core's
  `%evernifecore_top_[finaleconomy:baltop]_...%` reach it too); the `%finaleconomy_top_...%` names are kept.
- **A debit owes the backend exactly what left the wallet**: a withdraw with more than two decimals (12.345)
  records the amount at the cent scale in the unflushed delta and in BalanceChangeEvent, so a write-conflict merge
  on a shared storage no longer creates or loses a cent per sale.
- **Zero is a no-op**: withdrawing or transferring 0 succeeds without moving money or posting an event, even on an
  account in audited debt; Economy.has(player, 0) answers true there too.

## [2.0.1] - 2026-09-24

Rebuilt on EverNifeCore 3.x: the economy lives in a platform-neutral `common` module, the Bukkit
plugin publishes it through Vault and VaultUnlocked, and a Hytale plugin publishes the same economy
there.

### Changed

- **Balances move into EverNifeCore's storage, one wallet per account.** The 2.x `FinalEconomy.money`
  of every player file is imported once on the first boot, rounded to the cent, and the imported
  amount stays on record next to the account it went into. Linking two players adds their balances;
  when two servers of a network write the same account at once, the stored balance wins.
- **Money is exact**: balances are `BigDecimal` with two decimals instead of `double`.
- **`EconomyUpdateEvent` is posted on the EverNifeCore event bus** (`common.event`), carries the
  account id and the balance before and after, and fires only when the balance changes. A Bukkit
  `@EventHandler` still hears it.
- **`/baltop all` is gated by `evernifecore.pageviewer.all`**, the core's node for every "all" page;
  `finaleconomy.command.balancetop.all` is gone.
- **`Settings.moneyFormatLocale` is now `Settings.Money.locale`**; the first load moves the value over
  and drops the old key. `Settings.allowAsyncEconomyChanges` is gone.
- **Vault answers changed** - formatted amounts, `hasAccount(name)` for unknown names, banks,
  rounding, offline reads and account creation for a player the server never saw.
- **`/pay` refuses a player who shares your wallet** - yourself, or a player linked into your account.
- **Message placeholders use `${name}`**, and the admin command's texts moved to `CMDFinalEconomy.*`
  in `lang_XX.yml`. Delete `localization/lang_en_US.yml` and `lang_pt_BR.yml` from the data folder
  so the plugin writes new ones: the old files hold the keys under their 2.x names, the `%name%` syntax and the
  texts fixed below, and never receive the new `CMDPay.SAME_WALLET` text.
- **Commands, pages and the console follow EverNifeCore 3.x**: a failing command answers with an
  error message, `/eco <word>` that names no subcommand lists the ones you may use, `/eco reload`
  also tells the console, `/baltop` is framed by the core's page
  layout, a runtime disable takes the commands back, `config.yml` gains a `DebugMode` block and the
  enable ends with `FinalEconomy successfully enabled!`.
- **The API moved** to `br.com.finalcraft.finaleconomy.common.*` and is published as
  `br.com.finalcraft:finaleconomy-common` to Maven Local, with sources and javadoc jars. Other plugins move money
  through EverNifeCore's `FCEcoUtil` or Vault. `FinalEconomy.get()` answers the plugin on either platform.
- **The plugin enables after EverNifeCore** (`depend: [EverNifeCore, Vault]`, `loadbefore: [Essentials]`): it used to
  load ahead of the core and failed its enable with `PlayerController is not bootstrapped yet!`. The core finds the
  economy on first use, so nothing needs it earlier.

### Fixed

- **A negative Vault withdrawal no longer adds money.**
- **Bank calls answer `NOT_IMPLEMENTED`** instead of `null`.
- **`Settings.Money.locale` accepts `pt_BR`**: the 2.x reader silently fell back to the American format.
- **A Vault or EverNifeCore call for a player the server never saw** answers a zero balance and
  refuses transactions with a reason, instead of throwing.
- **`/eco take`'s "not enough money" text** no longer reads `$<player> does not have enought money`.
- **Portuguese texts**: `alterdo` reads `alterado`, `/pay` and the help of `/eco give` and `/eco take`
  say `dinheiro` instead of `money`, and `/eco take` lost the stray `$` before the player's name.
- **English texts**: `/pay` says `You have paid`, and `/eco set` says `<player>'s balance was set to`
  under the key `CMDFinalEconomy.SET_SUCCESS`.

### Added

- **Hytale support**, publishing the economy through VaultUnlocked and to EverNifeCore.
- **`/feeco` and `/fepay` aliases.**
