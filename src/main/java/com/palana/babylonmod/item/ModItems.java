package com.palana.babylonmod.item;

import net.minecraft.registry.Registry;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.block.ModBlocks;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.registry.Registries;
import net.minecraft.item.Item.Settings;
import net.minecraft.item.*;
import net.minecraft.util.Identifier;
// import net.minecraft.registry.Registries;
// import net.minecraft.util.Identifier;
// import net.minecraft.registry.Registry;
// import net.minecraft.item.*;

public class ModItems {

    public static final Item BABYLON_WHEAT_SEEDS = registerItem("babylon_wheat_seeds",
            new AliasedBlockItem(ModBlocks.BABYLON_WHEAT_CROP, new FabricItemSettings()));

    public static final Item DRYING_LINE = registerItem("drying_line",
            new DryingLineItem(new FabricItemSettings()));
    // Builder's tools for the township houses, creative mode only
    public static final Item HOUSE_WAND = registerItem("house_wand",
            new HouseWandItem(new FabricItemSettings().maxCount(1), false));
    public static final Item COURTYARD_ROOF_WAND = registerItem("courtyard_roof_wand",
            new HouseWandItem(new FabricItemSettings().maxCount(1), true));
    public static final Item PLOT_BRUSH = registerItem("plot_brush",
            new PlotBrushItem(new FabricItemSettings().maxCount(1)));
    public static final Item FARM_WAND = registerItem("farm_wand",
            new FarmWandItem(new FabricItemSettings().maxCount(1)));
    public static final Item DECOR_WAND = registerItem("decor_wand",
            new DecorWandItem(new FabricItemSettings().maxCount(1)));

    public static final Item TERRAIN_BRUSH = registerItem("terrain_brush",
            new TerrainBrushItem(new FabricItemSettings().maxCount(1)));

    public static final Item FOLIAGE_BRUSH = registerItem("foliage_brush",
            new FoliageBrushItem(new FabricItemSettings().maxCount(1)));

    public static final Item DOCK_WAND = registerItem("dock_wand",
            new DockWandItem(new FabricItemSettings().maxCount(1)));

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(BabylonMod.MOD_ID, name), item);
    }

    private static void itemGroupIngredients(FabricItemGroupEntries entries) {

        // entries.add(ModBlocks.BABYLON_WHEAT_CROP.asItem());

    }

    public static void registerModItems() {
        BabylonMod.LOGGER.info("Registering Mod Items for " + BabylonMod.MOD_ID);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(ModItems::itemGroupIngredients);
    }
}