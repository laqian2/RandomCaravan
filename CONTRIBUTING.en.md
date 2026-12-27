# Contributing

[繁體中文](CONTRIBUTING.md) | **English**

## Reporting a problem

Fill in the form under [Issues](https://github.com/laqian2/RandomCaravan/issues/new/choose). If there was an error, include that part of `logs/latest.log`.

## Building

You need JDK 25 and Maven.

```
mvn package
```

The result is `target/RandomCaravan.jar`.

## Where things are

| Path | Contents |
| --- | --- |
| `src/main/java/me/qian2/caravan/` | Code |
| `src/main/java/me/qian2/caravan/api/` | For other plugins |
| `src/main/java/me/qian2/shared/` | Shared by all four Random plugins. The master copy is in [RandomEvents](https://github.com/laqian2/RandomEvents). Do not edit it here, run `bash .github/shared.sh` to take the newest |
| `src/main/resources/` | Default settings |
| `src/main/resources/items/` | Special items |
| `src/main/resources/merchants/` | Merchants |
| `src/main/resources/themes/` | Goods of each biome. Add new files to the list in `Folders` |
| `src/main/resources/lang/` | Text in four languages |
| `release/` | Read by the automatic update. Please leave it alone |

## Before you change things

- Paper-only code belongs in `PaperServer.java` and Spigot code in `SpigotServer.java`. Everything else must run on both.
- Items are built from vanilla parts, so they keep working without the plugin.
- Add new text in all four languages.
- Contributions are licensed under the [GPL v3](LICENSE).
- Docs come in two pages, such as `README.md` and `README.en.md`. If you change one, change the other too.
