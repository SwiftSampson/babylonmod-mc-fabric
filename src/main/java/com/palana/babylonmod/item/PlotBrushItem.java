package com.palana.babylonmod.item;

import java.util.List;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Marks ground for the house wand to fit a house into, in place of laying an outline by hand.
 * Hold the use button and sweep it over the ground. Places nothing in the world.
 */
public class PlotBrushItem extends HouseWandItem {
    public PlotBrushItem(Settings settings) {
        super(settings, false);
    }

    /**
     * Nothing: the item only swallows the click. The painting is driven by the client, which
     * reports where the brush is every tick the button is held (see HousePaintOverlay), far more
     * often than the game repeats a held use.
     */
    @Override
    protected void apply(PlayerEntity player, World world, BlockPos pos) {
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Hold use and sweep over the ground to paint where a house or field goes").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Hold left click to rub paint out").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Ctrl+Z clears all the paint").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Then click the paint with the House Wand or Farm Wand").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("` + mouse wheel: the size of the brush").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
