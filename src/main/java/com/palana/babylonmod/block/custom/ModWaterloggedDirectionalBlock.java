package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Waterloggable;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

/**
 * A directional block for pieces that stand in water, such as bridge piers.
 *
 * Their models are much thinner or wider than the one block they occupy, so without water of
 * their own they leave a dry, block shaped hole in the river. This block fills itself with water
 * whenever water touches one of its sides, and being waterloggable also stops flowing water from
 * washing it away.
 */
public class ModWaterloggedDirectionalBlock extends ModDirectionalBlock implements Waterloggable {
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;

    public ModWaterloggedDirectionalBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(WATERLOGGED, false));
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        boolean inWater = ctx.getWorld().getFluidState(pos).getFluid() == Fluids.WATER;
        return super.getPlacementState(ctx).with(WATERLOGGED, inWater || touchesWater(ctx.getWorld(), pos));
    }

    @SuppressWarnings("deprecation")
    @Override
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @SuppressWarnings("deprecation")
    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        // Only ever fills up here. Emptying is left to a bucket, so a pier does not drain itself
        // because the block that happened to update was dry.
        if (!state.get(WATERLOGGED) && touchesWater(world, pos)) {
            state = state.with(WATERLOGGED, true);
        }
        if (state.get(WATERLOGGED)) {
            world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!state.get(WATERLOGGED) && touchesWater(world, pos)) {
            world.setBlockState(pos, state.with(WATERLOGGED, true), Block.NOTIFY_ALL);
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(WATERLOGGED);
    }

    /**
     * Real water blocks only: counting other waterlogged blocks would let a row of piers keep
     * each other full after the river is gone.
     */
    private static boolean touchesWater(WorldAccess world, BlockPos pos) {
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(pos.offset(direction)).isOf(Blocks.WATER)) {
                return true;
            }
        }
        return false;
    }
}
