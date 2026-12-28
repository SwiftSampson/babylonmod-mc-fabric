package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;

/** The corner of the painted band as a thin sheet; it turns the same way as {@link FriezeCornerBlock}. */
public class FriezeCornerFacadeBlock extends FacadeBlock {
    public FriezeCornerFacadeBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FriezeCornerBlock.CORNER, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FriezeCornerBlock.CORNER);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.with(FriezeCornerBlock.CORNER, FriezeCornerBlock.cornerFor(context));
    }
}
