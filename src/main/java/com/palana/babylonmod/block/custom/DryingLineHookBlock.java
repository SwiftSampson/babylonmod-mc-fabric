package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import com.palana.babylonmod.block.entity.DryingLineHookBlockEntity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * A wooden peg fixed to a wall. Two of them joined with a drying line item
 * carry a sagging washing line between them; the line itself is drawn by
 * {@code DryingLineRenderer} from the hook the line was started at.
 * FACING is the way the peg sticks out of the wall.
 */
public class DryingLineHookBlock extends BlockWithEntity {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    private static final VoxelShape NORTH = Block.createCuboidShape(6, 8, 7, 10, 12, 16);
    private static final VoxelShape SOUTH = Block.createCuboidShape(6, 8, 0, 10, 12, 9);
    private static final VoxelShape EAST = Block.createCuboidShape(0, 8, 6, 9, 12, 10);
    private static final VoxelShape WEST = Block.createCuboidShape(7, 8, 6, 16, 12, 10);

    public DryingLineHookBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction side = ctx.getSide();
        // pegs go into walls; clicking a floor or ceiling points it back at the player
        Direction facing = side.getAxis().isHorizontal() ? side : ctx.getHorizontalPlayerFacing().getOpposite();
        return getDefaultState().with(FACING, facing);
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
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DryingLineHookBlockEntity(pos, state);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
