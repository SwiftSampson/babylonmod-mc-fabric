package com.palana.babylonmod.build;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.PacketByteBuf;

/**
 * What a player has set on the dock wand's settings screen. Kept per player on the server, and
 * sent again by the client every time it joins a world.
 */
public record DockSettings(int[] values) {
    /** Chance, in percent, that a tower gets docks on both sides and not just one. */
    public static final int BOTH_SIDES = 0;
    /** How far the brick quay comes out from the tower, in blocks. */
    public static final int QUAY_DEPTH = 1;
    /** The most decks one side gets: one, or a second half a block lower than the first. */
    public static final int MAX_DECKS = 2;
    /** Shortest and longest a deck may be, in blocks along the wall. */
    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 4;
    /** The deepest a deck may be, in blocks out from the wall. */
    public static final int MAX_DEPTH = 5;
    /** How many poles stand along the decks, in percent. */
    public static final int POLES = 6;
    public static final int COUNT = 7;

    public static final int[] MIN = { 0, 2, 1, 2, 2, 2, 0 };
    public static final int[] MAX = { 100, 4, 2, 8, 10, 4, 100 };

    public static final DockSettings DEFAULT = new DockSettings(new int[] { 75, 2, 2, 3, 5, 3, 50 });

    private static final Map<UUID, DockSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public DockSettings {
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

    public static DockSettings of(UUID player) {
        return BY_PLAYER.getOrDefault(player, DEFAULT);
    }

    public static void set(UUID player, DockSettings settings) {
        BY_PLAYER.put(player, settings);
    }

    public void write(PacketByteBuf buf) {
        for (int value : values) {
            buf.writeVarInt(value);
        }
    }

    public static DockSettings read(PacketByteBuf buf) {
        int[] values = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            values[i] = buf.readVarInt();
        }
        return new DockSettings(values);
    }
}
