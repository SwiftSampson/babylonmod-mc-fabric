package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;
import com.palana.babylonmod.build.HousePlan.PlanException;
import com.palana.babylonmod.build.HousePlan.Region;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.StairShape;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Turns a baked brick outline into a finished township house, and remembers what was there
 * before so the same outline can be built again differently or put back.
 *
 * Heights are counted in layers from the outline layer up, roof layer included:
 * layer 0 dark bricks, layer 1 fading bricks, plain bricks, then the roof block on top.
 * The roof rim sits one layer above that.
 */
public final class HouseBuilder {
    /** How far a roofed courtyard stands above the roof round it. */
    private static final int BOX_HEIGHT = 3;
    /** Plain wall a window needs on each side before a corner or a wall that meets this one. */
    private static final int WINDOW_CLEARANCE = 2;
    private static final int MAX_REMEMBERED = 40;
    /** Changes blocks without letting their neighbours react, so nothing pops off or reshapes. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static final Direction[] SIDES = { Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH };

    /** One house the wand has built, with everything needed to rebuild or remove it. */
    private static final class Built {
        RegistryKey<World> dimension;
        HousePlan plan;
        /** The world as it was before the first build, for every block any variation has touched. */
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        final Set<Integer> roofedCourtyards = new HashSet<>();
        /** For a house made from painted ground: the paint, so another shape can be drawn in it. */
        Map<Long, Integer> area;
        long seed;
        int variation = 1;
        int tallest;
    }

    /** A rim block: which way it faces and whether it is a straight piece or a corner. */
    private record Rim(Direction facing, StairShape shape) {
    }

    private static final class Layout {
        /** Layers in each column: 0 for outside and open courtyards. */
        int[] top;
        /** Columns that belong to a roofed courtyard's box. */
        boolean[] box;
        /** Columns whose roof rim is the tall fence. */
        boolean[] tallRim;
        int sections;
        int tallest;
    }

    private static final Map<UUID, ArrayDeque<Built>> REMEMBERED = new ConcurrentHashMap<>();

    private HouseBuilder() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** The house wand: build from an outline, try another variation, or with sneak put the outline back. */
    public static void useWand(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean sneaking) {
        Built built = find(player, world, pos);

        if (sneaking) {
            if (built == null) {
                tell(player, "No house here that the wand remembers.", true);
                return;
            }
            REMEMBERED.get(player.getUuid()).remove(built);
            remove(player, world, built);
            tell(player, built.area == null ? "House removed, outline is back." : "House removed, paint is back.", false);
            return;
        }

        HouseSettings settings = HouseSettings.of(player.getUuid());
        long seed = world.getRandom().nextLong();
        boolean fresh = built == null;
        Map<Long, Integer> area = fresh ? HousePaint.takeAreaAt(player, world, pos) : built.area;
        HousePlan plan = null;
        if (area != null) {
            // Painted ground: draw a new ground plan in it, on the first click and on every later one.
            try {
                plan = HouseSketch.draw(area, settings, new Random(seed));
            } catch (PlanException e) {
                if (fresh) {
                    HousePaint.giveBack(player, world.getRegistryKey(), area);
                }
                tell(player, e.getMessage(), true);
                return;
            }
        }

        if (fresh) {
            built = new Built();
            built.dimension = world.getRegistryKey();
            built.area = area;
            if (area == null) {
                if (isHouseBlock(world.getBlockState(pos.up())) || isHouseBlock(world.getBlockState(pos.down()))) {
                    tell(player, "This house is already built and the wand no longer remembers it.", true);
                    return;
                }
                try {
                    plan = HousePlan.read(world, pos);
                } catch (PlanException e) {
                    tell(player, e.getMessage(), true);
                    return;
                }
            }
            ArrayDeque<Built> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
            list.addFirst(built);
            while (list.size() > MAX_REMEMBERED) {
                list.removeLast();
            }
        } else {
            built.variation++;
            // Whatever was worked on last is what Ctrl+Z takes back first.
            ArrayDeque<Built> list = REMEMBERED.get(player.getUuid());
            list.remove(built);
            list.addFirst(built);
        }

        if (plan != null) {
            // The old shape has to go before the plan changes, while its blocks are still known.
            restore(world, built);
            built.plan = plan;
            built.roofedCourtyards.clear();
            if (area != null) {
                Random chance = new Random(seed ^ 0x5DEECE66DL);
                for (Region yard : plan.courtyards()) {
                    if (chance.nextInt(100) < settings.roofedChance()) {
                        built.roofedCourtyards.add(yard.id);
                    }
                }
            }
        }
        built.seed = seed;
        String summary = build(world, built, settings);
        if (area != null) {
            // Show the paint the house left empty, so it is clear what another click may use.
            Map<Long, Integer> spare = new HashMap<>();
            for (Map.Entry<Long, Integer> column : area.entrySet()) {
                if (built.plan.cellAt(BlockPos.unpackLongX(column.getKey()), BlockPos.unpackLongZ(column.getKey())) < 0) {
                    spare.put(column.getKey(), column.getValue());
                }
            }
            HousePaint.showKept(player, built.dimension, spare);
        }
        tell(player, "Variation " + built.variation + ": " + summary
                + (area == null ? ". Click again for another" : ". Click again for another shape") + ", sneak-click to undo.", false);
    }

