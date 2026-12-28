package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerbedBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * The foliage tool: paints bushes of foliage_light and foliage_dark onto the ground.
 *
 * <p>In its bushes mode it scatters bushes of four kinds under the brush: a single block, two
 * side by side, two corner to corner, and a cross of five with a sixth on top. A bush is all
 * one colour, and bushes never touch each other. In its hedges mode it lays a line of single
 * blocks of one colour along the stroke.
 *
 * <p>Its third mode, plants and flowers, scatters ferns and flowers the same way the first
 * scatters bushes.
 *
 * <p>Its fourth mode, add grass, puts short grass on every bare grass block under the brush.
 *
 * <p>Bushes and hedges only go on the mod's grass block, grass_one and grass_two, and take the
 * place of short grass and other plants and of nothing else. Plants and flowers only go on the
 * grass block.
 */
public final class FoliagePainter {
    private static final int MAX_REMEMBERED = 40;
    /** A stroke that has had no dab for this many ticks is over, and the next dab starts a new one. */
    private static final int STROKE_GAP = 10;
    /** How far the ground may rise or fall from the height of the block the brush is on. */
    private static final int CLIMB = 8;
    /** Changes blocks without letting their neighbours react. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static final int[][] CROSS = { { 0, 0, 0 }, { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, 1, 0 } };
    /** The blocks of each kind of bush, as x, y and z from its first block. Each kind has two ways of lying. */
    private static final int[][][][] SHAPES = {
            { { { 0, 0, 0 } }, { { 0, 0, 0 } } },
            { { { 0, 0, 0 }, { 1, 0, 0 } }, { { 0, 0, 0 }, { 0, 0, 1 } } },
            { { { 0, 0, 0 }, { 1, 0, 1 } }, { { 0, 0, 0 }, { 1, 0, -1 } } },
            { CROSS, CROSS } };

    /** One sweep of the brush, from pressing the button to letting go. */
    private static final class Stroke {
        RegistryKey<World> dimension;
        /** The world as it was before the stroke. */
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        /** The columns the stroke has already been over, by x and z packed as in {@link HousePaint}. */
        final Set<Long> seen = new HashSet<>();
        /** Where the stroke began, and where it last was. */
        BlockPos start, last;
        int lastTick;
        /** A straight hedge: 0 once it runs along x, 1 along z, -1 until the brush has moved far enough to tell. */
        int axis = -1;
        final long seed = new Random().nextLong();
    }

    private static final Map<UUID, ArrayDeque<Stroke>> REMEMBERED = new ConcurrentHashMap<>();

    private FoliagePainter() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** One dab of the brush on {@code pos}. {@code first} is true when the button has just been pressed. */
    public static void paint(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean first) {
        FoliageSettings settings = FoliageSettings.of(player.getUuid());
        // Aimed at a bush, the brush is on the ground the bush stands on.
        while (isFoliage(world.getBlockState(pos)) && pos.getY() > world.getBottomY()) {
            pos = pos.down();
        }
        ArrayDeque<Stroke> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
        int tick = world.getServer().getTicks();
        Stroke stroke = list.peekFirst();
        if (first || stroke == null || stroke.dimension != world.getRegistryKey() || tick - stroke.lastTick > STROKE_GAP) {
            if (stroke != null && stroke.original.isEmpty()) {
                list.pollFirst(); // nothing came of the last one, so there is nothing to undo
            }
            stroke = new Stroke();
            stroke.dimension = world.getRegistryKey();
            stroke.start = pos;
            list.addFirst(stroke);
            while (list.size() > MAX_REMEMBERED) {
                list.pollLast();
            }
        }
        stroke.lastTick = tick;
        if (settings.hedges()) {
            hedge(world, stroke, settings, pos);
            return;
        }
        // The brush is reported once a tick, so a quick sweep leaves gaps. Fill them in.
        BlockPos from = stroke.last == null || stroke.last.getSquaredDistance(pos) > 64 * 64 ? pos : stroke.last;
        stroke.last = pos;
        if (settings.grass()) {
            grass(world, stroke, settings, from, pos);
        } else if (settings.plants()) {
            plants(world, stroke, settings, from, pos);
        } else {
            bushes(world, stroke, settings, from, pos);
        }
    }

