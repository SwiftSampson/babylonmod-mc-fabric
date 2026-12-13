package com.palana.babylonmod.build;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.palana.babylonmod.build.HousePlan.PlanException;

import net.minecraft.util.math.BlockPos;

/**
 * Invents the ground plan of a house to fit an area painted with the plot brush, in place of an
 * outline laid by hand. The result is an ordinary {@link HousePlan}, so the builder treats it
 * exactly like a hand made one.
 *
 * The house is a handful of overlapping rectangles that all lie inside the paint. Each rectangle
 * is a section with its own walls. Where two overlap, the earlier one keeps its full shape and
 * the later one becomes the part sticking out from it, which is what gives L, T and stepped
 * houses. Sections with enough room get a courtyard ring standing free inside them.
 */
final class HouseSketch {
    private static final int MAX_SPAN = 120;
    private static final int MAX_SECTIONS = 14;
    /** A plot is filled with about this many sections, so a big plot gets big sections. */
    private static final int SECTIONS_AIMED_FOR = 6;
    private static final int LARGEST_TYPICAL = 30;
    private static final int TRIES = 300;
    /** Outer size of the smallest section: walls plus a room three blocks across. */
    private static final int MIN_SIDE = 5;
    /** Clear floor kept between a courtyard ring and any wall. */
    private static final int YARD_GAP = 2;
    private static final int MIN_RING = 4, MAX_RING = 7;

    private HouseSketch() {
    }

