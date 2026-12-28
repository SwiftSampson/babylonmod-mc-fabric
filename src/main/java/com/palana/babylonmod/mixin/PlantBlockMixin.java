package com.palana.babylonmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.palana.babylonmod.BabylonMod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

/**
 * The mod's flowers, bushes and tall plants are for decorating, so they sit on any block that has a collision
 * shape (the mod's own grass, sand, brick planters, plaster) and not only on vanilla dirt.
 * Vases and planters have no collision, so they are listed in the babylonmod:plant_holders block tag instead.
 * Vanilla plants are untouched. Lily pads and crops have their own rule and never reach this method.
 */
@Mixin(PlantBlock.class)
public abstract class PlantBlockMixin {
    private static final TagKey<Block> PLANT_HOLDERS = TagKey.of(RegistryKeys.BLOCK,
            new Identifier(BabylonMod.MOD_ID, "plant_holders"));

    @Inject(method = "canPlantOnTop", at = @At("HEAD"), cancellable = true)
    private void babylonmod$plantOnAnySolidBlock(BlockState floor, BlockView world, BlockPos pos,
            CallbackInfoReturnable<Boolean> cir) {
        if (BabylonMod.MOD_ID.equals(Registries.BLOCK.getId((Block) (Object) this).getNamespace())
                && (floor.isIn(PLANT_HOLDERS) || !floor.getCollisionShape(world, pos).isEmpty())) {
            cir.setReturnValue(true);
        }
    }
}
