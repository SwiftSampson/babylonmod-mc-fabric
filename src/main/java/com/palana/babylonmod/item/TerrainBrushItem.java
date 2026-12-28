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
        tooltip.add(Text.literal("Grassify: grass along the stroke, fading out to sandy grass").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Detailing: a thin line of the gradient").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Blend: smooths the ground it finds, fading grass into sand").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Left Ctrl + mouse wheel: the type of door, or in grassify and detailing how much of the gradient").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("` + mouse wheel: the size of the brush").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Left Ctrl + ` + mouse wheel: in detailing, how evenly the gradient is spread").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Left click a house wall to put a door at its foot").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Ctrl+Z takes back the last stroke").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
