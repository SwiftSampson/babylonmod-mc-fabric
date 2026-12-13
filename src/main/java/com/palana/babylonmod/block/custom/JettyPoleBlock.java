package com.palana.babylonmod.block.custom;

import com.palana.babylonmod.block.custom.types.ThirdType;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * A slender round timber for jetties and mooring posts. It stands in the middle of its block,
 * at one side or in a corner, wherever in the block was clicked. One placed on or under
 * another pole lines up with it.
 */
public class JettyPoleBlock extends TimberBlock {
    private static final VoxelShape[] SHAPES = new VoxelShape[9];

    static {
        for (ThirdType x : ThirdType.values()) {
            for (ThirdType z : ThirdType.values()) {
                SHAPES[x.ordinal() * 3 + z.ordinal()] = Block.createCuboidShape(x.centre() - 3, 0, z.centre() - 3,
                        x.centre() + 3, 16, z.centre() + 3);
            }
        }
    }

    public JettyPoleBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(DeckParts.POLE_X, ThirdType.MIDDLE).with(DeckParts.POLE_Z, ThirdType.MIDDLE));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        BlockState state = getDefaultState();
        BlockState above = ctx.getWorld().getBlockState(pos.up()), below = ctx.getWorld().getBlockState(pos.down());
        BlockState other = below.getBlock() instanceof JettyPoleBlock ? below
                : above.getBlock() instanceof JettyPoleBlock ? above : null;
        if (other != null) {
            state = state.with(DeckParts.POLE_X, other.get(DeckParts.POLE_X)).with(DeckParts.POLE_Z, other.get(DeckParts.POLE_Z));
        } else {
            Vec3d hit = ctx.getHitPos();
            state = state.with(DeckParts.POLE_X, ThirdType.of(hit.x - pos.getX()))
                    .with(DeckParts.POLE_Z, ThirdType.of(hit.z - pos.getZ()));
        }
        return inWater(state, ctx);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(DeckParts.POLE_X).ordinal() * 3 + state.get(DeckParts.POLE_Z).ordinal()];
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(DeckParts.POLE_X, DeckParts.POLE_Z);
    }
}
