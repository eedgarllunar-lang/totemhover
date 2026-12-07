# TotemHover (Minecraft 26.3, Fabric, client-side)

Open your inventory and the cursor jumps onto a Totem of Undying. It only hovers: no clicks, no pick-up, no swapping.

- Prefers a totem in your hotbar, then your main inventory. A totem already in your offhand is ignored.
- Does nothing if you have no totem.
- Works with the recipe book open or closed.

## Build
JDK 25, then `./gradlew build` (Windows: `gradlew.bat build`). Jar: `build/libs/totemhover-1.0.0.jar`.
No JDK? Push to GitHub and download the jar from the Actions run.

## Install
Fabric Loader 0.19.5+ and Fabric API for 26.3, jar into `mods`.

## If it does nothing
Check `logs/latest.log` for a `totemhover` warning. If `fabric_version` can't be found when building, bump it in `gradle.properties`.
