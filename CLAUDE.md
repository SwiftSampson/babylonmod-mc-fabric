# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build Commands

```bash
./gradlew build          # Build the mod JAR → build/libs/babylonmod-0.1-1.20.1.jar
./gradlew runClient      # Launch Minecraft client with the mod loaded
./gradlew runDatagen     # Generate block models, blockstates, and world gen JSON into src/main/generated/
./gradlew runServer      # Run a dedicated server with the mod
```

There are no unit tests. The primary way to verify changes is `runClient`.

## Architecture Overview

**Mod ID:** `babylonmod` | **Package:** `com.palana.babylonmod` | **MC version:** 1.20.1 (Fabric)

The mod is a decorative/architectural content mod themed around ancient Mesopotamia (Babylon, Ishtar Gate, etc.). It is almost entirely blocks — one custom item (`babylon_wheat_seeds`) plus block items auto-generated for every registered block.

### Entry Points

| File | Interface | Purpose |
|------|-----------|---------|
| `BabylonMod.java` | `ModInitializer` | Registers blocks, items, item groups, world gen |
| `BabylonModClient.java` | `ClientModInitializer` | Sets render layers (cutout/translucent), color providers, Special Model Loader |
| `BabylonModDataGenerator.java` | `DataGeneratorEntrypoint` | Runs Fabric datagen providers |

### Block Registration Pattern

All blocks are registered as static fields in `ModBlocks.java` via a `registerBlock(name, Block)` helper that simultaneously creates and registers the associated `BlockItem`. Settings typically use `FabricBlockSettings.copyOf(Blocks.STONE)` (or another vanilla block) to inherit material properties.

When adding a new block:
1. Define it as a `public static final Block` in `ModBlocks.java`
2. Add it to the appropriate creative tab in `ModItemGroup.java`
3. Add blockstate JSON + model JSON (either by hand in `src/main/resources/assets/babylonmod/` or via datagen in `ModModelProvider.java`)
4. Add it to the shader block list, `src/main/resources/shaderpatch/complementary_v4/block_additions.properties`, and bump `PATCH_VERSION` (see "Mod blocks in the pack's `block.properties`" below)

### Custom Block Types (`block/custom/`)

| Class | Behavior |
|-------|----------|
| `ModDirectionalBlock` | Horizontal facing (`FACING` property) |
| `ModDiagonalBlock` | Diagonal placement |
| `ModScalableBlock` | Size variants using `SizeType` enum |
| `ModConnectedBlock` / `ModConnectedLionBlock` | Connected-texture logic |
| `ModPassableStairBlock` | Visually thin but walkable |
| `ModIshtarGateBlock` | Multi-block Ishtar Gate structure |
| `ModProcessionalBlock` | Processional way block |
| `ModGrassBlock` | Custom grass with biome color tinting |
| `ModDynamicSandBlock` | Falling sand variant |
| `ModRugBlock` | Decorative rug (non-full-cube) |
| `DirectionalPalmLeaves` | Directional leaves for palm trees |

Block property enums live in `block/custom/types/` (`SizeType`, `LocationType`, `SandType`).

### Creative Tabs

Four tabs registered in `ModItemGroup.java`:
- `babylon_tab` — architectural blocks (peaks, arches, walls, windows)
- `mc_babylon_tab` — reskinned vanilla blocks
- `items` — decorative items (rugs, vases, barrels, crates)
- `new_blocks` — recent additions (glazed tiles, baked bricks, etc.)

### World Generation

Custom palm and chestnut tree generation lives in `world/tree/`. Trees are triggered by sapling interaction (`PalmSaplingGenerator`, `ChestnutSaplingGenerator`) rather than world feature placement. Custom trunk/foliage placers are registered through mixins (`FoliagePlacerTypeInvoker`, `TrunkPlacerTypeInvoker`) that access package-private vanilla registries.

### Asset Layout

```
src/main/resources/assets/babylonmod/
├── blockstates/        # One JSON per block defining model variants
├── models/block/       # Block model JSONs (including walls/ subfolder for multi-part walls)
├── models/item/        # Item model JSONs
├── textures/block/     # Block textures (PNG)
├── textures/item/
└── optifine/ctm/       # OptiFine connected-texture properties files
```

Generated assets (from `runDatagen`) go to `src/main/generated/` and are included in the build automatically via `sourceSets` in `build.gradle`.

### Dependencies

- **Fabric API** — core mod hooks
- **REI** (Roughly Enough Items) — recipe viewer; `compileOnly` at build time, available at runtime
- **Special Model Loader** — enables custom OBJ/complex models referenced from blockstate JSON
- **Team Reborn Energy** — included as jar-in-jar (not actively used for gameplay yet)

