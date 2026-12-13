package com.palana.babylonmod.block.entity;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.block.ModBlocks;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModBlockEntities {
    public static BlockEntityType<DryingLineHookBlockEntity> DRYING_LINE_HOOK;

    public static void registerBlockEntities() {
        DRYING_LINE_HOOK = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(BabylonMod.MOD_ID, "drying_line_hook"),
                FabricBlockEntityTypeBuilder.create(DryingLineHookBlockEntity::new, ModBlocks.DRYING_LINE_HOOK).build());
    }
}
