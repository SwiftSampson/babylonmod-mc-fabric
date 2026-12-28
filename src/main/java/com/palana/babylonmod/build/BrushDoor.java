package com.palana.babylonmod.build;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Works out a doorway for the terrain brush to cut into a house wall: which blocks change, and
 * what happens to the windows it lands on or beside. Nothing is changed here; the blocks are
 * handed back for the brush to set, so the door can be undone like a stroke.
 *
 * <p>A wall is counted in layers from its foot: layer 0 is the dark bottom layer, layer 1 the
 * fading one, then plain baked brick up to the roof layer. A window is one block of air in the
 * plain brick, with a sill under it unless it sits on the fading layer.
 */
public final class BrushDoor {
    /** Two high and one wide, with nothing over it. */
    public static final int BASIC = 0;
    /** Two high with an arch block over it: one, two or three blocks wide. The widest has an arch two blocks high. */
    public static final int ARCH_ONE = 1, ARCH_TWO = 2, ARCH_THREE = 3;
    public static final int TYPES = 4;

    /** How far up a wall from its foot the brush may be aimed, and how far up windows are looked for. */
    private static final int REACH = 24;
    /** Wall there must be between a door and a window, as between any two openings of a house. */
    private static final int CLEARANCE = 2;
    /** How many places further along a window is tried in before it is given up. */
    private static final int MOVE_TRIES = 3;

    private final ServerWorld world;
    /** What is going to change. Everything is read through this, so each step sees the ones before it. */
    private final Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
    /** Along the wall, and through it. */
    private Direction along, through;
    private int removed, moved;

    private BrushDoor(ServerWorld world) {
        this.world = world;
    }

    /** What came of it: the blocks to set and a line to tell the player, or just the line if there is no door. */
    public record Result(Map<BlockPos, BlockState> blocks, String message) {
    }

    public static String name(int type) {
        return switch (type) {
            case ARCH_ONE -> "one wide arch door";
            case ARCH_TWO -> "two wide arch door";
            case ARCH_THREE -> "three wide arch door";
            default -> "basic door";
        };
    }

    /** A door of this type in the wall {@code aimed} is part of, at the foot of the wall. */
    public static Result at(ServerWorld world, BlockPos aimed, int type) {
        return new BrushDoor(world).make(aimed, type);
    }

    private Result make(BlockPos aimed, int type) {
        BlockPos.Mutable probe = aimed.mutableCopy();
        BlockPos foot = null;
        for (int i = 0; i <= REACH; i++) {
            BlockState state = world.getBlockState(probe);
            if (isFoot(state)) {
                foot = probe.toImmutable();
            } else if (foot != null || !solid(probe)) {
                break; // under the wall, or a gap in it
            }
            probe.move(Direction.DOWN);
        }
        if (foot == null) {
            return fail("Aim at a house wall to put a door in it.");
        }
        boolean alongX = wall(foot.east()) && wall(foot.west());
        boolean alongZ = wall(foot.north()) && wall(foot.south());
        if (alongX == alongZ) {
            return fail("A door needs a straight stretch of wall: not a corner, and not where another wall joins.");
        }
        along = alongX ? Direction.EAST : Direction.SOUTH;
        through = along.rotateYClockwise();

        int width = type == ARCH_TWO ? 2 : type == ARCH_THREE ? 3 : 1;
        // A door of two is the column aimed at and the one after it, or failing that the one before.
        int[] firsts = width == 3 ? new int[] { -1 } : width == 2 ? new int[] { 0, -1 } : new int[] { 0 };
        String problem = null;
        for (int first : firsts) {
            plan.clear();
            removed = 0;
            moved = 0;
            problem = cut(foot, first, first + width - 1, type);
            if (problem == null) {
                break;
            }
        }
        if (problem != null) {
            return fail(problem);
        }
        String windows = (removed == 0 ? "" : " " + removed + (removed == 1 ? " window" : " windows") + " removed.")
                + (moved == 0 ? "" : " " + moved + (moved == 1 ? " window" : " windows") + " moved over.");
        String label = name(type);
        return new Result(plan, Character.toUpperCase(label.charAt(0)) + label.substring(1) + " added." + windows);
    }

