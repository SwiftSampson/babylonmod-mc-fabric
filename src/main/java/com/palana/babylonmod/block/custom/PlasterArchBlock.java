package com.palana.babylonmod.block.custom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * One block that becomes a whole plaster arch. The blocks go inside the top of a doorway, in
 * the places the curve of the arch passes through, and each takes the look of its own place:
 * five across over two at each side for a doorway five wide, three across over one at each side
 * for three wide, two side by side for two wide, and a block on its own for one wide.
 *
 * The shapes, their curves and the order of their parts are repeated in
 * tools/arch/gen_plaster_arches.py, which makes the models, and have to stay the same in both.
 */
public class PlasterArchBlock extends Block {
    /** Top row first. X is a part of the arch, O is the opening. The biggest arch comes first. */
    private static final String[][] ARCHES = { { "XXXXX", "XOOOX", "XOOOX" }, { "XXX", "XOX" }, { "XX" }, { "X" } };
    /** Half the width of each opening, and how high its curve rises above the foot of the arch. */
    private static final double[] HALF = { 2.5, 1.5, 1.0, 0.5 }, RISE = { 2.55, 1.4, 0.85, 0.6 };

    public static final int PARTS = 17;
    /** Which way the wall runs. Parts are counted towards the east, or the south. */
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
    public static final IntProperty PART = IntProperty.of("part", 1, PARTS);

    /** For each part: its arch, and its place counted from the bottom left block of the arch's shape. */
    private static final int[] ARCH = new int[PARTS + 1], COL = new int[PARTS + 1], ROW = new int[PARTS + 1];
    private static final int[] MIRRORED = new int[PARTS + 1];
    private static final List<List<Integer>> MEMBERS = new ArrayList<>();
    private static final List<List<int[]>> OPENINGS = new ArrayList<>();
    private static final VoxelShape[][] SHAPES = new VoxelShape[2][PARTS + 1];
    /** A block on its own is the arch one wide. */
    private static final int ALONE;
    /** How far from a change blocks are looked at, and how far from it they are given a new look. */
    private static final int SEARCH_ACROSS = 9, SEARCH_UP = 5, CHANGE_ACROSS = 4, CHANGE_UP = 2;

    static {
        int part = 0;
        for (int arch = 0; arch < ARCHES.length; arch++) {
            String[] rows = ARCHES[arch];
            List<Integer> members = new ArrayList<>();
            List<int[]> opening = new ArrayList<>();
            for (int ri = rows.length - 1; ri >= 0; ri--) {
                for (int ci = 0; ci < rows[ri].length(); ci++) {
                    int row = rows.length - 1 - ri;
                    if (rows[ri].charAt(ci) == 'X') {
                        part++;
                        ARCH[part] = arch;
                        COL[part] = ci;
                        ROW[part] = row;
                        members.add(part);
                    } else {
                        opening.add(new int[] { ci, row });
                    }
                }
            }
            MEMBERS.add(members);
            OPENINGS.add(opening);
        }
        ALONE = part;
        for (int a = 1; a <= PARTS; a++) {
            for (int b = 1; b <= PARTS; b++) {
                if (ARCH[a] == ARCH[b] && ROW[a] == ROW[b] && COL[a] == ARCHES[ARCH[a]][0].length() - 1 - COL[b]) {
                    MIRRORED[a] = b;
                }
            }
            SHAPES[0][a] = shape(a, Direction.Axis.X);
            SHAPES[1][a] = shape(a, Direction.Axis.Z);
        }
    }

    /** The solid of a part, in upright slices two pixels wide that stop at the curve of the opening. */
    private static VoxelShape shape(int part, Direction.Axis axis) {
        double half = HALF[ARCH[part]], rise = RISE[ARCH[part]];
        double left = COL[part] - ARCHES[ARCH[part]][0].length() / 2.0;
        VoxelShape shape = VoxelShapes.empty();
        for (int i = 0; i < 8; i++) {
            double x = left + (i + 0.5) / 8;
            double curve = Math.abs(x) < half ? rise * Math.sqrt(1 - x * x / (half * half)) : 0;
            int from = (int) Math.floor(Math.max(0, Math.min(1, curve - ROW[part])) * 16 + 1e-6);
            if (from >= 16) {
                continue;
            }
            double a = i * 2, b = a + 2;
            shape = VoxelShapes.union(shape, axis == Direction.Axis.X
                    ? Block.createCuboidShape(a, from, 0, b, 16, 16)
                    : Block.createCuboidShape(0, from, a, 16, 16, b));
        }
        return shape.simplify();
    }

