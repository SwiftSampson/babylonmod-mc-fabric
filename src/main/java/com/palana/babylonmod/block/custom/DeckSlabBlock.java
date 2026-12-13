package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.Direction;

/** The slab of the bridge decking. A slab added to one already there keeps that one's direction. */
public class DeckSlabBlock extends SlabBlock {
    public DeckSlabBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(DeckParts.AXIS, Direction.Axis.X));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = super.getPlacementState(ctx);
        if (state == null || ctx.getWorld().getBlockState(ctx.getBlockPos()).isOf(this)) {
            return state;
        }
        return state.with(DeckParts.AXIS, DeckParts.axisFor(ctx));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(DeckParts.AXIS);
    }
}
