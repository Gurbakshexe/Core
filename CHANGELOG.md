# Changelog

## 1.0 (refactor, phase 6 - colour rule check)

* Re-verified section 13 against the source: no `translateAlternateColorCodes` calls remain outside `ColorUtils`. The two remaining `ChatColor` imports (TeamManager, QueueGUI) only use enum constants for `Team.setColor`, which is the API's own type and not a translator.
* Removed the last duplicate colour stripper (`SpawnerType.stripColors`). It now calls `ColorUtils.stripColors`.

## 1.0 (refactor, phase 5 - database and decompiler artifacts)

* **ClassCastException bugs (decompiler artifacts):** three places cast a `String` to `java.lang.invoke.CallSite`, which throws at runtime. They were Order potion effect names (`OrderItem`), Shop enchantment saving (`Shop`) and Shards level-log entries (`DatabaseManager`). All three now use `String`.
* **Compile fixes:** `List<Object>` / `ArrayList<Object>` for lore and leaderboard lists would not compile. They are now `List<String>` or `List<?>` (Settings, Auction GUIManager, Shop, ShopItem, LeaderboardGUI, RollingGUI).
* **Sell MySQL:** the connection is validated every 30 seconds and reopened if dropped. `autoReconnect` was removed because it is deprecated and unsafe. `Class.forName("com.mysql.jdbc.Driver")` was removed. That class is missing from newer Connector/J versions, so MySQL would have been silently disabled.

## 1.0 (refactor, phase 4 - Paycore data safety)

* **Paycore lost-update race:** the 15-minute cache clear and the size-based eviction saved and then dropped player data without taking the balance lock. A deposit or withdrawal landing in between was written to an object that was no longer cached and was lost. Eviction and unload now take the player's lock (eviction uses tryLock and skips busy players).
* **Balance locks:** now `ReentrantLock`s. Locks are no longer removed on unload, because removing one while another thread held it let two threads lock the same player separately.
* **Shutdown:** `closeConnection` now waits up to 10 seconds for queued backup writes before closing the SQLite connection. Previously they could fail against a closed connection.

## 1.0 (refactor, phase 3 - Folia cross-region audit)

Player and entity work that ran from the global scheduler (the wrong thread on Folia) now runs on the owning entity or region scheduler.

* **Spawn / SpawnManager / AFKManager:** join teleports, countdown timers, respawn monitoring and sounds moved from the global scheduler to the player's entity scheduler. A retired callback cleans the per-player maps if the player is removed.
* **TPA:** the countdown now runs on the teleporting player's scheduler. The destination location is read on the destination player's own thread. A null task (player retired) is no longer put into `teleportTasks`.
* **RTP zones:** the shared zone timer stays global, but teleports and cooldown messages are dispatched per player.
* **RTP queue:** countdown messages, titles and sounds run per player. Arena search hops to the region of the first location. The arena teleport was scheduled once per player (so it ran twice) and now runs once. Post-match state, glow and titles run on each player's own scheduler.
* **KillReward:** console commands stay global; messages and titles run on the killer's scheduler.
* **Crates holograms:** updates run on each armor stand's own scheduler. Removal goes through the stand's scheduler. Orphan cleanup no longer calls `world.getEntities()` from the global thread; it queries each bound crate's region. The per-crate stand list is now a CopyOnWriteArrayList.
* **BountyGUI:** async head loads now set inventory items on the player's scheduler.

Not changed (see docs/AUDIT.md): Paycore cache clearing, KillListener bounty deposit from an async callback, and economy thread-safety. `folia-supported: true` is still unverified.

## 1.0 (refactor, phase 2 - Folia scheduling and error handling)

### Fixed
* **Paycore on Folia:** all scheduling used reflection with non-existent method signatures; tasks silently ran on raw threads and the periodic data save / cache cleanup never ran. Now uses `Sched` (global, async, entity) and logs failures.
* **Sell:** `runAsyncTimer` had no Folia branch and threw `UnsupportedOperationException` on Folia.
* 184 `printStackTrace()` and 441 empty `catch` blocks no longer swallow errors silently (see `CoreLog`).

### Added
* `exe.gurbaksh.core.utils.CoreLog` (rate-limited diagnostics).
* `Sched.asyncLater` and `Sched.cancelAll`.

### Removed
* Dead debug memory task in Paycore, unused scheduler fields and imports.

## 1.0 (refactor, phase 1 - colours and build)

### Added
* `exe.gurbaksh.core.utils.ColorUtils`: the single colour/formatting class (legacy, HEX, MiniMessage, gradients).
* `docs/` with audit, compatibility, colour guide and generated permissions documentation.

### Changed
* All ~840 colour call sites in 126 files now use `ColorUtils`.
* `ChatHoverFeature`: player chat is escaped so players cannot inject MiniMessage tags; the console line is no longer coloured twice.
* Team-name and placeholder colour stripping use `ColorUtils.stripColors`.
* Three raw `List` declarations in the Homes, Auction and Sell `LangManager` classes are now `List<String>`.
* `pom.xml`: reproducible build timestamp, `-parameters`, compiler warnings, `plugin.yml` filtered for the version.
* `plugin.yml` version now comes from the build (`${project.version}`).

### Removed
* 24 duplicate colour helper classes and 11 module-local colour translators.
* CFR "Decompiled with" headers from all sources, unused regex/`ChatColor` imports in edited files.

### Not done yet
See `docs/AUDIT.md`: Folia scheduler audit, error handling, shared Lang/Sound/Sign/Data services,
component-based GUI/title/action-bar APIs, JDBC review, configuration validation, tests.