    /** Ctrl+Z: takes back the house the player built or changed last. Each press goes one house further back. */
    public static void undoLast(ServerPlayerEntity player) {
        ArrayDeque<Built> list = REMEMBERED.get(player.getUuid());
        Built built = list == null ? null : list.pollFirst();
        if (built == null) {
            tell(player, "No house left to undo.", true);
            return;
        }
        ServerWorld world = player.getServer().getWorld(built.dimension);
        if (world != null) {
            remove(player, world, built);
        }
        tell(player, (built.area == null ? "House removed, outline is back." : "House removed, paint is back.") + (list.isEmpty() ? "" : " " + list.size() + " more can be undone."), false);
    }

    /** Takes a house out of the world. One made from painted ground leaves its paint behind again. */
    private static void remove(ServerPlayerEntity player, ServerWorld world, Built built) {
        restore(world, built);
        if (built.area != null) {
            HousePaint.giveBack(player, built.dimension, built.area);
        }
    }

    /** The courtyard tool: switches the courtyard that was clicked between open and roofed. */
    public static void useRoofer(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        Built built = find(player, world, pos);
        if (built == null) {
            tell(player, "Build the house with the house wand first, then click one of its courtyards.", true);
            return;
        }
        List<Region> yards = built.plan.courtyards();
        Region yard = built.plan.courtyardNear(pos.getX(), pos.getZ());
        if (yard == null && yards.size() == 1) {
            yard = yards.get(0);
        }
        if (yard == null) {
            tell(player, yards.isEmpty() ? "This house has no courtyard." : "Click on or next to the courtyard to change.", true);
            return;
        }

        boolean roofed = built.roofedCourtyards.add(yard.id);
        if (!roofed) {
            built.roofedCourtyards.remove(yard.id);
        }
        // Same seed, so the rest of the house stays exactly as it was.
        build(world, built, HouseSettings.of(player.getUuid()));
        tell(player, roofed ? "Courtyard roofed. Click it again to open it." : "Courtyard opened.", false);
    }

    private static Built find(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        ArrayDeque<Built> list = REMEMBERED.get(player.getUuid());
        if (list == null) {
            return null;
        }
        for (Built built : list) {
            if (built.dimension == world.getRegistryKey()
                    && pos.getY() >= built.plan.y - 1 && pos.getY() <= built.plan.y + built.tallest + 1
                    && (built.plan.cellAt(pos.getX(), pos.getZ()) >= 0
                            || (built.area != null && built.area.containsKey(HousePaint.key(pos.getX(), pos.getZ()))))) {
                return built;
            }
        }
        return null;
    }

