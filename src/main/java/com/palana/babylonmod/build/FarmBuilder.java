package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;
import com.palana.babylonmod.block.custom.ModWheatBlock;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Turns ground painted with the plot brush into a field: lines of coarse dirt at an angle, with
 * grass between them and round the edge, and wheat on the dirt. Remembers what was there before
 * so the same field can be done again with other settings or put back.
 */
public final class FarmBuilder {
    private static final int MAX_REMEMBERED = 40;
    /** Changes blocks without letting their neighbours react. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    /** One field the wand has made. */
    private static final class Field {
        RegistryKey<World> dimension;
        /** The painted columns: x and z packed as in {@link HousePaint}, with the ground height. */
        Map<Long, Integer> area;
        /** The world as it was before the field. */
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
    }

    private static final Map<UUID, ArrayDeque<Field>> REMEMBERED = new ConcurrentHashMap<>();

    private FarmBuilder() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** The farm wand: fill painted ground, fill a field again with the current settings, or with sneak put the ground back. */
    public static void useWand(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean sneaking) {
        ArrayDeque<Field> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
        Field field = find(list, world, pos);

        if (sneaking) {
            if (field == null) {
                tell(player, "No field here that the wand remembers.", true);
                return;
            }
            list.remove(field);
            remove(player, world, field);
            tell(player, "Field removed, paint is back.", false);
            return;
        }

        if (field == null) {
            Map<Long, Integer> area = HousePaint.takeAreaAt(player, world, pos);
            if (area == null) {
                tell(player, "Paint the field's ground with the plot brush first, then click the paint.", true);
                return;
            }
            field = new Field();
            field.dimension = world.getRegistryKey();
            field.area = area;
            while (list.size() >= MAX_REMEMBERED) {
                list.pollLast();
            }
        } else {
            list.remove(field);
            restore(world, field);
        }
        list.addFirst(field); // the most recent is the one Ctrl+Z takes back

        FarmSettings settings = FarmSettings.of(player.getUuid());
        int planted = fill(world, field, settings, new Random(world.getRandom().nextLong()));
        tell(player, "Field of " + field.area.size() + " blocks at " + settings.angle() + " degrees"
                + (settings.crops() ? ", " + planted + " wheat" : "")
                + ". Click it again to redo it with the current settings.", false);
    }

    /** Ctrl+Z: takes back the field made or changed most recently. */
    public static void undoLast(ServerPlayerEntity player) {
        ArrayDeque<Field> list = REMEMBERED.get(player.getUuid());
        Field field = list == null ? null : list.pollFirst();
        if (field == null) {
            tell(player, "No field left to undo.", true);
            return;
        }
        ServerWorld world = player.getServer().getWorld(field.dimension);
        if (world != null) {
            remove(player, world, field);
        }
        tell(player, "Field removed, paint is back." + (list.isEmpty() ? "" : " " + list.size() + " more can be undone."), false);
    }

    private static Field find(ArrayDeque<Field> list, ServerWorld world, BlockPos pos) {
        long key = HousePaint.key(pos.getX(), pos.getZ());
        for (Field field : list) {
            if (field.dimension == world.getRegistryKey() && field.area.containsKey(key)) {
                return field;
            }
        }
        return null;
    }

    private static void remove(ServerPlayerEntity player, ServerWorld world, Field field) {
        restore(world, field);
        HousePaint.giveBack(player, field.dimension, field.area);
    }

    private static void restore(ServerWorld world, Field field) {
        for (Map.Entry<BlockPos, BlockState> was : field.original.entrySet()) {
            world.setBlockState(was.getKey(), was.getValue(), QUIET);
        }
    }

    /** Lays the field out. Returns how many wheat plants went in. */
    private static int fill(ServerWorld world, Field field, FarmSettings settings, Random random) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        for (long key : field.area.keySet()) {
            minX = Math.min(minX, BlockPos.unpackLongX(key));
            minZ = Math.min(minZ, BlockPos.unpackLongZ(key));
        }

        // Distance across the lines, measured along whichever axis the lines are further from,
        // so that a line is always a whole number of blocks thick and 45 degrees is a clean diagonal.
        double radians = Math.toRadians(settings.angle());
        double cos = Math.cos(radians), sin = Math.sin(radians);
        double scale = Math.max(Math.abs(cos), Math.abs(sin));
        double perX = -sin / scale, perZ = cos / scale;
        int period = settings.lineWidth() + settings.gap();

        BlockState dirt = ModBlocks.COARSE_DIRT.getDefaultState();
        BlockState grass = ModBlocks.GRASS_TWO.getDefaultState();
        BlockState grassOne = ModBlocks.GRASS_ONE.getDefaultState();
        BlockState grassThree = ModBlocks.GRASS_THREE.getDefaultState();
        BlockState shortGrass = ModBlocks.BABYLON_SHORT_GRASS.getDefaultState();
        BlockState wheat = ModBlocks.BABYLON_WHEAT_CROP.getDefaultState();
        int planted = 0;

        for (Map.Entry<Long, Integer> column : field.area.entrySet()) {
            int x = BlockPos.unpackLongX(column.getKey()), z = BlockPos.unpackLongZ(column.getKey());
            BlockPos ground = new BlockPos(x, column.getValue(), z);

            double across = (x - minX) * perX + (z - minZ) * perZ + 1.0e-6;
            boolean line = across - Math.floor(across / period) * period < settings.lineWidth();
            if (line && onEdge(field.area, x, z)) {
                line = false; // a rim of grass, so no line runs out of the field
            }

            BlockPos above = ground.up();
            BlockState over = world.getBlockState(above);
            if (!line) {
                // Mostly grass_two, with the odd block of the other two grasses.
                int roll = random.nextInt(100);
                if (roll < settings.grassOneChance()) {
                    set(world, field, ground, grassOne);
                    if ((over.isAir() || over.isReplaceable()) && over.getFluidState().isEmpty()) {
                        set(world, field, above, shortGrass);
                    }
                } else {
                    set(world, field, ground, roll < settings.grassOneChance() + settings.grassThreeChance() ? grassThree : grass);
                }
                continue;
            }
            set(world, field, ground, dirt);
            if (settings.crops() && (over.isAir() || over.isReplaceable())
                    && over.getFluidState().isEmpty() && random.nextInt(100) < settings.coverage()) {
                int age = settings.minAge() + random.nextInt(settings.maxAge() - settings.minAge() + 1);
                set(world, field, above, wheat.with(ModWheatBlock.AGE, age));
                planted++;
            }
        }
        return planted;
    }

    /** True if any of the eight columns round this one is not part of the field. */
    private static boolean onEdge(Map<Long, Integer> area, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && !area.containsKey(HousePaint.key(x + dx, z + dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void set(ServerWorld world, Field field, BlockPos pos, BlockState state) {
        field.original.putIfAbsent(pos, world.getBlockState(pos));
        world.setBlockState(pos, state, QUIET);
    }

    private static void tell(ServerPlayerEntity player, String message, boolean problem) {
        player.sendMessage(Text.literal(message).formatted(problem ? Formatting.RED : Formatting.GOLD), true);
    }
}
