# FinalEconomy - contract changes, 1.0.9 -> 2.0.1

Status: pending review (the owner replaces it with "approved <date>"). Anything not listed is unchanged.

| Surface | Before | After | Why |
|---|---|---|---|
| Permission | `finaleconomy.command.balancetop.all` gated `/baltop all` | removed; `/baltop all` is gated by the core's `evernifecore.pageviewer.all` | the page viewer of the 3.x core owns the "all" view of every paged list |
| Command | `/eco`, `/economy`, `/finaleconomy`; `/pay`, `/pagar` | the same, plus `/feeco` and `/fepay` | a prefixed alias still reaches this plugin when Essentials takes the short one |
| Command | `/eco take` on a player without the money answered `$<player> does not have enought money` | `<player> does not have enough money` | typo and a stray `$` before the name; a `lang_XX.yml` already on disk keeps its own text |
| Message | placeholders `%balance%`, `%target%`, `%amount%`... in every text; `lang_XX.yml` keys under `CMDEco.*` | `${balance}`, `${target}`, `${amount}`...; keys under `CMDFinalEconomy.*` | 3.x locale syntax; the command class was renamed, so customised texts under the old keys are orphaned |
| Placeholder | `%finaleconomy_top_position%` ranked each player | ranks the account - linked identities share one wallet and one position | the balance belongs to the account in 3.x |
| Placeholder | `%finaleconomy_money%` always answered | answers `-` while the player's account row is not in memory | a placeholder resolves on the server thread and never reads storage |
| Config | `Settings.moneyFormatLocale: en_US` | `Settings.Money.locale: en-US` (the `_` spelling is still accepted) | settings grouped by block; the old key is orphaned and the format falls back to `en-US` until it is set again |
| Config | `Settings.allowAsyncEconomyChanges` | removed | the event base decides sync/async on its own; the key did nothing else |
| Vault | `format(double)` returned the plain number (`1234.5`) | formatted by `Settings.Money.locale` (`1,234.50` / `1.234,50`) | shops print what the plugin's own messages print |
| Vault | `hasAccount(String name)` answered for any name, even one the server never saw | `false` for a name the server has never seen | the old answer invited an account for a typo |
| Vault | bank methods returned `null` | `EconomyResponse` of type `NOT_IMPLEMENTED`, "FinalEconomy does not support bank accounts" | a caller that skipped `hasBankSupport()` got a NullPointerException in its own code |
| Vault | `withdrawPlayer` with a negative amount added the money | refused | a negative withdrawal was a free deposit |
| Vault | a balance kept whatever decimals the `double` arithmetic produced | rounded to 2 decimals, held as `BigDecimal` | cents add up exactly; years of `double` drift stop here |
| Vault | a read of an offline player came from the YAML already in memory | resolves through storage on the calling thread | offline accounts are not kept in memory in 3.x |
| Vault | `getAccountName(UUID)` (VaultUnlocked) returned empty | the player's name | it was never implemented |
| Vault | any call for a uuid the server never saw threw | balance `0`, and every transaction refused with a reason | the core economy contract requires an answer |
| Player data | `PlayerData/<player>.yml`, block `FinalEconomy: {money}` | EverNifeCore account section `finaleconomy`; the 2.x block is imported once on the first boot and kept for audit in section `finaleconomylegacy` | the core owns player storage in 3.x |
| Player data | one balance per player | one balance per account; linking two players adds their balances | the wallet belongs to the account |
| `depend` | `[Vault]` | `[EverNifeCore, Vault]` | the plugin is built on EverNifeCore's plugin base |
| `softdepend` | none | `[PlaceholderAPI, VaultUnlocked]` | placeholders and the VaultUnlocked economy |
| Event | `api.events.EconomyUpdateEvent extends EconomyEvent` (a Bukkit `Event`): `getPlayerData()`, `getAmount()`, fired on every save of the section | `common.event.EconomyUpdateEvent extends ECEvent implements IECEvent`: `getAccountId()`, `getPreviousBalance()`, `getCurrentBalance()`, `getDelta()`, fired only when the balance changes; still heard by a Bukkit `@EventHandler` | every event goes through the EverNifeCore bus |
| API | `api.FinalEconomyAPI.getVaultAPI()`, `api.IFinalEconomy`, `vault.VaultEconomy`, `vault.vault2.VaultEconomyVaultV2`, `FinalEcoAbstract*` | removed; money is moved through EverNifeCore (`FCEcoUtil`, where this plugin is the registered economy) or Vault | the core centralises the economy, so the plugin has no API of its own |
| API | `config.data.FEPlayerData` (`PDSection`, `double` money, `getMoneyWrapper()`, `getBaltopPosition()`, `getPlayerName()`, `Comparable`) | `common.data.FEPlayerData` (`AccountSection`, `BigDecimal` money, `getAccountId()`) | 3.x player data, exact money, account wallet |
| API | `FinalEconomy.instance`, `FESettings.MONEY_FORMATTER` and the other static settings, `CMDBalanceTop.instance`, `BaltopTrackingCenter` | `FinalEconomy.get()`, `ConfigManager.settings.getMoneyFormat()`, `BaltopRanking` | 3.x bootstrap and immutable settings |
| Publication | `br.com.finalcraft:FinalEconomy` on `maven.petrus.dev`, POM stripped of dependencies | `br.com.finalcraft:finaleconomy-common` (Maven Local), with sources and javadoc jars | the event and the data class live in the `common` module |

Unchanged: the commands `/balance` (`/bal`, `/money`, `/febalance`), `/baltop` (`/balancetop`,
`/moneytop`, `/febalancetop`), `/eco give|add`, `/eco take|remove`, `/eco set`, `/eco reload`; the
permission nodes `finaleconomy.command.balance`, `.balance.other`, `.balancetop`, `.pay`, `.eco`,
`.reload`; the placeholders `%finaleconomy_money%`, `_top_position`, `_magnata_name`,
`_magnata_money`, `_top_<n>_money`, `_top_<n>_name`; the config keys `Settings.Placeholders.topTimeCache`,
`Settings.Baltop.includeTotalUsersCount`, `.includeDayOfToday`, `.maxPages`,
`Settings.Notification.notifyOnEcoGive`, `.notifyOnEcoTake`, `.notifyOnEcoSet`; `loadbefore:
[EverNifeCore, Essentials]`; the plugin reloading right after EverNifeCore; the plugin registering
itself as EverNifeCore's economy provider; the Vault 1 and VaultUnlocked services it publishes.
