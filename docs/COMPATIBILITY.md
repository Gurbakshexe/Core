# Compatibility report

**Nothing in this report has been compiled, started on a server or tested.** The refactor was done without
a Java compiler or the Paper/Vault/PlaceholderAPI/WorldGuard jars. Build it first and fix any compiler errors.

| Target | Status |
|---|---|
| Paper 1.21.1 / 1.21.x | Source compiles against `paper-api 1.21.1` in principle; **not built or run** |
| Paper 26.1 - 26.3 | **Unverified.** API and Java requirements were not checked. Compile against the matching `paper-api` before claiming support |
| Folia (all versions) | **Unverified.** Two real scheduler defects (Paycore, Sell) were fixed, but cross-region thread safety of the remaining modules was not audited. `folia-supported: true` is still in `plugin.yml` from the original; remove it until a Folia audit and a real Folia test run are done |
| `ColorUtils` | Pure Adventure text processing, no Bukkit access, designed to be thread-safe. Uses only classes that ship with Paper (MiniMessage, legacy and plain serializers) |

Java: release 21 (unchanged). Dependencies: unchanged, all `provided`, nothing is shaded into the jar.
