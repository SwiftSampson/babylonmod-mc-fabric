package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.palana.babylonmod.BabylonMod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Makes Complementary Shaders v4 work with Distant Horizons.
 *
 * Complementary v4 predates DH's Iris integration, so it has no dh_terrain /
 * dh_water programs and Iris refuses to draw LODs with it. We are not allowed to
 * redistribute a modified copy of the pack, so instead this builds a patched copy
 * of whatever the player already has installed, next to the original:
 *
 * shaderpacks/ComplementaryShaders_v4.7.2 -> shaderpacks/ComplementaryShaders_v4.7.2-BabylonDH
 *
 * The copy gets our DH programs (shipped in the mod jar under shaderpatch/) and
 * a few small edits to the pack's own files, such as its border fog ending at the
 * DH render distance instead of the vanilla one. It also lists the mod's plants and
 * bricks in the pack's block.properties, so they sway and are lit like their vanilla
 * counterparts. The original pack is never modified.
 */
public final class ShaderPackPatcher {
    /** Bump whenever the shipped shader files or the edits to the pack change, to rebuild existing copies. */
    private static final String PATCH_VERSION = "49";

    private static final String SUFFIX = "-BabylonDH";
    private static final String MARKER = "babylon_dh_patch.txt";
    private static final String PATCH_ROOT = "shaderpatch/complementary_v4";
    private static final Pattern PACK_NAME = Pattern.compile("ComplementaryShaders_v4(\\.\\d+)*(\\.zip)?");

    private static final List<String> PATCH_FILES = List.of(
            "shaders/dh_terrain.vsh",
            "shaders/dh_terrain.fsh",
            "shaders/dh_water.vsh",
            "shaders/dh_water.fsh",
            "shaders/dh_generic.vsh",
            "shaders/dh_generic.fsh",
            "shaders/dh_shadow.vsh",
            "shaders/dh_shadow.fsh",
            "shaders/program/dh.glsl",
            "shaders/program/dh_shadow.glsl",
            "shaders/lib/reflections/dhReflections.glsl");

    private static final String FOG_FILE = "shaders/lib/atmospherics/fog.glsl";
    private static final String FOG_HEADER = String.join("\n",
            "// Babylon Mod: with Distant Horizons the border fog fades out at the LOD",
            "// render distance, otherwise it would draw a wall of fog in front of the LODs.",
            "#ifdef DISTANT_HORIZONS",
            "\tuniform int dhRenderDistance;",
            "\t#define fog1Far max(far, float(dhRenderDistance))",
            "#else",
            "\t#define fog1Far far",
            "#endif",
            "",
            "// Babylon Mod: strength of the haze that builds up out to the LOD horizon. 0 turns it off.",
            "#define DH_HAZE 3.0 //[0.0 0.5 1.0 1.5 2.0 2.5 3.0 3.5 4.0 5.0 6.0 8.0 10.0]",
            "",
            "");

    /** Follows the pack's own border fog curve, so the haze uses the same sky-matched fog colour. */
    private static final String FOG_CURVE = "fog = 1.0 - exp(-6.0 * fog);";
    private static final String HAZE = String.join("\n",
            FOG_CURVE,
            "",
            "\t\t#ifdef DISTANT_HORIZONS",
            "\t\t\tfloat dhHaze = lViewPos / fog1Far;",
            "\t\t\tdhHaze = 1.0 - exp(-DH_HAZE * dhHaze * sqrt(dhHaze));",
            "\t\t\tfog = 1.0 - (1.0 - fog) * (1.0 - dhHaze);",
            "\t\t#endif");

    private static final String REFLECTION_FILE = "shaders/lib/reflections/simpleReflections.glsl";
    private static final String REFLECTION_HEADER = String.join("\n",
            "// Babylon Mod: lets water and glass reflect Distant Horizons LODs.",
            "#ifdef DISTANT_HORIZONS",
            "	#include \"/lib/reflections/dhReflections.glsl\"",
            "#endif",
            "",
            "");
    private static final String REFLECTION_RETURN = "return reflection;";
    /** Where the pack's own raytracer found nothing but sky, look again with the LODs included. */
    private static final String REFLECTION_LODS = String.join("\n",
            "#ifdef DISTANT_HORIZONS",
            "		if (reflection.a < 0.999) {",
            "			vec4 dhReflection = DHReflection(viewPos, normal, dither);",
            "			float dhAmount = dhReflection.a * (1.0 - reflection.a);",
            "			reflection.rgb = reflection.rgb * reflection.a + dhReflection.rgb * dhAmount;",
            "			reflection.a += dhAmount;",
            "			reflection.rgb /= max(reflection.a, 0.0001);",
            "		}",
            "	#endif",
            "",
            "	" + REFLECTION_RETURN);

