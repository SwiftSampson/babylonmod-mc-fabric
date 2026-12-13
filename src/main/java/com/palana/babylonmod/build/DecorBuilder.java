package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;
import com.palana.babylonmod.block.custom.MarketAwningBlock;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.StairShape;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Dresses the outside of a house: bushes, barrels, crates, tables and piles of goods against its
 * walls, awnings over its doors and, if asked for, market stalls. Remembers what was there
 * before so the same house can be dressed again differently or cleared.
 *
 * A house is found by its bottom layer of dark baked bricks. Everything stands on the ground
 * beside that layer, in the open: never under a roof, in front of a door or on top of something
 * that is already there.
 *
 * Pieces are laid out in a frame of their own: {@code a} runs along the wall, {@code o} out from
 * it (0 is the block touching the wall) and {@code h} up from the ground.
 */
public final class DecorBuilder {
    private static final int MAX_REMEMBERED = 40;
    private static final int MAX_WALL_BLOCKS = 6000;
    /** How far down from the block that was clicked the bottom layer may be. */
    private static final int MAX_WALL_HEIGHT = 14;
    /** Chance of a piece at one spot along a wall with every slider at 100. */
    private static final double FULL_CHANCE = 0.12;
    /** Free blocks every piece leaves in front of itself, so it never blocks the way between two walls. */
    private static final int WALKWAY = 2;
    /** Changes blocks without letting their neighbours react. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static final Direction[] SIDES = { Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH };

    private static final int BUSH = 0, BARRELS = 1, CRATES = 2, TABLE = 3, GOODS = 4, AWNING_STALL = 5, CANOPY_STALL = 6;

    /** One house the wand has dressed. */
    private static final class Decor {
        RegistryKey<World> dimension;
        /** The dark brick blocks the pieces stand against. */
        Set<BlockPos> walls;
        /** For decor on painted ground: the paint. */
        Map<Long, Integer> area;
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
    }

    /** A free block of ground beside a wall, and the way out from the wall. */
    private record Slot(BlockPos cell, Direction out) {
    }

    /** One go at dressing a house. */
    private static final class Job {
        ServerWorld world;
        Decor decor;
        Random random;
        /** Ground that is spoken for: under a piece, close beside one, or in front of a door. */
        final Set<Long> taken = new HashSet<>();
        /** Canopies, awnings and poles, which get their shape from their neighbours once all are in. */
        final List<BlockPos> marketParts = new ArrayList<>();
        int pieces;
    }

    private static final Map<UUID, ArrayDeque<Decor>> REMEMBERED = new ConcurrentHashMap<>();

    private DecorBuilder() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** The decor wand: dress a house, dress it again differently, or with sneak clear it. */
    public static void useWand(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean sneaking) {
        ArrayDeque<Decor> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
        Decor decor = find(list, world, pos);

        if (sneaking) {
            if (decor == null) {
                tell(player, "No decorations here that the wand remembers.", true);
                return;
            }
            list.remove(decor);
            remove(player, world, decor);
            tell(player, "Decorations removed.", false);
            return;
        }

        if (decor == null) {
            decor = new Decor();
            decor.dimension = world.getRegistryKey();
            decor.area = HousePaint.takeAreaAt(player, world, pos);
            decor.walls = decor.area != null ? wallsBeside(world, decor.area) : wallsFrom(world, pos);
            if (decor.walls.isEmpty()) {
                if (decor.area != null) {
                    HousePaint.giveBack(player, decor.dimension, decor.area);
                }
                tell(player, decor.area != null ? "This paint does not touch the bottom of a house wall."
                        : "Click a house wall, or ground painted beside one.", true);
                return;
            }
            while (list.size() >= MAX_REMEMBERED) {
                list.pollLast();
            }
        } else {
            list.remove(decor);
            restore(world, decor);
        }
        list.addFirst(decor); // the most recent is the one Ctrl+Z takes back

        Job job = new Job();
        job.world = world;
        job.decor = decor;
        job.random = new Random(world.getRandom().nextLong());
        dress(job, DecorSettings.of(player.getUuid()));
        tell(player, job.pieces == 0 ? "Nothing fitted here with these settings."
                : job.pieces + " decorations placed. Click again for another arrangement.", job.pieces == 0);
    }