    private static Result fail(String message) {
        return new Result(null, message);
    }

    /** Plans the door in columns {@code lo} to {@code hi} along the wall from {@code foot}. Returns what is wrong, or null. */
    private String cut(BlockPos foot, int lo, int hi, int type) {
        for (int i = lo; i <= hi; i++) {
            BlockPos column = foot.offset(along, i);
            if (!isFoot(state(column)) || !inLine(column)) {
                return "There is not enough straight wall here for a " + name(type) + ".";
            }
        }
        if (!wall(foot.offset(along, lo - 1)) || !wall(foot.offset(along, hi + 1))) {
            return "A door needs wall on both sides of it: not a corner, another door, or where another wall joins.";
        }

        // Windows the door lands on go first, so that what was a window counts as wall below.
        for (int i = lo; i <= hi; i++) {
            BlockPos column = foot.offset(along, i);
            for (int layer : windows(column)) {
                fill(column, layer);
                removed++;
            }
        }

        BlockState air = Blocks.AIR.getDefaultState();
        BlockState floor = ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP.getDefaultState();
        for (int i = lo; i <= hi; i++) {
            BlockPos column = foot.offset(along, i);
            if (isRoof(state(column.up()))) {
                return "The wall is too low here for a door.";
            }
            plan.put(column, air);
            plan.put(column.up(), air);
            if (!state(column.down()).isOf(floor.getBlock())) {
                plan.put(column.down(), floor);
            }
        }

        BlockPos left = foot.offset(along, lo), right = foot.offset(along, hi);
        Direction toLeft = along.getOpposite();
        boolean fits = true;
        switch (type) {
            case ARCH_ONE -> fits = arch(left.up(2), ModBlocks.SANDSTONE_SINGLE_ARCH.getDefaultState()
                    .with(Properties.HORIZONTAL_FACING, through));
            case ARCH_TWO -> {
                // Each block is half the arch, and faces the side its wall is on.
                BlockState half = ModBlocks.SANDSTONE_DOUBLE_ARCH.getDefaultState();
                fits = arch(left.up(2), half.with(Properties.HORIZONTAL_FACING, toLeft))
                        && arch(right.up(2), half.with(Properties.HORIZONTAL_FACING, along));
            }
            case ARCH_THREE -> {
                BlockState side = ModBlocks.SANDSTONE_TRIPLE_ARCH.getDefaultState();
                fits = arch(left.up(2), side.with(StairsBlock.FACING, toLeft).with(StairsBlock.HALF, BlockHalf.BOTTOM))
                        && arch(right.up(2), side.with(StairsBlock.FACING, along).with(StairsBlock.HALF, BlockHalf.BOTTOM))
                        && arch(left.up(3), side.with(StairsBlock.FACING, toLeft).with(StairsBlock.HALF, BlockHalf.TOP))
                        && arch(right.up(3), side.with(StairsBlock.FACING, along).with(StairsBlock.HALF, BlockHalf.TOP))
                        && arch(foot.up(2), air)
                        && arch(foot.up(3), ModBlocks.SANDSTONE_TRIPLE_ARCH_CENTER.getDefaultState()
                                .with(Properties.HORIZONTAL_FACING, through));
            }
            default -> fits = solid(left.up(2));
        }
        if (!fits) {
            return type == BASIC ? "The wall is too low here for a door."
                    : "The wall is too low here for a " + name(type) + ": the arch needs plain baked brick to go in.";
        }

        // Windows close beside the door move further along the wall, or go if they cannot.
        for (int way = -1; way <= 1; way += 2) {
            int edge = way < 0 ? lo : hi;
            for (int d = 1; d <= CLEARANCE; d++) {
                BlockPos column = foot.offset(along, edge + way * d);
                if (!solid(column) || !inLine(column)) {
                    break; // the end of the wall
                }
                for (int layer : windows(column)) {
                    fill(column, layer);
                    boolean placed = false;
                    for (int further = CLEARANCE + 1; further <= CLEARANCE + MOVE_TRIES && !placed; further++) {
                        BlockPos target = foot.offset(along, edge + way * further);
                        if (windowFits(target, layer)) {
                            plan.put(target.up(layer), air);
                            if (layer > 2) {
                                plan.put(target.up(layer - 1), floor); // the sill
                            }
                            placed = true;
                        }
                    }
                    if (placed) {
                        moved++;
                    } else {
                        removed++;
                    }
                }
            }
        }
        return null;
    }