    private static final String LIGHTING_FILE = "shaders/lib/lighting/forwardLighting.glsl";
    private static final String LIGHTING_HEADER = String.join("\n",
            "// Babylon Mod: distance in blocks at which leaves stop letting sunlight through. 1024 leaves the pack as it was.",
            "#define LEAF_GLOW_DISTANCE 96.0 //[32.0 48.0 64.0 96.0 128.0 160.0 192.0 256.0 384.0 512.0 1024.0]",
            "",
            "");
    private static final String LIGHTING_ANCHOR = "float emissive, float subsurface, float leaves, float materialAO) {";
    /**
     * The pack blurs a leaf's shadow lookup over a fixed slice of its distorted shadow map, which is
     * a fraction of a block near the player but whole canopies further out. Far leaves then lose their
     * self shadowing while still being lit from every side, and glow bright green.
     */
    private static final String LIGHTING_FADE = String.join("\n",
            LIGHTING_ANCHOR,
            "\t// Babylon Mod: far leaves are lit like ordinary blocks",
            "\tsubsurface *= 1.0 - leaves * smoothstep(LEAF_GLOW_DISTANCE * 0.5, LEAF_GLOW_DISTANCE, lViewPos);");

    private static final String BLOCKS_FILE = "shaders/block.properties";
    private static final String BLOCK_ADDITIONS = "block_additions.properties";
    private static final String SETTINGS_FILE = "shaders/lib/common.glsl";

    /** Packs built during this launch, announced in chat the first time the player joins a world. */
    private static final List<String> builtPacks = new ArrayList<>();

    private ShaderPackPatcher() {
    }

