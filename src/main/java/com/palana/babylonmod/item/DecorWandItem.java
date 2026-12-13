package com.palana.babylonmod.item;

import java.util.List;

import com.palana.babylonmod.build.DecorBuilder;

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
 * Dresses the outside of a house with bushes, barrels, crates, tables, awnings and stalls.
 * Creative mode only.
 */
public class DecorWandItem extends HouseWandItem {
    public DecorWandItem(Settings settings) {
        super(settings, false);
    }

    @Override
    protected void apply(PlayerEntity player, World world, BlockPos pos) {
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            DecorBuilder.useWand(serverPlayer, serverWorld, pos, player.isSneaking());
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Click a house wall to decorate round the whole house").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Or paint ground beside walls with the plot brush and click the paint").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Click again for another arrangement").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Sneak-click, or press Ctrl+Z, to take the decorations away").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
