package com.palana.babylonmod;

import com.palana.babylonmod.block.ModBlocks;
import com.palana.babylonmod.block.entity.ModBlockEntities;
import com.palana.babylonmod.client.DryingLineRenderer;
import com.palana.babylonmod.client.HousePaintOverlay;
import com.palana.babylonmod.client.DecorSettingsScreen;
import com.palana.babylonmod.client.DockSettingsScreen;
import com.palana.babylonmod.client.FoliageBrushScreen;
import com.palana.babylonmod.client.TerrainBrushScreen;
import com.palana.babylonmod.client.FarmSettingsScreen;
import com.palana.babylonmod.client.HouseSettingsScreen;
import com.palana.babylonmod.client.ShaderPackPatcher;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

import dev.felnull.specialmodelloader.api.event.SpecialModelLoaderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.ColorProviderRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.RenderLayer;

public class BabylonModClient implements ClientModInitializer {
    public static final String MOD_ID = "babylonmod";

    @Override
    public void onInitializeClient() {
        // Runs before Iris loads its shaderpack, so a freshly built copy is selectable straight away.
        ShaderPackPatcher.run();
        HouseSettingsScreen.register();
        FarmSettingsScreen.register();
        DecorSettingsScreen.register();
        DockSettingsScreen.register();
        TerrainBrushScreen.register();
        FoliageBrushScreen.register();
        HousePaintOverlay.register();

        BlockEntityRendererFactories.register(ModBlockEntities.DRYING_LINE_HOOK, DryingLineRenderer::new);

        SpecialModelLoaderEvents.LOAD_SCOPE.register(location -> BabylonMod.MOD_ID.equals(location.getNamespace()));

        BlockRenderLayerMap.INSTANCE.putBlock(Blocks.OAK_LOG, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(Blocks.OAK_LEAVES, RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BABYLON_WHEAT_CROP, RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PALM_SAPLING, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PALM_SAPLING_XSMALL, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PALM_SAPLING_SMALL, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PALM_SAPLING_LARGE, RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PALM_LEAVES, RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CYPRESS,
                RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CYPRESS_LARGE,
                RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CYPRESS_SMALL,
                RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CYPRESS_POT,
                RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CYPRESS_POT_SMALL,
                RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GRASS_BLOCK, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.GRASS_BLOCK);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.GRASS_BLOCK);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GRASS_ONE, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.GRASS_ONE);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.GRASS_ONE);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GRASS_TWO, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.GRASS_TWO);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.GRASS_TWO);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GRASS_THREE, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.GRASS_THREE);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.GRASS_THREE);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GRASS_FOUR, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.GRASS_FOUR);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.GRASS_FOUR);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BABYLON_SHORT_GRASS, RenderLayer.getCutout());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.BABYLON_SHORT_GRASS);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.BABYLON_SHORT_GRASS);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BABYLON_FERN, RenderLayer.getCutout());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.BABYLON_FERN);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.BABYLON_FERN);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BABYLON_LARGE_FERN, RenderLayer.getCutout());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xbfb755, ModBlocks.BABYLON_LARGE_FERN);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xbfb755, ModBlocks.BABYLON_LARGE_FERN);

        // Flowers
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                        ModBlocks.BABYLON_DANDELION,
                        ModBlocks.BABYLON_POPPY,
                        ModBlocks.BABYLON_BLUE_ORCHID,
                        ModBlocks.BABYLON_ALLIUM,
                        ModBlocks.BABYLON_AZURE_BLUET,
                        ModBlocks.BABYLON_RED_TULIP,
                        ModBlocks.BABYLON_ORANGE_TULIP,
                        ModBlocks.BABYLON_WHITE_TULIP,
                        ModBlocks.BABYLON_PINK_TULIP,
                        ModBlocks.BABYLON_OXEYE_DAISY,
                        ModBlocks.BABYLON_CORNFLOWER,
                        ModBlocks.BABYLON_LILY_OF_THE_VALLEY,
                        ModBlocks.BABYLON_WITHER_ROSE,
                        ModBlocks.BABYLON_TORCHFLOWER,
                        ModBlocks.BABYLON_SUNFLOWER,
                        ModBlocks.BABYLON_LILAC,
                        ModBlocks.BABYLON_ROSE_BUSH,
                        ModBlocks.BABYLON_PEONY,
                        ModBlocks.BABYLON_PITCHER_PLANT,
                        ModBlocks.BABYLON_PINK_PETALS,
                        ModBlocks.BABYLON_POTTED_DANDELION,
                        ModBlocks.BABYLON_POTTED_POPPY,
                        ModBlocks.BABYLON_POTTED_BLUE_ORCHID,
                        ModBlocks.BABYLON_POTTED_ALLIUM,
                        ModBlocks.BABYLON_POTTED_AZURE_BLUET,
                        ModBlocks.BABYLON_POTTED_RED_TULIP,
                        ModBlocks.BABYLON_POTTED_ORANGE_TULIP,
                        ModBlocks.BABYLON_POTTED_WHITE_TULIP,
                        ModBlocks.BABYLON_POTTED_PINK_TULIP,
                        ModBlocks.BABYLON_POTTED_OXEYE_DAISY,
                        ModBlocks.BABYLON_POTTED_CORNFLOWER,
                        ModBlocks.BABYLON_POTTED_LILY_OF_THE_VALLEY,
                        ModBlocks.BABYLON_POTTED_WITHER_ROSE,
                        ModBlocks.BABYLON_POTTED_TORCHFLOWER);
        // Garden plants and acacia style foliage: textures carry their own colour, no tint
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                        ModBlocks.BABYLON_IRIS,
                        ModBlocks.BABYLON_CROCUS,
                        ModBlocks.BABYLON_MADONNA_LILY,
                        ModBlocks.BABYLON_NARCISSUS,
                        ModBlocks.BABYLON_FLAX,
                        ModBlocks.BABYLON_CALENDULA,
                        ModBlocks.BABYLON_LOTUS,
                        ModBlocks.BABYLON_BOXWOOD_BUSH,
                        ModBlocks.BABYLON_MYRTLE_BUSH,
                        ModBlocks.BABYLON_TAMARISK_BUSH,
                        ModBlocks.BABYLON_FAN_PALM,
                        ModBlocks.BABYLON_SWORD_FERN,
                        ModBlocks.BABYLON_MAIDENHAIR_FERN,
                        ModBlocks.BABYLON_DRACAENA,
                        ModBlocks.BABYLON_RED_DRACAENA,
                        ModBlocks.BABYLON_ALOE,
                        ModBlocks.BABYLON_TARO,
                        ModBlocks.BABYLON_REEDS,
                        ModBlocks.BABYLON_HOLLYHOCK,
                        ModBlocks.BABYLON_OLEANDER,
                        ModBlocks.BABYLON_BANANA_PLANT,
                        ModBlocks.BABYLON_YOUNG_DATE_PALM,
                        ModBlocks.BABYLON_IVY,
                        ModBlocks.BABYLON_GRAPEVINE,
                        ModBlocks.BABYLON_HANGING_VINES,
                        ModBlocks.BABYLON_HANGING_JASMINE);
        // Petal stems take the same fixed grass colour as the mod's grass and ferns; the petals are untinted.
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> tintIndex != 0 ? 0xbfb755 : -1,
                        ModBlocks.BABYLON_PINK_PETALS);

        // Foliage Light — fixed colour sampled from BabylonCraft oak_leaves colormap
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.FOLIAGE_LIGHT, RenderLayer.getCutout());
        ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> 0xAFB260, ModBlocks.FOLIAGE_LIGHT);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xAFB260, ModBlocks.FOLIAGE_LIGHT);

        // Foliage Dark — untinted azalea leaves, texture colour is used as-is
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.FOLIAGE_DARK, RenderLayer.getCutout());

        // Foliage Flowers — untinted flowering azalea, texture colour is used as-is
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.FOLIAGE_FLOWERS, RenderLayer.getCutout());

        // Flower arch facade: only the band is drawn, the rest of each sheet is see-through
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.LAPIS_FLOWER_ARCH_FACADE, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.LAPIS_FLOWER_ARCH_STRAIGHT_FACADE, RenderLayer.getCutout());
        // Plaster arch facade: the opening is cut out of the sheets round it
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.LIME_GYPSUM_PLASTER_ARCH_FACADE, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BAKED_BRICK_ARCH_FACADE, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BRAZIER_FLAME, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BRONZE_STANDING_TORCH, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BRONZE_TRIPOD_BRAZIER, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BRONZE_CAULDRON_BRAZIER, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_ARCH_FACADE, RenderLayer.getCutout());
    }
}