    public static void run() {
        FabricLoader loader = FabricLoader.getInstance();
        if (!loader.isModLoaded("distanthorizons")) {
            return;
        }

        Path shaderpacks = loader.getGameDir().resolve("shaderpacks");
        if (!Files.isDirectory(shaderpacks)) {
            return;
        }

        List<Path> packs = new ArrayList<>();
        try (Stream<Path> entries = Files.list(shaderpacks)) {
            entries.filter(p -> PACK_NAME.matcher(p.getFileName().toString()).matches()).forEach(packs::add);
        } catch (IOException e) {
            BabylonMod.LOGGER.warn("Could not list shaderpacks folder", e);
            return;
        }

        for (Path pack : packs) {
            try {
                patch(shaderpacks, pack);
            } catch (IOException | RuntimeException e) {
                BabylonMod.LOGGER.error("Failed to build Distant Horizons copy of shaderpack {}", pack.getFileName(), e);
            }
        }

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            for (String name : builtPacks) {
                client.inGameHud.getChatHud().addMessage(Text.literal("Babylon Mod: built a Distant Horizons compatible shaderpack, ")
                        .append(Text.literal(name).formatted(Formatting.GOLD))
                        .append(". Select it in Options > Video Settings > Shader Packs."));
            }
            builtPacks.clear();
        });
    }

    private static void patch(Path shaderpacks, Path source) throws IOException {
        String baseName = source.getFileName().toString().replaceFirst("\\.zip$", "");
        Path target = shaderpacks.resolve(baseName + SUFFIX);
        Path marker = target.resolve(MARKER);

        if (Files.isRegularFile(marker) && Files.readString(marker).trim().equals(PATCH_VERSION)) {
            return;
        }

        // Only ever delete a folder we created ourselves.
        if (Files.exists(target)) {
            if (!Files.isRegularFile(marker)) {
                BabylonMod.LOGGER.warn("{} exists but was not created by Babylon Mod, leaving it alone", target);
                return;
            }
            deleteTree(target);
        }

        if (Files.isDirectory(source)) {
            copyDirectory(source, target);
        } else {
            extractZip(source, target);
        }

        if (!Files.isDirectory(target.resolve("shaders"))) {
            deleteTree(target);
            throw new IOException("No shaders folder found in " + source.getFileName());
        }

        ModContainer mod = FabricLoader.getInstance().getModContainer(BabylonMod.MOD_ID).orElseThrow();
        for (String file : PATCH_FILES) {
            Optional<Path> resource = mod.findPath(PATCH_ROOT + "/" + file);
            if (resource.isEmpty()) {
                throw new IOException("Missing mod resource " + PATCH_ROOT + "/" + file);
            }
            Path out = target.resolve(file);
            Files.createDirectories(out.getParent());
            try (InputStream in = Files.newInputStream(resource.get())) {
                Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        patchFog(target.resolve(FOG_FILE));
        patchReflections(target.resolve(REFLECTION_FILE));
        addHazeOption(target.resolve("shaders"));
        addNearCutOption(target.resolve("shaders"));
        patchLeafLighting(target.resolve("shaders"));
        disableBlockClouds(target.resolve("shaders/shaders.properties"));
        addModBlocks(mod, target.resolve(BLOCKS_FILE));
        enableWavingLeaves(target.resolve(SETTINGS_FILE));
        enableLodShadows(target.resolve("shaders/shaders.properties"));

        // Carry the player's shader options over to the copy.
        Path options = shaderpacks.resolve(baseName + ".txt");
        Path targetOptions = shaderpacks.resolve(baseName + SUFFIX + ".txt");
        if (Files.isRegularFile(options) && !Files.exists(targetOptions)) {
            Files.copy(options, targetOptions);
        }

        Files.writeString(marker, PATCH_VERSION + "\n");
        BabylonMod.LOGGER.info("Built Distant Horizons compatible shaderpack '{}'. Select it in the Iris shader menu.",
                target.getFileName());
        builtPacks.add(target.getFileName().toString());
    }

    /** Points the border fog (Fog1) at the DH render distance. Fog2 (haze) is left alone. */
    private static void patchFog(Path fogFile) throws IOException {
        if (!Files.isRegularFile(fogFile)) {
            BabylonMod.LOGGER.warn("{} not found, LODs will sit behind the pack's border fog", FOG_FILE);
            return;
        }

        String fog = Files.readString(fogFile, StandardCharsets.UTF_8);
        int fog2 = fog.indexOf("vec3 Fog2(");
        String fog1 = fog2 < 0 ? "" : fog.substring(0, fog2);
        String patched = fog1.replace("/ far *", "/ fog1Far *");

        if (patched.equals(fog1)) {
            BabylonMod.LOGGER.warn("Unexpected contents in {}, LODs will sit behind the pack's border fog", FOG_FILE);
            return;
        }

        // Only the first match: that is the Overworld branch of Fog1.
        int curve = patched.indexOf(FOG_CURVE);
        if (curve >= 0) {
            patched = patched.substring(0, curve) + HAZE + patched.substring(curve + FOG_CURVE.length());
        } else {
            BabylonMod.LOGGER.warn("Unexpected fog curve in {}, distance haze not added", FOG_FILE);
        }

        Files.writeString(fogFile, FOG_HEADER + patched + fog.substring(fog2), StandardCharsets.UTF_8);
    }

    /** Adds LODs to the reflections of the pack's own water, which otherwise reflects them as sky. */
    private static void patchReflections(Path reflectionFile) throws IOException {
        String reflections = Files.isRegularFile(reflectionFile) ? Files.readString(reflectionFile, StandardCharsets.UTF_8) : "";
        int end = reflections.lastIndexOf(REFLECTION_RETURN);
        if (end < 0 || !reflections.contains("vec4 SimpleReflection(vec3 viewPos, vec3 normal, float dither")) {
            BabylonMod.LOGGER.warn("Unexpected contents in {}, nearby water will not reflect LODs", REFLECTION_FILE);
            return;
        }

        Files.writeString(reflectionFile, REFLECTION_HEADER + reflections.substring(0, end) + REFLECTION_LODS
                + reflections.substring(end + REFLECTION_RETURN.length()), StandardCharsets.UTF_8);
    }

    /** Puts the haze strength slider in the pack's Fog Settings screen. */
    private static void addHazeOption(Path shaders) throws IOException {
        addOption(shaders, "FOG", "DH_HAZE", "Distant Horizons Haze",
                "Babylon Mod: strength of the haze that builds up out to the Distant Horizons render distance."
                        + " 0 turns it off.");
    }

    /** Puts the slider for how far out LODs are removed in the pack's World screen. The setting itself is in program/dh.glsl. */
    private static void addNearCutOption(Path shaders) throws IOException {
        addOption(shaders, "WORLD", "DH_NEAR_CUT", "Distant Horizons Near Cut",
                "Babylon Mod: how much of the render distance has its distant terrain removed. Higher hides the"
                        + " solid blocks that show behind battlements and arches further out, but shows chunks loading"
                        + " in when you move fast. 0 removes nothing, 1 removes it up to two chunks short of the"
                        + " render distance.");
    }

    /** Fades the see-through lighting of leaves out with distance, with a slider next to the pack's subsurface options. */
    private static void patchLeafLighting(Path shaders) throws IOException {
        Path lightingFile = shaders.getParent().resolve(LIGHTING_FILE);
        String lighting = Files.isRegularFile(lightingFile) ? Files.readString(lightingFile, StandardCharsets.UTF_8) : "";
        int anchor = lighting.indexOf(LIGHTING_ANCHOR);
        if (anchor < 0 || !lighting.contains("float lViewPos")) {
            BabylonMod.LOGGER.warn("Unexpected contents in {}, distant leaves will stay overly bright", LIGHTING_FILE);
            return;
        }

        Files.writeString(lightingFile, LIGHTING_HEADER + lighting.substring(0, anchor) + LIGHTING_FADE
                + lighting.substring(anchor + LIGHTING_ANCHOR.length()), StandardCharsets.UTF_8);
        addOption(shaders, "SUBSURFACE", "LEAF_GLOW_DISTANCE", "Leaf Scatter Distance",
                "Babylon Mod: distance in blocks at which leaves stop letting sunlight through. Further away their"
                        + " shadows are too blurred to hold the effect back and trees turn bright green."
                        + " 1024 leaves the pack as it was.");
    }

    /** Adds a slider for one of our settings to a screen of the pack's settings menu. */
    private static void addOption(Path shaders, String screen, String option, String label, String comment)
            throws IOException {
        Path properties = shaders.resolve("shaders.properties");
        if (Files.isRegularFile(properties)) {
            String text = Files.readString(properties, StandardCharsets.UTF_8);
            text = text.replaceFirst("(?m)^([ \\t]*screen\\." + screen + "[ \\t]*=.*?)[ \\t]*$", "$1 " + option);
            text = text.replaceFirst("(?m)^([ \\t]*sliders[ \\t]*=.*?)[ \\t]*$", "$1 " + option);
            Files.writeString(properties, text, StandardCharsets.UTF_8);
        }

        Path lang = shaders.resolve("lang/en_US.lang");
        if (Files.isRegularFile(lang)) {
            Files.writeString(lang, Files.readString(lang, StandardCharsets.UTF_8)
                    + "\noption." + option + "=" + label
                    + "\noption." + option + ".comment=" + comment + "\n",
                    StandardCharsets.UTF_8);
        }
    }

    /**
     * Turns off both kinds of block clouds, which cannot be drawn correctly over LODs:
     * - vanilla clouds, which the pack forces on with clouds=fancy and which render as black slabs;
     * - DH's own far clouds, which need a dh_generic program the pack does not have.
     * The pack's own shader clouds (the CLOUDS option) are drawn with the sky and still work.
     */
    private static void disableBlockClouds(Path properties) throws IOException {
        String existing = Files.isRegularFile(properties) ? Files.readString(properties, StandardCharsets.UTF_8) : "";
        existing = existing.replaceAll("(?m)^[ \t]*clouds[ \t]*=.*$", "");
        Files.writeString(properties,
                existing + "\n# Babylon Mod: block clouds do not work over Distant Horizons LODs\nclouds=off\ndhClouds=off\n",
                StandardCharsets.UTF_8);
    }

    /**
     * Lists the mod's blocks under the pack's block IDs. The pack decides what sways, what lets
     * light through and which material a block has purely from the names in block.properties, so
     * without this the mod's foliage is lit like stone and never moves.
     */
    private static void addModBlocks(ModContainer mod, Path blocksFile) throws IOException {
        Optional<Path> resource = mod.findPath(PATCH_ROOT + "/" + BLOCK_ADDITIONS);
        if (resource.isEmpty()) {
            throw new IOException("Missing mod resource " + PATCH_ROOT + "/" + BLOCK_ADDITIONS);
        }
        if (!Files.isRegularFile(blocksFile)) {
            BabylonMod.LOGGER.warn("{} not found, mod plants will not sway or be lit as foliage", BLOCKS_FILE);
            return;
        }

        List<String> lines = new ArrayList<>(Files.readAllLines(blocksFile, StandardCharsets.UTF_8));
        for (String addition : Files.readAllLines(resource.get(), StandardCharsets.UTF_8)) {
            int equals = addition.indexOf('=');
            if (addition.startsWith("#") || equals < 0) {
                continue;
            }
            String key = "block." + addition.substring(0, equals).trim();

            // Only the first match: that is the branch for current Minecraft versions.
            int index = -1;
            for (int i = 0; i < lines.size() && index < 0; i++) {
                String line = lines.get(i);
                if (line.startsWith(key) && line.substring(key.length()).trim().startsWith("=")) {
                    index = i;
                }
            }
            if (index < 0) {
                BabylonMod.LOGGER.warn("No {} in {}, skipping the mod blocks for it", key, BLOCKS_FILE);
                continue;
            }

            StringBuilder line = new StringBuilder(lines.get(index).stripTrailing());
            List<String> listed = List.of(line.substring(line.indexOf("=") + 1).trim().split("\\s+"));
            for (String block : addition.substring(equals + 1).trim().split("\\s+")) {
                // The player may have added some by hand already.
                if (!block.isEmpty() && !listed.contains(block)) {
                    line.append(' ').append(block);
                }
            }
            lines.set(index, line.toString());
        }
        Files.writeString(blocksFile, String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
    }

    /** Waving leaves are off by default in the pack. The player can still turn them off in its settings. */
    private static void enableWavingLeaves(Path settingsFile) throws IOException {
        String settings = Files.isRegularFile(settingsFile) ? Files.readString(settingsFile, StandardCharsets.UTF_8) : "";
        String patched = settings.replaceFirst("(?m)^([ \\t]*)//[ \\t]*(#define WAVING_LEAVES\\b)", "$1$2");
        if (patched.equals(settings)) {
            BabylonMod.LOGGER.warn("Unexpected contents in {}, leaves will not sway unless turned on in the pack's settings",
                    SETTINGS_FILE);
            return;
        }
        Files.writeString(settingsFile, patched, StandardCharsets.UTF_8);
    }

    /**
     * Makes dh_shadow follow the pack's own shadow toggle.
     *
     * dhShadow.enabled is deliberately left unset. Iris draws LODs into the shadow map either
     * way once dh_shadow exists, but with it set to true Iris culls the shadow pass against
     * DH's projection, whose near plane is far from the camera, and the vanilla chunks close
     * to the player drop out of the shadow map depending on where the camera points.
     */
    private static void enableLodShadows(Path properties) throws IOException {
        String existing = Files.isRegularFile(properties) ? Files.readString(properties, StandardCharsets.UTF_8) : "";
        Files.writeString(properties,
                existing + "\n# Babylon Mod: Distant Horizons LODs cast shadows\nprogram.dh_shadow.enabled=SHADOWS\n",
                StandardCharsets.UTF_8);
    }

    private static boolean skip(String relativePath) {
        String name = relativePath.substring(relativePath.lastIndexOf('/') + 1);
        // Leftovers from hand-installed DH patches; ours replace them.
        return name.endsWith(".bak") || (relativePath.equals("shaders/" + name) && name.startsWith("dh_"));
    }

    private static void copyDirectory(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                String relative = source.relativize(file).toString().replace('\\', '/');
                if (!skip(relative)) {
                    Files.copy(file, target.resolve(relative));
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void extractZip(Path source, Path target) throws IOException {
        try (ZipFile zip = new ZipFile(source.toFile())) {
            // Packs are zipped either with shaders/ at the root or inside one wrapper folder.
            String prefix = null;
            for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements();) {
                String name = e.nextElement().getName();
                int index = name.indexOf("shaders/");
                if (index >= 0 && (index == 0 || name.charAt(index - 1) == '/')
                        && (prefix == null || index < prefix.length())) {
                    prefix = name.substring(0, index);
                }
            }
            if (prefix == null) {
                throw new IOException("No shaders folder found in " + source.getFileName());
            }

            Path root = target.toAbsolutePath().normalize();
            for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements();) {
                ZipEntry entry = e.nextElement();
                if (!entry.getName().startsWith(prefix)) {
                    continue;
                }
                String relative = entry.getName().substring(prefix.length());
                Path out = root.resolve(relative).normalize();
                if (relative.isEmpty() || !out.startsWith(root) || skip(relative)) {
                    continue;
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    try (InputStream in = zip.getInputStream(entry)) {
                        Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        }
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
