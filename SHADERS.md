# Shader Setup — Babylon Mod

This mod is designed around **Complementary Shaders v4.7.x**. That pack predates **Distant Horizons** (DH) and normally cannot draw DH's distant terrain. Babylon Mod fixes this automatically: on launch it builds a DH-compatible copy of the pack you have installed.

## Setup (Minecraft 1.20.1)

1. Install these mods alongside Babylon Mod:

   | Mod | Tested version |
   |-----|----------------|
   | [Iris Shaders](https://modrinth.com/mod/iris) | 1.7.6+mc1.20.1 |
   | [Distant Horizons](https://modrinth.com/mod/distanthorizons) | 3.3.3 |
   | [Sodium](https://modrinth.com/mod/sodium) | 0.5.13+mc1.20.1 |
   | [Indium](https://modrinth.com/mod/indium) | 1.0.36+mc1.20.1 |

2. Download **ComplementaryShaders_v4.7.2** from the official Complementary page and put it in your `shaderpacks` folder. Zipped or unzipped both work, but keep the original file name (`ComplementaryShaders_v4...`).
3. Start the game once. Babylon Mod creates `ComplementaryShaders_v4.7.2-BabylonDH` next to the original and tells you in chat when you join a world.
4. Select the `-BabylonDH` pack in *Options > Video Settings > Shader Packs*.

Your shader settings are copied to the new pack the first time it is built. The original pack is never modified.

## What the copy changes

- Adds `dh_terrain` and `dh_water` programs so DH's distant terrain and water are lit and fogged like the rest of the pack.
- Moves the pack's border fog from the vanilla render distance out to the DH render distance, so there is no wall of fog in front of the distant terrain.
- Adds a distance haze that keeps building out to the DH horizon. Strength is the *Distant Horizons Haze* slider in the shader settings under *World > Fog Settings* (0 turns it off; it also needs the pack's *Border Fog* option on).
- Makes water reflect distant terrain: distant water gets real reflections instead of sky only, and nearby water no longer reflects distant terrain as sky. Follows the pack's *Reflections* option.
- Gives distant terrain sun and moon shadows, out to the pack's *Shadow Distance* setting (under *Shadows* in the shader settings). The default of 192 barely reaches past the vanilla chunks, so raise it to 512 or more to see mountains and buildings shade the land behind them. Shadows get softer with distance, and when the sun is low they stop about 600 blocks out in the direction of the sun.
- Hides the solid blocks that showed behind battlements, arches and other blocks that are not full cubes near the edge of the render distance. Distant terrain is made of whole cubes, and inside the render distance it used to be drawn behind the real blocks. The copy now removes distant terrain close to you. How far out is the *Distant Horizons Near Cut* slider under *World* in the shader settings (default 0.5, half the render distance). Higher hides the blocks further out, but you see chunks loading in when you fly fast; 0 turns it off.
- Stops trees near the edge of the render distance from turning bright green. The pack lets sunlight pass through leaves, which only looks right close up; the copy fades that out with distance. The distance is the *Leaf Scatter Distance* slider under *Shadows > Subsurface* in the shader settings (default 96 blocks; 1024 gives the pack's original look).
- Turns off vanilla block clouds and DH's own clouds, which both render incorrectly over distant terrain. The pack's own shader clouds (the *Clouds* option in the shader settings) still work.

Babylon Mod does not contain any part of Complementary Shaders. It only ships its own additions and applies them to the copy on your machine.

## Known limitations

- Distant terrain has no shadows beyond the pack's *Shadow Distance*, and trees and other small things far away are too fine for the shadow map to pick up.
- Reflections are screen space, like the rest of the pack: water only reflects what is on screen.
- Overworld only: the Nether and End have no distant terrain with this pack.
- If you update or change the original pack, delete the `-BabylonDH` folder and restart to rebuild it.
- A folder named `...-BabylonDH` that the mod did not create is left alone.

## For developers

- Shader sources: `src/main/resources/shaderpatch/complementary_v4/`.
- Patcher: `src/main/java/com/palana/babylonmod/client/ShaderPackPatcher.java`. Bump `PATCH_VERSION` after changing the shader sources or the patcher's edits, so existing copies are rebuilt on the next launch.
- `runClient` with Iris 1.7.6 and DH 3.x crashes with `NoSuchMethodError: DhApiMat4f.set`: the dev launcher remaps all mods together and Iris's bundled copy of the old DH API overwrites DH's own. Use an Iris jar with the `com/seibel/` classes removed in `run/mods` (dev only; the normal game is not affected).
