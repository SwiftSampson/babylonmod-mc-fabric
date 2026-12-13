package com.palana.babylonmod.build;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.PacketByteBuf;

/**
 * What a player has set on the house wand's settings screen. Kept per player on the server, and
 * sent again by the client every time it joins a world, so nothing here needs saving server side.
 *
 * The first four apply to every house. The rest only matter for houses made from painted ground:
 * {@code sectionSize} is the typical length of a section's side, the two chances are percentages,
 * and {@code brushSize} is how many blocks the plot brush reaches round the one aimed at.
 */
public record HouseSettings(int baseHeight, int windows, int doors, int mergeArea,
        int sectionSize, int courtyardChance, int roofedChance, int brushSize) {
    public static final int MIN_HEIGHT = 3, MAX_HEIGHT = 10;
    public static final int MAX_WINDOWS = 30;
    public static final int MAX_DOORS = 6;
    public static final int MAX_MERGE_AREA = 64;
    public static final int MIN_SECTION = 6, MAX_SECTION = 24;
    public static final int MAX_BRUSH = 6;

    public static final HouseSettings DEFAULT = new HouseSettings(4, 4, 0, 12, 10, 70, 30, 1);

    private static final Map<UUID, HouseSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public HouseSettings {
        baseHeight = clamp(baseHeight, MIN_HEIGHT, MAX_HEIGHT);
        windows = clamp(windows, 0, MAX_WINDOWS);
        doors = clamp(doors, 0, MAX_DOORS);
        mergeArea = clamp(mergeArea, 0, MAX_MERGE_AREA);
        sectionSize = clamp(sectionSize, MIN_SECTION, MAX_SECTION);
        courtyardChance = clamp(courtyardChance, 0, 100);
        roofedChance = clamp(roofedChance, 0, 100);
        brushSize = clamp(brushSize, 0, MAX_BRUSH);
    }

    public static HouseSettings of(UUID player) {
        return BY_PLAYER.getOrDefault(player, DEFAULT);
    }

    public static void set(UUID player, HouseSettings settings) {
        BY_PLAYER.put(player, settings);
    }

    public void write(PacketByteBuf buf) {
        buf.writeVarInt(baseHeight);
        buf.writeVarInt(windows);
        buf.writeVarInt(doors);
        buf.writeVarInt(mergeArea);
        buf.writeVarInt(sectionSize);
        buf.writeVarInt(courtyardChance);
        buf.writeVarInt(roofedChance);
        buf.writeVarInt(brushSize);
    }

    public static HouseSettings read(PacketByteBuf buf) {
        return new HouseSettings(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
