package com.palana.babylonmod.item;

import java.util.List;

import com.palana.babylonmod.build.DockBuilder;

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
 * Gives a river tower a doorway, a brick quay and timber docks along the wall beside it.
 * Creative mode only.
 */
public class DockWandItem extends HouseWandItem {
    public DockWandItem(Settings settings) {
        super(settings, false);
    }

    @Override
    protected void apply(PlayerEntity player, World world, BlockPos pos) {
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            DockBuilder.useWand(serverPlayer, serverWorld, pos, player.isSneaking());
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Click the river face of a tower for a door, a quay and docks").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Click it again for another layout").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Sneak-click, or press Ctrl+Z, to take the dock away").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
