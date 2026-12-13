package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A one block high baked brick outline, read off the ground and sorted into walls, rooms and
 * courtyards. It never changes once read: every variation of a house is built from the same plan.
 *
 * The outline is flattened into a grid with one spare cell all round. A room is an area the
 * outline closes off. A courtyard is the inside of a separate ring of bricks standing free
 * inside a room, touching the outer outline nowhere.
 */
public final class HousePlan {
    public static final byte OUTSIDE = 0, WALL = 1, INNER_WALL = 2, ROOM = 3, COURTYARD = 4;

    private static final int MAX_OUTLINE_BLOCKS = 8000;
    private static final int MAX_SPAN = 160;

    /** The four straight neighbours, then the four diagonal ones. */
    static final int[] DX = { 1, -1, 0, 0, 1, 1, -1, -1 };
    static final int[] DZ = { 0, 0, 1, -1, 1, -1, 1, -1 };

    public static final class Region {
        public final int id;
        public final boolean courtyard;
        public final List<Integer> cells = new ArrayList<>();
        /** For a courtyard: the room it stands in. */
        public int parent = -1;
        /** For a room: the rooms it shares a wall with. */
        public final Set<Integer> neighbours = new HashSet<>();
        /** For a room: floor area including the courtyards inside it, which is what "larger" means. */
        public int area;

        Region(int id, boolean courtyard) {
            this.id = id;
            this.courtyard = courtyard;
        }
    }

    /** Thrown with a message meant for the player. */
    public static final class PlanException extends Exception {
        public PlanException(String message) {
            super(message);
        }
    }

    public final int y;
    public final int originX, originZ;
    public final int width, depth;
    public final byte[] kind;
    /** Region id of a room or courtyard cell, -1 for anything else. */
    public final int[] regionOf;
    public final List<Region> regions = new ArrayList<>();

    private HousePlan(int y, int originX, int originZ, int width, int depth) {
        this.y = y;
        this.originX = originX;
        this.originZ = originZ;
        this.width = width;
        this.depth = depth;
        this.kind = new byte[width * depth];
        this.regionOf = new int[width * depth];
        Arrays.fill(regionOf, -1);
    }

    public int index(int gx, int gz) {
        return gz * width + gx;
    }

    public boolean inGrid(int gx, int gz) {
        return gx >= 0 && gz >= 0 && gx < width && gz < depth;
    }

    public int worldX(int cell) {
        return originX + cell % width;
    }

    public int worldZ(int cell) {
        return originZ + cell / width;
    }

    /** The grid cell over this column, or -1 if the column is not part of the house. */
    public int cellAt(int x, int z) {
        int gx = x - originX, gz = z - originZ;
        if (!inGrid(gx, gz)) {
            return -1;
        }
        int cell = index(gx, gz);
        return kind[cell] == OUTSIDE ? -1 : cell;
    }

    public List<Region> rooms() {
        return regions.stream().filter(r -> !r.courtyard).toList();
    }

    public List<Region> courtyards() {
        return regions.stream().filter(r -> r.courtyard).toList();
    }

    private static boolean isOutline(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(ModBlocks.BAKED_BRICK);
    }

