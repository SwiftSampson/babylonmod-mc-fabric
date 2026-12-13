package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The terrain brush: paints a gradient from sand through grass_four, grass_three and grass_two
 * to grass_one onto the ground, as a road with sand down the middle or as a river bank.
 *
 * <p>It keeps no record of what was painted before. By default a stroke only ever makes ground
 * sandier than it finds it, so the grass edge of a new road cannot cover the sand of an old one
 * however long ago the old one was painted. Within one stroke the same rule decides between
 * the many dabs that touch a block: the sandiest wins, which is what makes the bands follow the
 * line of the stroke.
 *
 * <p>It only paints over the five blocks of the gradient, the mod's grass block and its coarse
 * dirt, so paths, stone and buildings are safe from it.
 */
public final class GradientPainter {
    private static final int MAX_REMEMBERED = 40;
    /** A stroke that has had no dab for this many ticks is over, and the next dab starts a new one. */
    private static final int STROKE_GAP = 10;
    /** How far the ground may rise or fall from the height of the block the brush is on. */
    private static final int CLIMB = 8;
    /** Changes blocks without letting their neighbours react. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    /** One sweep of the brush, from pressing the button to letting go. */
    private static final class Stroke {
        RegistryKey<World> dimension;
        /** The world as it was before the stroke. */
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        /** The band each column has been given so far, by x and z packed as in {@link HousePaint}. */
        final Map<Long, Integer> band = new HashMap<>();
        BlockPos last;
        int lastTick;
    }

    private static final Map<UUID, ArrayDeque<Stroke>> REMEMBERED = new ConcurrentHashMap<>();

