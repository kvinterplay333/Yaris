# Yaris

Experimental client-side music-reactive visual effects mod for Minecraft Java 1.21.11.

## Installation
1. Install Fabric Loader 0.18.4 and Java 21.
2. Install Fabric API for Minecraft 1.21.11.
3. Download the Yaris artifact from a successful [GitHub Actions build](https://github.com/Kvinterplay333/Yaris/actions).
4. Extract the mod JAR (not a sources JAR) into your Minecraft mods folder.
5. Optionally install compatible Mod Menu.
6. Launch Minecraft, enter a world and press Y to open settings.

## Controls

Press **Y** in a world or open the settings from Mod Menu. The key can be changed in Minecraft's controls. The Russian UI has five tabs. Use **1–5** to switch tabs, **Tab** to focus a control, **Enter** to activate it and the arrow keys to adjust values. **Esc** returns from a picker or closes settings.

Click the record to choose a song. Use previous, play/pause and next for playback. Volume and repeat take effect without restarting the song. Drag sliders to adjust values. The level meter shows recent bass before output volume is applied. The model picker can clear a loaded model. Use the scroll wheel or Page Up and Page Down to browse files.

See the [Russian bug list and verification notes](docs/audit-ru.md) and [model support and limits](docs/visuals.md).

## Local assets
After first launch, place music in `config/Yaris/Sounds/` and models in `config/Yaris/Models/`.
Select assets in the Yaris screen and enable effects. Settings are saved in `config/Yaris/config.json`.

- Audio: WAV, MP3 and OGG are accepted; actual decoder and device compatibility still need in-game testing.
- OBJ: triangulated geometry and diffuse MTL colors. Keep MTL files alongside the OBJ.
- GLB/glTF: triangle geometry and base material colors. Standalone glTF supports a single embedded or sibling binary buffer.
- Model effects: floating, orbit and beat particles; configurable scale, count, radius, lifetime, sensitivity and color.
- Shake and squash targets are configurable, but individual render hooks require runtime verification.

## Known limitations
Only a subset of textures is supported. Full PBR materials, glTF scene transforms and individual terrain block deformation are not implemented. The block entity target applies to separately rendered objects such as chests. Successful CI compilation does not establish in-game compatibility. This is not yet a stable release.

## Build
Use Java 21 and Gradle 9.2.1: `gradle build`. GitHub Actions also builds and uploads JAR artifacts.

## Testing checklist
- Launch with Fabric API, then with optional Mod Menu.
- Open Yaris using Y and Mod Menu; change settings and restart.
- Play WAV, MP3 and OGG; switch tracks, adjust volume and test looping.
- Load OBJ/MTL, GLB and glTF; check filled and wireframe modes.
- Test each visual target separately and disable effects again.
- Record any crashes, missing effects or audio errors with the Minecraft log.
