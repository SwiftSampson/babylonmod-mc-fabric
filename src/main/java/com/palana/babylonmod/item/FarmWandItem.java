package com.palana.babylonmod.item;

import java.util.List;

import com.palana.babylonmod.build.FarmBuilder;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Turns ground painted with the plot brush into a field of dirt lines, grass and wheat.
 * Creative mode only.
 */
public class FarmWandItem extends HouseWandItem {
    public FarmWandItem(Settings settings) {
        super(settings, false);
    }

    @Override
    protected void apply(PlayerEntity player, World world, BlockPos pos) {
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            FarmBuilder.useWand(serverPlayer, serverWorld, pos, player.isSneaking());
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Paint ground with the plot brush, then click the paint to make a field").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Click the field again to redo it with the current settings").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Sneak-click the field, or press Ctrl+Z, to put the ground back").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
