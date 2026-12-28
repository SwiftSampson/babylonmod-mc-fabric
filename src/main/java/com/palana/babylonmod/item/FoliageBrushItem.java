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
 * Paints bushes and hedges of foliage onto grass. Hold the use button and sweep it over the
 * ground. Creative mode only.
 */
public class FoliageBrushItem extends HouseWandItem {
    public FoliageBrushItem(Settings settings) {
        super(settings, false);
    }

    /**
     * Nothing: the item only swallows the click. The painting is driven by the client, which
     * reports where the brush is every tick the button is held (see FoliageBrushScreen).
     */
    @Override
    protected void apply(PlayerEntity player, World world, BlockPos pos) {
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Hold use and sweep over grass to paint foliage").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Bushes: scatters bushes of four kinds under the brush").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Hedges: a line of single bushes along the stroke").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Plants and flowers: scatters ferns and flowers under the brush").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Add grass: short grass on every bare grass_block under the brush, and off anything else").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Bushes and hedges on grass_block, grass_one and grass_two; plants on grass_block only").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Ctrl+Z takes back the last stroke").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("` + mouse wheel: the size of the brush").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
