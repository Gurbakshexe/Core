# Audit report

Source: `Core-1_0-source.zip` (331 Java files, about 92,700 lines, 35 feature modules, Maven, Java 21,
`paper-api 1.21.1`). The sources are CFR-decompiled output (every file carried a "Decompiled with CFR" header).

## Findings and status

| Area | Finding | Status |
|---|---|---|
| Colours | 24 separate colour helpers (`HexColorCode` x7, `Hex` x5, `ColorUtil` x4, `HexUtils` x3, `HexManager` x3, `HexColor`, `Text`) plus 11 module-local translators inside feature classes (Rules, Help, Media, MSG, PayConfirmGUI, Killtoggle, bounty MessageUtils, WarpsFeature, EnderChest, ChatHoverFeature, NightVision) | **Fixed** - all replaced by `ColorUtils` |
| Colours | About 100 direct `ChatColor.translateAlternateColorCodes` / `ChatColor.stripColor` calls | **Fixed** |
| Colours | Many call sites still pass legacy `String`s into `setDisplayName`, `setLore`, `createInventory(String)`, `sendMessage(String)` | **Open** - works, but should move to `ColorUtils.component(...)` and the Component APIs |
| Security | Player chat is interpolated into the chat format before colouring | **Fixed** in ChatHoverFeature (`ColorUtils.escape`). Other modules that interpolate player-controlled text (team names, home names, auction text) should be reviewed |
| Folia | 211 classic-scheduler references were classified. Most are inside correct `isFolia` branches, entity-scheduler calls, or dead fallback branches. **Real defects found:** (1) `Paycore` looked up `GlobalRegionScheduler`/`EntityScheduler` methods by reflection with wrong signatures, so on Folia every call threw, was swallowed, and ran on a raw `Thread` or the caller's thread; the periodic player-data save and cache cleanup were never scheduled; (2) `Sell.runAsyncTimer` used the classic Bukkit scheduler with no Folia branch | **Fixed** - both now go through `Sched` (which gained `asyncLater` and `cancelAll`) |
| Folia | Cross-region safety (global/async tasks touching players, worlds or inventories; loops over `Bukkit.getOnlinePlayers()` in global timers) was **not** audited | **Open** |
| Stability | 184 `printStackTrace()` calls and 441 empty catch blocks (the earlier figure of 62 was a miscount) | **Fixed** - routed through `CoreLog` (errors always logged, handled warnings rate-limited to once per minute per location, expected parse failures at debug level). The catch bodies still *continue* as before; no error-recovery logic was changed |
| Stability | 222 reflection hits in 50 files, 12 potentially blocking calls (`Thread.sleep`, `join`, `Future.get`) in 4 files | **Open** |
| Architecture | Per-module copies of `LangManager`, `SoundManager`, `SignManager`, `DataManager` | **Open** |
| Architecture | 21 static plugin/instance singletons; `Core.java` and `CoreManaged.java` both extend `JavaPlugin` (only `CoreManaged` is in `plugin.yml`) | **Open** |
| Data | 104 JDBC references in 18 files (sell, shards, auction, ...) | **Open** - needs a threading and pooling review |
| Resources | `SpawnerTypes/` exists both at the resource root and under `Spawners/` | **Open** |
| Build | Maven only, no reproducible timestamp, plugin.yml version hard-coded | **Fixed** |
| Code hygiene | CFR headers in every file | **Fixed** |

## Known behaviour changes from the colour migration

* `ColorUtils.color(null)` returns `""` (some old helpers returned `null`).
* Bare `#RRGGBB` and MiniMessage tags are now recognised everywhere (previously only `&#RRGGBB` in most modules).
  A literal `#RRGGBB` or `<red>` in text that was meant to be displayed verbatim will now be coloured.
* `&#gradient(..)` output now uses MiniMessage's gradient, so the exact per-character colours differ slightly.
* `stripColors` also removes MiniMessage tags and bare hex, and is used for team-name validation and placeholders.
* `ChatColor` remains only where the Bukkit API needs it (`Team#setColor` in teams and the RTP queue scoreboard).

## Phase 3: cross-region Folia audit

Scanned every global and async scheduler body and every CompletableFuture callback for region-owned API use (players, entities, worlds, blocks, inventories).

Fixed (about 10 real violations; see CHANGELOG): Spawn, SpawnManager, AFKManager, TPA, RTPZoneManager, QueueGUI, KillReward, HologramManager, BountyGUI.

Reviewed and left alone:
* teleportAsync callbacks (TPA, RTPManager, RTPGui, RTPZoneManager) only message and play sounds for the teleported player. Those are packet sends, so the risk is low.
* HomeManager, MainGUI, ConfirmGUI: message and sound sends from future callbacks, packet-level and low risk.
* Auction runAsync: results come back through runForPlayer, which is correct.

Still open:
* KillListener calls the economy deposit from an async callback. Its thread-safety depends on the Paycore implementation.
* Hologram multiple-bind bug kept for compatibility: stands for a crate bound at several locations are tracked under one key, so only the last location is updated.
* Verified by static scan only. Nothing was compiled or run on Paper or Folia.

## Phase 4: Paycore data safety

Fixed the eviction/unload lost-update race and the shutdown ordering (see CHANGELOG).

Still open:
* The other JDBC users (sell MySQLManager, shards DatabaseManager, auction, leaderboards, rules, msg) were not reviewed in this phase.
* Paycore reads the SQLite backup from several threads over one shared connection. sqlite-jdbc serialises access, so this is slow rather than incorrect.
* `playerExists(UUID)` scans every `.yml` file in the data folder on a cache miss. It should use the name/UUID index.
* Nothing was compiled or run.

## Phase 5: database and decompiler artifacts

Fixed the items listed in CHANGELOG. The code is CFR output, so other type-inference artifacts may remain that only a compiler will find. Please send the first `mvn` error list.

Still open:
* Sell MySQL still uses one shared connection with no pool, and some calls may run on the main thread. A pool such as HikariCP would be the proper fix, but it adds a dependency.
* Shards: `fileLocks` uses `String.intern()` keys and the file-lock map is never pruned. The leak is small.
* Auction, leaderboards, rules and msg database code is unreviewed.
