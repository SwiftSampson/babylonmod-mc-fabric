package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * The fire of a lit torch or brazier. It is a block of its own, in the space above the bronze,
 * for two reasons: the light then comes from where the flame is, and a shader pack lights a
 * whole block one way, so the fire can be listed as fire and glow while the bronze stays metal.
 * It cannot be aimed at or walked into, anything may be built in its place, and it goes out
 * when the brazier under it does.
 */
public class BrazierFlameBlock extends Block {
    /** Which piece the flame belongs to: 0 the standing torch, 1 the tripod, 2 the cauldron. */
    public static final IntProperty KIND = IntProperty.of("kind", 0, 2);

    public BrazierFlameBlock(Settings settings) {
        super(settings.luminance(state -> BrazierBlock.LIGHT));
        setDefaultState(getStateManager().getDefaultState().with(KIND, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN
                && !(neighborState.getBlock() instanceof BrazierBlock && neighborState.get(BrazierBlock.LIT))) {
            return Blocks.AIR.getDefaultState();
        }
        return state;
    }
}
