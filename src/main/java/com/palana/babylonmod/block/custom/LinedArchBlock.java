package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.Direction;

/**
 * The self-forming arch with baked brick on one face and under the arch, and plaster on the
 * other face. The plaster faces whoever places the block. Models come from
 * tools/arch/gen_plaster_arches.py.
 */
public class LinedArchBlock extends PlasterArchBlock {
    /** False: the plaster is to the south of a wall that runs east-west, or to the west of one that runs north-south. True: the other side. */
    public static final BooleanProperty BACK = BooleanProperty.of("back");

    public LinedArchBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(BACK, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(BACK);
    }

    /** The side the plaster is on. */
    private static Direction plaster(BlockState state) {
        boolean back = state.get(BACK);
        return state.get(AXIS) == Direction.Axis.X ? (back ? Direction.NORTH : Direction.SOUTH) : (back ? Direction.EAST : Direction.WEST);
    }

    private static BlockState withPlaster(BlockState state, Direction side) {
        return state.with(BACK, side == Direction.NORTH || side == Direction.EAST);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : withPlaster(state, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return withPlaster(super.rotate(state, rotation), rotation.rotate(plaster(state)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return withPlaster(super.mirror(state, mirror), mirror.apply(plaster(state)));
    }
}