## Shader Work (Complementary v4 + Distant Horizons)

Player-facing notes are in `SHADERS.md`. This section is how the work is done, so it can be continued from any machine.

### The approach

Complementary Shaders v4.7.2 predates Distant Horizons (DH), so on its own Iris draws no LODs with it. Its licence forbids redistributing a modified pack, so **the mod never ships pack files**. Instead `client/ShaderPackPatcher.java` (called first thing in `BabylonModClient`) builds a patched copy of whatever pack the player has installed:

`shaderpacks/ComplementaryShaders_v4.x[.zip]` → `shaderpacks/ComplementaryShaders_v4.x-BabylonDH/`

Every shader change must fit one of these two forms:

1. **A file we wrote ourselves**, under `src/main/resources/shaderpatch/complementary_v4/shaders/`, listed in `PATCH_FILES` and copied into the pack. It may `#include` the pack's own libs.
   - `dh_terrain.vsh/.fsh`, `dh_water.vsh/.fsh` — stubs that set defines (`DH_TERRAIN` / `DH_WATER`, `VSH` / `FSH`, `OVERWORLD`) and include `program/dh.glsl`.
   - `program/dh.glsl` — all LOD lighting, shadow lookup, fog, water waves and water reflections.
   - `dh_shadow.vsh/.fsh` + `program/dh_shadow.glsl` — draws LODs into the pack's shadow map.
   - `lib/reflections/dhReflections.glsl` — screen space raytracer that can see LODs.
2. **A small text edit to one of the pack's files**, applied by a `patchXxx` method in the patcher (currently `patchFog`, `patchReflections`, `addHazeOption`, `addNearCutOption`, `patchLeafLighting`, `disableBlockClouds`, `addModBlocks`, `enableWavingLeaves`, `enableLodShadows`). Each edit finds an anchor string, and if the anchor is missing it logs a warning and skips rather than failing. Never copy a whole pack file into the mod.

### Mod blocks in the pack's `block.properties`

Complementary decides what sways, what lets sunlight through and which material a block has purely from block names listed under numeric IDs in `shaders/block.properties`. A mod block that is not listed is lit like plain stone and never moves. `addModBlocks` appends the names in `shaderpatch/complementary_v4/block_additions.properties` (`<pack ID>=<blocks>`) to the matching lines, skipping names already there.

**When adding a plant, leaf, crop or glazed/sandstone-type block to the mod, add it to that file too** and bump `PATCH_VERSION`. IDs in use: `18` leaves, `31` grass/ferns, `6` small plants and saplings, `175`/`176` tall plant upper/lower half, `59` crops, `10316` glazed and lapis brick, `10376` sandstone and plaster. The sway itself is in the pack's `lib/vertex/waving.glsl`; leaves waving is off by default in v4, so `enableWavingLeaves` turns the default on. A player's saved options (`shaderpacks/<pack>.txt`) still override it.

**Keep that file up to date with every new block.** The rules for which line a block goes on:

- A block based on an existing block (a retexture, a new shape or a variant of it) goes on the same line as the block it is based on.
- Any block with `sandstone`, `baked_brick` or `baked_bricks` in its name goes on `10376`. Plaster blocks go there too.
- Any block with `glazed_brick`, `glazed_bricks` or `lapis` in its name goes on `10316`.

**Bump `PATCH_VERSION`** after any change to the shader sources or the patcher's edits. The version is stored in `babylon_dh_patch.txt` inside the copy; a mismatch rebuilds the copy on the next launch. The patcher only ever deletes a `-BabylonDH` folder that has that marker file.

### Iris + DH facts (verified against Iris 1.7.6, DH 3.3.3)

