package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.Direction;

/** Bridge decking: long boards that run one way, and join end to end with the blocks beside them. */
public class DeckPlanksBlock extends Block {
    public DeckPlanksBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(DeckParts.AXIS, Direction.Axis.X));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(DeckParts.AXIS, DeckParts.axisFor(ctx));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(DeckParts.AXIS);
    }
}
