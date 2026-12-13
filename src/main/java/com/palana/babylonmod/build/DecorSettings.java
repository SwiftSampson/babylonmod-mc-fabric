package com.palana.babylonmod.build;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.PacketByteBuf;

/**
 * What a player has set on the decor wand's settings screen. Kept per player on the server, and
 * sent again by the client every time it joins a world.
 *
 * Everything is 0 to 100. {@code density} scales all the pieces that go along walls at once.
 * {@code doorAwning} is the chance each doorway gets an awning; the rest say how common each
 * piece is next to the others.
 */
public record DecorSettings(int density, int bush, int barrels, int crates, int table, int goods,
        int doorAwning, int awningStall, int canopyStall) {
    public static final DecorSettings DEFAULT = new DecorSettings(50, 40, 30, 30, 15, 10, 30, 0, 0);

    private static final Map<UUID, DecorSettings> BY_PLAYER = new ConcurrentHashMap<>();

    public DecorSettings {
        density = clamp(density);
        bush = clamp(bush);
        barrels = clamp(barrels);
        crates = clamp(crates);
        table = clamp(table);
        goods = clamp(goods);
        doorAwning = clamp(doorAwning);
        awningStall = clamp(awningStall);
        canopyStall = clamp(canopyStall);
    }

    public static DecorSettings of(UUID player) {
        return BY_PLAYER.getOrDefault(player, DEFAULT);
    }

    public static void set(UUID player, DecorSettings settings) {
        BY_PLAYER.put(player, settings);
    }

    public int[] values() {
        return new int[] { density, bush, barrels, crates, table, goods, doorAwning, awningStall, canopyStall };
    }

    public static DecorSettings of(int[] v) {
        return new DecorSettings(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]);
    }

    public void write(PacketByteBuf buf) {
        for (int value : values()) {
            buf.writeVarInt(value);
        }
    }

    public static DecorSettings read(PacketByteBuf buf) {
        int[] values = new int[9];
        for (int i = 0; i < values.length; i++) {
            values[i] = buf.readVarInt();
        }
        return of(values);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
