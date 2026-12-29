# Mini Pal (Fabric, Minecraft 1.21.11)

## Build
Needs a JDK (see .github/workflows/build.yml for the version).
- Windows: `gradlew.bat build`
- Mac/Linux: `./gradlew build`

The mod is `build/libs/minipal-1.0.0.jar` (not the -sources one).

## Install
Install Fabric Loader for 1.21.11, then put the jar and Fabric API in your `mods` folder.

## Use
Put a 64x64 skin at `.minecraft/config/minipal/skin.png`.
- `/minipal reload` loads a new skin and config
- Settings are in `.minecraft/config/minipal/config.json`
- `/minipal taunt` does a random taunt, or add `teabag`, `spin`, `hop`, `punch`, `sword`, `bow`, `armor` or `pet`
- `/minipal autotaunt` turns random taunts on or off
- `/minipal toggle` shows or hides it
- `/minipal size 0.45` changes its size