    /** The flowers of the third kind: every flower of the mod but the dandelion and the oxeye daisy, which are the second. */
    private static final Block[] FLOWERS = { ModBlocks.BABYLON_POPPY, ModBlocks.BABYLON_BLUE_ORCHID, ModBlocks.BABYLON_ALLIUM,
            ModBlocks.BABYLON_AZURE_BLUET, ModBlocks.BABYLON_RED_TULIP, ModBlocks.BABYLON_ORANGE_TULIP, ModBlocks.BABYLON_WHITE_TULIP,
            ModBlocks.BABYLON_PINK_TULIP, ModBlocks.BABYLON_CORNFLOWER, ModBlocks.BABYLON_LILY_OF_THE_VALLEY,
            ModBlocks.BABYLON_TORCHFLOWER, ModBlocks.BABYLON_SUNFLOWER, ModBlocks.BABYLON_LILAC, ModBlocks.BABYLON_ROSE_BUSH,
            ModBlocks.BABYLON_PEONY, ModBlocks.BABYLON_PITCHER_PLANT, ModBlocks.BABYLON_PINK_PETALS };

    /** Scatters ferns and flowers within the brush's reach of the line from {@code a} to {@code b}. */
    private static void plants(ServerWorld world, Stroke stroke, FoliageSettings settings, BlockPos a, BlockPos b) {
        int size = settings.get(FoliageSettings.PLANT_SIZE);
        double chance = settings.get(FoliageSettings.PLANT_DENSITY) * 0.015;
        int total = 0;
        for (int kind = 0; kind < FoliageSettings.PLANT_KINDS; kind++) {
            total += settings.get(FoliageSettings.PLANT_KIND + kind);
        }
        if (total == 0) {
            return;
        }
        double ax = a.getX(), az = a.getZ(), bx = b.getX(), bz = b.getZ();
        double lengthSq = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);
        for (int x = Math.min(a.getX(), b.getX()) - size; x <= Math.max(a.getX(), b.getX()) + size; x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) - size; z <= Math.max(a.getZ(), b.getZ()) + size; z++) {
                double along = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * (bx - ax) + (z - az) * (bz - az)) / lengthSq));
                if (Math.hypot(x - (ax + (bx - ax) * along), z - (az + (bz - az) * along)) > size - 0.5
                        || !stroke.seen.add(HousePaint.key(x, z))) {
                    continue; // out of reach, or the stroke has had its say on this column
                }
                Random random = new Random(stroke.seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL);
                random.nextLong();
                if (random.nextDouble() >= chance) {
                    continue;
                }
                BlockPos ground = surface(world, x, z, (int) Math.round(a.getY() + (b.getY() - a.getY()) * along));
                // Plants and flowers are for the plain grass block alone, not the sandier grasses bushes may stand on.
                if (ground == null || !world.getBlockState(ground).isOf(ModBlocks.GRASS_BLOCK)) {
                    continue;
                }
                int pick = random.nextInt(total), kind = 0;
                while (pick >= settings.get(FoliageSettings.PLANT_KIND + kind)) {
                    pick -= settings.get(FoliageSettings.PLANT_KIND + kind);
                    kind++;
                }
                Block block = kind == 0 ? (random.nextBoolean() ? ModBlocks.BABYLON_FERN : ModBlocks.BABYLON_LARGE_FERN)
                        : kind == 1 ? (random.nextBoolean() ? ModBlocks.BABYLON_DANDELION : ModBlocks.BABYLON_OXEYE_DAISY)
                        : FLOWERS[random.nextInt(FLOWERS.length)];
                plant(world, stroke, ground.up(), block, random);
            }
        }
    }

    /**
     * Short grass on every grass block that has nothing on it, within the brush's reach of the line
     * from {@code a} to {@code b}. Short grass standing on anything else there is taken away.
     */
    private static void grass(ServerWorld world, Stroke stroke, FoliageSettings settings, BlockPos a, BlockPos b) {
        int size = settings.get(FoliageSettings.GRASS_SIZE);
        double ax = a.getX(), az = a.getZ(), bx = b.getX(), bz = b.getZ();
        double lengthSq = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);
        for (int x = Math.min(a.getX(), b.getX()) - size; x <= Math.max(a.getX(), b.getX()) + size; x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) - size; z <= Math.max(a.getZ(), b.getZ()) + size; z++) {
                double along = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * (bx - ax) + (z - az) * (bz - az)) / lengthSq));
                if (Math.hypot(x - (ax + (bx - ax) * along), z - (az + (bz - az) * along)) > size - 0.5
                        || !stroke.seen.add(HousePaint.key(x, z))) {
                    continue;
                }
                BlockPos ground = surface(world, x, z, (int) Math.round(a.getY() + (b.getY() - a.getY()) * along));
                if (ground == null) {
                    continue;
                }
                boolean grassy = world.getBlockState(ground).isOf(ModBlocks.GRASS_BLOCK);
                BlockState above = world.getBlockState(ground.up());
                if (grassy && above.isAir()) {
                    set(world, stroke, ground.up(), ModBlocks.BABYLON_SHORT_GRASS.getDefaultState());
                } else if (!grassy && above.isOf(ModBlocks.BABYLON_SHORT_GRASS)) {
                    set(world, stroke, ground.up(), Blocks.AIR.getDefaultState()); // short grass only belongs on grass_block
                }
            }
        }
    }

    /** One plant, where there is air or short grass. Other plants are left as they are, so going over a patch again only fills it in. */
    private static void plant(ServerWorld world, Stroke stroke, BlockPos pos, Block block, Random random) {
        if (!isSpare(world.getBlockState(pos))) {
            return;
        }
        BlockState state = block.getDefaultState();
        if (block instanceof TallPlantBlock) {
            if (!isSpare(world.getBlockState(pos.up()))) {
                return; // no room for its top half
            }
            set(world, stroke, pos.up(), state.with(TallPlantBlock.HALF, DoubleBlockHalf.UPPER));
            state = state.with(TallPlantBlock.HALF, DoubleBlockHalf.LOWER);
        } else if (block instanceof FlowerbedBlock) {
            state = state.with(FlowerbedBlock.FLOWER_AMOUNT, 1 + random.nextInt(4))
                    .with(FlowerbedBlock.FACING, Direction.fromHorizontal(random.nextInt(4)));
        }
        set(world, stroke, pos, state);
    }

    private static boolean isSpare(BlockState state) {
        return state.isAir() || state.isOf(ModBlocks.BABYLON_SHORT_GRASS);
    }

    /** Scatters bushes within the brush's reach of the line from {@code a} to {@code b}. */
    private static void bushes(ServerWorld world, Stroke stroke, FoliageSettings settings, BlockPos a, BlockPos b) {
        int size = settings.get(FoliageSettings.SIZE);
        double chance = settings.get(FoliageSettings.DENSITY) * 0.01;
        double ax = a.getX(), az = a.getZ(), bx = b.getX(), bz = b.getZ();
        double lengthSq = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);
        for (int x = Math.min(a.getX(), b.getX()) - size; x <= Math.max(a.getX(), b.getX()) + size; x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) - size; z <= Math.max(a.getZ(), b.getZ()) + size; z++) {
                double along = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * (bx - ax) + (z - az) * (bz - az)) / lengthSq));
                if (Math.hypot(x - (ax + (bx - ax) * along), z - (az + (bz - az) * along)) > size - 0.5
                        || !stroke.seen.add(HousePaint.key(x, z))) {
                    continue; // out of reach, or the stroke has had its say on this column
                }
                Random random = new Random(stroke.seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL);
                random.nextLong();
                if (random.nextDouble() < chance) {
                    int nearY = (int) Math.round(a.getY() + (b.getY() - a.getY()) * along);
                    bush(world, stroke, settings, x, z, nearY, random);
                }
            }
        }
    }

    /** One bush with its first block on this column, of a kind and colour picked by the settings, if there is room. */
    private static void bush(ServerWorld world, Stroke stroke, FoliageSettings settings, int x, int z, int nearY, Random random) {
        BlockPos ground = surface(world, x, z, nearY);
        if (ground == null) {
            return;
        }
        int total = 0;
        for (int type = 0; type < FoliageSettings.TYPES; type++) {
            total += settings.get(FoliageSettings.TYPE + type);
        }
        if (total == 0) {
            return;
        }
        int pick = random.nextInt(total), kind = 0;
        while (pick >= settings.get(FoliageSettings.TYPE + kind)) {
            pick -= settings.get(FoliageSettings.TYPE + kind);
            kind++;
        }
        boolean light = random.nextInt(100) < settings.get(FoliageSettings.LIGHT);
        int[][] shape = SHAPES[kind][random.nextInt(2)];
        BlockPos base = ground.up();
        // A bush that has no room is not swapped for a smaller one: that would crowd single
        // bushes into every gap the big ones could not have.
        if (!fits(world, base, shape)) {
            return;
        }
        BlockState state = foliage(!light);
        for (int[] block : shape) {
            place(world, stroke, base.add(block[0], block[1], block[2]), state);
        }
    }

    /** Whether every block of a bush has ground it may stand on, nothing in its way, and no other bush touching it. */
    private static boolean fits(ServerWorld world, BlockPos base, int[][] shape) {
        for (int[] block : shape) {
            BlockPos pos = base.add(block[0], block[1], block[2]);
            if (!isOpen(world, pos) || block[1] == 0 && !isGround(world.getBlockState(pos.down()))) {
                return false;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (isFoliage(world.getBlockState(pos.add(dx, dy, dz)))) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    /** A line of single blocks from where the stroke last was to {@code pos}. */
    private static void hedge(ServerWorld world, Stroke stroke, FoliageSettings settings, BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        if (settings.get(FoliageSettings.HEDGE_STRAIGHT) != 0) {
            int dx = x - stroke.start.getX(), dz = z - stroke.start.getZ();
            if (stroke.axis < 0 && Math.max(Math.abs(dx), Math.abs(dz)) >= 2) {
                stroke.axis = Math.abs(dx) >= Math.abs(dz) ? 0 : 1;
            }
            // Until the brush has shown which way it is going, the hedge is its first block.
            if (stroke.axis != 0) {
                x = stroke.start.getX();
            }
            if (stroke.axis != 1) {
                z = stroke.start.getZ();
            }
        }
        BlockPos to = new BlockPos(x, pos.getY(), z);
        BlockPos from = stroke.last == null || stroke.last.getSquaredDistance(to) > 64 * 64 ? to : stroke.last;
        stroke.last = to;
        BlockState state = foliage(settings.get(FoliageSettings.HEDGE_DARK) != 0);
        // One block for each step along the longer way, so a slanting hedge goes corner to
        // corner and looks as sparse as one laid by hand.
        int steps = Math.max(Math.abs(x - from.getX()), Math.abs(z - from.getZ()));
        for (int i = 0; i <= steps; i++) {
            double f = steps == 0 ? 1 : i / (double) steps;
            int cx = (int) Math.round(from.getX() + (x - from.getX()) * f), cz = (int) Math.round(from.getZ() + (z - from.getZ()) * f);
            if (stroke.seen.add(HousePaint.key(cx, cz))) {
                int nearY = steps == 0 ? to.getY() : (int) Math.round(from.getY() + (to.getY() - from.getY()) * (i / (double) steps));
                BlockPos ground = surface(world, cx, cz, nearY);
                if (ground != null && isGround(world.getBlockState(ground))) {
                    place(world, stroke, ground.up(), state);
                }
            }
        }
    }

    /** Leaves that stay: without this the game lets them wither for want of a trunk. */
    private static BlockState foliage(boolean dark) {
        return (dark ? ModBlocks.FOLIAGE_DARK : ModBlocks.FOLIAGE_LIGHT).getDefaultState().with(LeavesBlock.PERSISTENT, true);
    }

    private static boolean isFoliage(BlockState state) {
        return state.isOf(ModBlocks.FOLIAGE_LIGHT) || state.isOf(ModBlocks.FOLIAGE_DARK);
    }

    private static boolean isGround(BlockState state) {
        return state.isOf(ModBlocks.GRASS_BLOCK) || state.isOf(ModBlocks.GRASS_ONE) || state.isOf(ModBlocks.GRASS_TWO);
    }

    /** Puts foliage where there is air or a plant. The top half of a tall plant goes with its foot. */
    private static void place(ServerWorld world, Stroke stroke, BlockPos pos, BlockState state) {
        if (!isOpen(world, pos)) {
            return;
        }
        if (world.getBlockState(pos).getBlock() instanceof TallPlantBlock
                && world.getBlockState(pos.up()).getBlock() instanceof TallPlantBlock) {
            set(world, stroke, pos.up(), Blocks.AIR.getDefaultState());
        }
        set(world, stroke, pos, state);
    }

    /**
     * The top block of the ground in a column, looking up and down from {@code nearY}. Plants
     * and anything else that can be walked through do not count as ground; a bush does, so a
     * column that has one is left alone. Null if the ground is more than {@link #CLIMB} blocks away.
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

    /** Air, or a plant or the like that can be walked through. Not water. */
    private static boolean isOpen(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && state.getCollisionShape(world, pos).isEmpty();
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
            player.sendMessage(Text.literal("Stroke undone.").formatted(Formatting.GOLD), true);
            return;
        }
        player.sendMessage(Text.literal("No stroke to undo.").formatted(Formatting.GOLD), true);
    }
}
