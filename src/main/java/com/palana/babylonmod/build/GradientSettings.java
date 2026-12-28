package com.palana.babylonmod.build;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.PacketByteBuf;

/**
 * What a player has set on the terrain brush's settings screen. Kept per player on the server,
 * and sent again by the client every time it joins a world.
 *
 * The brush paints a gradient of five bands, numbered from the sandiest: 0 sand, 1 grass_four,
 * 2 grass_three, 3 grass_two, 4 grass_one. It has three modes, each with its own set of values.
 * All the values are kept in one array so the modes can be handled alike; the constants below
 * say where each one is.
 *
 * The third mode, grassify, paints the gradient the other way round: the mod's grass block
 * down the middle of the stroke, then grass_one, grass_two, grass_three and grass_four. Its
 * bands are numbered from the greenest, 0 for the grass block to 4 for grass_four.
 *
 * The fourth mode, detailing, is a line one block wide, or wider by its reach, with the rest of the gradient one
 * block wide to each side of it. Its level says how much of the gradient it uses: 5 is all of
 * it from sand out to grass_one, and each level less drops the sandiest block, down to 1,
 * which is a line of grass_one alone.
 *
 * The fifth mode, blend, lays nothing of its own. It smooths the ground it finds, so a hard
 * edge between grass and sand becomes a fade and holes of sand in the grass fill in.
 */
public record GradientSettings(int[] values) {
    public static final int ROAD = 0, RIVER = 1, GRASS = 2, DETAIL = 3, BLEND = 4;
    public static final int MODES = 5;
    /** The blocks a grassify band may find: the five of the gradient and the grass block. */
    public static final int GROUNDS = 6;
    public static final int BANDS = 5;

    /** Which mode the brush is in. */
    public static final int MODE = 0;
    /** Road: how far the sand reaches from the middle of the stroke, then the width of each grass band, in blocks. */
    public static final int ROAD_WIDTH = 1;
    public static final int ROAD_ROUGH = 6, ROAD_SANDIER = 7, ROAD_PROTECT = 8;
    /** River: how far the brush reaches to each side, then the width of each grass band from grass_four out. */
    public static final int RIVER_BRUSH = 9, RIVER_WIDTH = 10;
    public static final int RIVER_ROUGH = 14, RIVER_SANDIER = 15, RIVER_PROTECT = 16;
    /** River: how far from the brush to look for the shore. */
    public static final int RIVER_REACH = 17;
    /** Road: the whole road as a percentage of the widths above, for a narrower road with the same settings. */
    public static final int ROAD_SCALE = 18;
    /** Grassify: how far the grass block reaches from the middle, then the width of each band from grass_one out. */
    public static final int GRASS_WIDTH = 19;
    public static final int GRASS_ROUGH = 24, GRASS_GREENER = 25, GRASS_PROTECT = 26, GRASS_SCALE = 27;
    /** Grassify: one bit for each band that is switched off and left out of the gradient. */
    public static final int GRASS_OFF = 28;
    /** Grassify: how much of the grass block it lays gets short grass on top, in percent. */
    public static final int GRASS_TUFTS = 29;
    /** Detailing: how many blocks of the gradient it uses, 1 to 5, and how far its edges wander. */
    public static final int DETAIL_LEVEL = 30, DETAIL_ROUGH = 31;
    /**
     * Grassify: how many blocks of its gradient it uses, 1 to 5. Each level less drops the
     * greenest, the grass block first, down to 1, which is grass_four alone.
     */
    public static final int GRASS_LEVEL = 32;
    /**
     * Blend: how far the brush reaches from the stroke, how far round a block it looks for the
     * ground to average, and how much it scatters the blocks it lays.
     */
    public static final int BLEND_RADIUS = 33, BLEND_SMOOTH = 34, BLEND_SCATTER = 35;
    /** Blend: how much of the grass block under the brush gets short grass on top, in percent. */
    public static final int BLEND_TUFTS = 36;
    /** Detailing: how far the line reaches to each side of the stroke, in blocks. 0 is a line one block wide. */
    public static final int DETAIL_REACH = 37;
    /**
     * Detailing: how evenly the brush is shared out between the blocks of its gradient, in
     * percent. At 0 the line has all of it but one block for each grass to each side. At 100
     * every block of the gradient is as wide as the line, and the brush is no wider for it.
     */
    public static final int DETAIL_SPREAD = 38;
    public static final int COUNT = 39;