- DH programs must be `#version 130`. Iris only registers its DH patcher for compatibility-profile sources; a core-profile source throws `Unknown patch type: DH_TERRAIN`.
- Iris gives DH its own depth buffer (`dhDepthTex0` / `dhDepthTex1`). LODs are never depth-tested against vanilla chunks, so `dh.glsl` discards LOD fragments where vanilla terrain is already drawn (`depthtex0 < 1.0`).
- Deferred and composite passes see LOD pixels as sky (depth 1.0). Anything a LOD needs (fog, haze, reflections) has to happen inside the dh programs, or by teaching a pack lib to read `dhDepthTex`.
- Inside dh programs `near` / `far` are DH's planes, not vanilla's. Use `gbufferProjection` for vanilla projection and `dhProjection` / `dhProjectionInverse` for DH's. Screen x/y is the same in both, only depth differs.
- Available names: macro `DISTANT_HORIZONS`; `DH_BLOCK_WATER` and the other `DH_BLOCK_*` ids; vertex input `dhMaterialId`; uniforms `dhRenderDistance` (int, blocks), `dhFarPlane`, `dhNearPlane`. `gl_MultiTexCoord1` is the 0-1 lightmap coordinate.
- The pack's reflection image is `gaux2` (colortex5), stored as `pow(colour, 0.125) * 0.5`, and it already contains the LODs.
- LODs only cast shadows if the pack has a `dh_shadow` program (there is no fallback to `shadow`). In that pass the `gl_` matrices are the shadow view and projection.
- Never set `dhShadow.enabled=true`. It is not needed (unset counts as on for creating the program), and it makes Iris build the shadow culling frustum from DH's projection instead of vanilla's. DH's near plane is far from the camera, so vanilla chunks near the player get culled from the shadow map depending on camera angle: sunlit tower interiors, and water turning flat brown because its bed is suddenly lit. Unset, the frustum is the vanilla one, which reaches 4 times the render distance, so LODs further than that cast no shadows.
- The pack's shadow map is distorted (`shadowMapBias = 1 - 25.6 / shadowDistance`), so a texel is about 0.02 blocks at the player but 2-3 blocks at 300 and over 20 at 1000 with `shadowDistance=1024`. The distortion is per vertex and LOD triangles are huge, so `dh_shadow.glsl` recomputes depth per pixel and `dh.glsl` scales its bias by the texel size.
- The shadow projection keeps Iris's default planes (0.05 to 256). The pack stores clip z * 0.2, which stretches that to about 600 blocks either side of the player along the light direction. Asking Iris for DH-sized planes (`shadowNearPlane`/`shadowFarPlane` = -1) would rescale depth and break every bias in the pack's own shadow code.
- The pack sets `clouds=fancy`; vanilla clouds and DH's own clouds both render wrongly over LODs, so the copy sets `clouds=off` and `dhClouds=off`. The pack's shader clouds still work.

### Dev setup on a new machine

`run/` is gitignored, so none of this comes with the repo:

- `run/mods`: Iris 1.7.6+mc1.20.1, Distant Horizons 3.3.3, Sodium 0.5.13, Indium 1.0.36, Fabric API 0.92.6 (Fabric Loader 0.18.4 is set in `gradle.properties`).
- **The Iris jar must have its `com/seibel/` classes removed** for `runClient`. The dev launcher remaps all mods together and Iris's bundled old DH API overwrites DH's own, which crashes with `NoSuchMethodError: DhApiMat4f.set`. The normal game is not affected.
- `run/shaderpacks/ComplementaryShaders_v4.7.2` (folder or zip, original file name) downloaded from the official Complementary page. The `-BabylonDH` copy is built on the first launch.
- Do not put Neruina in `run/mods`: in a dev environment it loads test mixins that throw errors on purpose.

### Iterating on shaders

1. Edit the files under `src/main/resources/shaderpatch/`.
2. For a quick look, copy the changed file into `run/shaderpacks/ComplementaryShaders_v4.7.2-BabylonDH/shaders/...` and reload shaders in game (R on the shader pack screen). This only works for files of form 1; a patcher edit needs a relaunch.
3. After a reload, search `run/logs/latest.log` for shader compile errors. A dh program that fails to compile makes the LODs vanish rather than showing an error on screen.
4. Before committing: bump `PATCH_VERSION`, run `./gradlew build`, relaunch once so the patcher rebuilds the copy from the jar, and update `SHADERS.md` if players would notice the change.

There is no automated check for any of this. The result has to be looked at in game, next to the pack's own near terrain and water, at the seam where vanilla chunks end and LODs begin.

### State and ideas

Done: LOD terrain and water lighting, border fog moved to the DH distance, distance haze with a settings slider, cloud fix, wave normals and terrain reflections on distant water, LODs in nearby water's reflections, shadow map shadows on LODs out to the pack's `shadowDistance` (written but not yet looked at in game), LODs removed inside part of the render distance (`DH_NEAR_CUT` slider, defined in `program/dh.glsl`; LOD terrain is drawn before vanilla terrain and cannot be tested against its depth, so full-cube LODs showed through merlons and arch pieces; a wider cut hides them further out but exposes chunk loading when flying fast), leaf subsurface lighting faded out with distance (`LEAF_GLOW_DISTANCE` slider; the pack's leaf shadow filter is a fixed 0.002 of the distorted shadow map, tens of blocks wide at range, so far canopies lost their self shadowing and glowed fluoro green).

Not done: shadows past `shadowDistance` (screen space shadows against `dhDepthTex` would be the way); Nether and End (only `OVERWORLD` dh programs exist); DH palm crowns (an attempt is on branch `dh-palm-crowns`, rejected as too blocky).

BSL is the visual reference for how distant water should look.
