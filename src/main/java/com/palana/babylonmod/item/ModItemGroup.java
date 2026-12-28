package com.palana.babylonmod.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.Blocks;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModItemGroup {

    public static final ItemGroup BABYLON_TAB = Registry.register(Registries.ITEM_GROUP,
            new Identifier(BabylonMod.MOD_ID, "babylon_tab"),
            FabricItemGroup.builder().displayName(Text.translatable("Babylon Blocks"))
                    .icon(() -> new ItemStack(Blocks.SANDSTONE)).entries((displayContext, entries) -> {
                        entries.add(ModBlocks.LAPIS_STEPPED_PEAK);
                        entries.add(ModBlocks.LAPIS_STEPPED_PEAK_CORNER);
                        entries.add(ModBlocks.LAPIS_PEAK);
                        entries.add(ModBlocks.LAPIS_PEAK_CORNER);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_PEAK);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_PEAK_CORNER);
                        entries.add(ModBlocks.SANDSTONE_PEAK);
                        entries.add(ModBlocks.SANDSTONE_PEAK_CORNER);

                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM_TOP);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM_SHADOW);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BOTTOM_CORNER_TOP);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BOTTOM_CORNER);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BOTTOM_CORNER_SHADOW);
                        entries.add(ModBlocks.SANDSTONE_EXTENDED_BLOCK);
                        entries.add(ModBlocks.SANDSTONE_EXTENDED_BLOCK_CORNER);
                        entries.add(ModBlocks.SANDSTONE_EXTENDED_FULL_BLOCK);

                        entries.add(ModBlocks.CHISELED_SANDSTONE_STEPPED_BLOCK_BOTTOM);
                        entries.add(ModBlocks.CHISELED_SANDSTONE_STEPPED_BOTTOM_CORNER);

                        entries.add(ModBlocks.LAPIS_STEPPED_BLOCK_BOTTOM_TOP);
                        entries.add(ModBlocks.LAPIS_STEPPED_BLOCK_BOTTOM);
                        entries.add(ModBlocks.LAPIS_STEPPED_BOTTOM_CORNER_TOP);
                        entries.add(ModBlocks.LAPIS_STEPPED_BOTTOM_CORNER);
                        entries.add(ModBlocks.LAPIS_EXTENDED_BLOCK);
                        entries.add(ModBlocks.LAPIS_EXTENDED_BLOCK_CORNER);

                        entries.add(ModBlocks.LAPIS_WINDOW_STEPPED_BLOCK_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_WINDOW_STEPPED_BLOCK_BOTTOM);

                        entries.add(ModBlocks.LAPIS_BANDED_EXTENDED_BLOCK);
                        entries.add(ModBlocks.LAPIS_BANDED_EXTENDED_BLOCK_CORNER);

                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_WALL);
                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_WALL_MUDDY_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_WALL_MUDDY_TOP);
                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_WALL_SHADOWED);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL_SHADOWED);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL_CORNER);
                        entries.add(ModBlocks.SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL_SHADOWED_CORNER);
                        entries.add(ModBlocks.SANDSTONE_EXTENDED_BLOCK_DIAGONAL);
                        entries.add(ModBlocks.SANDSTONE_EXTENDED_BLOCK_DIAGONAL_CORNER);
                        entries.add(ModBlocks.SANDSTONE_PEAK_DIAGONAL);
                        entries.add(ModBlocks.SANDSTONE_PEAK_CORNER_DIAGONAL);
                        entries.add(ModBlocks.EXTENDED_CORNER);

                        entries.add(ModBlocks.SANDSTONE_ROUND_WINDOW);
                        entries.add(ModBlocks.SANDSTONE_ROUND_WINDOW_EXTENDED);
                        entries.add(ModBlocks.LAPIS_ROUND_WINDOW);
                        entries.add(ModBlocks.LAPIS_ROUND_WINDOW_EXTENDED);
                        entries.add(ModBlocks.SANDSTONE_WINDOW_RECTANGLE);
                        entries.add(ModBlocks.SANDSTONE_WINDOW_RECTANGLE_STEPPED);

                        entries.add(ModBlocks.POLISHED_SANDSTONE_FENCE);
                        entries.add(ModBlocks.POLISHED_SANDSTONE_FENCE_SMALL);
                        entries.add(ModBlocks.POLISHED_SANDSTONE_FENCE_SHORT);
                        entries.add(ModBlocks.POLISHED_SANDSTONE_FENCE_SHORT_SMALL);

                        entries.add(ModBlocks.LAPIS_FENCE);
                        entries.add(ModBlocks.LAPIS_FENCE_SMALL);
                        entries.add(ModBlocks.LAPIS_FENCE_SHORT);
                        entries.add(ModBlocks.LAPIS_FENCE_SHORT_SMALL);

                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FENCE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FENCE_SMALL);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FENCE_SHORT);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FENCE_SHORT_SMALL);

                        entries.add(ModBlocks.PLASTER_STEPPED_BLOCK_BOTTOM_TOP);
                        entries.add(ModBlocks.PLASTER_STEPPED_BOTTOM_CORNER_TOP);
                        entries.add(ModBlocks.PLASTER_MERLON);
                        entries.add(ModBlocks.PLASTER_MERLON_CORNER);
                        entries.add(ModBlocks.PLASTER_STEPPED_PEAK);
                        entries.add(ModBlocks.PLASTER_STEPPED_PEAK_CORNER);
                        entries.add(ModBlocks.PLASTER_PEAK);
                        entries.add(ModBlocks.PLASTER_PEAK_CORNER);
                        entries.add(ModBlocks.PLASTER_EXTENDED_BLOCK);
                        entries.add(ModBlocks.PLASTER_EXTENDED_BLOCK_CORNER);

                        entries.add(ModBlocks.SANDSTONE_INSET_WINDOW);
                        entries.add(ModBlocks.PLASTER_INSET_WINDOW);
                        entries.add(ModBlocks.DIRECTIONAL_PLASTER_INSET_WINDOW);
                        entries.add(ModBlocks.SANDSTONE_SINGLE_ARCH);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_SINGLE_ARCH);
                        entries.add(ModBlocks.SANDSTONE_SINGLE_ARCH_STEPPED);
                        entries.add(ModBlocks.SANDSTONE_DOUBLE_ARCH);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_DOUBLE_ARCH);
                        entries.add(ModBlocks.SANDSTONE_TRIPLE_ARCH);
                        entries.add(ModBlocks.SANDSTONE_TRIPLE_ARCH_CENTER);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_TRIPLE_ARCH);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_TRIPLE_ARCH_CENTER);
                        entries.add(ModBlocks.SANDSTONE_FIVE_ARCH_CENTER);
                        entries.add(ModBlocks.SANDSTONE_FIVE_ARCH_TOP);
                        entries.add(ModBlocks.SANDSTONE_FIVE_ARCH_MID);
                        entries.add(ModBlocks.SANDSTONE_FIVE_ARCH_BOTTOM);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_ARCH);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_ARCH_SANDSTONE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_ARCH_LAPIS);
                        entries.add(ModBlocks.PLASTER_LINED_BAKED_BRICK);
                        entries.add(ModBlocks.PLASTER_LINED_BAKED_BRICKS_BOTTOM_DARK);
                        entries.add(ModBlocks.PLASTER_LINED_BAKED_BRICKS_BOTTOM_FADE);
                        entries.add(ModBlocks.PLASTER_LINED_BAKED_BRICKS_TOP_FADE_MUD_TOP);
                        entries.add(ModBlocks.PLASTER_LINED_BAKED_BRICK_ARCH);

                        entries.add(ModBlocks.NARROW_SANDSTONE_SINGLE_ARCH);
                        entries.add(ModBlocks.NARROW_SANDSTONE_SINGLE_ARCH_TALL);
                        entries.add(ModBlocks.NARROW_SANDSTONE_PEAK);

                        entries.add(ModBlocks.LAPIS_INSET_WINDOW);
                        entries.add(ModBlocks.LAPIS_SINGLE_ARCH);
                        entries.add(ModBlocks.LAPIS_DOUBLE_ARCH);
                        entries.add(ModBlocks.LAPIS_TRIPLE_ARCH);
                        entries.add(ModBlocks.LAPIS_TRIPLE_ARCH_CENTER);
                        entries.add(ModBlocks.NARROW_LAPIS_SINGLE_ARCH);
                        entries.add(ModBlocks.NARROW_LAPIS_SINGLE_ARCH_TALL);
                        entries.add(ModBlocks.LAPIS_FIVE_ARCH_CENTER);
                        entries.add(ModBlocks.LAPIS_FIVE_ARCH_TOP);
                        entries.add(ModBlocks.LAPIS_FIVE_ARCH_MID);
                        entries.add(ModBlocks.LAPIS_FIVE_ARCH_BOTTOM);
                        entries.add(ModBlocks.LAPIS_FLOWER_ARCH);
                        entries.add(ModBlocks.LAPIS_FLOWER_ARCH_FACADE);
                        entries.add(ModBlocks.LAPIS_FLOWER_ARCH_STRAIGHT_FACADE);

                        entries.add(ModBlocks.SANDY_STONES);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_DARK);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_BOTTOM_FADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_ROOF);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_RECESS);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FACADE);
                        entries.add(ModBlocks.BAKED_BRICK_FACADE);
                        entries.add(ModBlocks.BAKED_BRICKS_BOTTOM_DARK_FACADE);
                        entries.add(ModBlocks.BAKED_BRICKS_BOTTOM_FADE_FACADE);
                        entries.add(ModBlocks.BAKED_BRICKS_TOP_FADE_MUD_TOP_FACADE);
                        entries.add(ModBlocks.BAKED_BRICK_ARCH_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_DARK_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_BOTTOM_FADE_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_ROOF_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_ARCH_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_UPRIGHT);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_CORNER);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_UPRIGHT_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_CORNER_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_FRIEZE_ARCH_FACADE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_PALMETTE);
                        entries.add(ModBlocks.LIME_GYPSUM_PLASTER_PALMETTE_BAND);
                        entries.add(ModBlocks.REED_MATTING);
                        entries.add(ModBlocks.REED_MATTING_SLAB);
                        entries.add(ModBlocks.REED_MATTING_CEILING);
                        entries.add(ModBlocks.CEDAR_RAFTER);
                        entries.add(ModBlocks.CEDAR_RAFTER_MATTING);
                        entries.add(ModBlocks.CEDAR_BEAM);
                        entries.add(ModBlocks.CEDAR_BEAM_BANDED);
                        entries.add(ModBlocks.CEDAR_BEAM_END);
                        entries.add(ModBlocks.LAPIS_GATE_BORDER_LEFT);
                        entries.add(ModBlocks.LAPIS_GATE_BORDER_RIGHT);
                        entries.add(ModBlocks.LAPIS_GATE_BORDER_ANIMAL);
                        entries.add(ModBlocks.LAPIS_GATE_BORDER_LION);

                        entries.add(ModBlocks.ISHTAR_GATE_AUROCH_GOLD_LEFT);
                        entries.add(ModBlocks.ISHTAR_GATE_AUROCH_WHITE_LEFT);
                        entries.add(ModBlocks.ISHTAR_GATE_DRAGON_GOLD_LEFT);
                        entries.add(ModBlocks.ISHTAR_GATE_DRAGON_WHITE_LEFT);
                        entries.add(ModBlocks.ISHTAR_GATE_AUROCH_GOLD_RIGHT);
                        entries.add(ModBlocks.ISHTAR_GATE_AUROCH_WHITE_RIGHT);
                        entries.add(ModBlocks.ISHTAR_GATE_DRAGON_GOLD_RIGHT);
                        entries.add(ModBlocks.ISHTAR_GATE_DRAGON_WHITE_RIGHT);

                        // entries.add(ModBlocks.DRIFTWOOD_SAPLING);
                        entries.add(ModBlocks.OAK_LOG_TWO);
                        entries.add(ModBlocks.OAK_LOG_FULL);

                        entries.add(ModBlocks.SANDSTONE_COVER);

                        entries.add(ModBlocks.SANDSTONE_BRIDGE_BACK_LEFT);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_BACK_RIGHT);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_CENTER);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_RIGHT);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_LEFT);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_BACK_RIGHT_MUDDY_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_CENTER_MUDDY_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_RIGHT_MUDDY_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_LEFT_MUDDY_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_BACK_LEFT_MUDDY_BOTTOM);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_BACK_RIGHT_MUDDY_TOP);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_CENTER_MUDDY_TOP);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_RIGHT_MUDDY_TOP);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_FRONT_LEFT_MUDDY_TOP);
                        entries.add(ModBlocks.SANDSTONE_BRIDGE_BACK_LEFT_MUDDY_TOP);

                        entries.add(ModBlocks.MARKET_STALL);
                        entries.add(ModBlocks.OFFSET_FENCE_POST);
                        entries.add(ModBlocks.MARKET_ROOF_SLANTED);

                        entries.add(ModBlocks.BLUE_LEFT);
                        entries.add(ModBlocks.BLUE_RIGHT);
                        entries.add(ModBlocks.CYAN_LEFT);
                        entries.add(ModBlocks.CYAN_RIGHT);

                        entries.add(ModBlocks.MUD);
                        entries.add(ModBlocks.MUD_ONE);
                        entries.add(ModBlocks.MUD_TWO);
                        entries.add(ModBlocks.MUD_THREE);

                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_SINGLE_ARCH);
                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_SINGLE_ARCH_STEPPED);
                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_RECTANGLE_WINDOW);
                        entries.add(ModBlocks.SANDSTONE_DIAGONAL_ROUND_WINDOW);

                    }).build());

    public static final ItemGroup MC_BABYLON_TAB = Registry.register(Registries.ITEM_GROUP,
            new Identifier(BabylonMod.MOD_ID, "mc_babylon_tab"),
            FabricItemGroup.builder().displayName(Text.translatable("Repurposed Blocks"))
                    .icon(() -> new ItemStack(Blocks.SANDSTONE)).entries((displayContext, entries) -> {

                        entries.add(Blocks.BAMBOO_TRAPDOOR);
                        entries.add(Blocks.WARPED_TRAPDOOR);
                        entries.add(Blocks.DEEPSLATE_BRICKS);
                        entries.add(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
                        entries.add(Blocks.CRACKED_DEEPSLATE_BRICKS);
                        entries.add(Blocks.DEEPSLATE);
                        entries.add(Blocks.DEEPSLATE_BRICK_STAIRS);
                        entries.add(Blocks.DEEPSLATE_BRICK_SLAB);
                        entries.add(Blocks.DEEPSLATE_BRICK_WALL);
                        entries.add(Blocks.CRACKED_DEEPSLATE_TILES);
                        entries.add(Blocks.NETHER_BRICKS);
                        entries.add(Blocks.CRACKED_NETHER_BRICKS);
                        entries.add(Blocks.NETHER_BRICK_STAIRS);
                        entries.add(Blocks.NETHER_BRICK_SLAB);
                        entries.add(Blocks.NETHER_BRICK_WALL);
                        entries.add(Blocks.CHISELED_NETHER_BRICKS);
                        entries.add(Blocks.RED_NETHER_BRICKS);
                        entries.add(Blocks.RED_NETHER_BRICK_STAIRS);
                        entries.add(Blocks.RED_NETHER_BRICK_SLAB);
                        entries.add(Blocks.RED_NETHER_BRICK_WALL);
                        entries.add(Blocks.POLISHED_BLACKSTONE);
                        entries.add(Blocks.POLISHED_BLACKSTONE_STAIRS);
                        entries.add(Blocks.POLISHED_BLACKSTONE_SLAB);
                        entries.add(Blocks.POLISHED_BLACKSTONE_WALL);
                        entries.add(Blocks.POLISHED_BLACKSTONE_BRICKS);
                        entries.add(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS);
                        entries.add(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
                        entries.add(Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
                        entries.add(Blocks.WHITE_WOOL);
                        entries.add(Blocks.WHITE_CARPET);
                        entries.add(Blocks.LIGHT_GRAY_WOOL);
                        entries.add(Blocks.LIGHT_GRAY_CARPET);
                        entries.add(Blocks.PURPLE_WOOL);
                        entries.add(Blocks.PURPLE_CARPET);
                        entries.add(Blocks.MAGENTA_WOOL);
                        entries.add(Blocks.MAGENTA_CARPET);
                        entries.add(Blocks.RED_CONCRETE);
                        entries.add(Blocks.ANVIL);
                        entries.add(Blocks.CHIPPED_ANVIL);
                        entries.add(Blocks.DAMAGED_ANVIL);
                        entries.add(Blocks.LECTERN);
                        entries.add(Blocks.HOPPER);
                        entries.add(Blocks.CHISELED_SANDSTONE);
                        entries.add(Blocks.SANDSTONE);
                        entries.add(Blocks.SANDSTONE_STAIRS);
                        entries.add(Blocks.SANDSTONE_SLAB);
                        entries.add(Blocks.SANDSTONE_WALL);
                        entries.add(Blocks.RED_SANDSTONE);
                        entries.add(Blocks.CUT_RED_SANDSTONE);
                        entries.add(Blocks.CUT_RED_SANDSTONE_SLAB);
                        entries.add(Blocks.POLISHED_GRANITE);
                        entries.add(Blocks.POLISHED_GRANITE_STAIRS);
                        entries.add(Blocks.STONE_BRICKS);
                        entries.add(Blocks.STONE_BRICK_STAIRS);
                        entries.add(Blocks.POLISHED_ANDESITE);
                        entries.add(Blocks.POLISHED_ANDESITE_SLAB);
                        entries.add(Blocks.POLISHED_ANDESITE_STAIRS);

                        // entries.add(Blocks.POLISHED_DEEPSLATE);
                        // entries.add(Blocks.POLISHED_DEEPSLATE_SLAB);
                        // entries.add(Blocks.POLISHED_DEEPSLATE_STAIRS);

                        entries.add(Blocks.CHERRY_STAIRS);
                        entries.add(Blocks.CHERRY_SLAB);
                        entries.add(Blocks.PODZOL);
                        entries.add(Blocks.RED_SAND);
                        entries.add(Blocks.MYCELIUM);
                        entries.add(Blocks.SAND);
                        entries.add(Blocks.OAK_LEAVES);
                        entries.add(Blocks.AZALEA_LEAVES);
                        entries.add(Blocks.BIRCH_FENCE);

                    }).build());

    public static final ItemGroup ITEMS_TAB = Registry.register(Registries.ITEM_GROUP,
            new Identifier(BabylonMod.MOD_ID, "items"),
            FabricItemGroup.builder().displayName(Text.translatable("Items"))
                    .icon(() -> new ItemStack(ModBlocks.SMALL_BARREL)).entries((displayContext, entries) -> {
                        entries.add(ModBlocks.MARKET_TABLE);
                        entries.add(ModBlocks.MARKET_TABLE_SINGLE);
                        entries.add(ModBlocks.SMALL_BARREL);
                        entries.add(ModBlocks.LARGE_BARREL);
                        entries.add(ModBlocks.MARKET_TRAY_EMPTY);
                        entries.add(ModBlocks.MARKET_TRAY_FILLED_BERRIES);
                        entries.add(ModBlocks.MARKET_TRAY_FILLED_GRAPES);
                        entries.add(ModBlocks.MARKET_TRAY_FILLED_DATES);
                        entries.add(ModBlocks.SMALL_BLUE_RUG);
                        entries.add(ModBlocks.SMALL_WHITE_RUG);
                        entries.add(ModBlocks.SMALL_TAN_RUG);
                        entries.add(ModBlocks.SMALL_RED_RUG);
                        entries.add(ModBlocks.FLAT_BLUE_RUG);
                        entries.add(ModBlocks.FLAT_RED_RUG);
                        entries.add(ModBlocks.FLAT_WHITE_RUG);
                        entries.add(ModBlocks.FLAT_TAN_RUG);
                        entries.add(ModBlocks.HANGING_BLUE_RUG);
                        entries.add(ModBlocks.HANGING_RED_RUG);
                        entries.add(ModBlocks.HANGING_WHITE_RUG);
                        entries.add(ModBlocks.HANGING_TAN_RUG);
                        entries.add(ModBlocks.BLUE_WOVEN_CARPET);
                        entries.add(ModBlocks.RED_WOVEN_CARPET);
                        entries.add(ModBlocks.WHITE_WOVEN_CARPET);
                        entries.add(ModBlocks.TAN_WOVEN_CARPET);
                        entries.add(ModBlocks.DRYING_LINE_HOOK);
                        entries.add(ModItems.DRYING_LINE);
                        entries.add(ModBlocks.WHEAT_SACK);
                        entries.add(ModBlocks.BARLEY_SACK);
                        entries.add(ModBlocks.WIDE_VASE);
                        entries.add(ModBlocks.TALL_VASE);
                        entries.add(ModBlocks.ROUND_VASE);
                        entries.add(ModBlocks.CLAY_TALL_VASE);
                        entries.add(ModBlocks.CLAY_WIDE_VASE);
                        entries.add(ModBlocks.CLAY_ROUND_VASE);
                        entries.add(ModBlocks.ROSETTE_BOTTLE_VASE);
                        entries.add(ModBlocks.FADED_GLAZED_TALL_VASE);
                        entries.add(ModBlocks.FADED_GLAZED_WIDE_VASE);
                        entries.add(ModBlocks.FADED_GLAZED_ROUND_VASE);
                        entries.add(ModBlocks.SANDSTONE_TALL_VASE);
                        entries.add(ModBlocks.SANDSTONE_WIDE_VASE);
                        entries.add(ModBlocks.SANDSTONE_ROUND_VASE);
                        entries.add(ModBlocks.ROSETTE_TALL_VASE);
                        entries.add(ModBlocks.ROSETTE_WIDE_VASE);
                        entries.add(ModBlocks.ROSETTE_ROUND_VASE);
                        entries.add(ModBlocks.BARREL_PLANTER_SMALL);
                        entries.add(ModBlocks.BARREL_PLANTER);
                        entries.add(ModBlocks.PLANTABLE_BARREL_PLANTER);
                        entries.add(ModBlocks.LARGE_PLANTABLE_BARREL_PLANTER);
                        entries.add(ModItems.BABYLON_WHEAT_SEEDS);
                        entries.add(ModItems.PLOT_BRUSH);
                        entries.add(ModItems.HOUSE_WAND);
                        entries.add(ModItems.FARM_WAND);
                        entries.add(ModItems.DECOR_WAND);
                        entries.add(ModItems.TERRAIN_BRUSH);
                        entries.add(ModItems.FOLIAGE_BRUSH);
                        entries.add(ModItems.DOCK_WAND);
                        entries.add(ModItems.COURTYARD_ROOF_WAND);
                        entries.add(ModBlocks.CRATE_1);
                        entries.add(ModBlocks.CRATE_1_ANGLED);
                        entries.add(ModBlocks.CRATE_1_OFFSET);
                        entries.add(ModBlocks.CRATE_1_SMALL);
                        entries.add(ModBlocks.CRATE_1_SMALL_ANGLED);
                        entries.add(ModBlocks.CRATE_1_SMALL_OFFSET);
                        entries.add(ModBlocks.CRATE_1_SMALL_GROUP);
                        entries.add(ModBlocks.CRATE_2);
                        entries.add(ModBlocks.CRATE_2_ANGLED);
                        entries.add(ModBlocks.CRATE_2_OFFSET);
                        entries.add(ModBlocks.CRATE_2_SMALL);
                        entries.add(ModBlocks.CRATE_2_SMALL_ANGLED);
                        entries.add(ModBlocks.CRATE_2_SMALL_OFFSET);
                        entries.add(ModBlocks.SQUARE_BARREL);
                        entries.add(ModBlocks.SQUARE_BARREL_ANGLED);
                        entries.add(ModBlocks.SQUARE_BARREL_OFFSET);
                        entries.add(ModBlocks.LAMASSU);
                        entries.add(ModBlocks.LAMASSU_PAINTED);
                        entries.add(ModBlocks.LAMASSU_RELIEF);
                        entries.add(ModBlocks.LAMASSU_RELIEF_PAINTED);
                        entries.add(ModBlocks.BRONZE_AUROCHS_SMALL);
                        entries.add(ModBlocks.BRONZE_AUROCHS_LARGE);
                        entries.add(ModBlocks.BRONZE_STANDING_TORCH);
                        entries.add(ModBlocks.BRONZE_TRIPOD_BRAZIER);
                        entries.add(ModBlocks.BRONZE_CAULDRON_BRAZIER);
                        entries.add(ModBlocks.THRONE);
                        entries.add(ModBlocks.THRONE_FOOTSTOOL);

                    }).build());

    public static final ItemGroup NEW_BLOCKS_TAB = Registry.register(Registries.ITEM_GROUP,
            new Identifier(BabylonMod.MOD_ID, "new_blocks"),
            FabricItemGroup.builder().displayName(Text.translatable("New Blocks"))
                    .icon(() -> new ItemStack(ModBlocks.BAKED_BRICK_FLOOR_EASTWEST))
                    .entries((displayContext, entries) -> {

                        entries.add(ModBlocks.GRASS_BLOCK);
                        entries.add(ModBlocks.GRASS_ONE);
                        entries.add(ModBlocks.BABYLON_HAY_BALE);
                        entries.add(ModBlocks.BABYLON_BIRCH_FENCE);
                        entries.add(ModBlocks.GRASS_TWO);
                        entries.add(ModBlocks.GRASS_THREE);
                        entries.add(ModBlocks.GRASS_FOUR);
                        entries.add(ModBlocks.SAND);
                        entries.add(ModBlocks.COARSE_DIRT);
                        entries.add(ModBlocks.OAK_LOG_TWO);
                        entries.add(ModBlocks.OAK_LOG_FULL);
                        entries.add(ModBlocks.MARKET_CANOPY);
                        entries.add(ModBlocks.MARKET_AWNING);
                        entries.add(ModBlocks.MARKET_POLE);
                        entries.add(ModBlocks.OAK_PLANKS);
                        entries.add(ModBlocks.DECK_PLANKS);
                        entries.add(ModBlocks.DECK_PLANKS_SLAB);
                        entries.add(ModBlocks.DECK_PLANKS_THIN);
                        entries.add(ModBlocks.DECK_PLANKS_SEAM);
                        entries.add(ModBlocks.DECK_PLANKS_SEAM_SLAB);
                        entries.add(ModBlocks.DECK_BEAM);
                        entries.add(ModBlocks.DECK_BEAM_TALL);
                        entries.add(ModBlocks.GANGPLANK);
                        entries.add(ModBlocks.JETTY_DECK);
                        entries.add(ModBlocks.JETTY_POLE);
                        entries.add(ModBlocks.WOOD);
                        entries.add(ModBlocks.WOOD_SLAB);
                        entries.add(ModBlocks.WOOD_STAIRS);
                        entries.add(ModBlocks.BAKED_BRICK);
                        entries.add(ModBlocks.BAKED_BRICK_WALL);
                        entries.add(ModBlocks.BAKED_BRICK_SLAB);
                        entries.add(ModBlocks.BAKED_BRICK_STAIRS);


                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_EASTWEST);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_EASTWEST_SLAB);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_EASTWEST_STAIRS);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_EASTWEST_SLOPE);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_EASTWEST_SLOPE_UPPER);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_NORTHSOUTH);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_NORTHSOUTH_SLAB);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_NORTHSOUTH_STAIRS);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_NORTHSOUTH_SLOPE);
                        entries.add(ModBlocks.BAKED_BRICK_FLOOR_NORTHSOUTH_SLOPE_UPPER);
                        entries.add(ModBlocks.BAKED_BRICK_PILLAR_TOP);
                        entries.add(ModBlocks.BAKED_BRICKS_BOTTOM_DARK);
                        entries.add(ModBlocks.BAKED_BRICKS_BOTTOM_FADE);
                        entries.add(ModBlocks.BAKED_BRICKS_MERLON);
                        entries.add(ModBlocks.BAKED_BRICKS_MERLON_CORNER);
                        entries.add(ModBlocks.BAKED_BRICKS_SHADOWED_MUD_TOP);
                        entries.add(ModBlocks.BAKED_BRICKS_SHADOWED_STONE_TOP);
                        entries.add(ModBlocks.BAKED_BRICKS_TOP_FADE_MUD_TOP);
                        entries.add(ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP);
                        entries.add(ModBlocks.BRECCIA_BRIGHT);
                        entries.add(ModBlocks.BRECCIA_BRIGHT_WALL);
                        entries.add(ModBlocks.BRECCIA_BRIGHT_SLAB);
                        entries.add(ModBlocks.BRECCIA_BRIGHT_STAIRS);
                        entries.add(ModBlocks.BRECCIA_BRIGHT_SLOPE);
                        entries.add(ModBlocks.BRECCIA_BRIGHT_SLOPE_UPPER);
                        entries.add(ModBlocks.BRECCIA_DULL);
                        entries.add(ModBlocks.BRECCIA_DULL_SLAB);
                        entries.add(ModBlocks.BRECCIA_DULL_STAIRS);
                        entries.add(ModBlocks.BRECCIA_DULL_SLOPE);
                        entries.add(ModBlocks.BRECCIA_DULL_SLOPE_UPPER);
                        entries.add(ModBlocks.CHISELED_STONE);
                        entries.add(ModBlocks.GLAZED_BRICK_WALL);
                        entries.add(ModBlocks.GLAZED_BRICK_SLAB);
                        entries.add(ModBlocks.GLAZED_BRICK_STAIRS);
                        entries.add(ModBlocks.GLAZED_BRICKS);
                        entries.add(ModBlocks.GLAZED_BRICKS_ANIMAL_WALL);
                        entries.add(ModBlocks.GLAZED_BRICKS_ANIMAL_LEFT);
                        entries.add(ModBlocks.GLAZED_BRICKS_ANIMAL_RIGHT);
                        entries.add(ModBlocks.GLAZED_BRICKS_BANDED);
                        entries.add(ModBlocks.GLAZED_BRICKS_BANDED_VERTICAL);
                        // entries.add(ModBlocks.GLAZED_BRICKS_CONNECTED);
                        entries.add(ModBlocks.GLAZED_BRICKS_FLOWER);
                        entries.add(ModBlocks.GLAZED_BRICKS_FLOWER_VERTICAL);
                        entries.add(ModBlocks.GLAZED_BRICKS_FLOWER_FENCE);
                        entries.add(ModBlocks.GLAZED_BRICKS_MERLON);
                        entries.add(ModBlocks.GLAZED_BRICKS_MERLON_CORNER);

                        entries.add(ModBlocks.LIMESTONE_BRICK_SLAB);
                        entries.add(ModBlocks.LIMESTONE_BRICK_STAIRS);
                        entries.add(ModBlocks.LIMESTONE_BRICKS);
                        entries.add(ModBlocks.LIMESTONE_BRICKS_SLOPE);
                        entries.add(ModBlocks.LIMESTONE_BRICKS_SLOPE_UPPER);
                        entries.add(ModBlocks.LIMESTONE_BRICK_WALL);
                        entries.add(ModBlocks.MUD_STAIRS);
                        entries.add(ModBlocks.POLISHED_STONE);

                        entries.add(ModBlocks.POLISHED_STONE_FENCE);
                        entries.add(ModBlocks.POLISHED_STONE_SLAB);
                        entries.add(ModBlocks.POLISHED_STONE_STAIRS);
                        // entries.add(ModBlocks.SANDSTONE_DARK_CONNECTED);
                        // entries.add(ModBlocks.SANDSTONE_LIGHT_CONNECTED);
                        // entries.add(ModBlocks.STONE_TRAPDOOR);
                        // entries.add(ModBlocks.STONE_TRAPDOOR_TILES);
                        entries.add(ModBlocks.RED_PAINTED_LIME_GYPSUM_PLASTER);
                        entries.add(ModBlocks.RED_PAINTED_LIME_GYPSUM_PLASTER_WALL);
                        entries.add(ModBlocks.RED_PAINTED_LIME_GYPSUM_PLASTER_STAIRS);
                        entries.add(ModBlocks.RED_PAINTED_LIME_GYPSUM_PLASTER_SLAB);
                        entries.add(ModBlocks.TILED_GLAZED_BRICK_STAIRS);

                        entries.add(ModBlocks.GLAZED_BRICKS_CONNECTED);
                        entries.add(ModBlocks.POLISHED_STONE_CONNECTED);
                        entries.add(ModBlocks.SANDSTONE_DARK_CONNECTED);
                        entries.add(ModBlocks.SANDSTONE_LIGHT_CONNECTED);
                        entries.add(ModBlocks.STONE_TRAPDOOR);
                        entries.add(ModBlocks.STONE_TRAPDOOR_TILED);

                        entries.add(ModBlocks.VERTICAL_GLAZED_FLOWERS_LEFT);
                        entries.add(ModBlocks.VERTICAL_GLAZED_FLOWERS_RIGHT);
                        entries.add(ModBlocks.HORIZONTAL_GLAZED_FLOWERS_ONE);
                        entries.add(ModBlocks.HORIZONTAL_GLAZED_FLOWERS_TWO);
                        entries.add(ModBlocks.GLAZED_PALM_TOP);
                        entries.add(ModBlocks.GLAZED_PALM_TRUNK);
                        entries.add(ModBlocks.ASPHALT_DECORATION_ONE);
                        entries.add(ModBlocks.ASPHALT_DECORATION_TWO);
                        entries.add(ModBlocks.ASPHALT_DECORATION_THREE);
                        entries.add(ModBlocks.ASPHALT_DECORATION_FOUR);

                        entries.add(ModBlocks.GLAZED_LION_LARGE_LEFT);
                        entries.add(ModBlocks.GLAZED_LION_LARGE_RIGHT);
                        entries.add(ModBlocks.GLAZED_LION_LEFT);
                        entries.add(ModBlocks.GLAZED_LION_RIGHT);
                    }).build());

    // Ordered like vanilla's Natural Blocks tab: trunks, leaves, saplings, ground plants, flowers, tall plants, vines, water plants.
    public static final ItemGroup PLANTS_TAB = Registry.register(Registries.ITEM_GROUP,
            new Identifier(BabylonMod.MOD_ID, "plants"),
            FabricItemGroup.builder().displayName(Text.translatable("Plants"))
                    .icon(() -> new ItemStack(ModBlocks.BABYLON_IRIS))
                    .entries((displayContext, entries) -> {
                        // Trunks
                        entries.add(ModBlocks.OAK_LOG_TWO);
                        entries.add(ModBlocks.OAK_LOG_FULL);

                        // Leaves
                        entries.add(ModBlocks.FOLIAGE_LIGHT);
                        entries.add(ModBlocks.FOLIAGE_DARK);
                        entries.add(ModBlocks.FOLIAGE_FLOWERS);

                        // Saplings and young trees
                        entries.add(ModBlocks.PALM_SAPLING_XSMALL);
                        entries.add(ModBlocks.PALM_SAPLING_SMALL);
                        entries.add(ModBlocks.PALM_SAPLING);
                        entries.add(ModBlocks.PALM_SAPLING_LARGE);
                        entries.add(ModBlocks.CYPRESS_SMALL);
                        entries.add(ModBlocks.CYPRESS);
                        entries.add(ModBlocks.CYPRESS_LARGE);
                        entries.add(ModBlocks.CYPRESS_POT_SMALL);
                        entries.add(ModBlocks.CYPRESS_POT);

                        // Grass, ferns and bushes
                        entries.add(ModBlocks.BABYLON_SHORT_GRASS);
                        entries.add(ModBlocks.BABYLON_FERN);
                        entries.add(ModBlocks.BABYLON_SWORD_FERN);
                        entries.add(ModBlocks.BABYLON_MAIDENHAIR_FERN);
                        entries.add(ModBlocks.BABYLON_BOXWOOD_BUSH);
                        entries.add(ModBlocks.BABYLON_MYRTLE_BUSH);
                        entries.add(ModBlocks.BABYLON_TAMARISK_BUSH);
                        entries.add(ModBlocks.BABYLON_FAN_PALM);
                        entries.add(ModBlocks.BABYLON_DRACAENA);
                        entries.add(ModBlocks.BABYLON_RED_DRACAENA);
                        entries.add(ModBlocks.BABYLON_ALOE);
                        entries.add(ModBlocks.BABYLON_TARO);

                        // Small flowers
                        entries.add(ModBlocks.BABYLON_DANDELION);
                        entries.add(ModBlocks.BABYLON_POPPY);
                        entries.add(ModBlocks.BABYLON_BLUE_ORCHID);
                        entries.add(ModBlocks.BABYLON_ALLIUM);
                        entries.add(ModBlocks.BABYLON_AZURE_BLUET);
                        entries.add(ModBlocks.BABYLON_RED_TULIP);
                        entries.add(ModBlocks.BABYLON_ORANGE_TULIP);
                        entries.add(ModBlocks.BABYLON_WHITE_TULIP);
                        entries.add(ModBlocks.BABYLON_PINK_TULIP);
                        entries.add(ModBlocks.BABYLON_OXEYE_DAISY);
                        entries.add(ModBlocks.BABYLON_CORNFLOWER);
                        entries.add(ModBlocks.BABYLON_LILY_OF_THE_VALLEY);
                        entries.add(ModBlocks.BABYLON_WITHER_ROSE);
                        entries.add(ModBlocks.BABYLON_TORCHFLOWER);
                        entries.add(ModBlocks.BABYLON_IRIS);
                        entries.add(ModBlocks.BABYLON_CROCUS);
                        entries.add(ModBlocks.BABYLON_MADONNA_LILY);
                        entries.add(ModBlocks.BABYLON_NARCISSUS);
                        entries.add(ModBlocks.BABYLON_FLAX);
                        entries.add(ModBlocks.BABYLON_CALENDULA);
                        entries.add(ModBlocks.BABYLON_PINK_PETALS);

                        // Tall plants and flowers
                        entries.add(ModBlocks.BABYLON_LARGE_FERN);
                        entries.add(ModBlocks.BABYLON_SUNFLOWER);
                        entries.add(ModBlocks.BABYLON_LILAC);
                        entries.add(ModBlocks.BABYLON_ROSE_BUSH);
                        entries.add(ModBlocks.BABYLON_PEONY);
                        entries.add(ModBlocks.BABYLON_PITCHER_PLANT);
                        entries.add(ModBlocks.BABYLON_HOLLYHOCK);
                        entries.add(ModBlocks.BABYLON_OLEANDER);
                        entries.add(ModBlocks.BABYLON_REEDS);
                        entries.add(ModBlocks.BABYLON_BANANA_PLANT);
                        entries.add(ModBlocks.BABYLON_YOUNG_DATE_PALM);

                        // Vines
                        entries.add(ModBlocks.BABYLON_IVY);
                        entries.add(ModBlocks.BABYLON_GRAPEVINE);
                        entries.add(ModBlocks.BABYLON_HANGING_VINES);
                        entries.add(ModBlocks.BABYLON_HANGING_JASMINE);

                        // Water plants
                        entries.add(ModBlocks.BABYLON_LOTUS);

                        // Seeds
                        entries.add(ModItems.BABYLON_WHEAT_SEEDS);
                    }).build());

    public static void registerItemGroups() {

    }
}
