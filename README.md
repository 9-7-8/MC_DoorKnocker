# MC_DoorKnocker

An unofficial NeoForge **26.1.2** port of [Door_Knocker](https://modrinth.com/mod/door_knocker) 1.3 by **Apelsinpro2009**.

Door_Knocker plays knocks on doors near players, more often at night. Sometimes the door then creaks open by itself.

## What this port changes
- It's built against NeoForge 26.1.2.109. The original's newest builds are for 1.21.11 and 26.2. The code compiled against 26.1.2 without changes; only the version ranges in `neoforge.mods.toml` were changed, and the version is now `1.3-port.1`.
- **Knock only by default.** The door `openChance` is 0.0, `trapdoors.enabled` is false and the trapdoor `openChance` is 0.0. The original opens doors and trapdoors, iron ones included, 10% of the time. Set those values back in `config/doorknocker-common.toml` to get that behaviour back.
- The original publishes no source. `src/` was decompiled from the 26.2 jar with Vineflower 1.11.2, and the original jars are kept in `original/` for reference.

## Licence
The original jar's metadata gives the **Academic Free License v3.0**, and Modrinth lists MIT. Both allow modification and redistribution. This port is distributed under AFL-3.0 (`LICENSE-AFL-3.0.txt`). The list of changes is in `src/main/resources/META-INF/LICENSE-door_knocker.txt`.

All credit for the mod goes to Apelsinpro2009. This port isn't affiliated with or endorsed by them.

## Build
`build.sh` compiles against a NeoForge 26.1.2 server's libraries without Gradle. Paths are set at the top of the script. `test/` holds the throwaway-instance test that was used to check it.
