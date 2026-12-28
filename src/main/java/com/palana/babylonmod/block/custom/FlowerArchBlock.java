package com.palana.babylonmod.block.custom;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * One block that becomes a whole arch with a band of flowers bent over it. Lay the blocks out in
 * the shape of an arch, three or five wide, and when the last one goes in each takes the look of
 * its own place in it. Until then, and wherever the shape is broken, they are plain lapis brick.
 *
 * The two shapes and the order of their parts are repeated in tools/arch/GenFlowerArch.java,
 * which makes the textures and models, and have to stay the same in both.
 */
public class FlowerArchBlock extends HorizontalFacingBlock {
    /** Top row first. X is a part of the arch, O is the opening, a dot is ordinary wall. */
    private static final String[] FIVE = { ".XXXXX.", "XXXXXXX", "XXOOOXX", "XXOOOXX", "XOOOOOX" };
    private static final String[] TRIPLE = { ".XXX.", "XXXXX", "XXOXX", "XOOOX" };
    private static final String[][] ARCHES = { FIVE, TRIPLE };
    /** Half the width of each opening, and its height above the foot of the arch. */
    private static final double[] HALF = { 2.5, 1.5 }, RISE = { 2.5, 1.33 };

    public static final int PARTS = 36;
    /** 0 is a block that is not part of an arch. */
    public static final IntProperty PART = IntProperty.of("part", 0, PARTS);

    /** For each part: its arch, and where it is from the middle of the opening at the arch's foot. */
    private static final int[] ARCH = new int[PARTS + 1], COL = new int[PARTS + 1], ROW = new int[PARTS + 1];
    private static final int[] MIRRORED = new int[PARTS + 1];
    /** For each arch: the parts it is made of, and the places its opening must leave free, as {col, row}. */
    private static final List<List<Integer>> MEMBERS = new ArrayList<>();
    private static final List<List<int[]>> OPENINGS = new ArrayList<>();
    private static final VoxelShape[][] SHAPES = new VoxelShape[4][PARTS + 1];
    private static final boolean[] WHOLE = new boolean[PARTS + 1];
    /** How far a change can be from a block of an arch it belongs to. */
    private static final int REACH_ACROSS = 6, REACH_UP = 4;

    static {
        int part = 0;
        for (int arch = 0; arch < ARCHES.length; arch++) {
            String[] rows = ARCHES[arch];
            List<Integer> members = new ArrayList<>();
            List<int[]> opening = new ArrayList<>();
            for (int ri = rows.length - 1; ri >= 0; ri--) {
                for (int ci = 0; ci < rows[ri].length(); ci++) {
                    int col = ci - rows[ri].length() / 2, row = rows.length - 2 - ri;
                    if (rows[ri].charAt(ci) == 'X') {
                        part++;
                        ARCH[part] = arch;
                        COL[part] = col;
                        ROW[part] = row;
                        members.add(part);
                    } else if (rows[ri].charAt(ci) == 'O') {
                        opening.add(new int[] { col, row });
                    }
                }
            }
            MEMBERS.add(members);
            OPENINGS.add(opening);
        }
        for (int a = 1; a <= PARTS; a++) {
            for (int b = 1; b <= PARTS; b++) {
                if (ARCH[a] == ARCH[b] && ROW[a] == ROW[b] && COL[a] == -COL[b]) {
                    MIRRORED[a] = b;
                }
            }
        }
        for (Direction facing : Direction.Type.HORIZONTAL) {
            for (int p = 0; p <= PARTS; p++) {
                SHAPES[facing.getHorizontal()][p] = shape(p, facing);
            }
        }
    }

