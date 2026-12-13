package com.palana.babylonmod.build;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.PacketByteBuf;

/**
 * What a player has set on the farm wand's settings screen. Kept per player on the server, and
 * sent again by the client every time it joins a world.
 *
 * {@code angle} is the direction the dirt lines run, in degrees: 0 is east to west, 90 north to
 * south. {@code lineWidth} and {@code gap} are in blocks. Each wheat plant gets an age picked at
 * random from {@code minAge} to {@code maxAge}, and {@code coverage} is the percentage of dirt
 * blocks that get a plant at all.
 * The two grass chances are percentages of the grass blocks: one for a {@code grass_one} block with
 * short grass on it, one for a {@code grass_three} block.
 */
public record FarmSettings(int angle, int lineWidth, int gap, boolean crops, int minAge, int maxAge, int coverage,
        int grassOneChance, int grassThreeChance) {
    public static final int ANGLE_STEP = 5, MAX_ANGLE = 175;
    public static final int MAX_WIDTH = 4;
    public static final int MAX_AGE = 7;

    public static final FarmSettings DEFAULT = new FarmSettings(0, 1, 1, true, 7, 7, 100, 0, 0);

    private static final Map<UUID, FarmSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public FarmSettings {
        angle = clamp(angle, 0, MAX_ANGLE) / ANGLE_STEP * ANGLE_STEP;
        lineWidth = clamp(lineWidth, 1, MAX_WIDTH);
        gap = clamp(gap, 1, MAX_WIDTH);
        minAge = clamp(minAge, 0, MAX_AGE);
        maxAge = clamp(maxAge, minAge, MAX_AGE);
        coverage = clamp(coverage, 0, 100);
        grassOneChance = clamp(grassOneChance, 0, 100);
        grassThreeChance = clamp(grassThreeChance, 0, 100 - grassOneChance);
    }

    public static FarmSettings of(UUID player) {
        return BY_PLAYER.getOrDefault(player, DEFAULT);
    }

    public static void set(UUID player, FarmSettings settings) {
        BY_PLAYER.put(player, settings);
    }

    public void write(PacketByteBuf buf) {
        buf.writeVarInt(angle);
        buf.writeVarInt(lineWidth);
        buf.writeVarInt(gap);
        buf.writeBoolean(crops);
        buf.writeVarInt(minAge);
        buf.writeVarInt(maxAge);
        buf.writeVarInt(coverage);
        buf.writeVarInt(grassOneChance);
        buf.writeVarInt(grassThreeChance);
    }

    public static FarmSettings read(PacketByteBuf buf) {
        return new FarmSettings(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