    /** Puts a piece of an arch, or the air under one, where there is plain brick now. False if there is anything else. */
    private boolean arch(BlockPos pos, BlockState piece) {
        if (!state(pos).isOf(ModBlocks.BAKED_BRICK)) {
            return false;
        }
        plan.put(pos, piece);
        return true;
    }

    /**
     * The house wand's rules for a window, for one at {@code layer} of the column at {@code foot}:
     * plain brick to replace, two blocks of plain wall to each side with no other opening in
     * them, and nothing solid right outside or inside it.
     */
    private boolean windowFits(BlockPos foot, int layer) {
        if (!plainColumn(foot) || !state(foot.up(layer)).isOf(ModBlocks.BAKED_BRICK)
                || layer > 2 && !state(foot.up(layer - 1)).isOf(ModBlocks.BAKED_BRICK)
                || solid(foot.up(layer).offset(through)) || solid(foot.up(layer).offset(through.getOpposite()))) {
            return false;
        }
        for (int d = 1; d <= CLEARANCE; d++) {
            if (!plainColumn(foot.offset(along, d)) || !plainColumn(foot.offset(along, -d))) {
                return false;
            }
        }
        return true;
    }

    /** A column of the wall with no door or window in it. */
    private boolean plainColumn(BlockPos foot) {
        return solid(foot) && solid(foot.up()) && inLine(foot) && windows(foot).isEmpty();
    }

    /** The layers of this column that are windows. */
    private List<Integer> windows(BlockPos foot) {
        List<Integer> layers = new ArrayList<>();
        for (int layer = 2; layer <= REACH; layer++) {
            BlockState state = state(foot.up(layer));
            if (isRoof(state)) {
                break;
            }
            if (state.isAir()) {
                if (!solid(foot.up(layer + 1))) {
                    break; // above the wall
                }
                layers.add(layer);
            }
        }
        return layers;
    }

    /** Bricks a window up, and its sill with it. */
    private void fill(BlockPos foot, int layer) {
        BlockState brick = ModBlocks.BAKED_BRICK.getDefaultState();
        plan.put(foot.up(layer), brick);
        if (layer > 2 && state(foot.up(layer - 1)).isOf(ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP)) {
            plan.put(foot.up(layer - 1), brick);
        }
    }

    private static boolean isFoot(BlockState state) {
        return state.isOf(ModBlocks.BAKED_BRICKS_BOTTOM_DARK);
    }

    private static boolean isRoof(BlockState state) {
        return state.isOf(ModBlocks.BAKED_BRICKS_TOP_FADE_MUD_TOP);
    }

    private BlockState state(BlockPos pos) {
        BlockState planned = plan.get(pos);
        return planned != null ? planned : world.getBlockState(pos);
    }

    private boolean solid(BlockPos pos) {
        return state(pos).isSolidBlock(world, pos);
    }

    /** Wall at least two blocks high. */
    private boolean wall(BlockPos pos) {
        return solid(pos) && solid(pos.up());
    }

    /** Whether no other wall meets the wall at this column, in front of it or behind. */
    private boolean inLine(BlockPos foot) {
        return !wall(foot.offset(through)) && !wall(foot.offset(through.getOpposite()));
    }
}
