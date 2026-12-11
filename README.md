[![Discord](https://img.shields.io/discord/899151012290498620.svg?label=discord&logo=discord)](https://discord.petrus.dev/)
[![Spigot](https://img.shields.io/spiget/downloads/97740?label=Spigot%20Downloads&logo=data%3Aimage%2Fpng%3Bbase64%2CiVBORw0KGgoAAAANSUhEUgAAABAAAAAQBAMAAADt3eJSAAAABGdBTUEAALGPC%2FxhBQAAACBjSFJNAAB6JgAAgIQAAPoAAACA6AAAdTAAAOpgAAA6mAAAF3CculE8AAAAElBMVEUAAAAAAAD%2F0ADi6D86Ruj%2F%2F%2F%2BilASZAAAAAXRSTlMAQObYZgAAAAFiS0dEBfhv6ccAAAAHdElNRQfmBRoTHQ%2BKPgYQAAAAAW9yTlQBz6J3mgAAAFBJREFUCNdljdERgDAIQ8OdAxicgHQCZQH3n0raWn98P7y7QADAYkfHiInFK4yZwLWkTaHy7IPeMupOUkvVFiu5XL3hyLAhRsK%2FzvVlu%2F%2FyAL5yBqQb5SdrAAAAJXRFWHRkYXRlOmNyZWF0ZQAyMDIyLTA1LTI2VDE5OjI5OjEzKzAwOjAw2Eq4fQAAACV0RVh0ZGF0ZTptb2RpZnkAMjAyMi0wNS0yNlQxOToyOToxMyswMDowMKkXAMEAAAAASUVORK5CYII%3D)](https://www.spigotmc.org/resources/97740/)
# FinalEconomy

A plugin that handles economy for a server (using EverNifeCore as main dependency).

*I hate how slow EssentialsEco can be, so, its easier to create my own System!*

# Requirements

* This plugin requires [EverNifeCore](https://github.com/EverNife/EverNifeCore/releases) 3.x

### Network mode

On a network whose servers share the account storage (MariaDB, PostgreSQL or Mongo), `config.yml` decides how careful a
debit is (`Settings.Network`):

    Settings:
      Network:
        mode: auto            # auto | on | off - auto is on only with a live cache-sync transport (Redis or a native feed)
        attentionSeconds: 10  # an account another server just wrote stays under attention this long
        spendBatchSeconds: 1  # the first debit of a burst is written at once, the rest grouped this often

`/eco debug network` shows the resolved mode and its counters (synchronous reloads, grouped writes, conflicts merged by
delta, audited debts).

### Placeholders

    ● %finaleconomy_money% //Current player's money amount
    ● %finaleconomy_top_position% //Current player's baltop position
    ● %finaleconomy_magnata_name% //Top1 player's name
    ● %finaleconomy_magnata_money% //Top1 player's money amount
    ● %finaleconomy_top_{number}_money% //Top player's at number's position current amount
    ● %finaleconomy_top_{number}_name% //Top player's at number's position current name

The amounts are written in the format of `Settings.Money.locale` (`en-US` by default, `10,000,000`; `pt-BR` writes
`10.000.000`, and `pt_BR` with an underscore is read the same).

Example:

	ex:
	  - %finaleconomy_top_1_name%"
	  - %finaleconomy_top_3_money%"