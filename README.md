# Core

Core is an all-in-one server plugin for **Paper and Folia** (Minecraft 1.21.1 and newer, API target `1.21`, Java 21). It bundles 35 feature modules behind one `Core.jar`, shares one economy between them, and ships its own Vault-compatible `Economy` provider, so a separate Vault plugin is not needed.

> **Status:** the project builds in CI and its unit tests pass. It has been started on a Leaf 26.2 (Paper-based) server. Folia support is declared (`folia-supported: true`) and all scheduling goes through Folia-safe APIs, but it has **not been tested on a real Folia server**.

## Contents

- [Requirements](#requirements)
- [Installation](#installation)
- [Features](#features)
- [Commands](#commands)
- [Permissions](#permissions)
- [Economy and Vault](#economy-and-vault)
- [Folia and Paper](#folia-and-paper)
- [Colours and text formatting](#colours-and-text-formatting)
- [Configuration](#configuration)
- [Building](#building)
- [Project layout](#project-layout)
- [Known limitations](#known-limitations)

## Requirements

| Item | Requirement |
|---|---|
| Server | Paper or a fork (Leaf, Purpur, ...) or Folia, 1.21.1 or newer |
| Java | 21 or newer |
| Required plugin | [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) |
| Optional plugins | WorldGuard (region rules for Combat, Homes, RTP, Shards, Tools), LuckPerms |
| Do **not** install | A separate `Vault` plugin (see [Economy and Vault](#economy-and-vault)) |

## Installation

1. Stop the server.
2. Put `Core-1.0.jar` and PlaceholderAPI in `plugins/`.
3. Start the server once. Default files are created under `plugins/Core/`, one folder per feature.
4. Edit the configuration, then run `/core reload` or restart.

## Features

| Feature | What it does | Commands |
|---|---|---|
| **Paycore** | Server economy. Provides a Vault-compatible `Economy` service (balances, pay, admin economy commands, pay confirmation GUI and per-player toggles). | `/eco`, `/money`, `/pay`, `/payguitoggle`, `/paytoggle` |
| **Placeholders** | PlaceholderAPI expansions that expose balances, ranks and feature data. | - |
| **Shards** | Shard currency with its own pay and upgrade GUIs; uses the registered economy. | - |
| **Teams** | Player teams with a management GUI, team homes and a PlaceholderAPI expansion. | `/team` |
| **Auction** | Auction house (`/ah`) with a transaction history and fast-buy / fast-sell confirmation toggles. | `/ah`, `/ahfastbuytoggle`, `/ahfastselltoggle` |
| **Baltop** | Richest-players leaderboard based on the economy. | `/baltop` |
| **Billford** | Billford menu. | `/billford` |
| **Bounty** | Place and claim bounties on players, with signs. | `/bounty` |
| **Combat** | Combat tagging with optional WorldGuard region rules. | `/combat` |
| **Crates** | Crates and virtual keys with hologram and rolling-animation GUIs. | `/crate` |
| **DeathMessages** | Per-player toggle for death messages. | `/deathmessages` |
| **Discord** | Discord invite command. | `/discord` |
| **Help** | Help command and menu. | `/help` |
| **Homes** | Player homes with a GUI, region blocking through WorldGuard (optional) and team integration. | `/delhome`, `/home`, `/sethome` |
| **Keyall** | Timed or manual key-for-everyone rewards. | `/keyall` |
| **KillReward** | Rewards for kills. | `/killreward` |
| **Leaderboards** | Statistic leaderboards. | `/leaderboards` |
| **MSG** | Private messages, reply, per-player block list and message toggle. Stored in SQLite. | `/msg`, `/msgblock`, `/msgtoggle`, `/msgunblock`, `/reply` |
| **Media** | Media rank menu. | `/media` |
| **Order** | Player order (buy request) system with delivery, collect and edit GUIs. | - |
| **RTP** | Random teleport with a queue GUI and optional WorldGuard zone. | `/rtp`, `/rtpqueue` |
| **Rules** | Server rules command. | `/rules` |
| **Sell** | Sell GUIs, sell axe, worth lookup, worth editor and sell history. | `/sell`, `/sellaxe`, `/sellhistory`, `/setworth`, `/worth`, `/worthtoggle` |
| **Settings** | Per-player settings GUI. | `/settings` |
| **Shop** | Server shop GUI. | `/shop` |
| **Spawn** | Spawn points and AFK areas, with first-join spawn. | `/afk`, `/afks`, `/delafk`, `/delspawn`, `/setafk`, `/setspawn`, `/spawn`, `/spawns` |
| **Spawners** | Spawner items and management. | `/spawner` |
| **Stats** | Player statistics GUI. | `/stats` |
| **Store** | Store command. | `/store` |
| **TPA** | Teleport requests with GUIs, toggles and auto-accept. | `/tpa`, `/tpacancel`, `/tpaccept`, `/tpadeny`, `/tpagui`, `/tpahere`, `/tpaheregui`, `/tpaheretoggle`, `/tpatoggle`, `/tpauto` |
| **Tools** | Special tools with expiry (WorldGuard-aware building checks). | `/tool` |
| **NightVision** | Night vision toggle. | `/nv` |
| **ChatHover** | Hover text on chat. | `/chathover` |
| **Warps** | Warps with set / delete / list commands. | `/delwarp`, `/setwarp`, `/warp` |
| **EnderChest** | Open your ender chest or view another player's. | `/enderchest`, `/endersee` |
| **Core** | Plugin management. | `/core reload` |

## Commands

Aliases work exactly like the main command. "Permission" is the node Bukkit checks before running the command; features may check additional nodes inside the command (see [Permissions](#permissions)).

### Paycore

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/eco` | - | Administer player balances | `/eco` | - |
| `/money` | `/bal`, `/balance` | Show your balance | `/money` | - |
| `/pay` | - | Pay another player | `/pay` | - |
| `/payguitoggle` | - | Toggle the pay GUI | `/payguitoggle` | - |
| `/paytoggle` | - | Toggle receiving payments | `/paytoggle` | - |

### Teams

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/team` | `/teams` | Manage your team | `/team` | - |

### Auction

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/ah` | `/auction` | Open the auction house | `/ah` | - |
| `/ahfastbuytoggle` | `/auctionfastbuytoggle` | Toggle fast-buy confirmation in the auction house | `/ahfastbuytoggle` | - |
| `/ahfastselltoggle` | `/auctionfastselltoggle` | Toggle fast-sell confirmation in the auction house | `/ahfastselltoggle` | - |

### Baltop

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/baltop` | - | Show the richest players | `/baltop` | - |

### Billford

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/billford` | - | Open the Billford menu | `/billford` | - |

### Bounty

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/bounty` | - | Place or view bounties | `/bounty` | - |

### Combat

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/combat` | - | Manage combat tagging | `/combat` | - |

### Crates

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/crate` | `/crates` | Manage and open crates | `/crate` | - |

### DeathMessages

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/deathmessages` | - | Toggle death messages | `/deathmessages` | - |

### Discord

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/discord` | - | Show the Discord invite | `/discord` | - |

### Help

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/help` | `/guide` | Show help | `/help` | `help.use` |

### Homes

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/delhome` | - | Delete a home | `/delhome` | - |
| `/home` | `/homes` | Teleport to or manage your homes | `/home` | - |
| `/sethome` | - | Set a home | `/sethome` | - |

### Keyall

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/keyall` | - | Give a crate key to everyone online | `/keyall` | - |

### KillReward

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/killreward` | - | Manage kill rewards | `/killreward` | - |

### Leaderboards

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/leaderboards` | `/leaderboard` | Show leaderboards | `/leaderboards` | - |

### MSG

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/msg` | `/tell`, `/whisper`, `/w` | Send a private message | `/msg` | - |
| `/msgblock` | - | Block private messages from a player | `/msgblock` | - |
| `/msgtoggle` | - | Toggle receiving private messages | `/msgtoggle` | - |
| `/msgunblock` | - | Unblock private messages from a player | `/msgunblock` | - |
| `/reply` | `/r` | Reply to your last private message | `/reply` | - |

### Media

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/media` | - | Opens the media rank GUI | `/media` | `media.use` |

### RTP

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/rtp` | - | Teleport to a random location | `/rtp` | - |
| `/rtpqueue` | `/rtpq` | Join the random teleport queue | `/rtpqueue` | - |

### Rules

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/rules` | - | Show the server rules | `/rules` | - |

### Sell

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/sell` | - | Sell items | `/sell` | - |
| `/sellaxe` | - | Get the sell axe | `/sellaxe` | - |
| `/sellhistory` | - | Show your sell history | `/sellhistory` | - |
| `/setworth` | - | Set the worth of an item | `/setworth` | - |
| `/worth` | - | Show the worth of an item | `/worth` | - |
| `/worthtoggle` | - | Toggle worth lore on items | `/worthtoggle` | - |

### Settings

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/settings` | - | Open your personal settings | `/settings` | - |

### Shop

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/shop` | - | Open the shop | `/shop` | `shop.use` |

### Spawn

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/afk` | - | Teleport to the AFK area | `/afk` | - |
| `/afks` | - | List AFK areas | `/afks` | `afk.use` |
| `/delafk` | - | Delete an AFK area | `/delafk` | `afk.admin` |
| `/delspawn` | - | Delete a spawn point | `/delspawn` | `spawn.admin` |
| `/setafk` | - | Create an AFK area | `/setafk` | `afk.admin` |
| `/setspawn` | - | Create a spawn point | `/setspawn` | `spawn.admin` |
| `/spawn` | - | Teleport to spawn | `/spawn` | - |
| `/spawns` | - | List spawn points | `/spawns` | `spawn.use` |

### Spawners

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/spawner` | - | Give spawners | `/spawner give <spawner> [amount]` | `spawner.admin` |

### Stats

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/stats` | - | Show player statistics | `/stats` | - |

### Store

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/store` | - | Open the server store | `/store` | - |

### TPA

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/tpa` | - | Request to teleport to a player | `/tpa` | - |
| `/tpacancel` | - | Cancel your teleport request | `/tpacancel` | - |
| `/tpaccept` | - | Accept a teleport request | `/tpaccept` | - |
| `/tpadeny` | - | Deny a teleport request | `/tpadeny` | - |
| `/tpagui` | - | Open the teleport request menu | `/tpagui` | - |
| `/tpahere` | - | Request a player to teleport to you | `/tpahere` | - |
| `/tpaheregui` | - | Open the teleport-here menu | `/tpaheregui` | - |
| `/tpaheretoggle` | - | Toggle teleport-here requests | `/tpaheretoggle` | - |
| `/tpatoggle` | - | Toggle teleport requests | `/tpatoggle` | - |
| `/tpauto` | - | Toggle automatically accepting teleport requests | `/tpauto` | - |

### Tools

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/tool` | `/tools` | Manage special tools | `/tool` | `tools.admin` |

### NightVision

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/nv` | - | Toggle persistent NightVision or reload its config | `/nv [reload]` | - |

### ChatHover

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/chathover` | - | Reloads the ChatHover feature configuration | `/chathover reload` | - |

### Warps

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/delwarp` | - | Delete a warp | `/delwarp <name>` | - |
| `/setwarp` | - | Create a warp | `/setwarp <name>` | - |
| `/warp` | `/warps` | Teleport to a warp | `/warp <name>` | - |

### EnderChest

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/enderchest` | `/ec`, `/echest` | Open your ender chest | `/enderchest [reload]` | - |
| `/endersee` | - | View another player's ender chest | `/endersee <player>` | - |

### Core

| Command | Aliases | Description | Usage | Permission |
|---|---|---|---|---|
| `/core` | - | Reload Core | `/core reload` | `core.reload` |

## Permissions

`default` is who has the node without any permission plugin: `true` = everyone, `op` = operators, `false` = nobody (grant it explicitly). All 87 nodes declared in `plugin.yml`:

| Permission | Default |
|---|---|
| `afk.admin` | op |
| `afk.bypass` | false |
| `afk.use` | true |
| `auction.admin` | op |
| `auction.fastbuy` | false |
| `auction.fastsell` | false |
| `baltop.reload` | op |
| `baltop.use` | true |
| `billford.admin` | op |
| `billford.bypass` | false |
| `billford.use` | true |
| `bounty.reload` | op |
| `bounty.use` | true |
| `combat.bypass` | false |
| `combat.reload` | op |
| `core.chathover.reload` | op |
| `core.nightvision.reload` | op |
| `core.nightvision.use` | true |
| `core.reload` | op |
| `core.warps.admin` | op |
| `core.warps.bypasscountdown` | op |
| `core.warps.use` | true |
| `crates.admin` | op |
| `crates.use` | true |
| `crates.view` | false |
| `deathmessages.admin` | op |
| `deathmessages.toggle` | true |
| `discord.reload` | op |
| `enderchest.admin` | op |
| `enderchest.reload` | op |
| `enderchest.use` | true |
| `help.reload` | op |
| `help.use` | true |
| `home.bypass` | op |
| `home.others` | op |
| `home.reload` | op |
| `keyall.admin` | op |
| `killreward.reload` | op |
| `leaderboards.reload` | op |
| `leaderboards.use` | true |
| `media.reload` | op |
| `media.use` | true |
| `msg.reload` | op |
| `msg.use` | true |
| `msgblock.reload` | op |
| `order.admin` | op |
| `order.use` | true |
| `paycore.admin` | op |
| `paycore.bal.other` | op |
| `paycore.payguitoggle` | true |
| `paycore.paytoggle` | true |
| `plots.admin.build` | op |
| `rtp.admin` | op |
| `rtp.bypass` | op |
| `rtp.use` | true |
| `rules.reload` | op |
| `sell.admin` | op |
| `sell.history.other` | op |
| `sell.reload` | op |
| `sell.reset` | op |
| `sell.sellaxe` | op |
| `sell.setworth` | op |
| `sell.use` | true |
| `sell.vip` | false |
| `settings.reload` | op |
| `shards.admin` | op |
| `shards.pay` | true |
| `shards.use` | true |
| `shards.vip` | false |
| `shop.add` | op |
| `shop.addshop` | op |
| `shop.admin` | op |
| `shop.reload` | op |
| `shop.remove` | op |
| `shop.removeshop` | op |
| `shop.use` | true |
| `spawn.admin` | op |
| `spawn.bypass` | false |
| `spawn.use` | true |
| `spawner.admin` | op |
| `stats.reload` | op |
| `stats.use` | true |
| `store.reload` | op |
| `team.admin` | op |
| `team.home.bypass` | false |
| `tools.admin` | op |
| `tpa.admin` | op |

## Economy and Vault

Paycore registers a `net.milkbowl.vault.economy.Economy` service at the highest priority, and the VaultAPI classes are bundled in `Core.jar`. `plugin.yml` declares `provides: [Vault]`, so plugins that depend on Vault load after Core and use Core's economy.

- Banks are not supported; bank methods return `NOT_IMPLEMENTED`.
- Name-based lookups use the exact player name, and amounts that are negative, `NaN` or infinite are rejected.
- Because Core carries its own copy of the Vault API, **do not install the Vault plugin as well**. Core logs a warning at startup if it finds one.
- Plugin compatibility with Core's economy through `provides: Vault` has not been tested against third-party plugins.

## Folia and Paper

All tasks go through one helper, `exe.gurbaksh.core.Sched`. On Paper it uses the Bukkit scheduler. On Folia it uses the global, region, entity and async schedulers, chosen by what each task touches (a player or entity, a block location, plugin-only state, or I/O). No code outside `Sched` uses the legacy Bukkit scheduler.

## Colours and text formatting

All text is formatted by one class, `exe.gurbaksh.core.utils.ColorUtils`. Supported in messages, GUI titles and item text: legacy `&` codes, `&#RRGGBB`, `<#RRGGBB>`, MiniMessage tags, gradients and rainbow.

## Configuration

Each feature keeps its own `config.yml` (and language, GUI or data files) in `plugins/Core/<Feature>/`. Most features support reload through `/core reload`. Data is stored per feature (YAML or SQLite); Sell and Shards can use MySQL where their configuration enables it.

## Building

```
mvn -B -ntp clean package
```

Output: `target/Core-1.0.jar`. Needs JDK 21 and access to the Paper, JitPack, HelpChat and EngineHub Maven repositories. The build runs the unit tests (`ColorUtils`, `CompactNumber` and a `plugin.yml` consistency check). VaultAPI is the only dependency shaded into the jar.

GitHub Actions (`.github/workflows/build-release.yml`) builds every push to `main` and replaces the `1.0` release with the new jar.

## Project layout

```
src/main/java/exe/gurbaksh/
  core/            plugin entry point (CoreManaged), module loader (Core, CoreBridge, FeatureModule), Sched
    utils/         ColorUtils, CoreLog, SoundUtils, CompactNumber, NumberFormatting, pagination helpers
    region/        optional WorldGuard access (Regions)
  <feature>/       one package per feature (paycore, auction, homes, sell, teams, ...)
    commands/      command executors
    gui/           inventory menus
    listeners/     event listeners
    manager/       data and business logic
    utils/         feature-local helpers
src/main/resources/plugin.yml
src/test/java/     unit tests (mirror the main packages)
```

Sub-package names are the same in every feature. Core is one Bukkit plugin that loads each feature as an internal module, in the order listed in `Core.FEATURES` (Paycore first).

## Known limitations

- Not tested on Folia, and not tested against third-party plugins that use Vault.
- Parts of the code come from decompiled sources and are being cleaned up gradually; there is no config schema validation yet.
- Unit tests cover only pure helpers and the plugin descriptor.
