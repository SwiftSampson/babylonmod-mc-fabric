package com.palana.babylonmod.block.custom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Plaster with a painted band that turns a corner on its front face. Which way the band turns
 * is taken from where on the block the player aims when placing it: towards the left or right,
 * and the upper or lower half.
 */
public class FriezeCornerBlock extends HorizontalFacingBlock {
    /** 0: the band runs to the left and down. 1: right and down. 2: left and up. 3: right and up. */
    public static final IntProperty CORNER = IntProperty.of("corner", 0, 3);

    public FriezeCornerBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(CORNER, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, CORNER);
    }

    /** The painted face looks at whoever places the block. */
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(CORNER, cornerFor(context));
    }

    /** The corner the player is aiming towards, as they see the block. */
    public static int cornerFor(ItemPlacementContext context) {
        Vec3d aim = context.getHitPos().subtract(Vec3d.ofCenter(context.getBlockPos()));
        Direction right = context.getHorizontalPlayerFacing().rotateYClockwise();
        boolean toRight = aim.x * right.getOffsetX() + aim.z * right.getOffsetZ() > 0;
        return (toRight ? 1 : 0) + (aim.y > 0 ? 2 : 0);
    }
}
