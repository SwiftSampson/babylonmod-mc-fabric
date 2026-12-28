package com.palana.babylonmod.block.custom;

import com.palana.babylonmod.block.custom.types.ThirdType;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;

/** What the deck planks, their slab and the thin decks share: which way the boards run. */
public final class DeckParts {
    /** The direction the boards run in. */
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
    /** Where in its block a jetty pole stands, west to east and north to south. */
    public static final EnumProperty<ThirdType> POLE_X = EnumProperty.of("pole_x", ThirdType.class);
    public static final EnumProperty<ThirdType> POLE_Z = EnumProperty.of("pole_z", ThirdType.class);

    private DeckParts() {
    }

    static boolean isDeck(BlockState state) {
        Block block = state.getBlock();
        return block instanceof DeckPlanksBlock || block instanceof DeckSlabBlock || block instanceof ThinDeckBlock;
    }

    /**
     * Boards carry on the way the deck piece that was clicked runs. Anywhere else they are laid
     * across the way the player is facing, as when walking along a bridge and laying it ahead.
     * Sneaking turns them a quarter turn.
     */
    static Direction.Axis axisFor(ItemPlacementContext ctx) {
        BlockState clicked = ctx.getWorld().getBlockState(ctx.getBlockPos().offset(ctx.getSide().getOpposite()));
        Direction.Axis axis = isDeck(clicked) ? clicked.get(AXIS)
                : ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis();
        if (ctx.getPlayer() != null && ctx.getPlayer().isSneaking()) {
            axis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        }
        return axis;
    }
}