    static HousePlan draw(Map<Long, Integer> area, HouseSettings settings, Random random) throws PlanException {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        Map<Integer, Integer> levels = new HashMap<>();
        for (Map.Entry<Long, Integer> column : area.entrySet()) {
            int x = BlockPos.unpackLongX(column.getKey()), z = BlockPos.unpackLongZ(column.getKey());
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
            levels.merge(column.getValue(), 1, Integer::sum);
        }
        if (maxX - minX > MAX_SPAN || maxZ - minZ > MAX_SPAN) {
            throw new PlanException("That painted area is too big to be one house.");
        }
        // The house stands on the level most of the paint is at.
        int ground = 0, most = 0;
        for (Map.Entry<Integer, Integer> level : levels.entrySet()) {
            if (level.getValue() > most || (level.getValue() == most && level.getKey() < ground)) {
                ground = level.getKey();
                most = level.getValue();
            }
        }

        // The same grid a plan uses: one spare cell all round.
        int originX = minX - 1, originZ = minZ - 1;
        int width = maxX - minX + 3, depth = maxZ - minZ + 3;
        boolean[] painted = new boolean[width * depth];
        List<Integer> paintedCells = new ArrayList<>();
        for (int gz = 1; gz < depth - 1; gz++) { // in grid order, so one seed always gives one house
            for (int gx = 1; gx < width - 1; gx++) {
                if (area.containsKey(HousePaint.key(originX + gx, originZ + gz))) {
                    painted[gz * width + gx] = true;
                    paintedCells.add(gz * width + gx);
                }
            }
        }
        // Running totals, to ask "is this whole rectangle painted" in one step.
        int[] sums = new int[(width + 1) * (depth + 1)];
        for (int gz = 0; gz < depth; gz++) {
            for (int gx = 0; gx < width; gx++) {
                sums[(gz + 1) * (width + 1) + gx + 1] = (painted[gz * width + gx] ? 1 : 0)
                        + sums[gz * (width + 1) + gx + 1] + sums[(gz + 1) * (width + 1) + gx] - sums[gz * (width + 1) + gx];
            }
        }

        // The setting is the size for a small plot. On a big one the sections grow with it,
        // otherwise the house would be a few small rooms lost in the middle of the paint.
        int typical = Math.max(settings.sectionSize(),
                Math.min(LARGEST_TYPICAL, (int) Math.round(Math.sqrt(paintedCells.size() / (double) SECTIONS_AIMED_FOR))));
        int smallest = Math.max(MIN_SIDE, Math.round(typical * 0.6f));
        int largest = Math.max(smallest, Math.round(typical * 1.5f));

        // Which section each cell of the house belongs to, -1 for none.
        int[] owner = new int[width * depth];
        java.util.Arrays.fill(owner, -1);
        int covered = 0, sections = 0;
        List<int[]> placed = new ArrayList<>();
        while (sections < MAX_SECTIONS) {
            int[] best = null;
            double bestScore = 0;
            for (int attempt = 0; attempt < TRIES; attempt++) {
                // Mostly sections of the size asked for; the last tries take anything that fits.
                int low = attempt < TRIES * 2 / 3 ? smallest : MIN_SIDE;
                int w = low + random.nextInt(largest - low + 1), d = low + random.nextInt(largest - low + 1);
                int through = paintedCells.get(random.nextInt(paintedCells.size()));
                int x0 = through % width - random.nextInt(w), z0 = through / width - random.nextInt(d);
                if (x0 < 1 || z0 < 1 || x0 + w > width - 1 || z0 + d > depth - 1
                        || sums[(z0 + d) * (width + 1) + x0 + w] - sums[z0 * (width + 1) + x0 + w]
                                - sums[(z0 + d) * (width + 1) + x0] + sums[z0 * (width + 1) + x0] != w * d) {
                    continue;
                }
                // A wall line one block off another section's makes a one block step in the wall,
                // which reads as a mistake once the two sections have different heights.
                boolean step = false;
                for (int[] other : placed) {
                    // Only sections that touch can make a step.
                    if (x0 > other[0] + other[2] || x0 + w < other[0] || z0 > other[1] + other[3] || z0 + d < other[1]) {
                        continue;
                    }
                    step |= oneApart(x0, other[0]) || oneApart(x0, other[0] + other[2] - 1)
                            || oneApart(x0 + w - 1, other[0]) || oneApart(x0 + w - 1, other[0] + other[2] - 1)
                            || oneApart(z0, other[1]) || oneApart(z0, other[1] + other[3] - 1)
                            || oneApart(z0 + d - 1, other[1]) || oneApart(z0 + d - 1, other[1] + other[3] - 1);
                }
                if (step) {
                    continue;
                }
                int added = roomAdded(owner, width, x0, z0, w, d, sections > 0);
                if (added == 0) {
                    continue;
                }
                double score = added * (0.5 + random.nextDouble() * 0.5);
                if (score > bestScore) {
                    bestScore = score;
                    best = new int[] { x0, z0, w, d };
                }
            }
            if (best == null) {
                break;
            }
            for (int gz = best[1]; gz < best[1] + best[3]; gz++) {
                for (int gx = best[0]; gx < best[0] + best[2]; gx++) {
                    if (owner[gz * width + gx] < 0) {
                        owner[gz * width + gx] = sections;
                        covered++;
                    }
                }
            }
            placed.add(best);
            sections++;
            // Stop once the paint is nearly full, and now and then a little before that.
            if (covered >= paintedCells.size() * 0.92 || (covered >= paintedCells.size() * 0.8 && random.nextInt(100) < 20)) {
                break;
            }
        }
        if (sections == 0) {
            throw new PlanException("The painted area is too narrow for a house. It needs a clear " + MIN_SIDE + " by " + MIN_SIDE + " blocks.");
        }

        boolean[] walls = new boolean[width * depth];
        boolean[] floor = new boolean[width * depth];
        for (int cell = 0; cell < owner.length; cell++) {
            if (owner[cell] >= 0) {
                walls[cell] = isWall(owner, width, cell % width, cell / width, owner[cell]);
                floor[cell] = !walls[cell];
            }
        }

        boolean[] rings = new boolean[width * depth];
        for (int section = 0; section < sections; section++) {
            int room = 0;
            List<Integer> cells = new ArrayList<>();
            for (int cell = 0; cell < owner.length; cell++) {
                if (owner[cell] == section && floor[cell]) {
                    cells.add(cell);
                    room++;
                }
            }
            if (cells.isEmpty() || random.nextInt(100) >= settings.courtyardChance()) {
                continue;
            }
            // A large section may get a second courtyard, a very large one a third.
            int yards = 1 + random.nextInt(1 + Math.min(2, room / 200));
            for (int yard = 0; yard < yards; yard++) {
                // Every place a ring could stand, so a section with room for one always finds it.
                List<int[]> places = new ArrayList<>();
                for (int corner : cells) {
                    int x0 = corner % width, z0 = corner / width;
                    for (int w = MIN_RING; w <= MAX_RING; w++) {
                        for (int d = Math.max(MIN_RING, w - 1); d <= Math.min(MAX_RING, w + 1); d++) {
                            if (clearFloor(owner, floor, width, depth, section, x0 - YARD_GAP, z0 - YARD_GAP, w + 2 * YARD_GAP, d + 2 * YARD_GAP)) {
                                places.add(new int[] { x0, z0, w, d });
                            }
                        }
                    }
                }
                if (places.isEmpty()) {
                    break;
                }
                int[] place = places.get(random.nextInt(places.size()));
                int x0 = place[0], z0 = place[1], w = place[2], d = place[3];
                for (int gz = z0 - YARD_GAP; gz < z0 + d + YARD_GAP; gz++) {
                    for (int gx = x0 - YARD_GAP; gx < x0 + w + YARD_GAP; gx++) {
                        floor[gz * width + gx] = false; // nothing else may stand this close
                        if (gx >= x0 && gx < x0 + w && gz >= z0 && gz < z0 + d
                                && (gx == x0 || gx == x0 + w - 1 || gz == z0 || gz == z0 + d - 1)) {
                            rings[gz * width + gx] = true;
                        }
                    }
                }
            }
        }

        return HousePlan.of(ground + 1, originX, originZ, width, depth, walls, cell -> rings[cell]);
    }

