# Workbench Finder

Puts a matching name tag above every villager that has a workstation and above that workstation:
the profession, a number (Librarian 1, Librarian 2, ...) and the workstation's coordinates, in a colour picked from those coordinates.

The tags disappear when the workstation is broken or the villager dies. They are visible through walls
within about 32 blocks and are never written to the world save.

Put the jar for your Minecraft version and loader in the server's `mods` folder. Players need nothing installed, and
Fabric does not need Fabric API.

| Minecraft | Java | Jar ends in | Loaders | Source |
|---|---|---|---|---|
| 26.2 to 26.4.1 | 25 | `mc26.2-26.4.x` | Fabric, NeoForge, Forge | `main` |
| 26.1 to 26.1.2 | 25 | `mc26.1.x` | Fabric, NeoForge, Forge | `main` |
| 1.21.11 | 21 | `mc1.21.11-fabric`, `mc1.21.11-neoforge-forge` | Fabric, NeoForge, Forge | branch `1.21.11` |
| 1.21.1 | 21 | `mc1.21.1-fabric`, `mc1.21.1-neoforge-forge` | Fabric, NeoForge, Forge | branch `1.21.1` |
| 1.20.1 | 17 | `mc1.20.1-fabric`, `mc1.20.1-forge` | Fabric, Forge | branch `1.20.1` |

All of them behave the same, except that on 1.20.1 the tag above a walking villager moves less smoothly, because
that version cannot smooth the movement of floating text.

Numbers stay the same while the server runs, but may be handed out differently after a restart.

## Hiding or resizing the tags for yourself

Players who also install the mod can turn "Workbench name tags" off, or set "Tag size" from 50% to 300%, in its config screen, opened from the mod list
(on Fabric this needs [Mod Menu](https://modrinth.com/mod/modmenu)). It only affects what they see themselves.
The settings are stored in `config/workbenchfinder.properties`.

## Build

    ./gradlew build

The jars are written to `build/libs/`. On `main` this builds the one for 26.2 and later; for 26.1.x use
`./gradlew build -Pminecraft_version=26.1.2`.

## Test

`test/smoke.py` runs a real dedicated server and checks the labels. Use a throwaway server folder:

    python test/smoke.py <server dir> 25701 -jar server.jar nogui
