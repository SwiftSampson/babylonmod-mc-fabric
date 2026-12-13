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
 * 2 grass_three, 3 grass_two, 4 grass_one. It has two modes, each with its own set of values.
 * All the values are kept in one array so the two modes can be handled alike; the constants
 * below say where each one is.
 */
public record GradientSettings(int[] values) {
    public static final int ROAD = 0, RIVER = 1;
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
    public static final int COUNT = 19;

    public static final int MAX_WIDTH = 12, MAX_ROUGH = 8, MAX_BRUSH = 12, MIN_REACH = 8, MAX_REACH = 96;
    public static final int SCALE_STEP = 10, MAX_SCALE = 100;

    public static final GradientSettings DEFAULT = new GradientSettings(
            new int[] { ROAD, 2, 2, 2, 2, 2, 2, 1, 0, 4, 3, 3, 3, 3, 2, 1, 0, 48, MAX_SCALE });

    private static final Map<UUID, GradientSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public GradientSettings {
        int[] v = new int[COUNT];
        System.arraycopy(values, 0, v, 0, Math.min(values.length, COUNT));
        v[MODE] = v[MODE] == RIVER ? RIVER : ROAD;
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
        values = v;
    }

    public int get(int index) {
        return values[index];
    }

    public boolean river() {
        return values[MODE] == RIVER;
    }

    /** How far a band's edge wanders, in blocks. */
    public double roughness() {
        return values[river() ? RIVER_ROUGH : ROAD_ROUGH] / 2.0;
    }

    /** Whether the brush may only ever make ground sandier than it finds it. */
    public boolean onlySandier() {
        return values[river() ? RIVER_SANDIER : ROAD_SANDIER] != 0;
    }

    /** Whether {@code band} has been told to leave ground that is already {@code existing} alone. */
    public boolean keeps(int band, int existing) {
        return (values[river() ? RIVER_PROTECT : ROAD_PROTECT] & protectBit(band, existing)) != 0;
    }

    /**
     * How wide each band of a road is once the overall width has been applied: the sand's reach
     * from the middle first, then the four grass bands.
     *
     * <p>A narrow road has no room for every band, so the grass is treated as two pairs, the
     * sandy pair (grass_four, grass_three) and the grassy pair (grass_two, grass_one). A pair
     * never shrinks to less than one block, and when it has room for less than two it is all
     * one grass: grass_three for the sandy pair, grass_two for the grassy one. The narrowest
     * road is therefore one sand, one grass_three and one grass_two to each side; grass_four
     * next to so little sand made a narrow road look stark. Wider, each pair is shared out
     * between its two grasses.
     */
    public double[] roadWidths() {
        double scale = values[ROAD_SCALE] / 100.0;
        double[] width = new double[BANDS];
        width[0] = values[ROAD_WIDTH] * scale;
        for (int first = 1; first < BANDS; first += 2) {
            int a = values[ROAD_WIDTH + first], b = values[ROAD_WIDTH + first + 1];
            if (a + b == 0) {
                continue;
            }
            double total = Math.max(1, (a + b) * scale);
            if (total < 2) {
                // grass_three is the second of its pair, grass_two the first of its own.
                boolean second = first == 1 ? b > 0 : a == 0;
                width[second ? first + 1 : first] = total;
            } else {
                width[first] = total * a / (a + b);
                width[first + 1] = total * b / (a + b);
            }
        }
        return width;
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