    private static boolean oneApart(int a, int b) {
        return Math.abs(a - b) == 1;
    }

    /**
     * How many cells a new section would add to the house, or 0 if it should not be added: it
     * has to overlap what is there (so the walls are shared, not doubled) and the part that
     * sticks out has to be a proper room, at least three blocks across everywhere.
     */
    private static int roomAdded(int[] owner, int width, int x0, int z0, int w, int d, boolean mustJoin) {
        int overlap = 0;
        for (int gz = z0; gz < z0 + d; gz++) {
            for (int gx = x0; gx < x0 + w; gx++) {
                if (owner[gz * width + gx] >= 0) {
                    overlap++;
                }
            }
        }
        int added = w * d - overlap;
        if (mustJoin && (overlap < 3 || added < 12)) {
            return 0;
        }

        // The new part's floor: its cells that are not against the outside. Cells against an
        // earlier section need no wall, that section already has one there.
        boolean[] room = new boolean[w * d];
        boolean[] wall = new boolean[w * d];
        int roomCells = 0;
        for (int gz = z0; gz < z0 + d; gz++) {
            for (int gx = x0; gx < x0 + w; gx++) {
                if (owner[gz * width + gx] >= 0) {
                    continue;
                }
                boolean edge = false;
                for (int i = 0; i < 8 && !edge; i++) {
                    int nx = gx + HousePlan.DX[i], nz = gz + HousePlan.DZ[i];
                    boolean inRectangle = nx >= x0 && nx < x0 + w && nz >= z0 && nz < z0 + d;
                    edge = !inRectangle && owner[nz * width + nx] < 0;
                }
                if (edge) {
                    wall[(gz - z0) * w + gx - x0] = true;
                } else {
                    room[(gz - z0) * w + gx - x0] = true;
                    roomCells++;
                }
            }
        }
        if (roomCells < 9) {
            return 0;
        }
        // Every new wall has to have new floor beside it. A wall with none is a second wall laid
        // along an earlier section's, which shows as a channel between two rims.
        for (int rz = 0; rz < d; rz++) {
            for (int rx = 0; rx < w; rx++) {
                if (!wall[rz * w + rx]) {
                    continue;
                }
                boolean beside = false;
                for (int i = 0; i < 8 && !beside; i++) {
                    int nx = rx + HousePlan.DX[i], nz = rz + HousePlan.DZ[i];
                    beside = nx >= 0 && nx < w && nz >= 0 && nz < d && room[nz * w + nx];
                }
                if (!beside) {
                    return 0;
                }
            }
        }
        // Every floor cell has to sit in some three by three patch of floor.
        boolean[] roomy = new boolean[w * d];
        for (int rz = 0; rz + 2 < d; rz++) {
            for (int rx = 0; rx + 2 < w; rx++) {
                boolean all = true;
                for (int i = 0; i < 9 && all; i++) {
                    all = room[(rz + i / 3) * w + rx + i % 3];
                }
                if (all) {
                    for (int i = 0; i < 9; i++) {
                        roomy[(rz + i / 3) * w + rx + i % 3] = true;
                    }
                }
            }
        }
        for (int i = 0; i < room.length; i++) {
            if (room[i] && !roomy[i]) {
                return 0;
            }
        }
        return added;
    }

    /** A cell is wall if it is against the outside, or against a section added after its own. */
    private static boolean isWall(int[] owner, int width, int gx, int gz, int section) {
        for (int i = 0; i < 8; i++) {
            int other = owner[(gz + HousePlan.DZ[i]) * width + gx + HousePlan.DX[i]];
            if (other < 0 || other > section) {
                return true;
            }
        }
        return false;
    }

    private static boolean clearFloor(int[] owner, boolean[] floor, int width, int depth, int section, int x0, int z0, int w, int d) {
        if (x0 < 0 || z0 < 0 || x0 + w > width || z0 + d > depth) {
            return false;
        }
        for (int gz = z0; gz < z0 + d; gz++) {
            for (int gx = x0; gx < x0 + w; gx++) {
                if (!floor[gz * width + gx] || owner[gz * width + gx] != section) {
                    return false;
                }
            }
        }
        return true;
    }
}
