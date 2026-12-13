package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * The flat market stall roof. It has no rotation: it joins to the canopies beside it and hangs
 * its cloth edge on every side that has none. With a market pole under it, it shows the top of
 * the post in the corners the pole stands in.
 */
public class MarketCanopyBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(0, 7, 0, 16, 16, 16);

    public MarketCanopyBlock(Settings settings) {
        super(settings);
        BlockState state = getDefaultState();
        for (Direction side : MarketParts.sides()) {
            state = state.with(MarketParts.connection(side), false);
        }
        setDefaultState(MarketParts.withCorners(state, 0));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return resolve(getDefaultState(), ctx.getWorld(), ctx.getBlockPos());
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return resolve(state, world, pos);
    }

    private static BlockState resolve(BlockState state, BlockView world, BlockPos pos) {
        for (Direction side : MarketParts.sides()) {
            state = state.with(MarketParts.connection(side), MarketParts.isCanopy(world, pos.offset(side)));
        }
        return MarketParts.withCorners(state, MarketParts.isPole(world, pos.down()) ? MarketParts.canopyCorners(world, pos) : 0);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.NORTH, Properties.EAST, Properties.SOUTH, Properties.WEST,
                MarketParts.NORTH_EAST, MarketParts.SOUTH_EAST, MarketParts.SOUTH_WEST, MarketParts.NORTH_WEST);
    }
}