    /** The solid of a part, in upright slices two pixels wide that stop at the curve of the opening. */
    private static VoxelShape shape(int part, Direction facing) {
        WHOLE[part] = true;
        if (part == 0 || ROW[part] < 0) {
            return VoxelShapes.fullCube();
        }
        double half = HALF[ARCH[part]], rise = RISE[ARCH[part]];
        Direction right = facing.rotateYCounterclockwise();
        VoxelShape shape = VoxelShapes.empty();
        for (int i = 0; i < 8; i++) {
            double x = COL[part] - 0.5 + (i + 0.5) / 8;
            double curve = Math.abs(x) < half ? rise * Math.sqrt(1 - x * x / (half * half)) : 0;
            int from = (int) Math.floor(Math.max(0, Math.min(1, curve - ROW[part])) * 16 + 1e-6);
            if (from > 0) {
                WHOLE[part] = false;
            }
            if (from >= 16) {
                continue;
            }
            double a = i * 2, b = a + 2;
            if (right == Direction.WEST || right == Direction.NORTH) {
                double swap = 16 - b;
                b = 16 - a;
                a = swap;
            }
            shape = VoxelShapes.union(shape, right.getAxis() == Direction.Axis.X
                    ? Block.createCuboidShape(a, from, 0, b, 16, 16)
                    : Block.createCuboidShape(0, from, a, 16, 16, b));
        }
        return WHOLE[part] ? VoxelShapes.fullCube() : shape.simplify();
    }

    public FlowerArchBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(PART, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    /** The front of the block faces whoever places it. */
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(FACING).getHorizontal()][state.get(PART)];
    }

    /** A whole block of the arch stops light like any wall, though the block is not marked as solid. */
    @Override
    public int getOpacity(BlockState state, BlockView world, BlockPos pos) {
        return WHOLE[state.get(PART)] ? world.getMaxLightLevel() : super.getOpacity(state, world, pos);
    }

    /** Turned over, an arch keeps its shape but every part changes sides. */
    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        if (mirror == BlockMirror.NONE) {
            return state;
        }
        return state.with(FACING, mirror.apply(state.get(FACING))).with(PART, MIRRORED[state.get(PART)]);
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (world.isClient || oldState.isOf(this)) {
            return;
        }
        breakUp(world, pos);
        form(world, pos, state.get(FACING));
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient && !newState.isOf(this)) {
            breakUp(world, pos);
        }
    }

    private static BlockPos at(BlockPos origin, Direction right, int col, int row) {
        return origin.offset(right, col).up(row);
    }

    /** Whether every part of an arch is in place around this origin, and its opening is free of them. */
    private boolean complete(World world, BlockPos origin, Direction right, int arch) {
        for (int part : MEMBERS.get(arch)) {
            if (!world.getBlockState(at(origin, right, COL[part], ROW[part])).isOf(this)) {
                return false;
            }
        }
        for (int[] open : OPENINGS.get(arch)) {
            if (world.getBlockState(at(origin, right, open[0], open[1])).isOf(this)) {
                return false;
            }
        }
        return true;
    }

    /** If the block just placed completes an arch, gives every block of it its part, facing the same way. */
    private void form(World world, BlockPos pos, Direction facing) {
        Direction right = facing.rotateYCounterclockwise();
        for (int arch = 0; arch < ARCHES.length; arch++) {
            for (int placed : MEMBERS.get(arch)) {
                BlockPos origin = at(pos, right, -COL[placed], -ROW[placed]);
                if (!complete(world, origin, right, arch)) {
                    continue;
                }
                for (int part : MEMBERS.get(arch)) {
                    world.setBlockState(at(origin, right, COL[part], ROW[part]),
                            getDefaultState().with(FACING, facing).with(PART, part), Block.NOTIFY_LISTENERS);
                }
                return;
            }
        }
    }

    /** Turns the blocks of any arch near here that is no longer whole back into plain blocks. */
    private void breakUp(World world, BlockPos pos) {
        for (Direction across : new Direction[] { Direction.EAST, Direction.SOUTH }) {
            for (int dx = -REACH_ACROSS; dx <= REACH_ACROSS; dx++) {
                for (int dy = -REACH_UP; dy <= REACH_UP; dy++) {
                    BlockPos there = pos.offset(across, dx).up(dy);
                    BlockState state = world.getBlockState(there);
                    if (!state.isOf(this) || state.get(PART) == 0) {
                        continue;
                    }
                    int part = state.get(PART);
                    Direction right = state.get(FACING).rotateYCounterclockwise();
                    if (!complete(world, at(there, right, -COL[part], -ROW[part]), right, ARCH[part])) {
                        world.setBlockState(there, state.with(PART, 0), Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.literal("Lay out a whole arch and it draws itself.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("3 wide opening: 5 wide, 4 high.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("5 wide opening: 7 wide, 5 high.").formatted(Formatting.GRAY));
    }
}
