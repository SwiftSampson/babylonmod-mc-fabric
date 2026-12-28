package com.palana.babylonmod.build;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.PacketByteBuf;

/**
 * What a player has set on the foliage tool's settings screen. Kept per player on the server,
 * and sent again by the client every time it joins a world.
 */
public record FoliageSettings(int[] values) {
    public static final int BUSHES = 0, HEDGES = 1, PLANTS = 2, GRASS = 3;

    /** Which mode the tool is in. */
    public static final int MODE = 0;
    /** Bushes: how far the brush reaches from the middle of the stroke, in blocks. */
    public static final int SIZE = 1;
    /** Bushes: how many bushes the brush leaves behind, 1 for a few to 10 for as many as fit. */
    public static final int DENSITY = 2;
    /** Bushes: the chance, in percent, that a bush is light foliage and not dark. */
    public static final int LIGHT = 3;
    /** Bushes: how often each of the four kinds of bush comes up, against the others. The first of four. */
    public static final int TYPE = 4;
    /** Hedges: 1 for dark foliage, 0 for light. */
    public static final int HEDGE_DARK = 8;
    /** Hedges: 1 to keep a stroke to a straight line north-south or east-west. */
    public static final int HEDGE_STRAIGHT = 9;
    /** Plants and flowers: the brush's reach, and how many plants it leaves behind, 1 to 20. */
    public static final int PLANT_SIZE = 10, PLANT_DENSITY = 11;
    /** Plants and flowers: how often each kind comes up, against the others: ferns, dandelions and daisies, other flowers. */
    public static final int PLANT_KIND = 12;
    /** Add grass: the brush's reach. */
    public static final int GRASS_SIZE = 15;
    public static final int COUNT = 16;
    public static final int TYPES = 4, PLANT_KINDS = 3;

    public static final int[] MIN = { 0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 1 };
    public static final int[] MAX = { 3, 12, 10, 100, 10, 10, 10, 10, 1, 1, 12, 20, 10, 10, 10, 64 };

    public static final FoliageSettings DEFAULT = new FoliageSettings(new int[] { BUSHES, 4, 4, 50, 5, 3, 3, 2, 0, 0, 4, 8, 5, 5, 5, 8 });

    private static final Map<UUID, FoliageSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public FoliageSettings {
        int[] clean = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            int value = i < values.length ? values[i] : DEFAULT.values[i];
            clean[i] = Math.max(MIN[i], Math.min(MAX[i], value));
        }
        values = clean;
    }

    public int get(int index) {
        return values[index];
    }

    public boolean plants() {
        return values[MODE] == PLANTS;
    }

    public boolean grass() {
        return values[MODE] == GRASS;
    }

    public boolean hedges() {
        return values[MODE] == HEDGES;
    }

    public static FoliageSettings of(UUID player) {
        return BY_PLAYER.getOrDefault(player, DEFAULT);
    }

    public static void set(UUID player, FoliageSettings settings) {
        BY_PLAYER.put(player, settings);
    }

    public void write(PacketByteBuf buf) {
        for (int value : values) {
            buf.writeVarInt(value);
        }
    }

    public static FoliageSettings read(PacketByteBuf buf) {
        int[] values = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            values[i] = buf.readVarInt();
        }
        return new FoliageSettings(values);
    }
}
