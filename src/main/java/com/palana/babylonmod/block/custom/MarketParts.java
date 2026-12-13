package com.palana.babylonmod.block.custom;

import net.minecraft.block.BlockState;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

/**
 * What the market canopy, awning and pole share: the four corners of a block a post can stand
 * in, and the rule for which of them a roof piece wants its posts at. The pole asks the roof
 * above it, and the roof shows the top of the post in the same corners, so the two always agree.
 */
final class MarketParts {
    static final BooleanProperty NORTH_EAST = BooleanProperty.of("north_east");
    static final BooleanProperty SOUTH_EAST = BooleanProperty.of("south_east");
    static final BooleanProperty SOUTH_WEST = BooleanProperty.of("south_west");
    static final BooleanProperty NORTH_WEST = BooleanProperty.of("north_west");

    /** Corners as bits, so a set of them fits in an int. */
    static final int NE = 1, SE = 2, SW = 4, NW = 8;

    private static final Direction[] SIDES = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };

    private MarketParts() {
    }

    /** The corner between two sides that meet. */
    static int corner(Direction a, Direction b) {
        boolean north = a == Direction.NORTH || b == Direction.NORTH;
        boolean east = a == Direction.EAST || b == Direction.EAST;
        return north ? (east ? NE : NW) : (east ? SE : SW);
    }

    static BlockState withCorners(BlockState state, int corners) {
        return state.with(NORTH_EAST, (corners & NE) != 0).with(SOUTH_EAST, (corners & SE) != 0)
                .with(SOUTH_WEST, (corners & SW) != 0).with(NORTH_WEST, (corners & NW) != 0);
    }

    static int cornersOf(BlockState state) {
        return (state.get(NORTH_EAST) ? NE : 0) | (state.get(SOUTH_EAST) ? SE : 0)
                | (state.get(SOUTH_WEST) ? SW : 0) | (state.get(NORTH_WEST) ? NW : 0);
    }

    /** Where the roof piece at this position wants posts, or 0 if there is no roof piece there. */
    static int corners(BlockView world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof MarketCanopyBlock) {
            return canopyCorners(world, pos);
        }
        if (state.getBlock() instanceof MarketAwningBlock) {
            return awningCorners(world, pos, state.get(MarketAwningBlock.FACING));
        }
        return 0;
    }

    /**
     * A canopy has a post in every corner where two of its open sides meet. A piece with no such
     * corner (along an edge, or in the middle) still gets one post, so a pole put under it shows.
     */
    static int canopyCorners(BlockView world, BlockPos pos) {
        int corners = 0;
        Direction firstOpen = null;
        for (Direction side : SIDES) {
            if (isCanopy(world, pos.offset(side))) {
                continue;
            }
            if (firstOpen == null) {
                firstOpen = side;
            }
            Direction next = side.rotateYClockwise();
            if (!isCanopy(world, pos.offset(next))) {
                corners |= corner(side, next);
            }
        }
        if (corners == 0) {
            corners = firstOpen == null ? NE : corner(firstOpen, firstOpen.rotateYClockwise());
        }
        return corners;
    }

    /**
     * An awning has its posts along the low front edge: at both ends of a row, and so in both
     * corners of a piece on its own. A piece in the middle of a row gets one.
     */
    static int awningCorners(BlockView world, BlockPos pos, Direction facing) {
        Direction left = facing.rotateYClockwise(), right = facing.rotateYCounterclockwise();
        int corners = 0;
        if (!isAwning(world, pos.offset(left), facing)) {
            corners |= corner(facing, left);
        }
        if (!isAwning(world, pos.offset(right), facing)) {
            corners |= corner(facing, right);
        }
        return corners == 0 ? corner(facing, left) : corners;
    }

    static boolean isCanopy(BlockView world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof MarketCanopyBlock;
    }

    static boolean isAwning(BlockView world, BlockPos pos, Direction facing) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof MarketAwningBlock && state.get(MarketAwningBlock.FACING) == facing;
    }

    static boolean isPole(BlockView world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof MarketPoleBlock;
    }

    /** Sides in the order the blockstate properties are checked. */
    static Direction[] sides() {
        return SIDES;
    }

    static BooleanProperty connection(Direction side) {
        return switch (side) {
            case NORTH -> Properties.NORTH;
            case EAST -> Properties.EAST;
            case SOUTH -> Properties.SOUTH;
            default -> Properties.WEST;
        };
    }
}