    public static final int MAX_WIDTH = 12, MAX_ROUGH = 8, MAX_BRUSH = 12, MIN_REACH = 8, MAX_REACH = 96;
    public static final int MAX_DETAIL_REACH = 16;
    public static final int MIN_BLEND_RADIUS = 2, MAX_BLEND_RADIUS = 32, MAX_SMOOTH = 12, MAX_SCATTER = 8;
    public static final int SCALE_STEP = 10, MAX_SCALE = 100;

    public static final GradientSettings DEFAULT = new GradientSettings(
            new int[] { ROAD, 2, 2, 2, 2, 2, 2, 1, 0, 4, 3, 3, 3, 3, 2, 1, 0, 48, MAX_SCALE,
                    2, 2, 2, 2, 2, 2, 1, 0, MAX_SCALE, 0, 100, BANDS, 1, BANDS, 16, 6, 4, 100, 0, 0 });

    private static final Map<UUID, GradientSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public GradientSettings {
        int[] v = new int[COUNT];
        System.arraycopy(values, 0, v, 0, Math.min(values.length, COUNT));
        v[MODE] = v[MODE] == RIVER || v[MODE] == GRASS || v[MODE] == DETAIL || v[MODE] == BLEND ? v[MODE] : ROAD;
        v[BLEND_TUFTS] = clamp(v[BLEND_TUFTS], 0, 100) / 10 * 10;
        v[BLEND_RADIUS] = clamp(v[BLEND_RADIUS], MIN_BLEND_RADIUS, MAX_BLEND_RADIUS);
        v[BLEND_SMOOTH] = clamp(v[BLEND_SMOOTH], 1, MAX_SMOOTH);
        v[BLEND_SCATTER] = clamp(v[BLEND_SCATTER], 0, MAX_SCATTER);
        v[DETAIL_LEVEL] = clamp(v[DETAIL_LEVEL], 1, BANDS);
        v[GRASS_LEVEL] = clamp(v[GRASS_LEVEL], 1, BANDS);
        v[DETAIL_ROUGH] = clamp(v[DETAIL_ROUGH], 0, MAX_ROUGH);
        v[DETAIL_REACH] = clamp(v[DETAIL_REACH], 0, MAX_DETAIL_REACH);
        v[DETAIL_SPREAD] = clamp(v[DETAIL_SPREAD], 0, 100) / 10 * 10;
        for (int i = 0; i < BANDS; i++) {
            v[ROAD_WIDTH + i] = clamp(v[ROAD_WIDTH + i], 0, MAX_WIDTH);
        }
        for (int i = 0; i < BANDS - 1; i++) {
            v[RIVER_WIDTH + i] = clamp(v[RIVER_WIDTH + i], 0, MAX_WIDTH);
        }
        v[ROAD_ROUGH] = clamp(v[ROAD_ROUGH], 0, MAX_ROUGH);
        v[RIVER_ROUGH] = clamp(v[RIVER_ROUGH], 0, MAX_ROUGH);
        v[ROAD_SANDIER] = v[ROAD_SANDIER] != 0 ? 1 : 0;
        v[RIVER_SANDIER] = v[RIVER_SANDIER] != 0 ? 1 : 0;
        v[ROAD_PROTECT] &= (1 << BANDS * BANDS) - 1;
        v[RIVER_PROTECT] &= (1 << BANDS * BANDS) - 1;
        v[RIVER_BRUSH] = clamp(v[RIVER_BRUSH], 1, MAX_BRUSH);
        v[RIVER_REACH] = clamp(v[RIVER_REACH], MIN_REACH, MAX_REACH);
        v[ROAD_SCALE] = clamp(v[ROAD_SCALE], SCALE_STEP, MAX_SCALE) / SCALE_STEP * SCALE_STEP;
        for (int i = 0; i < BANDS; i++) {
            v[GRASS_WIDTH + i] = clamp(v[GRASS_WIDTH + i], 0, MAX_WIDTH);
        }
        v[GRASS_ROUGH] = clamp(v[GRASS_ROUGH], 0, MAX_ROUGH);
        v[GRASS_GREENER] = v[GRASS_GREENER] != 0 ? 1 : 0;
        v[GRASS_PROTECT] &= (1 << BANDS * GROUNDS) - 1;
        v[GRASS_SCALE] = clamp(v[GRASS_SCALE], SCALE_STEP, MAX_SCALE) / SCALE_STEP * SCALE_STEP;
        v[GRASS_OFF] &= (1 << BANDS) - 1;
        v[GRASS_TUFTS] = clamp(v[GRASS_TUFTS], 0, 100) / 10 * 10;
        values = v;
    }

    public boolean blend() {
        return values[MODE] == BLEND;
    }