    public static HousePlan read(World world, BlockPos start) throws PlanException {
        if (!isOutline(world, start)) {
            throw new PlanException("Click the baked brick outline of a house.");
        }
        int y = start.getY();

        // The run of bricks the player clicked, at this height only.
        Set<Long> outline = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        outline.add(start.asLong());
        queue.add(start);
        int minX = start.getX(), maxX = minX, minZ = start.getZ(), maxZ = minZ;
        BlockPos.Mutable probe = new BlockPos.Mutable();
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ());
            if (outline.size() > MAX_OUTLINE_BLOCKS || maxX - minX > MAX_SPAN || maxZ - minZ > MAX_SPAN) {
                throw new PlanException("That outline is too big to be one house. Is it joined to something else?");
            }
            for (int i = 0; i < 4; i++) {
                probe.set(pos.getX() + DX[i], y, pos.getZ() + DZ[i]);
                if (isOutline(world, probe) && outline.add(probe.asLong())) {
                    queue.add(probe.toImmutable());
                }
            }
        }

        int originX = minX - 1, originZ = minZ - 1;
        int width = maxX - minX + 3, depth = maxZ - minZ + 3;
        boolean[] walls = new boolean[width * depth];
        for (long packed : outline) {
            walls[(BlockPos.unpackLongZ(packed) - originZ) * width + BlockPos.unpackLongX(packed) - originX] = true;
        }
        return of(y, originX, originZ, width, depth, walls,
                cell -> isOutline(world, new BlockPos(originX + cell % width, y, originZ + cell / width)));
    }

    /**
     * Sorts a grid of bricks into a plan. {@code walls} is the outer outline with everything
     * joined to it, one spare cell all round. {@code innerBrick} says whether a cell inside the
     * outline holds a brick that is not part of it, which makes it part of a courtyard ring.
     */
    static HousePlan of(int y, int originX, int originZ, int width, int depth, boolean[] walls, IntPredicate innerBrick)
            throws PlanException {
        HousePlan plan = new HousePlan(y, originX, originZ, width, depth);
        for (int cell = 0; cell < walls.length; cell++) {
            if (walls[cell]) {
                plan.kind[cell] = WALL;
            }
        }

        // Everything the outline does not close off is outside. The spare cells round the edge
        // join it all up, so one fill from a corner finds it.
        boolean[] outside = new boolean[plan.kind.length];
        ArrayDeque<Integer> cells = new ArrayDeque<>();
        outside[0] = true;
        cells.add(0);
        while (!cells.isEmpty()) {
            int cell = cells.poll();
            int gx = cell % plan.width, gz = cell / plan.width;
            for (int i = 0; i < 4; i++) {
                int nx = gx + DX[i], nz = gz + DZ[i];
                if (plan.inGrid(nx, nz)) {
                    int next = plan.index(nx, nz);
                    if (!outside[next] && plan.kind[next] != WALL) {
                        outside[next] = true;
                        cells.add(next);
                    }
                }
            }
        }

        // Bricks standing free inside the outline are the rings round courtyards.
        boolean anyInside = false;
        for (int cell = 0; cell < plan.kind.length; cell++) {
            if (plan.kind[cell] == WALL || outside[cell]) {
                continue;
            }
            anyInside = true;
            plan.kind[cell] = innerBrick.test(cell) ? INNER_WALL : ROOM;
        }
        if (!anyInside) {
            throw new PlanException("That outline does not close off any space. Check it for gaps.");
        }

        // Split the open cells into separate areas. An area that touches the outer outline is a
        // room, one walled in by free standing bricks alone is a courtyard.
        for (int cell = 0; cell < plan.kind.length; cell++) {
            if (plan.kind[cell] != ROOM || plan.regionOf[cell] >= 0) {
                continue;
            }
            List<Integer> members = new ArrayList<>();
            boolean touchesOutline = false;
            plan.regionOf[cell] = plan.regions.size();
            cells.add(cell);
            while (!cells.isEmpty()) {
                int current = cells.poll();
                members.add(current);
                int gx = current % plan.width, gz = current / plan.width;
                for (int i = 0; i < 4; i++) {
                    int next = plan.index(gx + DX[i], gz + DZ[i]);
                    if (plan.kind[next] == WALL) {
                        touchesOutline = true;
                    } else if (plan.kind[next] == ROOM && plan.regionOf[next] < 0) {
                        plan.regionOf[next] = plan.regions.size();
                        cells.add(next);
                    }
                }
            }
            Region region = new Region(plan.regions.size(), !touchesOutline);
            region.cells.addAll(members);
            plan.regions.add(region);
        }

        plan.linkRegions();
        if (plan.rooms().isEmpty()) {
            throw new PlanException("That looks like a courtyard ring. Click the outer outline of the house.");
        }
        return plan;
    }

    /** Works out which room each courtyard stands in and which rooms share a wall. */
    private void linkRegions() {
        // Which areas each wall cell touches, corners included.
        Map<Integer, Set<Integer>> touching = new HashMap<>();
        for (int cell = 0; cell < kind.length; cell++) {
            if (kind[cell] != WALL && kind[cell] != INNER_WALL) {
                continue;
            }
            Set<Integer> found = new HashSet<>();
            int gx = cell % width, gz = cell / width;
            for (int i = 0; i < 8; i++) {
                int nx = gx + DX[i], nz = gz + DZ[i];
                if (inGrid(nx, nz) && regionOf[index(nx, nz)] >= 0) {
                    found.add(regionOf[index(nx, nz)]);
                }
            }
            touching.put(cell, found);
        }

        for (Region yard : courtyards()) {
            Map<Integer, Integer> votes = new HashMap<>();
            for (Set<Integer> found : touching.values()) {
                if (found.contains(yard.id)) {
                    for (int other : found) {
                        if (!regions.get(other).courtyard) {
                            votes.merge(other, 1, Integer::sum);
                        }
                    }
                }
            }
            votes.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(e -> yard.parent = e.getKey());
        }

        // A ring with no room round it has nothing to be a courtyard of, so it is just a room.
        for (int i = 0; i < regions.size(); i++) {
            Region region = regions.get(i);
            if (region.courtyard && region.parent < 0) {
                Region room = new Region(region.id, false);
                room.cells.addAll(region.cells);
                regions.set(i, room);
            }
        }

        for (Set<Integer> found : touching.values()) {
            for (int a : found) {
                for (int b : found) {
                    if (a != b && !regions.get(a).courtyard && !regions.get(b).courtyard) {
                        regions.get(a).neighbours.add(b);
                    }
                }
            }
        }

        for (Region room : rooms()) {
            room.area = room.cells.size();
        }
        for (Region yard : courtyards()) {
            regions.get(yard.parent).area += yard.cells.size();
        }
    }

    /** The courtyard at or nearest to this column, within a few blocks. */
    public Region courtyardNear(int x, int z) {
        Region best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Region yard : courtyards()) {
            for (int cell : yard.cells) {
                int distance = Math.max(Math.abs(worldX(cell) - x), Math.abs(worldZ(cell) - z));
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = yard;
                }
            }
        }
        return bestDistance <= 3 ? best : null;
    }
}
