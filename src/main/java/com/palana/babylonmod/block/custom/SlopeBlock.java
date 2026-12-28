package com.palana.babylonmod.block.custom;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.StairShape;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/**
 * A smooth ramp that climbs half a block, for roads that would otherwise step down through
 * full blocks and slabs. The lower one climbs from the ground to the height of a slab; the
 * upper one from the height of a slab to a full block. Two in a row climb one whole block.
 *
 * <p>It is a stair in everything but its looks: it faces the way it climbs, and beside another
 * slope or stair at a right angle it turns into a corner piece, an inner corner being a valley
 * and an outer corner a hip.
 */
public class SlopeBlock extends StairsBlock {
    /** Whether this is the upper half of a climb, standing on half a block of solid stone. */
    private final boolean upper;
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public SlopeBlock(BlockState base, Settings settings, boolean upper) {
        super(base, settings);
        this.upper = upper;
        for (BlockState state : getStateManager().getStates()) {
            shapes.put(state, shapeOf(state));
        }
    }

    /** Always the right way up: a ramp hanging from a ceiling is of no use on a road. */
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = super.getPlacementState(ctx);
        if (state == null || state.get(HALF) == BlockHalf.BOTTOM) {
            return state;
        }
        state = state.with(HALF, BlockHalf.BOTTOM).with(SHAPE, StairShape.STRAIGHT);
        BlockPos pos = ctx.getBlockPos();
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos beside = pos.offset(side);
            state = state.getStateForNeighborUpdate(side, ctx.getWorld().getBlockState(beside), ctx.getWorld(), pos, beside);
        }
        return state;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes.get(state);
    }

    /** How far along the block from its low side to its high side a point is, going this way. */
    private static double along(Direction way, double x, double z) {
        return switch (way) {
            case EAST -> x;
            case WEST -> 1 - x;
            case SOUTH -> z;
            default -> 1 - z;
        };
    }

    /**
     * The slope as sixteen little columns, each two pixels taller than the one before, low
     * enough to walk up without jumping.
     */
    private VoxelShape shapeOf(BlockState state) {
        Direction facing = state.get(FACING);
        StairShape shape = state.get(SHAPE);
        boolean left = shape == StairShape.INNER_LEFT || shape == StairShape.OUTER_LEFT;
        boolean inner = shape == StairShape.INNER_LEFT || shape == StairShape.INNER_RIGHT;
        Direction other = left ? facing.rotateYCounterclockwise() : facing.rotateYClockwise();
        boolean upsideDown = state.get(HALF) == BlockHalf.TOP;

        VoxelShape result = VoxelShapes.empty();
        for (int cx = 0; cx < 4; cx++) {
            for (int cz = 0; cz < 4; cz++) {
                double x = (cx + 0.5) / 4, z = (cz + 0.5) / 4;
                double climb = along(facing, x, z);
                if (shape != StairShape.STRAIGHT) {
                    double across = along(other, x, z);
                    climb = inner ? Math.max(climb, across) : Math.min(climb, across);
                }
                int height = Math.max(1, (int) Math.round(climb * 8)) + (upper ? 8 : 0);
                result = VoxelShapes.union(result, upsideDown
                        ? Block.createCuboidShape(cx * 4, 16 - height, cz * 4, cx * 4 + 4, 16, cz * 4 + 4)
                        : Block.createCuboidShape(cx * 4, 0, cz * 4, cx * 4 + 4, height, cz * 4 + 4));
            }
        }
        return result.simplify();
    }
}
