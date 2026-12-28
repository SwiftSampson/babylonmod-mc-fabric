package com.palana.babylonmod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Tells Distant Horizons to leave certain mod blocks out of its distant terrain altogether.
 *
 * Distant Horizons has no way for another mod to ask for this, only a list of block names in its
 * settings file, so the names are added to that list before the game starts and Distant Horizons
 * reads it. Nothing else in the file is touched. On a first launch the file does not exist yet,
 * and the names go in on the launch after.
 *
 * This runs before Minecraft is loaded, so it must not use any Minecraft class.
 */
public class DistantHorizonsSetup implements PreLaunchEntrypoint {
    private static final Logger LOGGER = LoggerFactory.getLogger("babylonmod");
    /** Thin overlays that would otherwise tint, or stand as a solid block in front of, what they cover. */
    private static final String[] SKIPPED = { "babylonmod:lapis_flower_arch_facade",
            "babylonmod:lapis_flower_arch_straight_facade",
            "babylonmod:lime_gypsum_plaster_facade",
            "babylonmod:baked_brick_facade",
            "babylonmod:baked_bricks_bottom_dark_facade",
            "babylonmod:baked_bricks_bottom_fade_facade",
            "babylonmod:baked_bricks_top_fade_mud_top_facade",
            "babylonmod:baked_brick_arch_facade",
            "babylonmod:lime_gypsum_plaster_dark_facade",
            "babylonmod:lime_gypsum_plaster_bottom_fade_facade",
            "babylonmod:lime_gypsum_plaster_roof_facade",
            "babylonmod:lime_gypsum_plaster_arch_facade",
            "babylonmod:lime_gypsum_plaster_frieze_arch_facade",
            "babylonmod:lime_gypsum_plaster_frieze_facade",
            "babylonmod:lime_gypsum_plaster_frieze_upright_facade",
            "babylonmod:lime_gypsum_plaster_frieze_corner_facade",
            "babylonmod:reed_matting_ceiling",
            "babylonmod:cedar_rafter",
            "babylonmod:cedar_rafter_matting" };
    private static final Pattern LIST = Pattern.compile("(?m)^(\\s*ignoredRenderBlockCsv\\s*=\\s*\")([^\"\\r\\n]*)(\")");

    @Override
    public void onPreLaunch() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("DistantHorizons.toml");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Matcher match = LIST.matcher(text);
            if (!match.find()) {
                LOGGER.warn("Distant Horizons settings have no ignoredRenderBlockCsv line, mod blocks were not added to it");
                return;
            }
            List<String> names = new ArrayList<>();
            for (String name : match.group(2).split(",")) {
                if (!name.trim().isEmpty()) {
                    names.add(name.trim());
                }
            }
            boolean added = false;
            for (String name : SKIPPED) {
                if (!names.contains(name)) {
                    names.add(name);
                    added = true;
                }
            }
            if (added) {
                String line = match.group(1) + String.join(",", names) + match.group(3);
                text = text.substring(0, match.start()) + line + text.substring(match.end());
            }
            if (!added) {
                return;
            }
            Files.write(file, text.getBytes(StandardCharsets.UTF_8));
            LOGGER.info("Added {} to the blocks Distant Horizons leaves out", Arrays.toString(SKIPPED));
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not update the Distant Horizons settings", e);
        }
    }
}
