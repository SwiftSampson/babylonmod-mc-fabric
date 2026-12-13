package com.palana.babylonmod.block.custom;

import com.palana.babylonmod.block.custom.types.ThirdType;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * A thin plank platform on two joists, at the top or the bottom of its block. Used for the
 * solid thin deck and for the jetty deck with gaps between its boards. At the top of its block
 * and with a jetty pole under it, it carries the pole on up to the boards.
 *
 * <p>Like a slab, it stops sunlight where it fills a whole face of its block, so the water
 * under a jetty is in shade. Shaders reflect the sky in any water that the sky lights, and a
 * deck that let the light through left a bright patch of sky under it.
 */
public class ThinDeckBlock extends TimberBlock {
    public static final EnumProperty<BlockHalf> HALF = Properties.BLOCK_HALF;
    public static final BooleanProperty POST = BooleanProperty.of("post");

    private static final VoxelShape TOP = Block.createCuboidShape(0, 11, 0, 16, 16, 16);
    private static final VoxelShape BOTTOM = Block.createCuboidShape(0, 0, 0, 16, 5, 16);

    /** Whether there are gaps between the boards that the block below shows through. */
    private final boolean gaps;

    public ThinDeckBlock(Settings settings, boolean gaps) {
        super(settings);
        this.gaps = gaps;
        setDefaultState(getDefaultState().with(DeckParts.AXIS, Direction.Axis.X).with(HALF, BlockHalf.TOP)
                .with(POST, false).with(DeckParts.POLE_X, ThirdType.MIDDLE).with(DeckParts.POLE_Z, ThirdType.MIDDLE));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        Direction side = ctx.getSide();
        boolean top = side == Direction.DOWN || side != Direction.UP && ctx.getHitPos().y - pos.getY() > 0.5;
        BlockState state = getDefaultState().with(DeckParts.AXIS, DeckParts.axisFor(ctx))
                .with(HALF, top ? BlockHalf.TOP : BlockHalf.BOTTOM);
        return inWater(withPost(state, ctx.getWorld(), pos), ctx);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        state = super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
        return direction == Direction.DOWN ? withPost(state, world, pos) : state;
    }

    private static BlockState withPost(BlockState state, BlockView world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        if (state.get(HALF) == BlockHalf.TOP && below.getBlock() instanceof JettyPoleBlock) {
            return state.with(POST, true).with(DeckParts.POLE_X, below.get(DeckParts.POLE_X))
                    .with(DeckParts.POLE_Z, below.get(DeckParts.POLE_Z));
        }
        return state.with(POST, false).with(DeckParts.POLE_X, ThirdType.MIDDLE).with(DeckParts.POLE_Z, ThirdType.MIDDLE);
    }

    @Override
    public boolean hasSidedTransparency(BlockState state) {
        return true;
    }

    /**
     * What hides the faces of the blocks next to it, and what stops light. A gapped deck lying
     * on a block must not hide the top of that block, which shows between its boards.
     */
    @Override
    public VoxelShape getCullingShape(BlockState state, BlockView world, BlockPos pos) {
        return gaps && state.get(HALF) == BlockHalf.BOTTOM ? VoxelShapes.empty() : getOutlineShape(state, world, pos, ShapeContext.absent());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(HALF) == BlockHalf.TOP ? TOP : BOTTOM;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(DeckParts.AXIS, HALF, POST, DeckParts.POLE_X, DeckParts.POLE_Z);
    }
}