    private static boolean isHouseBlock(BlockState state) {
        return state.isOf(ModBlocks.BAKED_BRICK) || state.isOf(ModBlocks.BAKED_BRICKS_BOTTOM_DARK)
                || state.isOf(ModBlocks.BAKED_BRICKS_BOTTOM_FADE) || state.isOf(ModBlocks.BAKED_BRICKS_TOP_FADE_MUD_TOP);
    }

    private static void tell(ServerPlayerEntity player, String message, boolean problem) {
        player.sendMessage(Text.literal(message).formatted(problem ? Formatting.RED : Formatting.GOLD), true);
    }

    private static void restore(ServerWorld world, Built built) {
        for (Map.Entry<BlockPos, BlockState> entry : built.original.entrySet()) {
            world.setBlockState(entry.getKey(), entry.getValue(), QUIET);
        }
    }

    /** Builds the house from scratch and returns a short description of what it made. */
    private static String build(ServerWorld world, Built built, HouseSettings settings) {
        restore(world, built);

        HousePlan plan = built.plan;
        Random random = new Random(built.seed);
        Layout layout = layOut(plan, settings, built.roofedCourtyards, random, built.variation == 1);
        built.tallest = layout.tallest;

        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        int y = plan.y;
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState roof = ModBlocks.BAKED_BRICKS_TOP_FADE_MUD_TOP.getDefaultState();
        BlockState floor = ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP.getDefaultState();
        BlockState fade = ModBlocks.BAKED_BRICKS_BOTTOM_FADE.getDefaultState();

        for (int cell = 0; cell < plan.kind.length; cell++) {
            byte kind = plan.kind[cell];
            if (kind == HousePlan.OUTSIDE) {
                continue;
            }
            int x = plan.worldX(cell), z = plan.worldZ(cell);
            int top = layout.top[cell];

            if (isWall(kind)) {
                // The box of a roofed courtyard starts with a fading layer where it leaves the roof.
                int boxBase = layout.box[cell] ? top - BOX_HEIGHT : -1;
                for (int layer = 0; layer < top; layer++) {
                    BlockState state = layer == top - 1 ? roof
                            : layer == 0 ? ModBlocks.BAKED_BRICKS_BOTTOM_DARK.getDefaultState()
                            : layer == 1 || layer == boxBase ? fade
                            : ModBlocks.BAKED_BRICK.getDefaultState();
                    blocks.put(new BlockPos(x, y + layer, z), state);
                }
                continue;
            }

            blocks.put(new BlockPos(x, y - 1, z), floor);
            if (top == 0) {
                // An open courtyard: clear it up past the rim of the roof round it.
                Region yard = plan.regions.get(plan.regionOf[cell]);
                int clear = layout.top[plan.regions.get(yard.parent).cells.get(0)];
                for (int layer = 0; layer <= clear; layer++) {
                    blocks.put(new BlockPos(x, y + layer, z), air);
                }
            } else {
                for (int layer = 0; layer < top - 1; layer++) {
                    blocks.put(new BlockPos(x, y + layer, z), air);
                }
                blocks.put(new BlockPos(x, y + top - 1, z), roof);
            }
        }

        int[] made = cutOpenings(world, plan, layout, settings, built.roofedCourtyards, random, blocks);

        // The rim goes on last, one layer above the roof, wherever the roof ends.
        for (int cell = 0; cell < plan.kind.length; cell++) {
            int top = layout.top[cell];
            Rim rim = top == 0 ? null : rimAt(plan, layout, cell);
            if (rim == null) {
                continue;
            }
            Block fence = layout.tallRim[cell] ? ModBlocks.POLISHED_SANDSTONE_FENCE : ModBlocks.POLISHED_SANDSTONE_FENCE_SHORT;
            blocks.put(new BlockPos(plan.worldX(cell), y + top, plan.worldZ(cell)),
                    fence.getDefaultState().with(StairsBlock.FACING, rim.facing()).with(StairsBlock.SHAPE, rim.shape()));
        }

        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            built.original.putIfAbsent(entry.getKey(), world.getBlockState(entry.getKey()));
            world.setBlockState(entry.getKey(), entry.getValue(), QUIET);
        }

