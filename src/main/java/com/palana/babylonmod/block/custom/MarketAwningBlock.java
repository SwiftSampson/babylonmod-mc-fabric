package com.palana.babylonmod.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

/**
 * The slanted market roof. {@code facing} is the way it slopes down, away from the wall it was
 * placed against. A piece drops half a block over its length: the {@code top} half runs from the
 * top of the block to the middle, the {@code bottom} half from the middle to the floor, so a
 * bottom piece in front of a top piece carries the slope on.
 *
 * With a market pole under it, it shows the top of the post at its front corners.
 */
public class MarketAwningBlock extends Block {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<BlockHalf> HALF = Properties.BLOCK_HALF;
    /** Left and right as seen from in front of the stall, looking at the wall. */
    public static final BooleanProperty POST_LEFT = BooleanProperty.of("post_left");
    public static final BooleanProperty POST_RIGHT = BooleanProperty.of("post_right");

    private static final VoxelShape TOP_SHAPE = Block.createCuboidShape(0, 8, 0, 16, 16, 16);
    private static final VoxelShape BOTTOM_SHAPE = Block.createCuboidShape(0, 0, 0, 16, 8, 16);

    public MarketAwningBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(HALF, BlockHalf.TOP)
                .with(POST_LEFT, false).with(POST_RIGHT, false));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        Direction side = ctx.getSide();
        BlockState clicked = world.getBlockState(pos.offset(side.getOpposite()));

        // Slope away from the wall that was clicked. Placed on another awning, match it instead,
        // and placed on a floor or ceiling, slope down towards the player.
        Direction facing;
        BlockHalf half = null;
        if (clicked.getBlock() == this) {
            facing = clicked.get(FACING);
            half = clicked.get(HALF);
        } else if (side.getAxis().isHorizontal()) {
            facing = side;
        } else {
            facing = ctx.getHorizontalPlayerFacing().getOpposite();
        }

        // In front of a top piece, carry its slope on down. Beside a piece, sit level with it.
        BlockState behind = world.getBlockState(pos.offset(facing.getOpposite()));
        if (behind.getBlock() == this && behind.get(FACING) == facing) {
            half = behind.get(HALF) == BlockHalf.TOP ? BlockHalf.BOTTOM : BlockHalf.TOP;
        } else {
            for (Direction beside : new Direction[] { facing.rotateYClockwise(), facing.rotateYCounterclockwise() }) {
                BlockState neighbour = world.getBlockState(pos.offset(beside));
                if (neighbour.getBlock() == this && neighbour.get(FACING) == facing) {
                    half = neighbour.get(HALF);
                    break;
                }
            }
        }
        BlockState state = getDefaultState().with(FACING, facing).with(HALF, half == null ? BlockHalf.TOP : half);
        return resolve(state, world, pos);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return resolve(state, world, pos);
    }

    private static BlockState resolve(BlockState state, BlockView world, BlockPos pos) {
        Direction facing = state.get(FACING);
        int corners = MarketParts.isPole(world, pos.down()) ? MarketParts.awningCorners(world, pos, facing) : 0;
        return state.with(POST_LEFT, (corners & MarketParts.corner(facing, facing.rotateYClockwise())) != 0)
                .with(POST_RIGHT, (corners & MarketParts.corner(facing, facing.rotateYCounterclockwise())) != 0);
    }

    /** An empty hand switches the piece between its upper and lower half. */
    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.getStackInHand(hand).isEmpty()) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            world.setBlockState(pos, state.cycle(HALF));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(HALF) == BlockHalf.TOP ? TOP_SHAPE : BOTTOM_SHAPE;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, POST_LEFT, POST_RIGHT);
    }
}
