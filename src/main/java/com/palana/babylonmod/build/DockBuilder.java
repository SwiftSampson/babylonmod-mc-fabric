package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;
import com.palana.babylonmod.block.custom.DeckParts;
import com.palana.babylonmod.block.custom.GangplankBlock;
import com.palana.babylonmod.block.custom.ModDirectionalBlock;
import com.palana.babylonmod.block.custom.ThinDeckBlock;
import com.palana.babylonmod.block.custom.TimberBlock;
import com.palana.babylonmod.block.custom.types.ThirdType;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.StairShape;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The dock wand. Clicked on the river face of a wall tower it cuts a doorway in the middle of
 * the tower with a small room behind it, builds a brick quay in front, and runs timber decks
 * along the wall from one or both ends of the quay, each a step lower than the one before, with
 * poles driven into the river bed beside them.
 *
 * Everything is laid out in a frame of its own: {@code a} runs along the wall, {@code o} out
 * from it (0 is the tower's face, 1 the first block of open water) and y is the world's.
 *
 * Heights above the top block of water, {@code w}: the quay is the two blocks w+1 and w+2 and
 * is walked on at w+3. The first deck lies in the top of block w+1 and the second in the bottom
 * of it. Gangplanks join the first to the quay and the second to the first.
 */
public final class DockBuilder {
    private static final int MAX_REMEMBERED = 40;
    /** Changes blocks without letting their neighbours react. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
    /** A tower's face is at most this far either side of the block that was clicked. */
    private static final int MAX_HALF_WIDTH = 24;
    /** How far behind the tower's face the wall beside it may stand. */
    private static final int MAX_BACK = 10;
    /** How far down quay bricks and poles go looking for the river bed. */
    private static final int MAX_DROP = 40;
    private static final int NONE = Integer.MIN_VALUE;
    /** Inside of the room behind the door: blocks along the wall, into it, and up. */
    private static final int ROOM_WIDTH = 6, ROOM_DEPTH = 6, ROOM_HEIGHT = 3;

    /** One tower the wand has given a dock. */
    private static final class Dock {
        RegistryKey<World> dimension;
        /** The block that was clicked and the way out from the wall there, to build again from. */
        BlockPos anchor;
        Direction out;
        /** Every column the dock or the tower's face stands in. */
        final Set<Long> columns = new HashSet<>();
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
    }

    /** One go at building a dock. */
    private static final class Job {
        ServerWorld world;
        Random random;
        DockSettings settings;
        Direction out, lat;
        /** The world x and z of a = 0, o = 0. */
        int bx, bz;
        /** The y of the top block of water. */
        int water;
        /** The tower's face, from a = left to a = right. */
        int left, right;
        final Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        int decks;
    }

    private static final Map<UUID, ArrayDeque<Dock>> REMEMBERED = new ConcurrentHashMap<>();

    private DockBuilder() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** The dock wand: build a dock, build it again differently, or with sneak take it away. */
    public static void useWand(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean sneaking) {
        ArrayDeque<Dock> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
        Dock old = find(list, world, pos);

        if (sneaking) {
            if (old == null) {
                tell(player, "No dock here that the wand remembers.", true);
                return;
            }
            list.remove(old);
            restore(world, old);
            tell(player, "Dock removed.", false);
            return;
        }

        BlockPos anchor = pos;
        Direction out;
        if (old != null) {
            list.remove(old);
            restore(world, old);
            anchor = old.anchor;
            out = old.out;
        } else {
            out = wayOut(player, world, pos);
            if (out == null) {
                tell(player, "Click the river face of a tower.", true);
                return;
            }
        }

        Job job = new Job();
        job.world = world;
        job.random = new Random(world.getRandom().nextLong());
        job.settings = DockSettings.of(player.getUuid());
        job.out = out;
        job.lat = out.rotateYClockwise();
        String problem = measure(job, anchor);
        if (problem != null) {
            tell(player, problem, true);
            return;
        }
        plan(job);

        Dock dock = new Dock();
        dock.dimension = world.getRegistryKey();
        dock.anchor = anchor;
        dock.out = out;
        for (int a = job.left; a <= job.right; a++) {
            dock.columns.add(key(at(job, a, 0, 0)));
        }
        for (Map.Entry<BlockPos, BlockState> entry : job.plan.entrySet()) {
            dock.columns.add(key(entry.getKey()));
            dock.original.put(entry.getKey(), world.getBlockState(entry.getKey()));
        }
        for (Map.Entry<BlockPos, BlockState> entry : job.plan.entrySet()) {
            world.setBlockState(entry.getKey(), entry.getValue(), QUIET);
        }
        while (list.size() >= MAX_REMEMBERED) {
            list.pollLast();
        }
        list.addFirst(dock); // the most recent is the one Ctrl+Z takes back

        tell(player, "Door, quay and " + job.decks + (job.decks == 1 ? " deck" : " decks")
                + " built. Click again for another layout.", false);
    }

    /** Ctrl+Z: takes away the dock built or changed most recently. */
    public static void undoLast(ServerPlayerEntity player) {
        ArrayDeque<Dock> list = REMEMBERED.get(player.getUuid());
        Dock dock = list == null ? null : list.pollFirst();
        if (dock == null) {
            tell(player, "No docks left to undo.", true);
            return;
        }
        ServerWorld world = player.getServer().getWorld(dock.dimension);
        if (world != null) {
            restore(world, dock);
        }
        tell(player, "Dock removed." + (list.isEmpty() ? "" : " " + list.size() + " more can be undone."), false);
    }

    private static Dock find(ArrayDeque<Dock> list, ServerWorld world, BlockPos pos) {
        for (Dock dock : list) {
            if (dock.dimension == world.getRegistryKey() && dock.columns.contains(key(pos))) {
                return dock;
            }
        }
        return null;
    }

    private static void restore(ServerWorld world, Dock dock) {
        for (Map.Entry<BlockPos, BlockState> was : dock.original.entrySet()) {
            world.setBlockState(was.getKey(), was.getValue(), QUIET);
        }
        dock.original.clear();
    }

    private static long key(BlockPos pos) {
        return (long) pos.getX() << 32 | pos.getZ() & 0xFFFFFFFFL;
    }

    // ---- finding the tower

    /** Air, water, plants: anything a wall is not. */
    private static boolean isOpen(BlockState state) {
        return !state.blocksMovement() || state.isReplaceable();
    }

    /** The open side of the clicked block that faces the player most squarely. */
    private static Direction wayOut(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        Vec3d toPlayer = player.getEyePos().subtract(Vec3d.ofCenter(pos));
        Direction best = null;
        double bestScore = 0;
        for (Direction side : Direction.Type.HORIZONTAL) {
            double score = toPlayer.x * side.getOffsetX() + toPlayer.z * side.getOffsetZ();
            if (isOpen(world.getBlockState(pos.offset(side))) && (best == null || score > bestScore)) {
                best = side;
                bestScore = score;
            }
        }
        return best;
    }

    /** Finds the water and the tower's face. Returns what is wrong, or null if all is well. */
    private static String measure(Job job, BlockPos anchor) {
        ServerWorld world = job.world;
        job.water = NONE;
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int o = 1; o <= 8 && job.water == NONE; o++) {
            p.set(anchor).move(job.out, o);
            for (int y = anchor.getY(); y >= anchor.getY() - 64 && y >= world.getBottomY(); y--) {
                BlockState state = world.getBlockState(p.setY(y));
                if (state.getFluidState().isIn(FluidTags.WATER)) {
                    job.water = y;
                    break;
                }
                if (!isOpen(state)) {
                    break;
                }
            }
        }
        if (job.water == NONE) {
            return "No water in front of this wall.";
        }
        p.setY(job.water);
        while (world.getBlockState(p.move(Direction.UP)).getFluidState().isIn(FluidTags.WATER)) {
            job.water++;
        }

        // The face at the height of the door, which is where the tower is measured.
        int y = job.water + 3;
        p.set(anchor.getX(), y, anchor.getZ());
        int steps = 0;
        if (isOpen(world.getBlockState(p))) {
            while (isOpen(world.getBlockState(p))) {
                p.move(job.out.getOpposite());
                if (++steps > 8) {
                    return "No wall here at the height a door would be, three blocks above the water.";
                }
            }
        } else {
            while (!isOpen(world.getBlockState(p.offset(job.out)))) {
                p.move(job.out);
                if (++steps > 8) {
                    return "The wall is not clear at the height a door would be, three blocks above the water.";
                }
            }
        }
        job.bx = p.getX();
        job.bz = p.getZ();

        job.left = 0;
        job.right = 0;
        while (isFace(job, job.left - 1, y)) {
            if (--job.left < -MAX_HALF_WIDTH) {
                return "This wall carries on flat too far to be a tower. Click the front of a tower that stands out from the wall.";
            }
        }
        while (isFace(job, job.right + 1, y)) {
            if (++job.right > MAX_HALF_WIDTH) {
                return "This wall carries on flat too far to be a tower. Click the front of a tower that stands out from the wall.";
            }
        }
        if (job.right - job.left + 1 < 3) {
            return "This tower is less than three blocks wide at the height of the door.";
        }
        return null;
    }

    /** Whether the tower's flat face carries on to this place along the wall. */
    private static boolean isFace(Job job, int a, int y) {
        return !isOpen(job.world.getBlockState(at(job, a, 0, y))) && isOpen(job.world.getBlockState(at(job, a, 1, y)));
    }

    // ---- building

    private static BlockPos at(Job job, int a, int o, int y) {
        return new BlockPos(job.bx + job.lat.getOffsetX() * a + job.out.getOffsetX() * o, y,
                job.bz + job.lat.getOffsetZ() * a + job.out.getOffsetZ() * o);
    }

    /** Whether something can be built here: nothing in the way and nothing planned yet. */
    private static boolean free(Job job, int a, int o, int y) {
        BlockPos pos = at(job, a, o, y);
        return !job.plan.containsKey(pos) && isOpen(job.world.getBlockState(pos));
    }

    /**
     * Going in from {@code front} towards the wall, the last free block before it: where a deck
     * meets the wall. {@link #NONE} if the front is not free or there is no wall behind it.
     */
    private static int wallMost(Job job, int a, int front, int y) {
        if (!free(job, a, front, y)) {
            return NONE;
        }
        int o = front;
        while (free(job, a, o - 1, y)) {
            if (--o < -MAX_BACK) {
                return NONE;
            }
        }
        return o;
    }

    private static void put(Job job, int a, int o, int y, BlockState state) {
        job.plan.put(at(job, a, o, y), state);
    }

    private static void plan(Job job) {
        boolean both = job.random.nextInt(100) < job.settings.get(DockSettings.BOTH_SIDES);
        boolean leftOnly = job.random.nextBoolean();
        int openLeft = both || leftOnly ? dockRun(job, -1) : NONE;
        int openRight = both || !leftOnly ? dockRun(job, 1) : NONE;
        if (openLeft == NONE && openRight == NONE && !both) {
            // The side that was picked had no room: try the other.
            if (leftOnly) {
                openRight = dockRun(job, 1);
            } else {
                openLeft = dockRun(job, -1);
            }
        }
        quay(job, openLeft, openRight);
        room(job);
    }

    /**
     * The brick quay across the front of the tower and one block past each end of it, with a low
     * wall round its rim. {@code openLeft} and {@code openRight} are where, out from the wall,
     * the gangplank of a dock lands at that end; the rim is left open there.
     */
    private static void quay(Job job, int openLeft, int openRight) {
        int depth = job.settings.get(DockSettings.QUAY_DEPTH);
        int floor = job.water + 2;
        BlockState top = ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP.getDefaultState();
        BlockState fade = ModBlocks.BAKED_BRICKS_BOTTOM_FADE.getDefaultState();
        BlockState dark = ModBlocks.BAKED_BRICKS_BOTTOM_DARK.getDefaultState();
        BlockState fence = ModBlocks.POLISHED_SANDSTONE_FENCE.getDefaultState();

        for (int a = job.left - 1; a <= job.right + 1; a++) {
            int back = wallMost(job, a, depth, floor);
            if (back == NONE) {
                back = 1;
            }
            boolean end = a < job.left || a > job.right;
            Direction side = a < job.left ? job.lat.getOpposite() : job.lat;
            int open = a < job.left ? openLeft : openRight;
            for (int o = depth; o >= back; o--) {
                if (!free(job, a, o, floor)) {
                    continue;
                }
                put(job, a, o, floor, top);
                // Bricks down to the river bed, lighter in the one layer that is out of the water.
                for (int y = floor - 1; y >= floor - MAX_DROP && free(job, a, o, y); y--) {
                    put(job, a, o, y, y > job.water ? fade : dark);
                }
                if (!free(job, a, o, floor + 1)) {
                    continue;
                }
                if (o == depth) {
                    BlockState rim = fence.with(StairsBlock.FACING, job.out);
                    if (end) {
                        rim = rim.with(StairsBlock.SHAPE, side == job.out.rotateYCounterclockwise()
                                ? StairShape.INNER_LEFT : StairShape.INNER_RIGHT);
                    }
                    put(job, a, o, floor + 1, rim);
                } else if (end && o != open) {
                    put(job, a, o, floor + 1, fence.with(StairsBlock.FACING, side));
                }
            }
        }
    }

    /**
     * The decks along the wall from one end of the quay: {@code way} is -1 for the left end and
     * 1 for the right. Returns where, out from the wall, the gangplank up to the quay lands, or
     * {@link #NONE} if no deck fitted.
     *
     * The first deck lies in the top of block w+1, a full block under the quay's floor, and two
     * gangplanks against the wall climb from it to the quay. The second deck lies in the bottom
     * of the same block, and one gangplank across its width climbs to the first.
     */
    private static int dockRun(Job job, int way) {
        Random random = job.random;
        DockSettings settings = job.settings;
        int y = job.water + 1;
        int quayEnd = way < 0 ? job.left - 1 : job.right + 1;
        Direction toQuay = way > 0 ? job.lat.getOpposite() : job.lat;
        Direction away = toQuay.getOpposite();
        Direction toWall = job.out.getOpposite();
        BlockState deck = ModBlocks.JETTY_DECK.getDefaultState().with(DeckParts.AXIS, job.out.getAxis());
        BlockState plank = ModBlocks.GANGPLANK.getDefaultState().with(GangplankBlock.FACING, toQuay);

        int shortest = Math.min(settings.get(DockSettings.MIN_LENGTH), settings.get(DockSettings.MAX_LENGTH));
        int longest = Math.max(settings.get(DockSettings.MIN_LENGTH), settings.get(DockSettings.MAX_LENGTH));
        int wanted = 1 + random.nextInt(settings.get(DockSettings.MAX_DECKS));
        int quayDepth = settings.get(DockSettings.QUAY_DEPTH);
        double amount = settings.get(DockSettings.POLES) / 100.0;

        // ---- the first deck
        int a = quayEnd + way;
        int back = wallMost(job, a, quayDepth, y);
        if (back == NONE) {
            return NONE;
        }
        int front = back + 1 + random.nextInt(settings.get(DockSettings.MAX_DEPTH) - 1);
        Map<BlockPos, BlockState> part = new LinkedHashMap<>();
        List<int[]> columns = new ArrayList<>();
        // Long enough for the two gangplanks and a block to step off them onto.
        int length = Math.max(3, shortest + random.nextInt(longest - shortest + 1));
        for (int i = 0; i < length; i++, a += way) {
            int inner = wallMost(job, a, front, y);
            if (inner == NONE) {
                break;
            }
            for (int o = inner; o <= front; o++) {
                part.put(at(job, a, o, y), deck.with(ThinDeckBlock.HALF, BlockHalf.TOP));
            }
            columns.add(new int[] { a, inner });
        }
        if (columns.size() < 2) {
            return NONE;
        }
        job.plan.putAll(part);
        job.decks++;

        // The two gangplanks up to the quay, against the wall, and a short post beside them.
        int open = NONE + 1; // one more than NONE says a deck was built but no gangplank reaches the quay
        int first = columns.get(0)[0], second = columns.get(1)[0];
        int quayBack = wallMost(job, quayEnd, quayDepth, y + 1);
        int landing = Math.max(Math.max(columns.get(0)[1], columns.get(1)[1]), quayBack == NONE ? 1 : quayBack);
        if (landing <= Math.min(front, quayDepth - 1) && free(job, first, landing, y + 1) && free(job, second, landing, y + 1)) {
            put(job, first, landing, y + 1, plank.with(GangplankBlock.HALF, BlockHalf.TOP));
            put(job, second, landing, y + 1, plank.with(GangplankBlock.HALF, BlockHalf.BOTTOM));
            open = landing;
            if (landing + 1 <= front && free(job, first, landing + 1, y + 1)) {
                put(job, first, landing + 1, y + 1, poleState(toQuay, toWall));
            }
        }

        int lastA = columns.get(columns.size() - 1)[0], lastInner = columns.get(columns.size() - 1)[1];
        int lastFront = front, lastTop = y + 1;
        edgePoles(job, columns, front, y + 1, toQuay, away, amount);

        // ---- the second deck, half a block lower
        if (wanted > 1) {
            int rampA = a;
            int rampBack = wallMost(job, rampA, front, y);
            if (rampBack != NONE) {
                int lowFront = rampBack + 1 + random.nextInt(settings.get(DockSettings.MAX_DEPTH) - 1);
                part = new LinkedHashMap<>();
                columns = new ArrayList<>();
                for (int o = rampBack; o <= Math.min(front, lowFront); o++) {
                    if (free(job, rampA, o, y)) {
                        part.put(at(job, rampA, o, y), plank.with(GangplankBlock.HALF, BlockHalf.TOP));
                    }
                }
                a = rampA + way;
                length = shortest + random.nextInt(longest - shortest + 1);
                for (int i = 0; i < length; i++, a += way) {
                    int inner = wallMost(job, a, lowFront, y);
                    if (inner == NONE) {
                        break;
                    }
                    for (int o = inner; o <= lowFront; o++) {
                        part.put(at(job, a, o, y), deck.with(ThinDeckBlock.HALF, BlockHalf.BOTTOM));
                    }
                    columns.add(new int[] { a, inner });
                }
                if (columns.size() >= 2) {
                    job.plan.putAll(part);
                    job.decks++;
                    edgePoles(job, columns, lowFront, y, toQuay, away, amount);
                    lastA = columns.get(columns.size() - 1)[0];
                    lastInner = columns.get(columns.size() - 1)[1];
                    lastFront = lowFront;
                    lastTop = y;
                }
            }
        }

        // Off the far end of the last deck: one post at the outer corner and one against the wall.
        pole(job, lastA + way, lastFront, lastTop, toQuay, job.out);
        if (lastInner != lastFront) {
            pole(job, lastA + way, lastInner, lastTop, toQuay, toWall);
        }
        return open;
    }

    /**
     * Posts along the outer edge of one deck. There is always one at each end of the edge: where
     * the deck meets the quay or a gangplank, and at its far corner. Between them there are more
     * or fewer with the Poles setting, never two side by side, and a few of those stop short
     * under the boards.
     */
    private static void edgePoles(Job job, List<int[]> columns, int front, int top, Direction toQuay, Direction away, double amount) {
        Direction toWall = job.out.getOpposite();
        int last = columns.size() - 1;
        pole(job, columns.get(0)[0], front + 1, top, toWall, toQuay);
        pole(job, columns.get(last)[0], front + 1, top, toWall, away);
        boolean before = true;
        for (int i = 1; i < last; i++) {
            // The one beside the far post is left out, so that posts never stand side by side.
            before = !before && i < last - 1 && job.random.nextDouble() < amount * 1.4;
            if (before) {
                pole(job, columns.get(i)[0], front + 1, job.random.nextInt(5) == 0 ? top - 1 : top, toWall, null);
            }
        }
    }

    private static BlockState poleState(Direction hug, Direction alsoHug) {
        int x = hug.getOffsetX() + (alsoHug == null ? 0 : alsoHug.getOffsetX());
        int z = hug.getOffsetZ() + (alsoHug == null ? 0 : alsoHug.getOffsetZ());
        return ModBlocks.JETTY_POLE.getDefaultState().with(DeckParts.POLE_X, third(x)).with(DeckParts.POLE_Z, third(z));
    }

    /**
     * A post from {@code top} down to the river bed or the sand bank. It stands at the side or
     * in the corner of its block that is towards {@code hug} and {@code alsoHug}.
     */
    private static void pole(Job job, int a, int o, int top, Direction hug, Direction alsoHug) {
        BlockState state = poleState(hug, alsoHug);
        for (int y = top; y >= top - MAX_DROP && free(job, a, o, y); y--) {
            boolean wet = job.world.getFluidState(at(job, a, o, y)).isIn(FluidTags.WATER);
            put(job, a, o, y, state.with(TimberBlock.WATERLOGGED, wet));
        }
    }

    private static ThirdType third(int offset) {
        return offset > 0 ? ThirdType.HIGH : offset < 0 ? ThirdType.LOW : ThirdType.MIDDLE;
    }

    /**
     * The doorway in the middle of the tower's face, level with the quay, and a small brick room
     * behind it. The room is kept inside the tower's width, so a narrow tower gets a narrow room.
     */
    private static void room(Job job) {
        int floorY = job.water + 2;
        int centre = Math.floorDiv(job.left + job.right, 2);
        BlockState floor = ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        int width = Math.min(ROOM_WIDTH, job.right - job.left - 1);
        int first = Math.max(job.left + 1, Math.min(centre - width / 2, job.right - width));
        int lastA = first + width - 1;
        for (int o = -1; o >= -ROOM_DEPTH - 1; o--) {
            for (int a = first - 1; a <= lastA + 1; a++) {
                boolean inside = a >= first && a <= lastA && o >= -ROOM_DEPTH;
                for (int y = floorY; y <= floorY + ROOM_HEIGHT + 1; y++) {
                    if (!inside) {
                        shell(job, a, o, y);
                    } else if (y == floorY) {
                        put(job, a, o, y, floor);
                    } else if (y == floorY + ROOM_HEIGHT + 1) {
                        shell(job, a, o, y);
                    } else {
                        put(job, a, o, y, air);
                    }
                }
            }
        }

        put(job, centre, 0, floorY, floor);
        put(job, centre, 0, floorY + 1, air);
        put(job, centre, 0, floorY + 2, air);
        put(job, centre, 0, floorY + 3, ModBlocks.SANDSTONE_SINGLE_ARCH.getDefaultState()
                .with(ModDirectionalBlock.FACING, job.out.getOpposite()));
    }

    /**
     * A block of the room's walls or ceiling. In the tower's two outermost columns, which may be
     * its side faces, what is there is kept and only holes are filled.
     */
    private static void shell(Job job, int a, int o, int y) {
        if (a > job.left && a < job.right || isOpen(job.world.getBlockState(at(job, a, o, y)))) {
            put(job, a, o, y, ModBlocks.BAKED_BRICK.getDefaultState());
        }
    }

    private static void tell(ServerPlayerEntity player, String message, boolean problem) {
        player.sendMessage(Text.literal(message).formatted(problem ? Formatting.RED : Formatting.GOLD), true);
    }
}
