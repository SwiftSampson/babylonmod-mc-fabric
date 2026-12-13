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
 * Paints roads and river banks as a gradient from sand to grass_one. Hold the use button and
 * sweep it over the ground. Creative mode only.
 */
public class TerrainBrushItem extends HouseWandItem {
    public TerrainBrushItem(Settings settings) {
        super(settings, false);
    }

    /**
     * Nothing: the item only swallows the click. The painting is driven by the client, which
     * reports where the brush is every tick the button is held (see TerrainBrushScreen).
     */
    @Override
    protected void apply(PlayerEntity player, World world, BlockPos pos) {
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Hold use and sweep over the ground to paint").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Road: sand along the stroke, fading out to grass").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("River: the stroke is the outer edge, sand fills back to the shore").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Ctrl+Z takes back the last stroke").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