    public boolean grassify() {
        return values[MODE] == GRASS;
    }

    /** Grassify: whether the brush may only ever make ground greener than it finds it. */
    public boolean onlyGreener() {
        return values[GRASS_GREENER] != 0;
    }

    /**
     * Grassify: whether {@code band} has been told to leave ground alone that is already
     * {@code ground}, which is 0 for sand to 4 for grass_one and 5 for the grass block.
     */
    public boolean grassKeeps(int band, int ground) {
        return (values[GRASS_PROTECT] & grassProtectBit(band, ground)) != 0;
    }

    public static int grassProtectBit(int band, int ground) {
        return 1 << band * GROUNDS + ground;
    }

    /**
     * Grassify: how wide each band is once the overall width has been applied, the grass
     * block's reach from the middle first. A band that is switched off, or left out by the
     * level, is -1.
     */
    public double[] grassWidths() {
        double[] width = new double[BANDS];
        for (int band = 0; band < BANDS; band++) {
            width[band] = band < BANDS - values[GRASS_LEVEL] || (values[GRASS_OFF] & 1 << band) != 0 ? -1 : values[GRASS_WIDTH + band] * values[GRASS_SCALE] / 100.0;
        }
        return width;
    }

    public int get(int index) {
        return values[index];
    }

    public boolean detail() {
        return values[MODE] == DETAIL;
    }

    public boolean river() {
        return values[MODE] == RIVER;
    }

    /** How far a band's edge wanders, in blocks. */
    public double roughness() {
        return values[detail() ? DETAIL_ROUGH : grassify() ? GRASS_ROUGH : river() ? RIVER_ROUGH : ROAD_ROUGH] / 2.0;
    }

    /** Whether the brush may only ever make ground sandier than it finds it. */
    public boolean onlySandier() {
        return detail() || values[river() ? RIVER_SANDIER : ROAD_SANDIER] != 0;
    }

    /** Whether {@code band} has been told to leave ground that is already {@code existing} alone. */
    public boolean keeps(int band, int existing) {
        return !detail() && (values[river() ? RIVER_PROTECT : ROAD_PROTECT] & protectBit(band, existing)) != 0;
    }

    /**
     * The make-up of a road once the overall width has been applied: the sand's reach from the
     * middle, then for each of the two pairs of grasses its width and how much of it is the
     * pair's outermost grass. The sandy pair is grass_four and grass_three, and its outermost
     * grass is grass_four, next to the sand. The grassy pair is grass_two and grass_one, and
     * its outermost grass is grass_one, at the edge of the road.
     *
     * <p>A pair never shrinks to less than one block. The outermost grass of each pair has its
     * full share at an overall width of 100% and less and less of it below that, down to none
     * at 10%, so a narrow road fades out of grass_four and grass_one instead of losing them at
     * once. The narrowest road is one sand, one grass_three and one grass_two to each side.
     *
     * @return sand reach, sandy pair width, grass_four's share of it, grassy pair width, grass_one's share of it
     */
    public double[] roadPairs() {
        double scale = values[ROAD_SCALE] / 100.0;
        double fade = (values[ROAD_SCALE] - SCALE_STEP) / (double) (MAX_SCALE - SCALE_STEP);
        double[] result = new double[5];
        result[0] = values[ROAD_WIDTH] * scale;
        for (int pair = 0; pair < 2; pair++) {
            int inner = values[ROAD_WIDTH + 1 + pair * 2], outer = values[ROAD_WIDTH + 2 + pair * 2];
            int extreme = pair == 0 ? inner : outer, other = pair == 0 ? outer : inner;
            if (extreme + other == 0) {
                continue;
            }
            result[1 + pair * 2] = Math.max(1, (extreme + other) * scale);
            // With the other grass of the pair set to nothing, the pair is all its outermost grass.
            result[2 + pair * 2] = other == 0 ? 1 : fade * extreme / (extreme + other);
        }
        return result;
    }

    public static int protectBit(int band, int existing) {
        return 1 << band * BANDS + existing;
    }

    public static GradientSettings of(UUID player) {
        return BY_PLAYER.getOrDefault(player, DEFAULT);
    }

    public static void set(UUID player, GradientSettings settings) {
        BY_PLAYER.put(player, settings);
    }

    public void write(PacketByteBuf buf) {
        for (int value : values) {
            buf.writeVarInt(value);
        }
    }

    public static GradientSettings read(PacketByteBuf buf) {
        int[] values = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            values[i] = buf.readVarInt();
        }
        return new GradientSettings(values);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
