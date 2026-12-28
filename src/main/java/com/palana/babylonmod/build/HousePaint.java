package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Ground a player has marked with the plot brush, for the house wand to fit a house into.
 * Nothing is placed in the world: the marks are kept here per player, and every change is sent
 * to that player's client, which draws them over the ground.
 *
 * A column is stored as its x and z packed into a long, with the height of its ground block.
 */
public final class HousePaint {
    /** What a {@link HouseNetworking#PAINT_SYNC} message does with the columns it carries. */
    public static final int ADD = 0, REMOVE = 1, REPLACE = 2, REPLACE_KEPT = 3;

    private static final int MAX_COLUMNS = 16000;
    /** Dabs this close together in time are one stroke, and the ground between them is filled in. */
    private static final int STROKE_TICKS = 4;
    private static final int MAX_STROKE_LENGTH = 64;

    private static final class State {
        RegistryKey<World> dimension;
        final Map<Long, Integer> columns = new HashMap<>();
        /** Painted ground the last house left empty, shown so the player can see what a reroll may use. */
        Map<Long, Integer> kept = Map.of();
        BlockPos lastDab;
        int lastDabTick;
        boolean lastErase;
    }

    private static final Map<UUID, State> BY_PLAYER = new ConcurrentHashMap<>();

    private HousePaint() {
    }

    public static void forgetAll() {
        BY_PLAYER.clear();
    }

    /** Ctrl+Z with the plot brush: takes away all the player's paint, and what the last house left showing. */
    public static void clear(ServerPlayerEntity player) {
        State state = BY_PLAYER.get(player.getUuid());
        boolean any = state != null && (!state.columns.isEmpty() || !state.kept.isEmpty());
        if (any) {
            state.columns.clear();
            state.kept = Map.of();
            state.lastDab = null;
        }
        // Sent even when the server has none, in case the client is still showing some.
        send(player, REPLACE, Map.of());
        send(player, REPLACE_KEPT, Map.of());
        player.sendMessage(Text.literal(any ? "Plot paint cleared." : "No plot paint to clear.").formatted(Formatting.GOLD), true);
    }

