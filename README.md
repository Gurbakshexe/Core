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

## Documentation

* `docs/COLORS.md` - colour formats and the `ColorUtils` API
* `docs/PERMISSIONS.md` - commands and permission nodes
* `docs/AUDIT.md` - audit findings and what is still open
* `docs/COMPATIBILITY.md` - what is and is not verified
* `CHANGELOG.md`

## Release

Push a tag: `git tag v1.0 && git push origin v1.0`. GitHub Actions builds the jar and attaches it to the release.