    public PlasterArchBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(AXIS, Direction.Axis.X).with(PART, ALONE));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AXIS, PART);
    }

    /** The wall runs across the way the player is looking. */
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(AXIS, context.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(AXIS) == Direction.Axis.X ? 0 : 1][state.get(PART)];
    }

    /** Turned, a wall may run the other way along its line, and then every part changes sides. */
    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        Direction.Axis axis = state.get(AXIS);
        boolean x = axis == Direction.Axis.X;
        switch (rotation) {
            case CLOCKWISE_180:
                return state.with(PART, MIRRORED[state.get(PART)]);
            case CLOCKWISE_90:
                return state.with(AXIS, x ? Direction.Axis.Z : Direction.Axis.X).with(PART, x ? state.get(PART) : MIRRORED[state.get(PART)]);
            case COUNTERCLOCKWISE_90:
                return state.with(AXIS, x ? Direction.Axis.Z : Direction.Axis.X).with(PART, x ? MIRRORED[state.get(PART)] : state.get(PART));
            default:
                return state;
        }
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        boolean flipsX = mirror == BlockMirror.FRONT_BACK, flipsZ = mirror == BlockMirror.LEFT_RIGHT;
        boolean x = state.get(AXIS) == Direction.Axis.X;
        return (x && flipsX) || (!x && flipsZ) ? state.with(PART, MIRRORED[state.get(PART)]) : state;
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !oldState.isOf(this)) {
            arrange(world, pos);
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient && !newState.isOf(this)) {
            arrange(world, pos);
        }
    }

    private boolean mine(World world, BlockPos pos, Direction.Axis axis) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(this) && state.get(AXIS) == axis;
    }

    /**
     * Works out afresh which arch every block near a change belongs to, the biggest arches
     * first, and gives each block the look of its place. A block in no bigger arch stands alone.
     */
    private void arrange(World world, BlockPos pos) {
        for (Direction across : new Direction[] { Direction.EAST, Direction.SOUTH }) {
            Direction.Axis axis = across.getAxis();
            Map<BlockPos, Integer> parts = new HashMap<>();
            for (int arch = 0; arch < ARCHES.length; arch++) {
                for (int dy = -SEARCH_UP; dy <= SEARCH_UP; dy++) {
                    for (int dx = -SEARCH_ACROSS; dx <= SEARCH_ACROSS; dx++) {
                        BlockPos origin = pos.offset(across, dx).up(dy);
                        if (!whole(world, origin, across, axis, arch, parts)) {
                            continue;
                        }
                        for (int part : MEMBERS.get(arch)) {
                            parts.put(origin.offset(across, COL[part]).up(ROW[part]), part);
                        }
                    }
                }
            }
            for (int dy = -CHANGE_UP; dy <= CHANGE_UP; dy++) {
                for (int dx = -CHANGE_ACROSS; dx <= CHANGE_ACROSS; dx++) {
                    BlockPos there = pos.offset(across, dx).up(dy);
                    Integer part = parts.get(there);
                    if (part == null) {
                        continue;
                    }
                    BlockState state = world.getBlockState(there);
                    if (state.get(PART) != part) {
                        world.setBlockState(there, state.with(PART, part), Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }
    }

    /** Whether every block of an arch is in place from this origin, none of them taken, and its opening free. */
    private boolean whole(World world, BlockPos origin, Direction across, Direction.Axis axis, int arch,
            Map<BlockPos, Integer> taken) {
        for (int part : MEMBERS.get(arch)) {
            BlockPos there = origin.offset(across, COL[part]).up(ROW[part]);
            if (taken.containsKey(there) || !mine(world, there, axis)) {
                return false;
            }
        }
        for (int[] open : OPENINGS.get(arch)) {
            if (world.getBlockState(origin.offset(across, open[0]).up(open[1])).isOf(this)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.literal("Place inside the top of a doorway and the arch draws itself.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("1 wide: one block. 2 wide: two side by side.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("3 wide: three across, one below each end.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("5 wide: five across, two below each end.").formatted(Formatting.GRAY));
    }
}