        return layout.sections + (layout.sections == 1 ? " section, " : " sections, ")
                + made[0] + (made[0] == 1 ? " window, " : " windows, ")
                + made[1] + (made[1] == 1 ? " door" : " doors");
    }

    private static Layout layOut(HousePlan plan, HouseSettings settings, Set<Integer> roofed, Random random,
            boolean bySize) {
        Layout layout = new Layout();
        int count = plan.regions.size();
        int[] height = new int[count];
        List<Region> rooms = plan.rooms();

        // Areas too small to count join a neighbour. The rest are the sections of the house.
        List<Region> sections = new ArrayList<>(rooms.stream().filter(r -> r.area >= settings.mergeArea()).toList());
        if (sections.isEmpty()) {
            sections.add(Collections.max(rooms, Comparator.comparingInt((Region r) -> r.area)));
        }
        Set<Integer> sectionIds = new HashSet<>();
        for (Region section : sections) {
            sectionIds.add(section.id);
        }

        // Two sections' roofs meet if they share a wall, or both border the same small area
        // (which will end up as part of one of them).
        Map<Integer, Set<Integer>> meets = new HashMap<>();
        for (Region section : sections) {
            Set<Integer> found = new HashSet<>();
            Set<Integer> seen = new HashSet<>(Set.of(section.id));
            ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(section.id));
            while (!queue.isEmpty()) {
                for (int next : plan.regions.get(queue.poll()).neighbours) {
                    if (!seen.add(next)) {
                        continue;
                    }
                    if (sectionIds.contains(next)) {
                        found.add(next);
                    } else {
                        queue.add(next);
                    }
                }
            }
            meets.put(section.id, found);
        }

        // Every section stays as low as it can: the base height, unless a section whose roof it
        // meets already has that height, then the next one free. The first build hands heights
        // out from the smallest section up, so larger sections end up higher. Later variations
        // hand them out in a random order, which is what makes the roof line change.
        Collections.shuffle(sections, random);
        if (bySize) {
            sections.sort(Comparator.comparingInt((Region r) -> r.area));
        }
        for (Region section : sections) {
            Set<Integer> taken = new HashSet<>();
            for (int other : meets.get(section.id)) {
                taken.add(height[other]);
            }
            int free = settings.baseHeight();
            while (taken.contains(free)) {
                free++;
            }
            height[section.id] = free;
            layout.tallest = Math.max(layout.tallest, free);
        }
        layout.sections = sections.size();

        // Tall rim on the sections with a courtyard, and on the tallest when the house has steps.
        Set<Integer> withCourtyard = new HashSet<>();
        for (Region yard : plan.courtyards()) {
            withCourtyard.add(yard.parent);
        }
        boolean[] tall = new boolean[count];
        for (Region section : sections) {
            tall[section.id] = withCourtyard.contains(section.id)
                    || (layout.tallest > settings.baseHeight() && height[section.id] == layout.tallest);
        }

        // Small areas take on the tallest section they touch.
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Region room : rooms) {
                if (height[room.id] > 0) {
                    continue;
                }
                int best = -1;
                for (int other : room.neighbours) {
                    if (height[other] > 0 && (best < 0 || height[other] > height[best])) {
                        best = other;
                    }
                }
                if (best >= 0) {
                    height[room.id] = height[best];
                    tall[room.id] = tall[best];
                    changed = true;
                }
            }
        }
        for (Region room : rooms) {
            if (height[room.id] == 0) {
                height[room.id] = layout.tallest;
            }
        }

        int cells = plan.kind.length;
        layout.top = new int[cells];
        layout.box = new boolean[cells];
        layout.tallRim = new boolean[cells];
        for (Region region : plan.regions) {
            int top = height[region.id];
            boolean box = false;
            if (region.courtyard) {
                box = roofed.contains(region.id);
                top = box ? height[region.parent] + BOX_HEIGHT : 0;
            }
            for (int cell : region.cells) {
                layout.top[cell] = top;
                layout.box[cell] = box;
                layout.tallRim[cell] = !box && tall[region.id];
            }
        }
        for (int yard : roofed) {
            layout.tallest = Math.max(layout.tallest, height[plan.regions.get(yard).parent] + BOX_HEIGHT);
        }

        // A wall is as tall as the tallest thing it holds up, and carries that roof's rim.
        for (int cell = 0; cell < cells; cell++) {
            if (!isWall(plan.kind[cell])) {
                continue;
            }
            int gx = cell % plan.width, gz = cell / plan.width;
            for (int i = 0; i < 8; i++) {
                int nx = gx + HousePlan.DX[i], nz = gz + HousePlan.DZ[i];
                if (!plan.inGrid(nx, nz)) {
                    continue;
                }
                int next = plan.index(nx, nz);
                if (!isWall(plan.kind[next]) && layout.top[next] > layout.top[cell]) {
                    copyColumn(layout, next, cell);
                }
            }
        }
        // Wall blocks that touch no room at all (a doubled outline, a stub) match the wall beside them.
        changed = true;
        while (changed) {
            changed = false;
            for (int cell = 0; cell < cells; cell++) {
                if (!isWall(plan.kind[cell]) || layout.top[cell] > 0) {
                    continue;
                }
                int gx = cell % plan.width, gz = cell / plan.width;
                for (int i = 0; i < 8; i++) {
                    int nx = gx + HousePlan.DX[i], nz = gz + HousePlan.DZ[i];
                    if (plan.inGrid(nx, nz) && isWall(plan.kind[plan.index(nx, nz)])
                            && layout.top[plan.index(nx, nz)] > layout.top[cell]) {
                        copyColumn(layout, plan.index(nx, nz), cell);
                        changed = true;
                    }
                }
            }
        }
        return layout;
    }

    private static void copyColumn(Layout layout, int from, int to) {
        layout.top[to] = layout.top[from];
        layout.box[to] = layout.box[from];
        layout.tallRim[to] = layout.tallRim[from];
    }

    private static boolean isWall(byte kind) {
        return kind == HousePlan.WALL || kind == HousePlan.INNER_WALL;
    }

    private static int topAt(HousePlan plan, Layout layout, int gx, int gz) {
        return plan.inGrid(gx, gz) ? layout.top[plan.index(gx, gz)] : 0;
    }

    /**
     * The rim block for a column, or null if the roof does not end here. The rim blocks are
     * stairs whose raised half lies on the side they face, so a straight piece faces the drop.
     * Where the roof drops away on two sides that meet, the piece is an L round that corner
     * (the stairs' "inner" shape), whatever its neighbours are, so the rim always runs on to a
     * taller wall beside it. Where only the corner of the column touches a drop, as at the
     * corners of a courtyard opening, it is the small corner piece (the "outer" shape).
     */
    private static Rim rimAt(HousePlan plan, Layout layout, int cell) {
        int gx = cell % plan.width, gz = cell / plan.width;
        int top = layout.top[cell];
        List<Direction> drops = new ArrayList<>();
        for (Direction side : SIDES) {
            if (topAt(plan, layout, gx + side.getOffsetX(), gz + side.getOffsetZ()) < top) {
                drops.add(side);
            }
        }
        if (drops.size() == 2 && drops.get(0).getAxis() != drops.get(1).getAxis()) {
            Direction facing = drops.get(0), other = drops.get(1);
            return new Rim(facing, other == facing.rotateYCounterclockwise() ? StairShape.INNER_LEFT : StairShape.INNER_RIGHT);
        }
        if (!drops.isEmpty()) {
            return new Rim(drops.get(0), StairShape.STRAIGHT);
        }
        for (int i = 4; i < 8; i++) {
            int dx = HousePlan.DX[i], dz = HousePlan.DZ[i];
            if (topAt(plan, layout, gx + dx, gz + dz) < top) {
                Direction facing = dx > 0 ? Direction.EAST : Direction.WEST;
                Direction other = dz > 0 ? Direction.SOUTH : Direction.NORTH;
                return new Rim(facing, other == facing.rotateYCounterclockwise() ? StairShape.OUTER_LEFT : StairShape.OUTER_RIGHT);
            }
        }
        return null;
    }

    /** Punches doors and windows into the block list. Returns how many windows and outside doors it made. */
    private static int[] cutOpenings(ServerWorld world, HousePlan plan, Layout layout, HouseSettings settings,
            Set<Integer> roofed, Random random, Map<BlockPos, BlockState> blocks) {
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState floor = ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP.getDefaultState();
        int y = plan.y;

        // Plain stretches of outer wall: outside on one side, a room on the other, wall both ways
        // along. A corner, or a spot where another wall joins, is not plain.
        Map<Integer, Direction> plain = new HashMap<>();
        for (int cell = 0; cell < plan.kind.length; cell++) {
            if (plan.kind[cell] != HousePlan.WALL) {
                continue;
            }
            int gx = cell % plan.width, gz = cell / plan.width;
            for (Direction side : SIDES) {
                int dx = side.getOffsetX(), dz = side.getOffsetZ();
                if (plan.kind[plan.index(gx + dx, gz + dz)] == HousePlan.OUTSIDE
                        && plan.kind[plan.index(gx - dx, gz - dz)] == HousePlan.ROOM
                        && isWall(plan.kind[plan.index(gx + dz, gz + dx)])
                        && isWall(plan.kind[plan.index(gx - dz, gz - dx)])) {
                    plain.put(cell, side);
                    break;
                }
            }
        }
        List<Integer> spots = new ArrayList<>(plain.keySet());
        Collections.sort(spots); // a set's order is not fixed, and the same seed must give the same house
        Collections.shuffle(spots, random);

        List<int[]> used = new ArrayList<>();
        int doors = 0, windows = 0;
        Iterator<Integer> iterator = spots.iterator();
        while (iterator.hasNext() && doors < settings.doors()) {
            int cell = iterator.next();
            Direction out = plain.get(cell);
            int x = plan.worldX(cell), z = plan.worldZ(cell);
            if (crowded(used, x, z) || blocked(world, x + out.getOffsetX(), y, z + out.getOffsetZ())
                    || blocked(world, x + out.getOffsetX(), y + 1, z + out.getOffsetZ())) {
                continue;
            }
            iterator.remove();
            used.add(new int[] { x, z });
            cutDoor(blocks, x, y, z, air, floor);
            doors++;
        }

        for (int cell : spots) {
            if (windows >= settings.windows()) {
                break;
            }
            Direction out = plain.get(cell);
            // Keep clear of corners and of walls that meet this one.
            int gx = cell % plan.width, gz = cell / plan.width;
            boolean clear = true;
            for (int step = 1; step <= WINDOW_CLEARANCE && clear; step++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    int nx = gx + sign * step * out.getOffsetZ(), nz = gz + sign * step * out.getOffsetX();
                    clear &= plan.inGrid(nx, nz) && plain.get(plan.index(nx, nz)) == out;
                }
            }
            // Windows only replace plain bricks: not the two dark layers, not the roof layer.
            int lowest = 2, highest = layout.top[cell] - 2;
            if (!clear || highest < lowest) {
                continue;
            }
            int layer = lowest + random.nextInt(highest - lowest + 1);
            int x = plan.worldX(cell), z = plan.worldZ(cell);
            if (crowded(used, x, z) || blocked(world, x + out.getOffsetX(), y + layer, z + out.getOffsetZ())) {
                continue;
            }
            used.add(new int[] { x, z });
            blocks.put(new BlockPos(x, y + layer, z), air);
            if (layer > lowest) {
                // A sill, unless the window already sits on the fading layer.
                blocks.put(new BlockPos(x, y + layer - 1, z), floor);
            }
            windows++;
        }

        for (Region yard : plan.courtyards()) {
            // The ring wall, side by side: the courtyard on one side, the house on the other.
            Map<Direction, List<Integer>> sides = new HashMap<>();
            for (int cell = 0; cell < plan.kind.length; cell++) {
                if (plan.kind[cell] != HousePlan.INNER_WALL) {
                    continue;
                }
                int gx = cell % plan.width, gz = cell / plan.width;
                for (Direction side : SIDES) {
                    int dx = side.getOffsetX(), dz = side.getOffsetZ();
                    if (plan.regionOf[plan.index(gx + dx, gz + dz)] == yard.id
                            && plan.kind[plan.index(gx - dx, gz - dz)] == HousePlan.ROOM) {
                        sides.computeIfAbsent(side, s -> new ArrayList<>()).add(cell);
                    }
                }
            }

            // A door into the house through each side, as near the middle of it as it can be.
            for (Direction side : SIDES) {
                List<Integer> wall = sides.get(side);
                if (wall == null) {
                    continue;
                }
                boolean alongX = side.getOffsetX() == 0;
                double middle = wall.stream().mapToInt(c -> alongX ? plan.worldX(c) : plan.worldZ(c)).average().orElse(0);
                int door = Collections.min(wall,
                        Comparator.comparingDouble((Integer c) -> Math.abs((alongX ? plan.worldX(c) : plan.worldZ(c)) - middle)));
                cutDoor(blocks, plan.worldX(door), y, plan.worldZ(door), air, floor);
            }

            // A roofed courtyard gets as many windows as fit: every second block of each side.
            if (!roofed.contains(yard.id)) {
                continue;
            }
            Set<Integer> straight = new HashSet<>();
            sides.values().forEach(straight::addAll);
            int layer = layout.top[yard.cells.get(0)] - 2; // the middle of the three
            for (int cell : straight) {
                int gx = cell % plan.width, gz = cell / plan.width;
                boolean alone = true;
                for (Direction side : SIDES) {
                    alone &= !straight.contains(plan.index(gx + side.getOffsetX(), gz + side.getOffsetZ()));
                }
                if (alone || ((plan.worldX(cell) + plan.worldZ(cell)) & 1) == 0) {
                    blocks.put(new BlockPos(plan.worldX(cell), y + layer, plan.worldZ(cell)), air);
                    windows++;
                }
            }
        }
        return new int[] { windows, doors };
    }

    /** A doorway two blocks high, with the house's floor carried through under it. */
    private static void cutDoor(Map<BlockPos, BlockState> blocks, int x, int y, int z, BlockState air, BlockState floor) {
        blocks.put(new BlockPos(x, y - 1, z), floor);
        blocks.put(new BlockPos(x, y, z), air);
        blocks.put(new BlockPos(x, y + 1, z), air);
    }

    /** Keeps openings at least two blocks apart. */
    private static boolean crowded(List<int[]> used, int x, int z) {
        for (int[] other : used) {
            if (Math.abs(other[0] - x) + Math.abs(other[1] - z) < 3) {
                return true;
            }
        }
        return false;
    }

    /** True if something solid stands right outside, such as the wall of the house next door. */
    private static boolean blocked(ServerWorld world, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return world.getBlockState(pos).isSolidBlock(world, pos);
    }
}
