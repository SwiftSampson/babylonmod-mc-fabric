package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/**
 * A sloping run of deck boards that climbs half a block: the bottom half of its block, or the
 * top half. Two in a row climb one whole block. {@code FACING} is the way it climbs, which is
 * the way the player is looking when it is placed. A piece placed in line with another takes
 * the other half by itself, so a ramp can be laid by walking up it.
 */
public class GangplankBlock extends TimberBlock {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<BlockHalf> HALF = Properties.BLOCK_HALF;

    /** Four low steps stand in for the slope, low enough to walk up without jumping. */
    private static final VoxelShape[] SHAPES = new VoxelShape[8];

    static {
        for (int half = 0; half < 2; half++) {
            for (Direction facing : Direction.Type.HORIZONTAL) {
                VoxelShape shape = VoxelShapes.empty();
                for (int step = 0; step < 4; step++) {
                    int top = half * 8 + (step + 1) * 2, bottom = Math.max(0, top - 5);
                    int from = facing.getDirection() == Direction.AxisDirection.POSITIVE ? step * 4 : 12 - step * 4;
                    shape = VoxelShapes.union(shape, facing.getAxis() == Direction.Axis.X
                            ? Block.createCuboidShape(from, bottom, 0, from + 4, top, 16)
                            : Block.createCuboidShape(0, bottom, from, 16, top, from + 4));
                }
                SHAPES[half * 4 + facing.getHorizontal()] = shape;
            }
        }
    }

    public GangplankBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(HALF, BlockHalf.BOTTOM));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        Direction facing = ctx.getHorizontalPlayerFacing();
        Direction side = ctx.getSide();
        boolean top = side == Direction.DOWN || side != Direction.UP && ctx.getHitPos().y - pos.getY() > 0.5;
        for (Direction along : new Direction[] { facing.getOpposite(), facing }) {
            BlockState other = ctx.getWorld().getBlockState(pos.offset(along));
            if (other.getBlock() instanceof GangplankBlock && other.get(FACING) == facing) {
                top = other.get(HALF) == BlockHalf.BOTTOM;
                break;
            }
        }
        return inWater(getDefaultState().with(FACING, facing).with(HALF, top ? BlockHalf.TOP : BlockHalf.BOTTOM), ctx);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[(state.get(HALF) == BlockHalf.TOP ? 4 : 0) + state.get(FACING).getHorizontal()];
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING, HALF);
    }
}
