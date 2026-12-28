package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/**
 * A piece of furniture that is placed with its front towards the player. Its shape is given
 * as boxes for a piece facing south, each {x0, y0, z0, x1, y1, z1} in sixteenths of a block,
 * and turned here for the other three ways.
 */
public class FurnitureBlock extends HorizontalFacingBlock {
    private final VoxelShape[] shapes = new VoxelShape[4];

    public FurnitureBlock(Settings settings, double[][] boxes) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.SOUTH));
        for (Direction facing : Direction.Type.HORIZONTAL) {
            VoxelShape shape = VoxelShapes.empty();
            for (double[] b : boxes) {
                double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
                for (Direction d = Direction.SOUTH; d != facing; d = d.rotateYClockwise()) {
                    double nx0 = 16 - z1, nx1 = 16 - z0, nz0 = x0, nz1 = x1;     // a quarter turn clockwise
                    x0 = nx0;
                    x1 = nx1;
                    z0 = nz0;
                    z1 = nz1;
                }
                shape = VoxelShapes.combineAndSimplify(shape, Block.createCuboidShape(x0, b[1], z0, x1, b[4], z1),
                        BooleanBiFunction.OR);
            }
            shapes[facing.getHorizontal()] = shape;
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes[state.get(FACING).getHorizontal()];
    }
}
