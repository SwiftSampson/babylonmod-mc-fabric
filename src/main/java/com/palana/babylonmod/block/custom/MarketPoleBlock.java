package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * The post that holds up a market canopy or awning. It stands in the corners of its block, and
 * works out which by itself: under a roof piece, the corners that piece wants posts in; under
 * another pole, the same corners as that one. With neither above it, it stays in the corner of
 * the block that was clicked.
 */
public class MarketPoleBlock extends Block {
    /** One shape for each set of corners, a little fatter than the posts so they are easy to aim at. */
    private static final VoxelShape[] SHAPES = new VoxelShape[16];

    static {
        VoxelShape[] post = {
                Block.createCuboidShape(11, 0, 0, 16, 16, 5), // north east
                Block.createCuboidShape(11, 0, 11, 16, 16, 16), // south east
                Block.createCuboidShape(0, 0, 11, 5, 16, 16), // south west
                Block.createCuboidShape(0, 0, 0, 5, 16, 5) }; // north west
        for (int corners = 0; corners < 16; corners++) {
            VoxelShape shape = VoxelShapes.empty();
            for (int i = 0; i < 4; i++) {
                if ((corners & 1 << i) != 0) {
                    shape = VoxelShapes.union(shape, post[i]);
                }
            }
            SHAPES[corners] = corners == 0 ? VoxelShapes.fullCube() : shape;
        }
    }

    public MarketPoleBlock(Settings settings) {
        super(settings);
        setDefaultState(MarketParts.withCorners(getDefaultState(), MarketParts.NE));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        int corners = cornersFromAbove(ctx.getWorld(), pos);
        if (corners == 0) {
            Vec3d hit = ctx.getHitPos();
            boolean east = hit.x - pos.getX() >= 0.5, north = hit.z - pos.getZ() < 0.5;
            corners = north ? (east ? MarketParts.NE : MarketParts.NW) : (east ? MarketParts.SE : MarketParts.SW);
        }
        return MarketParts.withCorners(getDefaultState(), corners);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction != Direction.UP) {
            return state;
        }
        int corners = cornersFromAbove(world, pos);
        return corners == 0 ? state : MarketParts.withCorners(state, corners);
    }

    /** The corners the block above asks for, or 0 if it is neither a roof piece nor a pole. */
    private static int cornersFromAbove(BlockView world, BlockPos pos) {
        BlockState above = world.getBlockState(pos.up());
        if (above.getBlock() instanceof MarketPoleBlock) {
            return MarketParts.cornersOf(above);
        }
        return MarketParts.corners(world, pos.up());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[MarketParts.cornersOf(state)];
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(MarketParts.NORTH_EAST, MarketParts.SOUTH_EAST, MarketParts.SOUTH_WEST, MarketParts.NORTH_WEST);
    }
}