    /** Ctrl+Z: clears the house dressed or changed most recently. */
    public static void undoLast(ServerPlayerEntity player) {
        ArrayDeque<Decor> list = REMEMBERED.get(player.getUuid());
        Decor decor = list == null ? null : list.pollFirst();
        if (decor == null) {
            tell(player, "No decorations left to undo.", true);
            return;
        }
        ServerWorld world = player.getServer().getWorld(decor.dimension);
        if (world != null) {
            remove(player, world, decor);
        }
        tell(player, "Decorations removed." + (list.isEmpty() ? "" : " " + list.size() + " more can be undone."), false);
    }

    private static Decor find(ArrayDeque<Decor> list, ServerWorld world, BlockPos pos) {
        long column = HousePaint.key(pos.getX(), pos.getZ());
        BlockPos base = baseOf(world, pos);
        for (Decor decor : list) {
            if (decor.dimension != world.getRegistryKey()) {
                continue;
            }
            if (decor.original.containsKey(pos) || (base != null && decor.walls.contains(base))
                    || (decor.area != null && decor.area.containsKey(column))) {
                return decor;
            }
        }
        return null;
    }

    private static void remove(ServerPlayerEntity player, ServerWorld world, Decor decor) {
        restore(world, decor);
        if (decor.area != null) {
            HousePaint.giveBack(player, decor.dimension, decor.area);
        }
    }

    private static void restore(ServerWorld world, Decor decor) {
        for (Map.Entry<BlockPos, BlockState> was : decor.original.entrySet()) {
            world.setBlockState(was.getKey(), was.getValue(), QUIET);
        }
        decor.original.clear();
    }

    // ---- finding the house

    private static boolean isBase(BlockState state) {
        return state.isOf(ModBlocks.BAKED_BRICKS_BOTTOM_DARK);
    }

    /** The bottom layer block of the wall that was clicked, or null. */
    private static BlockPos baseOf(ServerWorld world, BlockPos pos) {
        BlockPos.Mutable probe = pos.mutableCopy();
        for (int i = 0; i <= MAX_WALL_HEIGHT; i++) {
            BlockState state = world.getBlockState(probe);
            if (isBase(state)) {
                return probe.toImmutable();
            }
            if (state.isAir()) {
                return null;
            }
            probe.move(Direction.DOWN);
        }
        return null;
    }

