# Commands and permissions

Generated from `plugin.yml` (the single source of truth).

## Commands

| Command | Aliases | Permission | Notes |
|---|---|---|---|
| `/afk` | - | checked in code |  |
| `/afks` | - | `afk.use` |  |
| `/ah` | `/auction` | checked in code |  |
| `/ahfastbuytoggle` | `/auctionfastbuytoggle` | checked in code |  |
| `/ahfastselltoggle` | `/auctionfastselltoggle` | checked in code |  |
| `/baltop` | - | checked in code |  |
| `/billford` | - | checked in code |  |
| `/bounty` | - | checked in code |  |
| `/chathover` | - | checked in code | Reloads the ChatHover feature configuration |
| `/combat` | - | checked in code |  |
| `/crate` | `/crates` | checked in code |  |
| `/deathmessages` | - | checked in code |  |
| `/delafk` | - | `afk.admin` |  |
| `/delhome` | - | checked in code |  |
| `/delspawn` | - | `spawn.admin` |  |
| `/delwarp` | - | checked in code | /delwarp <name> |
| `/discord` | - | checked in code |  |
| `/eco` | - | checked in code |  |
| `/enderchest` | `/ec`, `/echest` | checked in code | /enderchest [reload] |
| `/endersee` | - | checked in code | /endersee <player> |
| `/help` | `/guide` | `help.use` |  |
| `/home` | `/homes` | checked in code |  |
| `/keyall` | - | checked in code |  |
| `/killreward` | - | checked in code |  |
| `/leaderboards` | `/leaderboard` | checked in code |  |
| `/media` | - | `media.use` | Opens the media rank GUI |
| `/money` | `/bal`, `/balance` | checked in code |  |
| `/msg` | `/tell`, `/whisper`, `/w` | checked in code |  |
| `/msgblock` | - | checked in code |  |
| `/msgtoggle` | - | checked in code |  |
| `/msgunblock` | - | checked in code |  |
| `/nv` | - | checked in code | Toggle persistent NightVision or reload its config |
| `/pay` | - | checked in code |  |
| `/payguitoggle` | - | checked in code |  |
| `/paytoggle` | - | checked in code |  |
| `/reply` | `/r` | checked in code |  |
| `/rtp` | - | checked in code |  |
| `/rtpqueue` | `/rtpq` | checked in code |  |
| `/rules` | - | checked in code |  |
| `/sell` | - | checked in code |  |
| `/sellaxe` | - | checked in code |  |
| `/sellhistory` | - | checked in code |  |
| `/setafk` | - | `afk.admin` |  |
| `/sethome` | - | checked in code |  |
| `/setspawn` | - | `spawn.admin` |  |
| `/settings` | - | checked in code |  |
| `/setwarp` | - | checked in code | /setwarp <name> |
| `/setworth` | - | checked in code |  |
| `/shop` | - | `shop.use` |  |
| `/spawn` | - | checked in code |  |
| `/spawner` | - | `spawner.admin` | /spawner give <spawner> [amount] |
| `/spawns` | - | `spawn.use` |  |
| `/stats` | - | checked in code |  |
| `/store` | - | checked in code |  |
| `/team` | `/teams` | checked in code |  |
| `/tool` | `/tools` | `tools.admin` |  |
| `/tpa` | - | checked in code |  |
| `/tpacancel` | - | checked in code |  |
| `/tpaccept` | - | checked in code |  |
| `/tpadeny` | - | checked in code |  |
| `/tpagui` | - | checked in code |  |
| `/tpahere` | - | checked in code |  |
| `/tpaheregui` | - | checked in code |  |
| `/tpaheretoggle` | - | checked in code |  |
| `/tpatoggle` | - | checked in code |  |
| `/tpauto` | - | checked in code |  |
| `/warp` | `/warps` | checked in code | /warp <name> |
| `/worth` | - | checked in code |  |
| `/worthtoggle` | - | checked in code |  |

## Permission nodes

| Node | Default | Description |
|---|---|---|
| `afk.admin` | op |  |
| `afk.bypass` | False |  |
| `afk.use` | True |  |
| `auction.admin` | op |  |
| `auction.fastbuy` | False |  |
| `auction.fastsell` | False |  |
| `baltop.use` | True |  |
| `billford.admin` | op |  |
| `billford.bypass` | False |  |
| `billford.use` | True |  |
| `bounty.use` | True |  |
| `combat.bypass` | False |  |
| `core.chathover.reload` | op |  |
| `core.nightvision.reload` | op |  |
| `core.nightvision.use` | True |  |
| `core.warps.admin` | op |  |
| `core.warps.bypasscountdown` | op |  |
| `core.warps.use` | True |  |
| `crates.admin` | op |  |
| `crates.use` | True |  |
| `crates.view` | False |  |
| `deathmessages.admin` | op |  |
| `deathmessages.toggle` | True |  |
| `enderchest.admin` | op |  |
| `enderchest.reload` | op |  |
| `enderchest.use` | True |  |
| `help.reload` | op |  |
| `help.use` | True |  |
| `home.bypass` | op |  |
| `home.others` | op |  |
| `keyall.admin` | op |  |
| `leaderboards.reload` | op |  |
| `leaderboards.use` | True |  |
| `media.use` | True |  |
| `msg.use` | True |  |
| `order.admin` | op |  |
| `order.use` | True |  |
| `paycore.admin` | op |  |
| `paycore.bal.other` | op |  |
| `paycore.payguitoggle` | True |  |
| `paycore.paytoggle` | True |  |
| `rtp.admin` | op |  |
| `rtp.bypass` | op |  |
| `rtp.use` | True |  |
| `sell.admin` | op |  |
| `sell.history.other` | op |  |
| `sell.reset` | op |  |
| `sell.sellaxe` | op |  |
| `sell.setworth` | op |  |
| `sell.use` | True |  |
| `sell.vip` | False |  |
| `shards.admin` | op |  |
| `shards.use` | True |  |
| `shards.vip` | False |  |
| `shop.add` | op |  |
| `shop.addshop` | op |  |
| `shop.admin` | op |  |
| `shop.remove` | op |  |
| `shop.removeshop` | op |  |
| `shop.use` | True |  |
| `spawn.admin` | op |  |
| `spawn.bypass` | False |  |
| `spawn.use` | True |  |
| `stats.use` | True |  |
| `team.admin` | op |  |
| `team.home.bypass` | False |  |
| `tpa.admin` | op |  |

Nodes that a command checks in code but that are not declared above default to `op`.
Declare additional nodes in `plugin.yml` if you want them to appear in permission plugins.
