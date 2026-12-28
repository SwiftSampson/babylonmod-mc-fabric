package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Plaster painted with one palmette to a block, blue and pale by turns along a wall. A new
 * block takes the colour its neighbour does not have; with no neighbour it goes by where it
 * stands, so separate runs still agree when they meet.
 */
public class PalmetteBlock extends Block {
    public static final BooleanProperty BLUE = BooleanProperty.of("blue");

    public PalmetteBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(BLUE, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(BLUE);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockPos pos = context.getBlockPos();
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockState beside = context.getWorld().getBlockState(pos.offset(side));
            if (beside.isOf(this)) {
                return getDefaultState().with(BLUE, !beside.get(BLUE));
            }
        }
        return getDefaultState().with(BLUE, ((pos.getX() + pos.getZ()) & 1) == 0);
    }
}
