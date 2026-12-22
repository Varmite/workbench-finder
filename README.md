# Workbench Finder

Puts a matching name tag above every villager that has a workstation and above that workstation:
the profession, a number (Librarian 1, Librarian 2, ...) and the workstation's coordinates, in a colour picked from those coordinates.

The tags disappear when the workstation is broken or the villager dies. They are visible through walls
within about 32 blocks and are never written to the world save.

Minecraft 26.4.1, Java 25. One jar for Fabric (no Fabric API needed), NeoForge and Forge.
Put it in the server's `mods` folder; players need nothing installed.

Numbers stay the same while the server runs, but may be handed out differently after a restart.

## Hiding or resizing the tags for yourself

Players who also install the mod can turn "Workbench name tags" off, or set "Tag size" from 50% to 300%, in its config screen, opened from the mod list
(on Fabric this needs [Mod Menu](https://modrinth.com/mod/modmenu)). It only affects what they see themselves.
The settings are stored in `config/workbenchfinder.properties`.

## Build

    ./gradlew build

The jar is written to `build/libs/`.

## Test

`test/smoke.py` runs a real dedicated server and checks the labels. Use a throwaway server folder:

    python test/smoke.py <server dir> 25701 -jar server.jar nogui