    private GradientPainter() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** One dab of the brush on {@code pos}. {@code first} is true when the button has just been pressed. */
    public static void paint(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean first) {
        GradientSettings settings = GradientSettings.of(player.getUuid());
        ArrayDeque<Stroke> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
        int tick = world.getServer().getTicks();
        Stroke stroke = list.peekFirst();
        if (first || stroke == null || stroke.dimension != world.getRegistryKey() || tick - stroke.lastTick > STROKE_GAP) {
            if (stroke != null && stroke.original.isEmpty()) {
                list.pollFirst(); // nothing came of the last one, so there is nothing to undo
            }
            stroke = new Stroke();
            stroke.dimension = world.getRegistryKey();
            list.addFirst(stroke);
            while (list.size() > MAX_REMEMBERED) {
                list.pollLast();
            }
        }
        // The brush is reported once a tick, so a quick sweep leaves gaps. Fill them in.
        BlockPos from = stroke.last == null || stroke.last.getSquaredDistance(pos) > 64 * 64 ? pos : stroke.last;
        stroke.last = pos;
        stroke.lastTick = tick;

        if (!settings.river()) {
            road(world, stroke, settings, from, pos);
            return;
        }
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(from.getSquaredDistance(pos))));
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            BlockPos at = new BlockPos((int) Math.round(from.getX() + (pos.getX() - from.getX()) * f),
                    (int) Math.round(from.getY() + (pos.getY() - from.getY()) * f),
                    (int) Math.round(from.getZ() + (pos.getZ() - from.getZ()) * f));
            if (!river(world, stroke, settings, at) && i == steps) {
                tell(player, "No sand or water within " + settings.get(GradientSettings.RIVER_REACH) + " blocks of the brush.");
            }
        }
    }

    /** Sand within its reach of the line from {@code a} to {@code b}, then the grass bands outside it. */
    private static void road(ServerWorld world, Stroke stroke, GradientSettings settings, BlockPos a, BlockPos b) {
        double[] edge = new double[GradientSettings.BANDS];
        double sum = 0.5; // so a reach of 0 is still a line of sand one block wide
        double[] width = settings.roadWidths();
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            sum += width[band];
            edge[band] = sum;
        }
        // A narrow road has narrow bands, and the full roughness would scatter them into each other.
        double rough = settings.roughness() * settings.get(GradientSettings.ROAD_SCALE) / 100.0;
        int reach = (int) Math.ceil(sum + rough);
        double ax = a.getX(), az = a.getZ(), bx = b.getX(), bz = b.getZ();
        double lengthSq = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);

        for (int x = Math.min(a.getX(), b.getX()) - reach; x <= Math.max(a.getX(), b.getX()) + reach; x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) - reach; z <= Math.max(a.getZ(), b.getZ()) + reach; z++) {
                double along = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * (bx - ax) + (z - az) * (bz - az)) / lengthSq));
                double distance = Math.hypot(x - (ax + (bx - ax) * along), z - (az + (bz - az) * along));
                distance = Math.max(0, distance + noise(x, z) * rough);
                for (int band = 0; band < GradientSettings.BANDS; band++) {
                    if (distance < edge[band] && (band == 0 || edge[band] > edge[band - 1])) {
                        int nearY = (int) Math.round(a.getY() + (b.getY() - a.getY()) * along);
                        apply(world, stroke, settings, x, z, nearY, band);
                        break;
                    }
                }
            }
        }
    }

    /**
     * The brush marks the outer edge of the bank. From there towards the nearest sand or water
     * go grass_one, grass_two, grass_three and grass_four, and whatever is left between them
     * and the shore becomes sand. False if there is no shore in reach.
     */
    private static boolean river(ServerWorld world, Stroke stroke, GradientSettings settings, BlockPos at) {
        if (isShore(world, at.getX(), at.getZ(), at.getY())) {
            return true; // the brush is on the beach itself
        }
        BlockPos shore = nearestShore(world, at, settings.get(GradientSettings.RIVER_REACH));
        if (shore == null) {
            return false;
        }
        double length = Math.hypot(shore.getX() - at.getX(), shore.getZ() - at.getZ());
        double ux = (shore.getX() - at.getX()) / length, uz = (shore.getZ() - at.getZ()) / length;
        // From the brush inwards: grass_one first, grass_four last.
        double[] edge = new double[GradientSettings.BANDS];
        double sum = 0;
        for (int band = GradientSettings.BANDS - 1; band >= 1; band--) {
            sum += settings.get(GradientSettings.RIVER_WIDTH + band - 1);
            edge[band] = sum;
        }
        double rough = settings.roughness();
        double side = settings.get(GradientSettings.RIVER_BRUSH) + 0.5;
        int reach = (int) Math.ceil(length + side) + 1;

        for (int x = at.getX() - reach; x <= at.getX() + reach; x++) {
            for (int z = at.getZ() - reach; z <= at.getZ() + reach; z++) {
                double dx = x - at.getX(), dz = z - at.getZ();
                double along = dx * ux + dz * uz;
                if (along < -0.5 || along > length + 1 || Math.abs(dx * uz - dz * ux) > side) {
                    continue;
                }
                double distance = Math.max(0, along + noise(x, z) * rough);
                int band = 0;
                for (int b = GradientSettings.BANDS - 1; b >= 1; b--) {
                    if (distance < edge[b]) {
                        band = b;
                        break;
                    }
                }
                int nearY = (int) Math.round(at.getY() + (shore.getY() - at.getY()) * Math.max(0, Math.min(1, along / length)));
                apply(world, stroke, settings, x, z, nearY, band);
            }
        }
        return true;
    }

    /** The nearest column to {@code at}, within {@code reach}, whose surface is sand or water. */
    private static BlockPos nearestShore(ServerWorld world, BlockPos at, int reach) {
        BlockPos best = null;
        double bestSq = Double.MAX_VALUE;
        for (int ring = 1; ring <= reach; ring++) {
            if (best != null && ring * (double) ring > bestSq) {
                break; // nothing in a wider ring can be nearer
            }
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring || dx * dx + dz * dz >= bestSq || dx * dx + dz * dz > reach * reach) {
                        continue;
                    }
                    BlockPos ground = surface(world, at.getX() + dx, at.getZ() + dz, at.getY());
                    if (ground != null && isShore(world.getBlockState(ground))) {
                        best = ground;
                        bestSq = dx * dx + dz * dz;
                    }
                }
            }
        }
        return best;
    }

    private static boolean isShore(ServerWorld world, int x, int z, int nearY) {
        BlockPos ground = surface(world, x, z, nearY);
        return ground != null && isShore(world.getBlockState(ground));
    }

    private static boolean isShore(BlockState state) {
        return !state.getFluidState().isEmpty() || state.isOf(ModBlocks.SAND) || state.isOf(Blocks.SAND);
    }

    /** Gives one column its band, if the rules allow it. */
    private static void apply(ServerWorld world, Stroke stroke, GradientSettings settings, int x, int z, int nearY, int band) {
        long key = HousePaint.key(x, z);
        Integer given = stroke.band.get(key);
        if (given != null && given <= band) {
            return; // this stroke has already made it at least as sandy
        }
        BlockPos ground = surface(world, x, z, nearY);
        if (ground == null) {
            return;
        }
        int existing = rank(world.getBlockState(ground));
        if (existing < 0 || existing == band) {
            return;
        }
        // What the stroke itself painted may always be made sandier. The rules are for the
        // ground as the stroke found it.
        if (given == null && existing < GradientSettings.BANDS
                && (settings.onlySandier() && existing < band || settings.keeps(band, existing))) {
            return;
        }
        set(world, stroke, ground, block(band).getDefaultState());
        stroke.band.put(key, band);
        // Short grass and other plants belong on the plain grass block only.
        BlockState over = world.getBlockState(ground.up());
        if (!over.isAir() && over.getFluidState().isEmpty() && over.getCollisionShape(world, ground.up()).isEmpty()) {
            set(world, stroke, ground.up(), Blocks.AIR.getDefaultState());
        }
    }

    /** How sandy a block is, 0 for sand to 4 for grass_one, 5 for ground with no sand in it, or -1 if the brush leaves it alone. */
    private static int rank(BlockState state) {
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            if (state.isOf(block(band))) {
                return band;
            }
        }
        return state.isOf(ModBlocks.GRASS_BLOCK) || state.isOf(ModBlocks.COARSE_DIRT) ? GradientSettings.BANDS : -1;
    }

    private static Block block(int band) {
        return switch (band) {
            case 0 -> ModBlocks.SAND;
            case 1 -> ModBlocks.GRASS_FOUR;
            case 2 -> ModBlocks.GRASS_THREE;
            case 3 -> ModBlocks.GRASS_TWO;
            default -> ModBlocks.GRASS_ONE;
        };
    }

    /**
     * The top block of the ground in a column, looking up and down from {@code nearY}. Plants
     * and anything else that can be walked through do not count as ground; water does. Null if
     * the ground is more than {@link #CLIMB} blocks away, as under a wall or over a cliff.
     */
    private static BlockPos surface(ServerWorld world, int x, int z, int nearY) {
        BlockPos.Mutable pos = new BlockPos.Mutable(x, nearY, z);
        if (isOpen(world, pos)) {
            for (int i = 0; i < CLIMB; i++) {
                pos.move(0, -1, 0);
                if (!isOpen(world, pos)) {
                    return pos.toImmutable();
                }
            }
            return null;
        }
        for (int i = 0; i <= CLIMB; i++) {
            pos.move(0, 1, 0);
            if (isOpen(world, pos)) {
                return pos.down();
            }
        }
        return null;
    }

    private static boolean isOpen(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && state.getCollisionShape(world, pos).isEmpty();
    }

    /** The same number from -1 to 1 for a column every time, so going over a stroke again does not eat at its edges. */
    private static double noise(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h & 0xFFFF) / 32767.5 - 1;
    }

    private static void set(ServerWorld world, Stroke stroke, BlockPos pos, BlockState state) {
        stroke.original.putIfAbsent(pos, world.getBlockState(pos));
        world.setBlockState(pos, state, QUIET);
    }

    /** Ctrl+Z: takes back the player's last stroke that changed anything. */
    public static void undoLast(ServerPlayerEntity player) {
        ArrayDeque<Stroke> list = REMEMBERED.get(player.getUuid());
        while (list != null && !list.isEmpty()) {
            Stroke stroke = list.pollFirst();
            ServerWorld world = player.getServer().getWorld(stroke.dimension);
            if (stroke.original.isEmpty() || world == null) {
                continue;
            }
            for (Map.Entry<BlockPos, BlockState> entry : stroke.original.entrySet()) {
                world.setBlockState(entry.getKey(), entry.getValue(), QUIET);
            }
            tell(player, "Stroke undone.");
            return;
        }
        tell(player, "No stroke to undo.");
    }

    private static void tell(ServerPlayerEntity player, String message) {
        player.sendMessage(Text.literal(message).formatted(Formatting.GOLD), true);
    }
}