    /** The whole bottom layer of the house whose wall was clicked. A doorway does not end it. */
    private static Set<BlockPos> wallsFrom(ServerWorld world, BlockPos clicked) {
        Set<BlockPos> walls = new HashSet<>();
        BlockPos base = baseOf(world, clicked);
        if (base == null) {
            return walls;
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        walls.add(base);
        queue.add(base);
        while (!queue.isEmpty() && walls.size() < MAX_WALL_BLOCKS) {
            BlockPos at = queue.poll();
            for (Direction side : SIDES) {
                for (int step = 1; step <= 2; step++) {
                    BlockPos next = at.offset(side, step);
                    if (isBase(world.getBlockState(next)) && walls.add(next)) {
                        queue.add(next);
                    }
                }
            }
        }
        return walls;
    }

    /** The bottom layer blocks that painted ground touches. */
    private static Set<BlockPos> wallsBeside(ServerWorld world, Map<Long, Integer> area) {
        Set<BlockPos> walls = new HashSet<>();
        for (Map.Entry<Long, Integer> column : area.entrySet()) {
            BlockPos cell = new BlockPos(BlockPos.unpackLongX(column.getKey()), column.getValue() + 1,
                    BlockPos.unpackLongZ(column.getKey()));
            for (Direction side : SIDES) {
                BlockPos beside = cell.offset(side);
                if (isBase(world.getBlockState(beside))) {
                    walls.add(beside);
                }
            }
        }
        return walls;
    }

    // ---- what the ground is like

    private static long key(BlockPos pos) {
        return HousePaint.key(pos.getX(), pos.getZ());
    }

    private static boolean isFree(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return (state.isAir() || state.isReplaceable()) && state.getFluidState().isEmpty();
    }

    /** Under a roof: something solid, other than leaves, not far overhead. */
    private static boolean isCovered(ServerWorld world, BlockPos cell) {
        BlockPos.Mutable probe = cell.mutableCopy();
        for (int i = 0; i < 12; i++) {
            probe.move(Direction.UP);
            BlockState state = world.getBlockState(probe);
            if (state.isOpaqueFullCube(world, probe) && !state.isIn(BlockTags.LEAVES)) {
                return true;
            }
        }
        return false;
    }

    /** Open ground a piece may stand on: free, not under a roof, and for paint jobs, painted. */
    private static boolean isOpenGround(Job job, BlockPos cell) {
        if (job.decor.area != null && !job.decor.area.containsKey(key(cell))) {
            return false;
        }
        return isFree(job.world, cell) && job.world.getBlockState(cell.down()).isSideSolidFullSquare(job.world, cell.down(), Direction.UP)
                && !isCovered(job.world, cell);
    }

    private static BlockPos at(Slot slot, int a, int o, int h) {
        return slot.cell.offset(slot.out.rotateYClockwise(), a).offset(slot.out, o).up(h);
    }

    /**
     * Whether a piece fits at a slot: {@code width} along the wall, {@code depth} out from it and
     * {@code height} tall, every block of it free, on open ground nothing else has claimed, and
     * with wall behind all of it. A piece taller than two also wants wall, not a window, behind
     * its upper part.
     */
    private static boolean fits(Job job, Slot slot, int width, int depth, int height) {
        for (int a = 0; a < width; a++) {
            if (!isBase(job.world.getBlockState(at(slot, a, -1, 0)))) {
                return false;
            }
            for (int h = 1; h < height; h++) {
                if (job.world.getBlockState(at(slot, a, -1, h)).isAir()) {
                    return false;
                }
            }
            for (int o = 0; o < depth; o++) {
                BlockPos ground = at(slot, a, o, 0);
                if (job.taken.contains(key(ground)) || !isOpenGround(job, ground)) {
                    return false;
                }
                for (int h = 1; h < height; h++) {
                    if (!isFree(job.world, ground.up(h))) {
                        return false;
                    }
                }
            }
            if (!isWalkable(job, slot, a, depth)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether there is still room to walk past in front of a piece: {@link #WALKWAY} blocks, from
     * {@code o} outwards, with nothing solid in them at foot or head height. Keeps the alleys
     * between houses open.
     */
    private static boolean isWalkable(Job job, Slot slot, int a, int o) {
        for (int step = 0; step < WALKWAY; step++) {
            BlockPos ground = at(slot, a, o + step, 0);
            if (job.taken.contains(key(ground)) && step == 0) {
                continue; // another piece's margin, not a wall
            }
            if (!isFree(job.world, ground) || !isFree(job.world, ground.up())) {
                return false;
            }
        }
        return true;
    }

    /** Claims a piece's ground and a little round it, so pieces do not run into each other. */
    private static void claim(Job job, Slot slot, int width, int depth) {
        for (int a = -2; a < width + 2; a++) {
            for (int o = 0; o < depth + 1; o++) {
                job.taken.add(key(at(slot, a, o, 0)));
            }
        }
        job.pieces++;
    }

    private static void put(Job job, BlockPos pos, BlockState state) {
        job.decor.original.putIfAbsent(pos, job.world.getBlockState(pos));
        job.world.setBlockState(pos, state, QUIET);
    }

    /**
     * An optional extra block of a piece, in front of its block {@code a}: only if its ground is
     * open and unclaimed and it leaves room to walk past.
     */
    private static boolean putExtra(Job job, Slot slot, int a, BlockState state) {
        BlockPos pos = at(slot, a, 1, 0);
        if (job.taken.contains(key(pos)) || !isOpenGround(job, pos) || !isWalkable(job, slot, a, 2)) {
            return false;
        }
        put(job, pos, state);
        return true;
    }

    private static void putMarketPart(Job job, BlockPos pos, BlockState state) {
        put(job, pos, state);
        job.marketParts.add(pos);
    }

    // ---- laying it all out

    private static void dress(Job job, DecorSettings settings) {
        ServerWorld world = job.world;
        List<Slot> slots = new ArrayList<>();
        List<Slot> doors = new ArrayList<>();
        Set<BlockPos> seenDoors = new HashSet<>();
        for (BlockPos wall : job.decor.walls) {
            for (Direction side : SIDES) {
                BlockPos beside = wall.offset(side);
                if (!isFree(world, beside)) {
                    continue;
                }
                Slot door = doorAt(world, beside, side);
                if (door != null) {
                    if (seenDoors.add(beside)) {
                        doors.add(door);
                    }
                } else if (isOpenGround(job, beside)) {
                    slots.add(new Slot(beside, side));
                }
            }
        }
        // Walls come out of a hash set: sort so that one seed always gives one result.
        slots.sort((x, y) -> Long.compare(x.cell.asLong() * 4 + x.out.getHorizontal(), y.cell.asLong() * 4 + y.out.getHorizontal()));
        doors.sort((x, y) -> Long.compare(x.cell.asLong(), y.cell.asLong()));
        Collections.shuffle(slots, job.random);

        // Doors first: the way in and out of each stays clear, awning or not.
        for (Slot door : doors) {
            Direction along = door.out.rotateYClockwise();
            for (BlockPos clear : new BlockPos[] { door.cell, door.cell.offset(door.out), door.cell.offset(along), door.cell.offset(along.getOpposite()) }) {
                job.taken.add(key(clear));
            }
        }
        for (Slot door : doors) {
            if (job.random.nextInt(100) < settings.doorAwning()) {
                doorAwning(job, door);
            }
        }

        double[] chance = { settings.bush(), settings.barrels(), settings.crates(), settings.table(), settings.goods(),
                settings.awningStall(), settings.canopyStall() };
        for (int i = 0; i < chance.length; i++) {
            chance[i] *= settings.density() / 10000.0 * FULL_CHANCE;
        }
        for (Slot slot : slots) {
            if (job.taken.contains(key(slot.cell))) {
                continue;
            }
            double roll = job.random.nextDouble();
            for (int kind = 0; kind < chance.length; kind++) {
                // Bushes like corners.
                double here = kind == BUSH && inCorner(world, slot) ? chance[kind] * 2.5 : chance[kind];
                if (roll < here) {
                    place(job, slot, kind);
                    break;
                }
                roll -= here;
            }
        }

        // Canopies and awnings look at the poles under them, and poles at what is above them.
        for (BlockPos pos : job.marketParts) {
            BlockState state = world.getBlockState(pos);
            if (!state.isOf(ModBlocks.MARKET_POLE)) {
                world.setBlockState(pos, Block.postProcessState(state, world, pos), QUIET);
            }
        }
        job.marketParts.sort((x, y) -> Integer.compare(y.getY(), x.getY()));
        for (BlockPos pos : job.marketParts) {
            BlockState state = world.getBlockState(pos);
            if (state.isOf(ModBlocks.MARKET_POLE)) {
                world.setBlockState(pos, Block.postProcessState(state, world, pos), QUIET);
            }
        }
    }

    /**
     * A doorway is a gap one wide and two high in a wall, with wall on both sides and over it.
     * Returns the block in front of it and the way out, or null if this is no doorway.
     */
    private static Slot doorAt(ServerWorld world, BlockPos gap, Direction fromWall) {
        if (!world.getBlockState(gap.offset(fromWall)).isSolidBlock(world, gap.offset(fromWall))
                || !isFree(world, gap.up()) || !world.getBlockState(gap.up(2)).isSolidBlock(world, gap.up(2))) {
            return null;
        }
        Direction through = fromWall.rotateYClockwise();
        BlockPos one = gap.offset(through), other = gap.offset(through.getOpposite());
        if (!isFree(world, one) || !isFree(world, other)) {
            return null;
        }
        // Every doorway, inside the house or out, has the stone-topped floor block under it. Put
        // in where it was forgotten, and left in when the decorations are taken away.
        BlockState floor = ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP.getDefaultState();
        if (!world.getBlockState(gap.down()).isOf(floor.getBlock())) {
            world.setBlockState(gap.down(), floor, QUIET);
        }
        boolean oneCovered = isCovered(world, one), otherCovered = isCovered(world, other);
        if (oneCovered == otherCovered) {
            return null;
        }
        return oneCovered ? new Slot(other, through.getOpposite()) : new Slot(one, through);
    }

    private static boolean inCorner(ServerWorld world, Slot slot) {
        Direction along = slot.out.rotateYClockwise();
        return !isFree(world, slot.cell.offset(along)) || !isFree(world, slot.cell.offset(along.getOpposite()));
    }

    private static void place(Job job, Slot slot, int kind) {
        switch (kind) {
            case BUSH -> bush(job, slot);
            case BARRELS -> barrels(job, slot);
            case CRATES -> crates(job, slot);
            case TABLE -> table(job, slot);
            case GOODS -> goods(job, slot);
            case AWNING_STALL -> awningStall(job, slot);
            default -> canopyStall(job, slot);
        }
    }

    /** The widest a piece can be here, up to the width wanted, or 0 if even one block does not fit. */
    private static int widest(Job job, Slot slot, int wanted, int depth, int height) {
        for (int width = wanted; width >= 1; width--) {
            if (fits(job, slot, width, depth, height)) {
                return width;
            }
        }
        return 0;
    }

    // ---- the pieces

    /** Bushes only grow out of grass, never a sandy patch or a path. */
    private static boolean isBushGround(ServerWorld world, BlockPos cell) {
        BlockState ground = world.getBlockState(cell.down());
        return ground.isOf(ModBlocks.GRASS_BLOCK) || ground.isOf(ModBlocks.GRASS_ONE) || ground.isOf(ModBlocks.GRASS_TWO);
    }

    /**
     * A bush is a low hedge two to four blocks long, all of one kind of leaf. It may bulge out
     * at the front, and may rise to two high in one place, but only where it has bush or wall on
     * at least two sides of that place, so it reads as a mound and never as a lone stack. It
     * keeps away from the open end of a wall, where it would stick out round the corner.
     */
    private static void bush(Job job, Slot slot) {
        Random random = job.random;
        ServerWorld world = job.world;
        int roll = random.nextInt(100);
        int wanted = roll < 30 ? 2 : roll < 75 ? 3 : 4;
        int width = 0;
        for (int w = wanted; w >= 2 && width == 0; w--) {
            boolean grass = true;
            for (int a = 0; a < w; a++) {
                grass &= isBushGround(world, at(slot, a, 0, 0));
            }
            // Wall carrying on behind both ends: true in an inside corner and along a wall, false at its open end.
            if (grass && world.getBlockState(at(slot, -1, -1, 0)).isSolidBlock(world, at(slot, -1, -1, 0))
                    && world.getBlockState(at(slot, w, -1, 0)).isSolidBlock(world, at(slot, w, -1, 0))
                    && fits(job, slot, w, 1, 2)) {
                width = w;
            }
        }
        if (width == 0) {
            return;
        }
        BlockState leaf = (random.nextBoolean() ? ModBlocks.FOLIAGE_DARK : ModBlocks.FOLIAGE_LIGHT).getDefaultState()
                .with(LeavesBlock.PERSISTENT, true);

        boolean[] front = new boolean[width];
        for (int a = 0; a < width; a++) {
            put(job, at(slot, a, 0, 0), leaf);
        }
        for (int a = 0; a < width; a++) {
            if (random.nextInt(100) < 30 && isBushGround(world, at(slot, a, 1, 0))) {
                front[a] = putExtra(job, slot, a, leaf);
            }
        }

        if (random.nextInt(100) < 55) {
            // The places a second layer may go, the best supported first.
            List<Integer> places = new ArrayList<>();
            for (int a = 0; a < width; a++) {
                places.add(a);
            }
            Collections.shuffle(places, random);
            int best = -1, bestSupport = 1;
            for (int a : places) {
                int support = front[a] ? 1 : 0;
                support += a > 0 || !isFree(world, at(slot, -1, 0, 0)) ? 1 : 0;
                support += a < width - 1 || !isFree(world, at(slot, width, 0, 0)) ? 1 : 0;
                if (support > bestSupport) {
                    best = a;
                    bestSupport = support;
                }
            }
            if (best >= 0) {
                put(job, at(slot, best, 0, 1), leaf);
                // A long hedge may be two high for two blocks, if the second is as well supported.
                int next = best + 1;
                if (width == 4 && next < width - 1 && random.nextInt(100) < 35) {
                    put(job, at(slot, next, 0, 1), leaf);
                }
            }
        }
        claim(job, slot, width, 2);
    }

    private static BlockState barrel(Random random) {
        return (random.nextInt(100) < 60 ? ModBlocks.SMALL_BARREL : ModBlocks.LARGE_BARREL).getDefaultState();
    }

    private static void barrels(Job job, Slot slot) {
        Random random = job.random;
        int count = 1 + random.nextInt(3);
        int width = widest(job, slot, Math.min(count, 2), 1, 1);
        if (width == 0) {
            return;
        }
        for (int a = 0; a < width; a++) {
            put(job, at(slot, a, 0, 0), barrel(random));
        }
        if (count > width) {
            putExtra(job, slot, random.nextInt(width), barrel(random));
        }
        claim(job, slot, width, 2);
    }

    private static BlockState turned(Block block, Random random) {
        BlockState state = block.getDefaultState();
        return state.contains(Properties.HORIZONTAL_FACING)
                ? state.with(Properties.HORIZONTAL_FACING, SIDES[random.nextInt(SIDES.length)]) : state;
    }

    private static BlockState bigCrate(Random random) {
        return (random.nextBoolean() ? ModBlocks.CRATE_1 : ModBlocks.CRATE_2).getDefaultState();
    }

    private static BlockState anyCrate(Random random) {
        Block[] crates = { ModBlocks.CRATE_1, ModBlocks.CRATE_2, ModBlocks.CRATE_1_SMALL, ModBlocks.CRATE_2_SMALL,
                ModBlocks.CRATE_1_SMALL_GROUP, ModBlocks.CRATE_1_ANGLED, ModBlocks.CRATE_2_ANGLED };
        return turned(crates[random.nextInt(crates.length)], random);
    }

    private static void crates(Job job, Slot slot) {
        Random random = job.random;
        int width = widest(job, slot, 1 + random.nextInt(2), 1, 2);
        if (width == 0) {
            return;
        }
        put(job, at(slot, 0, 0, 0), bigCrate(random));
        if (random.nextInt(100) < 45) {
            put(job, at(slot, 0, 0, 1), turned(random.nextBoolean() ? ModBlocks.CRATE_1_SMALL : ModBlocks.CRATE_2_SMALL, random));
        }
        if (width > 1) {
            put(job, at(slot, 1, 0, 0), anyCrate(random));
        }
        if (random.nextInt(100) < 20) {
            putExtra(job, slot, random.nextInt(width), anyCrate(random));
        }
        claim(job, slot, width, 2);
    }

    private static void table(Job job, Slot slot) {
        int width = widest(job, slot, 1 + job.random.nextInt(3), 1, 1);
        if (width == 0) {
            return;
        }
        tableRow(job, slot, 0, width);
        claim(job, slot, width, 1);
    }

    /**
     * A table along the wall, {@code length} blocks from {@code first}. The table block is a
     * stair underneath: its straight shape is the middle of a table and two of its corner shapes
     * are the ends, with the legs on the east or north side for one and west or south for the other.
     */
    private static void tableRow(Job job, Slot slot, int first, int length) {
        if (length == 1) {
            put(job, at(slot, first, 0, 0), ModBlocks.MARKET_TABLE_SINGLE.getDefaultState());
            return;
        }
        Direction along = slot.out.rotateYClockwise();
        boolean eastWest = along.getAxis() == Direction.Axis.X;
        BlockState base = ModBlocks.MARKET_TABLE.getDefaultState().with(StairsBlock.HALF, BlockHalf.BOTTOM)
                .with(StairsBlock.FACING, eastWest ? Direction.EAST : Direction.NORTH);
        for (int i = 0; i < length; i++) {
            StairShape shape = StairShape.STRAIGHT;
            if (i == 0 || i == length - 1) {
                // Which end this is: the one towards east or north has its legs there.
                boolean lowEnd = (i == 0) == (along.getDirection() == Direction.AxisDirection.POSITIVE);
                boolean legsEastOrNorth = eastWest ? !lowEnd : lowEnd;
                shape = legsEastOrNorth ? StairShape.INNER_LEFT : StairShape.OUTER_LEFT;
            }
            put(job, at(slot, first + i, 0, 0), base.with(StairsBlock.SHAPE, shape));
        }
    }

    private static BlockState sack(Random random) {
        return turned(random.nextBoolean() ? ModBlocks.WHEAT_SACK : ModBlocks.BARLEY_SACK, random);
    }

    /** Always the right way up. */
    private static BlockState bale(Random random, Slot slot) {
        return ModBlocks.BABYLON_HAY_BALE.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y);
    }

    private static void goods(Job job, Slot slot) {
        Random random = job.random;
        int width = widest(job, slot, 2 + random.nextInt(2), 1, 3);
        if (width < 2) {
            return;
        }
        // Bales stepping down from one end, with sacks on and beside them.
        boolean flip = random.nextBoolean();
        for (int i = 0; i < width; i++) {
            int a = flip ? width - 1 - i : i;
            if (i == 0) {
                put(job, at(slot, a, 0, 0), bale(random, slot));
                put(job, at(slot, a, 0, 1), random.nextInt(100) < 60 ? bale(random, slot) : sack(random));
            } else if (i == 1) {
                put(job, at(slot, a, 0, 0), bale(random, slot));
                if (random.nextBoolean()) {
                    put(job, at(slot, a, 0, 1), sack(random));
                }
            } else {
                put(job, at(slot, a, 0, 0), sack(random));
            }
        }
        if (random.nextInt(100) < 60) {
            putExtra(job, slot, random.nextInt(width), sack(random));
        }
        claim(job, slot, width, 2);
    }

    /** Something to sell, for one block under a stall. */
    private static void stock(Job job, BlockPos pos, Slot slot) {
        Random random = job.random;
        switch (random.nextInt(6)) {
            case 0 -> put(job, pos, ModBlocks.MARKET_TABLE_SINGLE.getDefaultState());
            case 1 -> put(job, pos, bigCrate(random));
            case 2 -> put(job, pos, anyCrate(random));
            case 3 -> put(job, pos, barrel(random));
            case 4 -> {
                put(job, pos, bale(random, slot));
                put(job, pos.up(), sack(random));
            }
            default -> {
            }
        }
    }

    private static BlockState pole() {
        return ModBlocks.MARKET_POLE.getDefaultState();
    }

    private static BlockState awning(Direction out, BlockHalf half) {
        return ModBlocks.MARKET_AWNING.getDefaultState().with(MarketAwningBlock.FACING, out).with(MarketAwningBlock.HALF, half);
    }

    /**
     * An awning over a doorway: three wide, so it reaches a block past the door on each side,
     * with a pole under each end. {@code door} is the block in front of the door. Left out if
     * there is no room for all three.
     */
    private static void doorAwning(Job job, Slot door) {
        ServerWorld world = job.world;
        for (int a = -1; a <= 1; a++) {
            for (int h = 0; h < 3; h++) {
                if (!isFree(world, at(door, a, 0, h))) {
                    return;
                }
            }
            if (a != 0 && (!world.getBlockState(at(door, a, 0, -1)).isSideSolidFullSquare(world, at(door, a, 0, -1), Direction.UP)
                    || world.getBlockState(at(door, a, -1, 2)).isAir() || isCovered(world, at(door, a, 0, 0)))) {
                return;
            }
        }
        for (int a = -1; a <= 1; a++) {
            putMarketPart(job, at(door, a, 0, 2), awning(door.out, BlockHalf.TOP));
            if (a != 0) {
                putMarketPart(job, at(door, a, 0, 0), pole());
                putMarketPart(job, at(door, a, 0, 1), pole());
                job.taken.add(key(at(door, a * 2, 0, 0)));
            }
        }
        job.pieces++;
    }

    /** An awning two or three wide and two deep, on poles at its front corners, with goods at the wall. */
    private static void awningStall(Job job, Slot slot) {
        Random random = job.random;
        int width = widest(job, slot, 2 + random.nextInt(2), 2, 3);
        if (width < 2) {
            return;
        }
        for (int a = 0; a < width; a++) {
            putMarketPart(job, at(slot, a, 0, 2), awning(slot.out, BlockHalf.TOP));
            putMarketPart(job, at(slot, a, 1, 2), awning(slot.out, BlockHalf.BOTTOM));
        }
        for (int a : new int[] { 0, width - 1 }) {
            putMarketPart(job, at(slot, a, 1, 0), pole());
            putMarketPart(job, at(slot, a, 1, 1), pole());
        }
        if (random.nextInt(100) < 40) {
            tableRow(job, slot, 0, width);
        } else {
            for (int a = 0; a < width; a++) {
                stock(job, at(slot, a, 0, 0), slot);
            }
        }
        claim(job, slot, width, 2);
    }

    /** A flat canopy three or four wide and two deep, on a pole at each corner, with goods under the middle. */
    private static void canopyStall(Job job, Slot slot) {
        Random random = job.random;
        int width = widest(job, slot, 3 + random.nextInt(2), 2, 3);
        if (width < 3) {
            return;
        }
        for (int a = 0; a < width; a++) {
            for (int o = 0; o < 2; o++) {
                putMarketPart(job, at(slot, a, o, 2), ModBlocks.MARKET_CANOPY.getDefaultState());
                if (a == 0 || a == width - 1) {
                    putMarketPart(job, at(slot, a, o, 0), pole());
                    putMarketPart(job, at(slot, a, o, 1), pole());
                }
            }
        }
        if (width == 4 && random.nextBoolean()) {
            tableRow(job, slot, 1, 2);
        } else {
            for (int a = 1; a < width - 1; a++) {
                stock(job, at(slot, a, 0, 0), slot);
            }
        }
        for (int a = 1; a < width - 1; a++) {
            if (random.nextInt(100) < 40) {
                stock(job, at(slot, a, 1, 0), slot);
            }
        }
        claim(job, slot, width, 2);
    }

    private static void tell(ServerPlayerEntity player, String message, boolean problem) {
        player.sendMessage(Text.literal(message).formatted(problem ? Formatting.RED : Formatting.GOLD), true);
    }
}
