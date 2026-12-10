# Yaris

Experimental client-side music-reactive visual effects mod for Minecraft Java 1.21.11.

## Installation
1. Install Fabric Loader 0.18.4 and Java 21.
2. Install Fabric API for Minecraft 1.21.11.
3. Download the Yaris artifact from a successful [GitHub Actions build](https://github.com/Kvinterplay333/Yaris/actions).
4. Extract the mod JAR (not a sources JAR) into your Minecraft mods folder.
5. Optionally install compatible Mod Menu.
6. Launch Minecraft, enter a world and press Y to open settings.

## Local assets
After first launch, place music in `config/Yaris/Sounds/` and models in `config/Yaris/Models/`.
Select assets in the Yaris screen and enable effects. Settings are saved in `config/Yaris/config.json`.

- Audio: WAV, MP3 and OGG are accepted; actual decoder and device compatibility still need in-game testing.
- OBJ: triangulated geometry and diffuse MTL colors. Keep MTL files alongside the OBJ.
- GLB/glTF: triangle geometry and base material colors. Standalone glTF supports a single embedded or sibling binary buffer.
- Model effects: floating, orbit and beat particles; configurable scale, count, radius, lifetime, sensitivity and color.
- Shake and squash targets are configurable, but individual render hooks require runtime verification.

## Known limitations
Image textures, full PBR materials, glTF scene transforms and ordinary terrain block deformation are not implemented. Successful CI compilation does not establish in-game compatibility. This is not yet a stable release.

## Build
Use Java 21 and Gradle 9.2.1: `gradle build`. GitHub Actions also builds and uploads JAR artifacts.

## Testing checklist
- Launch with Fabric API, then with optional Mod Menu.
- Open Yaris using Y and Mod Menu; change settings and restart.
- Play WAV, MP3 and OGG; switch tracks, adjust volume and test looping.
- Load OBJ/MTL, GLB and glTF; check filled and wireframe modes.
- Test each visual target separately and disable effects again.
- Record any crashes, missing effects or audio errors with the Minecraft log.
