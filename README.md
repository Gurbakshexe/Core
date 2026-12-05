# Core

All-in-one Paper/Folia plugin (Java 21). Requires PlaceholderAPI and a Vault-compatible economy
(Core provides one). Optional: LuckPerms, WorldGuard.

## Build

```
mvn -B clean package
```

Output: `target/Core-1.0.jar`. Requires JDK 21 and network access to the Paper, JitPack, HelpChat and EnginHub repositories.

## Install

1. Stop the server, put `Core-1.0.jar` and PlaceholderAPI in `plugins/`.
2. Start the server once; default configs are generated under `plugins/Core/`.
3. Adjust the configs, then restart.
