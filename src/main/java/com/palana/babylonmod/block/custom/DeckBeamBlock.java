package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * A squared timber lying along one side of its block, at the bottom or the top: the kerb down
 * the edge of a bridge deck. {@code FACING} is the side of the block it lies against. Clicked
 * on the side of a block it lies against that block; clicked on a floor or ceiling it lies
 * along the nearest edge of the spot that was clicked. It comes in two heights: the low one
 * stands above a thin deck, the tall one above a slab.
 */
public class DeckBeamBlock extends TimberBlock {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<BlockHalf> HALF = Properties.BLOCK_HALF;

    private final VoxelShape[] shapes = new VoxelShape[8];

    /** @param height how tall the timber is, in pixels */
    public DeckBeamBlock(Settings settings, int height) {
        super(settings);
        for (int half = 0; half < 2; half++) {
            int y = half == 0 ? 0 : 16 - height, top = y + height;
            shapes[half * 4 + Direction.NORTH.getHorizontal()] = Block.createCuboidShape(0, y, 0, 16, top, 6);
            shapes[half * 4 + Direction.SOUTH.getHorizontal()] = Block.createCuboidShape(0, y, 10, 16, top, 16);
            shapes[half * 4 + Direction.WEST.getHorizontal()] = Block.createCuboidShape(0, y, 0, 6, top, 16);
            shapes[half * 4 + Direction.EAST.getHorizontal()] = Block.createCuboidShape(10, y, 0, 16, top, 16);
        }
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(HALF, BlockHalf.BOTTOM));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        Vec3d hit = ctx.getHitPos();
        Direction side = ctx.getSide();
        Direction facing;
        boolean top;
        if (side.getAxis().isHorizontal()) {
            facing = side.getOpposite();
            top = hit.y - pos.getY() > 0.5;
        } else {
            double dx = hit.x - pos.getX() - 0.5, dz = hit.z - pos.getZ() - 0.5;
            facing = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST)
                    : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            top = side == Direction.DOWN;
        }
        return inWater(getDefaultState().with(FACING, facing).with(HALF, top ? BlockHalf.TOP : BlockHalf.BOTTOM), ctx);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes[(state.get(HALF) == BlockHalf.TOP ? 4 : 0) + state.get(FACING).getHorizontal()];
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING, HALF);
    }
}