    static long key(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    /** Sends a player everything they have painted, for a client that has just joined. */
    public static void resend(ServerPlayerEntity player) {
        State state = BY_PLAYER.get(player.getUuid());
        boolean here = state != null && state.dimension == player.getWorld().getRegistryKey();
        send(player, REPLACE, here ? state.columns : Map.of());
        send(player, REPLACE_KEPT, here ? state.kept : Map.of());
    }

    /**
     * The brush at the block the player is aiming at. The client sends one of these every tick
     * the button is held, and the ground between two in a row is painted too, so a fast sweep
     * leaves a solid stroke.
     */
    public static void paint(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean erase) {
        State state = BY_PLAYER.computeIfAbsent(player.getUuid(), id -> new State());
        if (state.dimension != world.getRegistryKey()) {
            state.columns.clear();
            state.dimension = world.getRegistryKey();
            state.lastDab = null;
            send(player, REPLACE, state.columns);
        }
        if (!state.kept.isEmpty()) {
            state.kept = Map.of(); // painting again means the player has moved on from the last house
            send(player, REPLACE_KEPT, state.kept);
        }

        int radius = HouseSettings.of(player.getUuid()).brushSize();
        int tick = world.getServer().getTicks();
        Map<Long, Integer> changed = new HashMap<>();
        BlockPos from = state.lastDab;
        boolean sameStroke = from != null && tick - state.lastDabTick <= STROKE_TICKS && state.lastErase == erase
                && from.getManhattanDistance(pos) <= MAX_STROKE_LENGTH;
        if (sameStroke && !from.equals(pos)) {
            int steps = Math.max(Math.abs(pos.getX() - from.getX()), Math.abs(pos.getZ() - from.getZ()));
            for (int step = 1; step < steps; step++) {
                double part = step / (double) steps;
                dab(world, state, new BlockPos((int) Math.round(from.getX() + (pos.getX() - from.getX()) * part),
                        (int) Math.round(from.getY() + (pos.getY() - from.getY()) * part),
                        (int) Math.round(from.getZ() + (pos.getZ() - from.getZ()) * part)), radius, erase, changed);
            }
        }
        boolean full = dab(world, state, pos, radius, erase, changed);
        state.lastDab = pos;
        state.lastDabTick = tick;
        state.lastErase = erase;

        if (!changed.isEmpty()) {
            send(player, erase ? REMOVE : ADD, changed);
        }
        if (full) {
            tell(player, "That is as much as can be painted at once. Build on some of it first.", true);
        } else if (!changed.isEmpty()) {
            tell(player, state.columns.size() + " blocks painted. Click the paint with the House, Farm or Decor Wand.", false);
        }
    }

    /** One round dab. Returns true if the player has run out of paint. */
    private static boolean dab(ServerWorld world, State state, BlockPos pos, int radius, boolean erase, Map<Long, Integer> changed) {
        BlockPos.Mutable probe = new BlockPos.Mutable();
        boolean full = false;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + radius) {
                    continue;
                }
                int x = pos.getX() + dx, z = pos.getZ() + dz;
                long key = key(x, z);
                if (erase) {
                    Integer was = state.columns.remove(key);
                    if (was != null) {
                        changed.put(key, was);
                    }
                    continue;
                }
                if (state.columns.containsKey(key)) {
                    continue;
                }
                if (state.columns.size() >= MAX_COLUMNS) {
                    full = true;
                    continue;
                }
                // The ground here: the highest thing to stand on within a few blocks of the aim.
                for (int y = pos.getY() + 3; y >= pos.getY() - 3; y--) {
                    probe.set(x, y, z);
                    if (world.getBlockState(probe).getCollisionShape(world, probe).isEmpty()) {
                        continue;
                    }
                    probe.set(x, y + 1, z);
                    if (world.getBlockState(probe).getCollisionShape(world, probe).isEmpty()) {
                        state.columns.put(key, y);
                        changed.put(key, y);
                    }
                    break;
                }
            }
        }
        return full;
    }

    /**
     * The painted area that includes this column, taken out of the player's paint, or null if
     * the column is not painted. An area is all the paint joined edge to edge.
     */
    static Map<Long, Integer> takeAreaAt(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        State state = BY_PLAYER.get(player.getUuid());
        if (state == null || state.dimension != world.getRegistryKey()) {
            return null;
        }
        Integer ground = state.columns.remove(key(pos.getX(), pos.getZ()));
        if (ground == null) {
            return null;
        }
        Map<Long, Integer> area = new HashMap<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        area.put(key(pos.getX(), pos.getZ()), ground);
        queue.add(new int[] { pos.getX(), pos.getZ() });
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int i = 0; i < 4; i++) {
                int x = at[0] + HousePlan.DX[i], z = at[1] + HousePlan.DZ[i];
                Integer y = state.columns.remove(key(x, z));
                if (y != null) {
                    area.put(key(x, z), y);
                    queue.add(new int[] { x, z });
                }
            }
        }
        send(player, REMOVE, area);
        return area;
    }

    /** Puts an area back as paint, after the house built on it was removed. */
    static void giveBack(ServerPlayerEntity player, RegistryKey<World> dimension, Map<Long, Integer> area) {
        State state = BY_PLAYER.computeIfAbsent(player.getUuid(), id -> new State());
        if (state.dimension != dimension) {
            state.columns.clear();
            state.dimension = dimension;
        }
        state.columns.putAll(area);
        state.kept = Map.of();
        if (player.getWorld().getRegistryKey() == dimension) {
            send(player, REPLACE, state.columns);
            send(player, REPLACE_KEPT, state.kept);
        }
    }

    static void showKept(ServerPlayerEntity player, RegistryKey<World> dimension, Map<Long, Integer> kept) {
        State state = BY_PLAYER.computeIfAbsent(player.getUuid(), id -> new State());
        if (state.dimension != dimension) {
            state.columns.clear();
            state.dimension = dimension;
        }
        state.kept = kept;
        send(player, REPLACE_KEPT, kept);
    }

    private static void send(ServerPlayerEntity player, int kind, Map<Long, Integer> columns) {
        if (!ServerPlayNetworking.canSend(player, HouseNetworking.PAINT_SYNC)) {
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(kind);
        buf.writeVarInt(columns.size());
        for (Map.Entry<Long, Integer> column : columns.entrySet()) {
            buf.writeLong(column.getKey());
            buf.writeInt(column.getValue());
        }
        ServerPlayNetworking.send(player, HouseNetworking.PAINT_SYNC, buf);
    }

    private static void tell(ServerPlayerEntity player, String message, boolean problem) {
        player.sendMessage(Text.literal(message).formatted(problem ? Formatting.RED : Formatting.AQUA), true);
    }
}
