package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * A rug hung flat against a wall, like a tapestry. FACING is the way the rug's
 * front faces (away from the wall). Rugs of the same kind stacked in a column
 * join up: the top one carries the hanging rod, the bottom one the fringe.
 * Rugs side by side join too, so a wall of them reads as one big rug with a
 * border only round the outside. LEFT and RIGHT are as seen from the front.
 */
public class ModHangingRugBlock extends HorizontalFacingBlock {
    /** true when the same rug, facing the same way, hangs directly above */
    public static final BooleanProperty UP = Properties.UP;
    /** true when the same rug, facing the same way, hangs directly below */
    public static final BooleanProperty DOWN = Properties.DOWN;
    /** true when the same rug, facing the same way, hangs to the viewer's left */
    public static final BooleanProperty LEFT = BooleanProperty.of("left");
    /** true when the same rug, facing the same way, hangs to the viewer's right */
    public static final BooleanProperty RIGHT = BooleanProperty.of("right");

    private static final VoxelShape NORTH = Block.createCuboidShape(0, 0, 14, 16, 16, 16);
    private static final VoxelShape SOUTH = Block.createCuboidShape(0, 0, 0, 16, 16, 2);
    private static final VoxelShape EAST = Block.createCuboidShape(0, 0, 0, 2, 16, 16);
    private static final VoxelShape WEST = Block.createCuboidShape(14, 0, 0, 16, 16, 16);

    public ModHangingRugBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(UP, false).with(DOWN, false)
                .with(LEFT, false).with(RIGHT, false));
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        BlockState above = ctx.getWorld().getBlockState(pos.up());
        Direction facing;
        if (above.isOf(this)) {
            // hanging a rug under another continues it
            facing = above.get(FACING);
        } else if (ctx.getSide().getAxis().isHorizontal()) {
            // clicked a wall: the rug faces out from it
            facing = ctx.getSide();
        } else {
            facing = ctx.getHorizontalPlayerFacing().getOpposite();
        }
        BlockState state = getDefaultState().with(FACING, facing);
        return connect(state, ctx.getWorld(), pos);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return connect(state, world, pos);
    }

    private BlockState connect(BlockState state, BlockView world, BlockPos pos) {
        Direction facing = state.get(FACING);
        // facing north the viewer looks south, so their left hand is east
        Direction left = facing.rotateYClockwise();
        return state.with(UP, joins(world.getBlockState(pos.up()), facing))
                .with(DOWN, joins(world.getBlockState(pos.down()), facing))
                .with(LEFT, joins(world.getBlockState(pos.offset(left)), facing))
                .with(RIGHT, joins(world.getBlockState(pos.offset(left.getOpposite())), facing));
    }

    private boolean joins(BlockState other, Direction facing) {
        return other.isOf(this) && other.get(FACING) == facing;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, DOWN, LEFT, RIGHT);
    }
}
