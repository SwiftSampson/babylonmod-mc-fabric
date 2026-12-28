package com.palana.babylonmod.block;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.block.custom.DeckBeamBlock;
import com.palana.babylonmod.block.custom.DeckPlanksBlock;
import com.palana.babylonmod.block.custom.DeckSlabBlock;
import com.palana.babylonmod.block.custom.DirectionalPalmLeaves;
import com.palana.babylonmod.block.custom.CeilingBlock;
import com.palana.babylonmod.block.custom.FacadeBlock;
import com.palana.babylonmod.block.custom.BrazierBlock;
import com.palana.babylonmod.block.custom.LinedArchBlock;
import com.palana.babylonmod.block.custom.BrickArchFacadeBlock;
import com.palana.babylonmod.block.custom.BrazierFlameBlock;
import com.palana.babylonmod.block.custom.FriezeArchFacadeBlock;
import com.palana.babylonmod.block.custom.FurnitureBlock;
import com.palana.babylonmod.block.custom.FriezeCornerBlock;
import com.palana.babylonmod.block.custom.FriezeCornerFacadeBlock;
import com.palana.babylonmod.block.custom.PalmetteBlock;
import com.palana.babylonmod.block.custom.PlasterArchBlock;
import com.palana.babylonmod.block.custom.FlowerArchBlock;
import com.palana.babylonmod.block.custom.FlowerArchFacadeBlock;
import com.palana.babylonmod.block.custom.GateBorderAnimalBlock;
import com.palana.babylonmod.block.custom.GateBorderLionBlock;
import com.palana.babylonmod.block.custom.GangplankBlock;
import com.palana.babylonmod.block.custom.SlopeBlock;
import com.palana.babylonmod.block.custom.TrunkPoleBlock;
import com.palana.babylonmod.block.custom.JettyPoleBlock;
import com.palana.babylonmod.block.custom.MarketAwningBlock;
import com.palana.babylonmod.block.custom.MarketCanopyBlock;
import com.palana.babylonmod.block.custom.MarketPoleBlock;
import com.palana.babylonmod.block.custom.ModConnectedBlock;
import com.palana.babylonmod.block.custom.ModConnectedLionBlock;
import com.palana.babylonmod.block.custom.ModDiagonalBlock;
import com.palana.babylonmod.block.custom.ModDirectionalBlock;
import com.palana.babylonmod.block.custom.ModDirectionalSlabBlock;
import com.palana.babylonmod.block.custom.ModDynamicSandBlock;
import com.palana.babylonmod.block.custom.ModGrassBlock;
import com.palana.babylonmod.block.custom.ModLilyPadBlock;
import com.palana.babylonmod.block.custom.ModVineBlock;
import com.palana.babylonmod.block.custom.ModIshtarGateBlock;
import com.palana.babylonmod.block.custom.ModPassableStairBlock;
import com.palana.babylonmod.block.custom.ModProcessionalBlock;
import com.palana.babylonmod.block.custom.ModRugBlock;
import com.palana.babylonmod.block.custom.ModFlatRugBlock;
import com.palana.babylonmod.block.custom.ModHangingRugBlock;
import com.palana.babylonmod.block.custom.DryingLineHookBlock;
import com.palana.babylonmod.block.custom.ModConnectedCarpetBlock;
import com.palana.babylonmod.block.custom.ModSaplingBlock;
import com.palana.babylonmod.block.custom.ModScalableBlock;
import com.palana.babylonmod.block.custom.ModWaterloggedDirectionalBlock;
import com.palana.babylonmod.block.custom.ModWheatBlock;
import com.palana.babylonmod.block.custom.ThinDeckBlock;
import com.palana.babylonmod.block.custom.types.SizeType;
import com.palana.babylonmod.world.ModConfiguredFeatures;
import com.palana.babylonmod.world.tree.PalmSaplingGenerator;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.PlaceableOnWaterItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.block.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.block.sapling.SaplingGenerator;
import net.minecraft.entity.effect.StatusEffects;

// Block transparency: https://fabricmc.net/wiki/tutorial:blockappearance

public class ModBlocks {

        public static Block PALM_LEAVES = registerBlock("palm_leaves",
                        new DirectionalPalmLeaves(
                                        FabricBlockSettings.copyOf(Blocks.OAK_LEAVES)));

        public static Block PALM_TRUNK = registerBlock("palm_trunk",
                        new ModScalableBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_LEAVES)));

        public static Block OAK_LOG_TWO = registerBlock("oak_log_two",
                        new ModScalableBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block OAK_LOG_FULL = registerBlock("oak_log_full",
                        new PillarBlock(FabricBlockSettings.copyOf(Blocks.OAK_LOG)));

        // Straight tower shit
        public static Block SANDSTONE_PEAK = registerBlock("sandstone_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_PEAK = registerBlock("lapis_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_PEAK_CORNER = registerBlock("lapis_peak_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_STEPPED_PEAK = registerBlock("lapis_stepped_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_STEPPED_PEAK_CORNER = registerBlock("lapis_stepped_peak_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block SANDSTONE_STEPPED_PEAK = registerBlock("sandstone_stepped_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block SANDSTONE_STEPPED_PEAK_CORNER = registerBlock(
                        "sandstone_stepped_peak_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block PLASTER_STEPPED_PEAK = registerBlock("plaster_stepped_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block PLASTER_STEPPED_PEAK_CORNER = registerBlock(
                        "plaster_stepped_peak_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block PLASTER_MERLON = registerBlock("plaster_merlon",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block PLASTER_MERLON_CORNER = registerBlock(
                        "plaster_merlon_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        // Plaster versions of the sandstone peak and extended block, same settings as those
        public static Block PLASTER_PEAK = registerBlock("plaster_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block PLASTER_PEAK_CORNER = registerBlock("plaster_peak_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block PLASTER_EXTENDED_BLOCK = registerBlock(
                        "plaster_extended_block",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block PLASTER_EXTENDED_BLOCK_CORNER = registerBlock(
                        "plaster_extended_block_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block PLASTER_INSET_WINDOW = registerBlock("plaster_inset_window",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));
        // Plaster on the side that faces whoever places it, baked brick on the other.
        public static Block DIRECTIONAL_PLASTER_INSET_WINDOW = registerBlock("directional_plaster_inset_window",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));
        public static Block SANDSTONE_INSET_WINDOW = registerBlock("sandstone_inset_window",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block SANDSTONE_SINGLE_ARCH = registerBlock("sandstone_single_arch",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block LIME_GYPSUM_PLASTER_SINGLE_ARCH = registerBlock(
                        "lime_gypsum_plaster_single_arch",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block SANDSTONE_SINGLE_ARCH_STEPPED = registerBlock(
                        "sandstone_single_arch_stepped",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block SANDSTONE_DOUBLE_ARCH = registerBlock("sandstone_double_arch",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block LIME_GYPSUM_PLASTER_DOUBLE_ARCH = registerBlock(
                        "lime_gypsum_plaster_double_arch",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block NARROW_SANDSTONE_PEAK = registerBlock("narrow_sandstone_peak",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL).nonOpaque()));

        public static Block SANDSTONE_TRIPLE_ARCH = registerBlock("sandstone_triple_arch",
                        new ModPassableStairBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_STAIRS).nonOpaque()));

        public static Block SANDSTONE_TRIPLE_ARCH_CENTER = registerBlock(
                        "sandstone_triple_arch_center",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block LIME_GYPSUM_PLASTER_TRIPLE_ARCH = registerBlock(
                        "lime_gypsum_plaster_triple_arch",
                        new ModPassableStairBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_STAIRS).nonOpaque()));

        public static Block LIME_GYPSUM_PLASTER_TRIPLE_ARCH_CENTER = registerBlock(
                        "lime_gypsum_plaster_triple_arch_center",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block SANDSTONE_FIVE_ARCH_CENTER = registerBlock(
                        "sandstone_five_arch_center",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block SANDSTONE_FIVE_ARCH_TOP = registerBlock(
                        "sandstone_five_arch_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block SANDSTONE_FIVE_ARCH_MID = registerBlock(
                        "sandstone_five_arch_mid",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block SANDSTONE_FIVE_ARCH_BOTTOM = registerBlock(
                        "sandstone_five_arch_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        // Bronze torches and braziers and a throne, made by tools/statues/gen_furnishings.py. A right
        // click lights a fire or puts it out.
        public static Block BRONZE_STANDING_TORCH = registerBlock("bronze_standing_torch",
                        new BrazierBlock(FabricBlockSettings.copyOf(Blocks.COPPER_BLOCK).nonOpaque(),
                                        Block.createCuboidShape(4, 0, 4, 12, 32, 12), 0, 1.86, 0.34));
        public static Block BRONZE_TRIPOD_BRAZIER = registerBlock("bronze_tripod_brazier",
                        new BrazierBlock(FabricBlockSettings.copyOf(Blocks.COPPER_BLOCK).nonOpaque(),
                                        Block.createCuboidShape(3, 0, 3, 13, 32, 13), 1, 1.86, 0.46));
        public static Block BRONZE_CAULDRON_BRAZIER = registerBlock("bronze_cauldron_brazier",
                        new BrazierBlock(FabricBlockSettings.copyOf(Blocks.COPPER_BLOCK).nonOpaque(),
                                        Block.createCuboidShape(1, 0, 1, 15, 14, 15), 2, 0.76, 0.70));
        public static Block BRAZIER_FLAME = registerBlockWithoutItem("brazier_flame",
                        new BrazierFlameBlock(FabricBlockSettings.create().noCollision().nonOpaque().replaceable()
                                        .breakInstantly().dropsNothing()));
        public static Block THRONE = registerBlock("throne",
                        new FurnitureBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).nonOpaque(), new double[][] {
                                        { 1, 0, 2, 15, 10, 14.5 }, { 1, 10, 2, 15, 31, 4 },
                                        { 1, 10, 4, 2.5, 14, 14.5 }, { 13.5, 10, 4, 15, 14, 14.5 } }));
        public static Block THRONE_FOOTSTOOL = registerBlock("throne_footstool",
                        new FurnitureBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).nonOpaque(), new double[][] { { 3, 0, 4.5, 13, 4.5, 11.5 } }));

        // Baked brick outside, plaster on the side that faces whoever places them. Assets come from
        // tools/arch/gen_plaster_lined.py, and the arch from tools/arch/gen_plaster_arches.py.
        public static Block PLASTER_LINED_BAKED_BRICK = registerBlock("plaster_lined_baked_brick",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block PLASTER_LINED_BAKED_BRICKS_BOTTOM_DARK = registerBlock("plaster_lined_baked_bricks_bottom_dark",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block PLASTER_LINED_BAKED_BRICKS_BOTTOM_FADE = registerBlock("plaster_lined_baked_bricks_bottom_fade",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block PLASTER_LINED_BAKED_BRICKS_TOP_FADE_MUD_TOP = registerBlock("plaster_lined_baked_bricks_top_fade_mud_top",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block PLASTER_LINED_BAKED_BRICK_ARCH = registerBlock("plaster_lined_baked_brick_arch",
                        new LinedArchBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        // The plaster arch as one block that draws itself, with the underside of the arch in
        // plaster, sandstone or lapis brick. Models come from tools/arch/gen_plaster_arches.py.
        public static Block LIME_GYPSUM_PLASTER_ARCH = registerBlock("lime_gypsum_plaster_arch",
                        new PlasterArchBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));
        public static Block LIME_GYPSUM_PLASTER_ARCH_SANDSTONE = registerBlock("lime_gypsum_plaster_arch_sandstone",
                        new PlasterArchBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));
        public static Block LIME_GYPSUM_PLASTER_ARCH_LAPIS = registerBlock("lime_gypsum_plaster_arch_lapis",
                        new PlasterArchBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block LAPIS_GATE_BORDER_ANIMAL = registerBlock("lapis_gate_border_animal",
                        new GateBorderAnimalBlock(FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));
        public static Block LAPIS_GATE_BORDER_LION = registerBlock("lapis_gate_border_lion",
                        new GateBorderLionBlock(FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));
        public static Block LAPIS_FLOWER_ARCH = registerBlock("lapis_flower_arch",
                        new FlowerArchBlock(FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));
        public static Block LAPIS_FLOWER_ARCH_FACADE = registerBlock("lapis_flower_arch_facade",
                        new FlowerArchFacadeBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque().noCollision()));
        public static Block LAPIS_FLOWER_ARCH_STRAIGHT_FACADE = registerBlock("lapis_flower_arch_straight_facade",
                        new FlowerArchFacadeBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque().noCollision()));

        public static Block LAPIS_FIVE_ARCH_CENTER = registerBlock(
                        "lapis_five_arch_center",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_FIVE_ARCH_TOP = registerBlock(
                        "lapis_five_arch_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_FIVE_ARCH_MID = registerBlock(
                        "lapis_five_arch_mid",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_FIVE_ARCH_BOTTOM = registerBlock(
                        "lapis_five_arch_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block NARROW_SANDSTONE_SINGLE_ARCH = registerBlock(
                        "narrow_sandstone_single_arch",
                        new ModPassableStairBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block NARROW_SANDSTONE_SINGLE_ARCH_TALL = registerBlock(
                        "narrow_sandstone_single_arch_tall",
                        new ModPassableStairBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque()));

        public static Block LAPIS_INSET_WINDOW = registerBlock("lapis_inset_window",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block LAPIS_SINGLE_ARCH = registerBlock("lapis_single_arch",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block LAPIS_DOUBLE_ARCH = registerBlock("lapis_double_arch",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_TRIPLE_ARCH = registerBlock("lapis_triple_arch",
                        new ModPassableStairBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_TRIPLE_ARCH_CENTER = registerBlock(
                        "lapis_triple_arch_center",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block NARROW_LAPIS_SINGLE_ARCH = registerBlock(
                        "narrow_lapis_single_arch",
                        new ModPassableStairBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block NARROW_LAPIS_SINGLE_ARCH_TALL = registerBlock(
                        "narrow_lapis_single_arch_tall",
                        new ModPassableStairBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block SANDSTONE_PEAK_CORNER = registerBlock("sandstone_peak_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));

        public static Block SANDSTONE_COVER = registerBlock(
                        "sandstone_cover",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK)));

        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM_TOP = registerBlock(
                        "sandstone_stepped_block_bottom_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block PLASTER_STEPPED_BLOCK_BOTTOM_TOP = registerBlock(
                        "plaster_stepped_block_bottom_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM = registerBlock(
                        "sandstone_stepped_block_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM_SHADOW = registerBlock(
                        "sandstone_stepped_block_bottom_shadow",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block CHISELED_SANDSTONE_STEPPED_BLOCK_BOTTOM = registerBlock(
                        "chiseled_sandstone_stepped_block_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_WINDOW_STEPPED_BLOCK_BOTTOM = registerBlock(
                        "sandstone_window_stepped_block_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block LAPIS_WINDOW_STEPPED_BLOCK_BOTTOM = registerBlock(
                        "lapis_window_stepped_block_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_STEPPED_BLOCK_BOTTOM = registerBlock(
                        "lapis_stepped_block_bottom",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_STEPPED_BLOCK_BOTTOM_TOP = registerBlock(
                        "lapis_stepped_block_bottom_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block SANDSTONE_EXTENDED_BLOCK = registerBlock(
                        "sandstone_extended_block",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block SANDSTONE_EXTENDED_FULL_BLOCK = registerBlock(
                        "sandstone_extended_full_block",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_BANDED_EXTENDED_BLOCK = registerBlock(
                        "lapis_banded_extended_block",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_EXTENDED_BLOCK = registerBlock(
                        "lapis_extended_block",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block SANDSTONE_STEPPED_BOTTOM_CORNER_TOP = registerBlock(
                        "sandstone_stepped_bottom_corner_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block PLASTER_STEPPED_BOTTOM_CORNER_TOP = registerBlock(
                        "plaster_stepped_bottom_corner_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BOTTOM_CORNER = registerBlock(
                        "sandstone_stepped_bottom_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BOTTOM_CORNER_SHADOW = registerBlock(
                        "sandstone_stepped_bottom_corner_shadow",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block CHISELED_SANDSTONE_STEPPED_BOTTOM_CORNER = registerBlock(
                        "chiseled_sandstone_stepped_bottom_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block LAPIS_STEPPED_BOTTOM_CORNER = registerBlock(
                        "lapis_stepped_bottom_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_STEPPED_BOTTOM_CORNER_TOP = registerBlock(
                        "lapis_stepped_bottom_corner_top",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block SANDSTONE_EXTENDED_BLOCK_CORNER = registerBlock(
                        "sandstone_extended_block_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block EXTENDED_CORNER = registerBlock(
                        "extended_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_BANDED_EXTENDED_BLOCK_CORNER = registerBlock(
                        "lapis_banded_extended_block_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_EXTENDED_BLOCK_CORNER = registerBlock(
                        "lapis_extended_block_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        // Diagonal tower shit
        public static Block SANDSTONE_DIAGONAL_WALL = registerBlock(
                        "sandstone_diagonal_wall",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL).nonOpaque()));

        public static Block SANDSTONE_DIAGONAL_WALL_MUDDY_TOP = registerBlock(
                        "sandstone_diagonal_wall_muddy_top",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL).nonOpaque()));

        public static Block SANDSTONE_DIAGONAL_WALL_MUDDY_BOTTOM = registerBlock(
                        "sandstone_diagonal_wall_muddy_bottom",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL).nonOpaque()));

        public static Block SANDSTONE_DIAGONAL_WALL_SHADOWED = registerBlock(
                        "sandstone_diagonal_wall_shadowed",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL).nonOpaque()));

        public static Block SANDSTONE_PEAK_DIAGONAL = registerBlock("sandstone_peak_diagonal",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block GRASS_TWO = registerBlock("grass_two",
                        new ModGrassBlock(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK)));

        public static Block SANDY_STONES = registerBlock("sandy_stones",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SAND)));

        public static Block LIME_GYPSUM_PLASTER = registerBlock("lime_gypsum_plaster",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block LIME_GYPSUM_PLASTER_DARK = registerBlock("lime_gypsum_plaster_dark",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block LIME_GYPSUM_PLASTER_BOTTOM_FADE = registerBlock(
                        "lime_gypsum_plaster_bottom_fade",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block LIME_GYPSUM_PLASTER_ROOF = registerBlock("lime_gypsum_plaster_roof",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        // Plaster facades: thin sheets that put a plaster face on a wall that is already built.
        // The arch one is laid out and forms like the lapis flower arch facade, and is plaster
        // everywhere but the opening. Assets come from tools/arch/gen_plaster_facades.py.
        public static Block LIME_GYPSUM_PLASTER_FACADE = registerBlock("lime_gypsum_plaster_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block BAKED_BRICK_FACADE = registerBlock("baked_brick_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block BAKED_BRICKS_BOTTOM_DARK_FACADE = registerBlock("baked_bricks_bottom_dark_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block BAKED_BRICKS_BOTTOM_FADE_FACADE = registerBlock("baked_bricks_bottom_fade_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block BAKED_BRICKS_TOP_FADE_MUD_TOP_FACADE = registerBlock("baked_bricks_top_fade_mud_top_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block BAKED_BRICK_ARCH_FACADE = registerBlock("baked_brick_arch_facade",
                        new BrickArchFacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_DARK_FACADE = registerBlock("lime_gypsum_plaster_dark_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_BOTTOM_FADE_FACADE = registerBlock("lime_gypsum_plaster_bottom_fade_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_ROOF_FACADE = registerBlock("lime_gypsum_plaster_roof_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_ARCH_FACADE = registerBlock("lime_gypsum_plaster_arch_facade",
                        new FlowerArchFacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        // Throne room pieces: painted friezes on the plaster, reed matting, cedar rafters and
        // beams. Assets come from tools/ceiling/gen_throne_room.py.
        public static Block LIME_GYPSUM_PLASTER_FRIEZE = registerBlock("lime_gypsum_plaster_frieze",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block LIME_GYPSUM_PLASTER_FRIEZE_UPRIGHT = registerBlock("lime_gypsum_plaster_frieze_upright",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block LIME_GYPSUM_PLASTER_FRIEZE_CORNER = registerBlock("lime_gypsum_plaster_frieze_corner",
                        new FriezeCornerBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block LIME_GYPSUM_PLASTER_FRIEZE_FACADE = registerBlock("lime_gypsum_plaster_frieze_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_FRIEZE_UPRIGHT_FACADE = registerBlock("lime_gypsum_plaster_frieze_upright_facade",
                        new FacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_FRIEZE_CORNER_FACADE = registerBlock("lime_gypsum_plaster_frieze_corner_facade",
                        new FriezeCornerFacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_FRIEZE_ARCH_FACADE = registerBlock("lime_gypsum_plaster_frieze_arch_facade",
                        new FriezeArchFacadeBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));
        public static Block LIME_GYPSUM_PLASTER_PALMETTE = registerBlock("lime_gypsum_plaster_palmette",
                        new PalmetteBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block LIME_GYPSUM_PLASTER_PALMETTE_BAND = registerBlock("lime_gypsum_plaster_palmette_band",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block REED_MATTING = registerBlock("reed_matting",
                        new Block(FabricBlockSettings.copyOf(Blocks.HAY_BLOCK)));
        public static Block REED_MATTING_SLAB = registerBlock("reed_matting_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.HAY_BLOCK)));
        public static Block REED_MATTING_CEILING = registerBlock("reed_matting_ceiling",
                        new CeilingBlock(FabricBlockSettings.copyOf(Blocks.HAY_BLOCK).nonOpaque().noCollision(), 1));
        public static Block CEDAR_RAFTER = registerBlock("cedar_rafter",
                        new CeilingBlock(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS).nonOpaque().noCollision(), 5));
        public static Block CEDAR_RAFTER_MATTING = registerBlock("cedar_rafter_matting",
                        new CeilingBlock(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS).nonOpaque().noCollision(), 5));
        public static Block CEDAR_BEAM = registerBlock("cedar_beam",
                        new PillarBlock(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS)));
        public static Block CEDAR_BEAM_BANDED = registerBlock("cedar_beam_banded",
                        new PillarBlock(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS)));
        public static Block CEDAR_BEAM_END = registerBlock("cedar_beam_end",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS).nonOpaque()));

        public static Block LIME_GYPSUM_PLASTER_RECESS = registerBlock(
                        "lime_gypsum_plaster_recess",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block SANDSTONE_PEAK_CORNER_DIAGONAL = registerBlock(
                        "sandstone_peak_corner_diagonal",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL = registerBlock(
                        "sandstone_stepped_block_bottom_diagonal",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL_SHADOWED = registerBlock(
                        "sandstone_stepped_block_bottom_diagonal_shadowed",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));
        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL_CORNER = registerBlock(
                        "sandstone_stepped_block_bottom_diagonal_corner",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BLOCK_BOTTOM_DIAGONAL_SHADOWED_CORNER = registerBlock(
                        "sandstone_stepped_block_bottom_diagonal_shadowed_corner",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_EXTENDED_BLOCK_DIAGONAL = registerBlock(
                        "sandstone_extended_block_diagonal",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_EXTENDED_BLOCK_DIAGONAL_CORNER = registerBlock(
                        "sandstone_extended_block_diagonal_corner",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_STEPPED_BOTTOM_CORNER_DIAGONAL = registerBlock(
                        "sandstone_stepped_bottom_corner_diagonal",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_ROUND_WINDOW = registerBlock(
                        "sandstone_round_window",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block SANDSTONE_ROUND_WINDOW_EXTENDED = registerBlock(
                        "sandstone_round_window_extended",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).nonOpaque()));

        public static Block LAPIS_ROUND_WINDOW = registerBlock(
                        "lapis_round_window",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block LAPIS_ROUND_WINDOW_EXTENDED = registerBlock(
                        "lapis_round_window_extended",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS).nonOpaque()));

        public static Block SANDSTONE_WINDOW_RECTANGLE = registerBlock(
                        "sandstone_window_rectangle",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_STAIRS).nonOpaque()));

        public static Block SANDSTONE_WINDOW_RECTANGLE_STEPPED = registerBlock(
                        "sandstone_window_rectangle_stepped",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_STAIRS)));

        public static Block POLISHED_SANDSTONE_FENCE = registerBlock(
                        "polished_sandstone_fence",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block POLISHED_SANDSTONE_FENCE_SMALL = registerBlock(
                        "polished_sandstone_fence_small",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block POLISHED_SANDSTONE_FENCE_SHORT = registerBlock(
                        "polished_sandstone_fence_short",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block POLISHED_SANDSTONE_FENCE_SHORT_SMALL = registerBlock(
                        "polished_sandstone_fence_short_small",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LAPIS_FENCE = registerBlock(
                        "lapis_fence",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LAPIS_FENCE_SMALL = registerBlock(
                        "lapis_fence_small",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LAPIS_FENCE_SHORT = registerBlock(
                        "lapis_fence_short",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LAPIS_FENCE_SHORT_SMALL = registerBlock(
                        "lapis_fence_short_small",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LIME_GYPSUM_PLASTER_FENCE = registerBlock(
                        "lime_gypsum_plaster_fence",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LIME_GYPSUM_PLASTER_FENCE_SMALL = registerBlock(
                        "lime_gypsum_plaster_fence_small",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LIME_GYPSUM_PLASTER_FENCE_SHORT = registerBlock(
                        "lime_gypsum_plaster_fence_short",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block LIME_GYPSUM_PLASTER_FENCE_SHORT_SMALL = registerBlock(
                        "lime_gypsum_plaster_fence_short_small",
                        new StairsBlock(Blocks.SANDSTONE.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid()));

        public static Block DYNAMIC_SAND = registerBlock(
                        "dynamic_sand",
                        new ModDynamicSandBlock(
                                        FabricBlockSettings.copyOf(Blocks.SAND)));

        public static Block ISHTAR_GATE_AUROCH_GOLD_LEFT = registerBlock(
                        "ishtar_gate_auroch_gold_left",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_AUROCH_WHITE_LEFT = registerBlock(
                        "ishtar_gate_auroch_white_left",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_DRAGON_GOLD_LEFT = registerBlock(
                        "ishtar_gate_dragon_gold_left",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_DRAGON_WHITE_LEFT = registerBlock(
                        "ishtar_gate_dragon_white_left",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_AUROCH_GOLD_RIGHT = registerBlock(
                        "ishtar_gate_auroch_gold_right",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_AUROCH_WHITE_RIGHT = registerBlock(
                        "ishtar_gate_auroch_white_right",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_DRAGON_GOLD_RIGHT = registerBlock(
                        "ishtar_gate_dragon_gold_right",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block ISHTAR_GATE_DRAGON_WHITE_RIGHT = registerBlock(
                        "ishtar_gate_dragon_white_right",
                        new ModIshtarGateBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block LAPIS_GATE_BORDER_RIGHT = registerBlock(
                        "lapis_gate_border_right",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block LAPIS_GATE_BORDER_LEFT = registerBlock(
                        "lapis_gate_border_left",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block PALM_SAPLING_XSMALL = registerBlock("palm_sapling_xsmall",
                        new ModSaplingBlock(new PalmSaplingGenerator(null, null, SizeType.XSMALL),
                                        FabricBlockSettings.copyOf(Blocks.OAK_SAPLING).strength(1f)));

        public static Block PALM_SAPLING = registerBlock("palm_sapling",
                        new ModSaplingBlock(new PalmSaplingGenerator(null, null, SizeType.MEDIUM),
                                        FabricBlockSettings.copyOf(Blocks.OAK_SAPLING).strength(1f)));

        public static Block PALM_SAPLING_LARGE = registerBlock("palm_sapling_large",
                        new ModSaplingBlock(new PalmSaplingGenerator(null, null, SizeType.LARGE),
                                        FabricBlockSettings.copyOf(Blocks.OAK_SAPLING).strength(1f)));

        public static Block PALM_SAPLING_SMALL = registerBlock("palm_sapling_small",
                        new ModSaplingBlock(new PalmSaplingGenerator(null, null, SizeType.SMALL),
                                        FabricBlockSettings.copyOf(Blocks.OAK_SAPLING)));

        // public static final Block DRIFTWOOD_SAPLING =
        // registerBlock("driftwood_sapling",
        // new ModSaplingBlock(new DriftwoodSaplingGenerator(),
        // FabricBlockSettings.copyOf(Blocks.OAK_SAPLING).strength(1f)));

        // public static final Block PALM_SAPLING = registerBlock("palm_sapling",
        // new ModSaplingBlock(new PalmSaplingGenerator(),
        // FabricBlockSettings.copyOf(Blocks.OAK_SAPLING)));

        public static Block SANDSTONE_BRIDGE_BACK_RIGHT = registerBlock(
                        "sandstone_bridge_back_right",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_BACK_LEFT = registerBlock(
                        "sandstone_bridge_back_left",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_CENTER = registerBlock(
                        "sandstone_bridge_front_center",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_RIGHT = registerBlock(
                        "sandstone_bridge_front_right",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_LEFT = registerBlock(
                        "sandstone_bridge_front_left",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block MARKET_STALL = registerBlock(
                        "market_stall",
                        new ModConnectedBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block OFFSET_FENCE_POST = registerBlock(
                        "offset_fence_post",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_ROOF_SLANTED = registerBlock(
                        "market_roof_slanted",
                        new ModDirectionalSlabBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        // The market stall pieces again, with shapes that work themselves out from their neighbours.
        public static Block MARKET_CANOPY = registerBlock("market_canopy",
                        new MarketCanopyBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block MARKET_AWNING = registerBlock("market_awning",
                        new MarketAwningBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block MARKET_POLE = registerBlock("market_pole",
                        new MarketPoleBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block SANDSTONE_BRIDGE_BACK_RIGHT_MUDDY_BOTTOM = registerBlock(
                        "sandstone_bridge_back_right_muddy_bottom",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_BACK_LEFT_MUDDY_BOTTOM = registerBlock(
                        "sandstone_bridge_back_left_muddy_bottom",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_CENTER_MUDDY_BOTTOM = registerBlock(
                        "sandstone_bridge_front_center_muddy_bottom",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_RIGHT_MUDDY_BOTTOM = registerBlock(
                        "sandstone_bridge_front_right_muddy_bottom",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_LEFT_MUDDY_BOTTOM = registerBlock(
                        "sandstone_bridge_front_left_muddy_bottom",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_BACK_RIGHT_MUDDY_TOP = registerBlock(
                        "sandstone_bridge_back_right_muddy_top",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_BACK_LEFT_MUDDY_TOP = registerBlock(
                        "sandstone_bridge_back_left_muddy_top",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_CENTER_MUDDY_TOP = registerBlock(
                        "sandstone_bridge_front_center_muddy_top",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_RIGHT_MUDDY_TOP = registerBlock(
                        "sandstone_bridge_front_right_muddy_top",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block SANDSTONE_BRIDGE_FRONT_LEFT_MUDDY_TOP = registerBlock(
                        "sandstone_bridge_front_left_muddy_top",
                        new ModWaterloggedDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision()));

        public static Block LAMASSU = registerBlock(
                        "lamassu",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision().solid()));

        public static Block LAMASSU_PAINTED = registerBlock(
                        "lamassu_painted",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision().solid()));

        public static Block LAMASSU_RELIEF = registerBlock(
                        "lamassu_relief",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision().solid()));

        public static Block LAMASSU_RELIEF_PAINTED = registerBlock(
                        "lamassu_relief_painted",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).nonOpaque().noCollision().solid()));

        // Bronze statues: the model is the animal on its bronze plate, two blocks long,
        // to stand on a pedestal built from ordinary blocks.
        public static Block BRONZE_AUROCHS_SMALL = registerBlock(
                        "bronze_aurochs_small",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.COPPER_BLOCK).nonOpaque().noCollision().solid()));

        // Four blocks long and two wide: it stands on the placed block and the one to its
        // right as the player sees it, running three blocks back.
        public static Block BRONZE_AUROCHS_LARGE = registerBlock(
                        "bronze_aurochs_large",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.COPPER_BLOCK).nonOpaque().noCollision().solid()));


        public static Block SMALL_BARREL = registerBlock(
                        "small_barrel",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block LARGE_BARREL = registerBlock(
                        "large_barrel",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_TABLE = registerBlock(
                        "market_table",
                        new ModPassableStairBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_TABLE_SINGLE = registerBlock(
                        "market_table_single",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_TRAY_EMPTY = registerBlock(
                        "market_tray_empty",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_TRAY_FILLED_BERRIES = registerBlock(
                        "market_tray_filled_berries",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_TRAY_FILLED_GRAPES = registerBlock(
                        "market_tray_filled_grapes",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block MARKET_TRAY_FILLED_DATES = registerBlock(
                        "market_tray_filled_dates",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block BLUE_LEFT = registerBlock(
                        "blue_left",
                        new ModProcessionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block BLUE_RIGHT = registerBlock(
                        "blue_right",
                        new ModProcessionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block CYAN_LEFT = registerBlock(
                        "cyan_left",
                        new ModProcessionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block CYAN_RIGHT = registerBlock(
                        "cyan_right",
                        new ModProcessionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_NETHER_BRICKS)));

        public static Block SMALL_BLUE_RUG = registerBlock(
                        "small_blue_rug",
                        new ModRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_WOOL)));

        public static Block SMALL_RED_RUG = registerBlock(
                        "small_red_rug",
                        new ModRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_WOOL)));

        public static Block SMALL_WHITE_RUG = registerBlock(
                        "small_white_rug",
                        new ModRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_WOOL)));

        public static Block SMALL_TAN_RUG = registerBlock(
                        "small_tan_rug",
                        new ModRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.RED_WOOL)));

        public static Block FLAT_BLUE_RUG = registerBlock(
                        "flat_blue_rug",
                        new ModFlatRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_CARPET).nonOpaque()));

        public static Block FLAT_RED_RUG = registerBlock(
                        "flat_red_rug",
                        new ModFlatRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_CARPET).nonOpaque()));

        public static Block FLAT_WHITE_RUG = registerBlock(
                        "flat_white_rug",
                        new ModFlatRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_CARPET).nonOpaque()));

        public static Block FLAT_TAN_RUG = registerBlock(
                        "flat_tan_rug",
                        new ModFlatRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_CARPET).nonOpaque()));

        public static Block HANGING_BLUE_RUG = registerBlock(
                        "hanging_blue_rug",
                        new ModHangingRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).noCollision().nonOpaque()));

        public static Block HANGING_RED_RUG = registerBlock(
                        "hanging_red_rug",
                        new ModHangingRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).noCollision().nonOpaque()));

        public static Block HANGING_WHITE_RUG = registerBlock(
                        "hanging_white_rug",
                        new ModHangingRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).noCollision().nonOpaque()));

        public static Block HANGING_TAN_RUG = registerBlock(
                        "hanging_tan_rug",
                        new ModHangingRugBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).noCollision().nonOpaque()));

        public static Block BLUE_WOVEN_CARPET = registerBlock(
                        "blue_woven_carpet",
                        new ModConnectedCarpetBlock(FabricBlockSettings.copyOf(Blocks.WHITE_CARPET)));

        public static Block RED_WOVEN_CARPET = registerBlock(
                        "red_woven_carpet",
                        new ModConnectedCarpetBlock(FabricBlockSettings.copyOf(Blocks.WHITE_CARPET)));

        public static Block WHITE_WOVEN_CARPET = registerBlock(
                        "white_woven_carpet",
                        new ModConnectedCarpetBlock(FabricBlockSettings.copyOf(Blocks.WHITE_CARPET)));

        public static Block TAN_WOVEN_CARPET = registerBlock(
                        "tan_woven_carpet",
                        new ModConnectedCarpetBlock(FabricBlockSettings.copyOf(Blocks.WHITE_CARPET)));

        public static Block DRYING_LINE_HOOK = registerBlock(
                        "drying_line_hook",
                        new DryingLineHookBlock(
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().nonOpaque()
                                                        .strength(0.5f)));

        public static Block WHEAT_SACK = registerBlock(
                        "wheat_sack",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).noCollision().solid()));

        public static Block BARLEY_SACK = registerBlock(
                        "barley_sack",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).noCollision().solid()));

        public static Block WIDE_VASE = registerBlock(
                        "wide_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block TALL_VASE = registerBlock(
                        "tall_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block ROUND_VASE = registerBlock(
                        "round_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block CLAY_TALL_VASE = registerBlock(
                        "clay_tall_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block CLAY_WIDE_VASE = registerBlock(
                        "clay_wide_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block CLAY_ROUND_VASE = registerBlock(
                        "clay_round_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block ROSETTE_BOTTLE_VASE = registerBlock(
                        "rosette_bottle_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block FADED_GLAZED_TALL_VASE = registerBlock(
                        "faded_glazed_tall_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block FADED_GLAZED_WIDE_VASE = registerBlock(
                        "faded_glazed_wide_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block FADED_GLAZED_ROUND_VASE = registerBlock(
                        "faded_glazed_round_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block SANDSTONE_TALL_VASE = registerBlock(
                        "sandstone_tall_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block SANDSTONE_WIDE_VASE = registerBlock(
                        "sandstone_wide_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block SANDSTONE_ROUND_VASE = registerBlock(
                        "sandstone_round_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block ROSETTE_TALL_VASE = registerBlock(
                        "rosette_tall_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block ROSETTE_WIDE_VASE = registerBlock(
                        "rosette_wide_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block ROSETTE_ROUND_VASE = registerBlock(
                        "rosette_round_vase",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block BARREL_PLANTER_SMALL = registerBlock(
                        "barrel_planter_small",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block BARREL_PLANTER = registerBlock(
                        "barrel_planter",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block PLANTABLE_BARREL_PLANTER = registerBlock(
                        "plantable_barrel_planter",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block LARGE_PLANTABLE_BARREL_PLANTER = registerBlock(
                        "large_plantable_barrel_planter",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block CYPRESS = registerBlock("cypress",
                        new Block(FabricBlockSettings.copyOf(Blocks.FERN)));

        public static Block CYPRESS_LARGE = registerBlock("cypress_large",
                        new Block(FabricBlockSettings.copyOf(Blocks.FERN)));

        public static Block CYPRESS_SMALL = registerBlock("cypress_small",
                        new Block(FabricBlockSettings.copyOf(Blocks.FERN)));

        public static Block CYPRESS_POT_SMALL = registerBlock("cypress_pot_small",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block CYPRESS_POT = registerBlock("cypress_pot",
                        new Block(FabricBlockSettings.copyOf(Blocks.TERRACOTTA).noCollision().solid()));

        public static Block MUD = registerBlock("mud",
                        new Block(
                                        FabricBlockSettings.copyOf(Blocks.SAND)));
        public static Block MUD_ONE = registerBlock("mud_one",
                        new Block(
                                        FabricBlockSettings.copyOf(Blocks.SAND)));
        public static Block MUD_TWO = registerBlock("mud_two",
                        new Block(
                                        FabricBlockSettings.copyOf(Blocks.SAND)));
        public static Block MUD_THREE = registerBlock("mud_three",
                        new Block(
                                        FabricBlockSettings.copyOf(Blocks.SAND)));

        public static Block SANDSTONE_DIAGONAL_SINGLE_ARCH = registerBlock(
                        "sandstone_diagonal_single_arch",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block SANDSTONE_DIAGONAL_SINGLE_ARCH_STEPPED = registerBlock(
                        "sandstone_diagonal_single_arch_stepped",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));

        public static Block SANDSTONE_DIAGONAL_RECTANGLE_WINDOW = registerBlock(
                        "sandstone_diagonal_rectangle_window",
                        new ModPassableStairBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_STAIRS).nonOpaque()));

        public static Block SANDSTONE_DIAGONAL_ROUND_WINDOW = registerBlock(
                        "sandstone_diagonal_single_window",
                        new ModDiagonalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));

        public static Block CRATE_1 = registerBlock(
                        "crate_1",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_1_ANGLED = registerBlock(
                        "crate_1_angled",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_1_OFFSET = registerBlock(
                        "crate_1_offset",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_1_SMALL = registerBlock(
                        "crate_1_small",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_1_SMALL_ANGLED = registerBlock(
                        "crate_1_small_angled",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_1_SMALL_OFFSET = registerBlock(
                        "crate_1_small_offset",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_1_SMALL_GROUP = registerBlock(
                        "crate_1_small_group",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_2 = registerBlock(
                        "crate_2",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_2_OFFSET = registerBlock(
                        "crate_2_offset",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_2_ANGLED = registerBlock(
                        "crate_2_angled",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_2_SMALL = registerBlock(
                        "crate_2_small",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_2_SMALL_ANGLED = registerBlock(
                        "crate_2_small_angled",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block CRATE_2_SMALL_OFFSET = registerBlock(
                        "crate_2_small_offset",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block SQUARE_BARREL = registerBlock(
                        "square_barrel",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block SQUARE_BARREL_ANGLED = registerBlock(
                        "square_barrel_angled",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));
        public static Block SQUARE_BARREL_OFFSET = registerBlock(
                        "square_barrel_offset",
                        new ModDirectionalBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).noCollision().solid()));

        public static Block BABYLON_WHEAT_CROP = registerBlock("babylon_wheat_crop",
                        new ModWheatBlock(
                                        FabricBlockSettings.copyOf(Blocks.WHEAT).noCollision().nonOpaque()));

        public static Block BAKED_BRICK_FLOOR_EASTWEST = registerBlock("baked_brick_floor_eastwest",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block BAKED_BRICK_FLOOR_EASTWEST_SLAB = registerBlock("baked_brick_floor_eastwest_slab",
                        new SlabBlock(
                                        FabricBlockSettings.copyOf(Blocks.POLISHED_DEEPSLATE_SLAB)));

        public static Block BAKED_BRICK_FLOOR_EASTWEST_STAIRS = registerBlock("baked_brick_floor_eastwest_stairs",
                        new StairsBlock(Blocks.POLISHED_DEEPSLATE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.POLISHED_DEEPSLATE_STAIRS)));

        public static Block BAKED_BRICKS_BOTTOM_DARK = registerBlock("baked_bricks_bottom_dark",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICKS_BOTTOM_FADE = registerBlock("baked_bricks_bottom_fade",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICKS_SHADOWED_MUD_TOP = registerBlock("baked_bricks_shadowed_mud_top",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICKS_SHADOWED_STONE_TOP = registerBlock("baked_bricks_shadowed_stone_top",
                        new PillarBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICKS_TOP_FADE_STONE_TOP = registerBlock("baked_bricks_top_fade_stone_top",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICKS_TOP_FADE_MUD_TOP = registerBlock("baked_bricks_top_fade_mud_top",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS_ANIMAL_RIGHT = registerBlock("glazed_bricks_animal_right",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS_ANIMAL_LEFT = registerBlock("glazed_bricks_animal_left",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS_BANDED = registerBlock("glazed_bricks_banded",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS = registerBlock("glazed_bricks",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block POLISHED_STONE = registerBlock("polished_stone",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS_FLOWER = registerBlock("glazed_bricks_flower",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS_FLOWER_VERTICAL = registerBlock("glazed_bricks_flower_vertical",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICKS_BANDED_VERTICAL = registerBlock("glazed_bricks_banded_vertical",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block CHISELED_STONE = registerBlock("chiseled_stone",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BRECCIA_BRIGHT = registerBlock("breccia_bright",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BRECCIA_DULL = registerBlock("breccia_dull",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block LIMESTONE_BRICKS = registerBlock("limestone_bricks",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block RED_PAINTED_LIME_GYPSUM_PLASTER = registerBlock("red_painted_lime_gypsum_plaster",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block RED_PAINTED_LIME_GYPSUM_PLASTER_WALL = registerBlock("red_painted_lime_gypsum_plaster_wall",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));

        public static Block RED_PAINTED_LIME_GYPSUM_PLASTER_STAIRS = registerBlock(
                        "red_painted_lime_gypsum_plaster_stairs",
                        new StairsBlock(
                                        Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block RED_PAINTED_LIME_GYPSUM_PLASTER_SLAB = registerBlock("red_painted_lime_gypsum_plaster_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));

        public static Block GRASS_ONE = registerBlock("grass_one",
                        new ModGrassBlock(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK)));
        public static Block GRASS_THREE = registerBlock("grass_three",
                        new ModGrassBlock(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK)));
        public static Block GRASS_FOUR = registerBlock("grass_four",
                        new ModGrassBlock(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK)));
        public static Block BAKED_BRICK_FLOOR_NORTHSOUTH = registerBlock("baked_brick_floor_northsouth",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICK_PILLAR_TOP = registerBlock("baked_brick_pillar_top",
                        new HopperBlock(FabricBlockSettings.copyOf(Blocks.HOPPER)));

        public static Block BAKED_BRICKS_MERLON_CORNER = registerBlock("baked_bricks_merlon_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));
        public static Block BAKED_BRICKS_MERLON = registerBlock("baked_bricks_merlon",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));
        public static Block GLAZED_BRICKS_MERLON_CORNER = registerBlock("glazed_bricks_merlon_corner",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));
        public static Block GLAZED_BRICKS_MERLON = registerBlock("glazed_bricks_merlon",
                        new ModDirectionalBlock(
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE).noCollision().solid().nonOpaque()));
        public static Block GLAZED_BRICKS_ANIMAL_WALL = registerBlock("glazed_bricks_animal_wall",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block GLAZED_BRICK_WALL = registerBlock("glazed_brick_wall",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block POLISHED_STONE_FENCE = registerBlock("polished_stone_fence",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block GLAZED_BRICKS_FLOWER_FENCE = registerBlock("glazed_bricks_flower_fence",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.OAK_FENCE)));
        public static Block BRECCIA_BRIGHT_WALL = registerBlock("breccia_bright_wall",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block GLAZED_BRICK_SLAB = registerBlock("glazed_brick_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block POLISHED_STONE_SLAB = registerBlock("polished_stone_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block BRECCIA_BRIGHT_SLAB = registerBlock("breccia_bright_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block LIMESTONE_BRICK_SLAB = registerBlock("limestone_brick_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block BAKED_BRICK_FLOOR_NORTHSOUTH_SLAB = registerBlock("baked_brick_floor_northsouth_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block BRECCIA_DULL_SLAB = registerBlock("breccia_dull_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE_SLAB)));
        public static Block TILED_GLAZED_BRICK_STAIRS = registerBlock("tiled_glazed_brick_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block GLAZED_BRICK_STAIRS = registerBlock("glazed_brick_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block POLISHED_STONE_STAIRS = registerBlock("polished_stone_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BRECCIA_BRIGHT_STAIRS = registerBlock("breccia_bright_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block MUD_STAIRS = registerBlock("mud_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block LIMESTONE_BRICK_STAIRS = registerBlock("limestone_brick_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BAKED_BRICK_FLOOR_NORTHSOUTH_STAIRS = registerBlock("baked_brick_floor_northsouth_stairs",
                        new StairsBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        public static Block BRECCIA_DULL_STAIRS = registerBlock("breccia_dull_stairs", new StairsBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE)));
        // Smooth ramps: the first climbs from the ground to slab height, the upper from slab height to a full block
        public static Block BRECCIA_DULL_SLOPE = registerBlock("breccia_dull_slope", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), false));
        public static Block BRECCIA_DULL_SLOPE_UPPER = registerBlock("breccia_dull_slope_upper", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), true));
        public static Block BRECCIA_BRIGHT_SLOPE = registerBlock("breccia_bright_slope", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), false));
        public static Block BRECCIA_BRIGHT_SLOPE_UPPER = registerBlock("breccia_bright_slope_upper", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), true));
        public static Block LIMESTONE_BRICKS_SLOPE = registerBlock("limestone_bricks_slope", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), false));
        public static Block LIMESTONE_BRICKS_SLOPE_UPPER = registerBlock("limestone_bricks_slope_upper", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), true));
        public static Block BAKED_BRICK_FLOOR_EASTWEST_SLOPE = registerBlock("baked_brick_floor_eastwest_slope", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), false));
        public static Block BAKED_BRICK_FLOOR_EASTWEST_SLOPE_UPPER = registerBlock("baked_brick_floor_eastwest_slope_upper", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), true));
        public static Block BAKED_BRICK_FLOOR_NORTHSOUTH_SLOPE = registerBlock("baked_brick_floor_northsouth_slope", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), false));
        public static Block BAKED_BRICK_FLOOR_NORTHSOUTH_SLOPE_UPPER = registerBlock("baked_brick_floor_northsouth_slope_upper", new SlopeBlock(
                        Blocks.SANDSTONE_STAIRS.getDefaultState(), FabricBlockSettings.copyOf(Blocks.SANDSTONE), true));

        public static Block GRASS_BLOCK = registerBlock(
                        "grass_block",
                        new ModGrassBlock(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK)));

        public static Block COARSE_DIRT = registerBlock("coarse_dirt",
                        new Block(FabricBlockSettings.copyOf(Blocks.COARSE_DIRT)));

        public static Block SAND = registerBlock(
                        "sand",
                        new SandBlock(14406560, FabricBlockSettings.copyOf(Blocks.SAND)));

        public static Block OAK_PLANKS = registerBlock("oak_planks",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));

        // Weathered timber for bridges and jetties
        public static Block DECK_PLANKS = registerBlock("deck_planks",
                        new DeckPlanksBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));
        public static Block DECK_PLANKS_SLAB = registerBlock("deck_planks_slab",
                        new DeckSlabBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));
        public static Block DECK_PLANKS_THIN = registerBlock("deck_planks_thin",
                        new ThinDeckBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS), false));
        public static Block DECK_PLANKS_SEAM = registerBlock("deck_planks_seam",
                        new DeckPlanksBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));
        public static Block DECK_PLANKS_SEAM_SLAB = registerBlock("deck_planks_seam_slab",
                        new DeckSlabBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));
        public static Block DECK_BEAM = registerBlock("deck_beam",
                        new DeckBeamBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).nonOpaque(), 6));
        public static Block DECK_BEAM_TALL = registerBlock("deck_beam_tall",
                        new DeckBeamBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).nonOpaque(), 10));
        public static Block GANGPLANK = registerBlock("gangplank",
                        new GangplankBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).nonOpaque()));
        public static Block JETTY_DECK = registerBlock("jetty_deck",
                        new ThinDeckBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS), true));
        public static Block JETTY_POLE = registerBlock("jetty_pole",
                        new JettyPoleBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).nonOpaque()));

        public static Block WOOD = registerBlock("wood",
                        new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));
        public static Block WOOD_SLAB = registerBlock("wood_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));
        public static Block WOOD_STAIRS = registerBlock("wood_stairs",
                        new StairsBlock(ModBlocks.WOOD.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.OAK_PLANKS)));

        public static Block BAKED_BRICK = registerBlock(
                        "baked_brick",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block BAKED_BRICK_WALL = registerBlock("baked_brick_wall",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block BAKED_BRICK_SLAB = registerBlock("baked_brick_slab",
                        new SlabBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block BAKED_BRICK_STAIRS = registerBlock("baked_brick_stairs",
                        new StairsBlock(Blocks.SANDSTONE_STAIRS.getDefaultState(),
                                        FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block FOLIAGE_LIGHT = registerBlock("foliage_light",
                        new LeavesBlock(FabricBlockSettings.copyOf(Blocks.OAK_LEAVES)));

        public static Block FOLIAGE_DARK = registerBlock("foliage_dark",
                        new LeavesBlock(FabricBlockSettings.copyOf(Blocks.OAK_LEAVES)));

        public static Block FOLIAGE_FLOWERS = registerBlock("foliage_flowers",
                        new LeavesBlock(FabricBlockSettings.copyOf(Blocks.OAK_LEAVES)));

        public static Block STONE_TRAPDOOR = registerBlock(
                        "stone_trapdoor",
                        new TrapdoorBlock(FabricBlockSettings.copyOf(Blocks.BAMBOO_TRAPDOOR),
                                        BlockSetType.STONE)

        );

        public static Block STONE_TRAPDOOR_TILED = registerBlock(
                        "stone_trapdoor_tiled",
                        new TrapdoorBlock(FabricBlockSettings.copyOf(Blocks.BAMBOO_TRAPDOOR),
                                        BlockSetType.STONE)

        );

        public static Block VERTICAL_GLAZED_FLOWERS_LEFT = registerBlock("vertical_glazed_flowers_left",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block VERTICAL_GLAZED_FLOWERS_RIGHT = registerBlock("vertical_glazed_flowers_right",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block HORIZONTAL_GLAZED_FLOWERS_ONE = registerBlock("horizontal_glazed_flowers_one",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block HORIZONTAL_GLAZED_FLOWERS_TWO = registerBlock("horizontal_glazed_flowers_two",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block GLAZED_PALM_TRUNK = registerBlock("glazed_palm_trunk",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block GLAZED_PALM_TOP = registerBlock("glazed_palm_top",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block ASPHALT_DECORATION_ONE = registerBlock("asphalt_decoration_one",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block ASPHALT_DECORATION_TWO = registerBlock("asphalt_decoration_two",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block ASPHALT_DECORATION_THREE = registerBlock("asphalt_decoration_three",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block ASPHALT_DECORATION_FOUR = registerBlock("asphalt_decoration_four",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));

        public static Block GLAZED_BRICKS_CONNECTED = registerBlock("glazed_bricks_connected",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block POLISHED_STONE_CONNECTED = registerBlock("polished_stone_connected",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block SANDSTONE_DARK_CONNECTED = registerBlock("sandstone_dark_connected",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));
        public static Block SANDSTONE_LIGHT_CONNECTED = registerBlock("sandstone_light_connected",
                        new Block(FabricBlockSettings.copyOf(Blocks.SANDSTONE_WALL)));

        public static Block GLAZED_LION_LARGE_RIGHT = registerBlock("glazed_lion_large_right",
                        new ModConnectedLionBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block GLAZED_LION_LARGE_LEFT = registerBlock("glazed_lion_large_left",
                        new ModConnectedLionBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block GLAZED_LION_LEFT = registerBlock("glazed_lion_left",
                        new ModConnectedLionBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block GLAZED_LION_RIGHT = registerBlock("glazed_lion_right",
                        new ModConnectedLionBlock(FabricBlockSettings.copyOf(Blocks.SANDSTONE)));

        public static Block LIMESTONE_BRICK_WALL = registerBlock("limestone_brick_wall",
                        new WallBlock(FabricBlockSettings.copyOf(Blocks.STONE_BRICKS)));

        public static Block BABYLON_SHORT_GRASS = registerBlock("babylon_short_grass",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.GRASS)));

        public static Block BABYLON_FERN = registerBlock("babylon_fern",
                        new FernBlock(FabricBlockSettings.copyOf(Blocks.FERN)));

        public static Block BABYLON_LARGE_FERN = registerBlock("babylon_large_fern",
                        new TallPlantBlock(FabricBlockSettings.copyOf(Blocks.LARGE_FERN)));

        // Copies of the vanilla flowers with the mod's own textures, so they look the same under any resource pack.
        public static Block BABYLON_DANDELION = registerBlock("babylon_dandelion",
                        new FlowerBlock(StatusEffects.SATURATION, 7, FabricBlockSettings.copyOf(Blocks.DANDELION)));
        public static Block BABYLON_POPPY = registerBlock("babylon_poppy",
                        new FlowerBlock(StatusEffects.NIGHT_VISION, 5, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_BLUE_ORCHID = registerBlock("babylon_blue_orchid",
                        new FlowerBlock(StatusEffects.SATURATION, 7, FabricBlockSettings.copyOf(Blocks.BLUE_ORCHID)));
        public static Block BABYLON_ALLIUM = registerBlock("babylon_allium",
                        new FlowerBlock(StatusEffects.FIRE_RESISTANCE, 4, FabricBlockSettings.copyOf(Blocks.ALLIUM)));
        public static Block BABYLON_AZURE_BLUET = registerBlock("babylon_azure_bluet",
                        new FlowerBlock(StatusEffects.BLINDNESS, 8, FabricBlockSettings.copyOf(Blocks.AZURE_BLUET)));
        public static Block BABYLON_RED_TULIP = registerBlock("babylon_red_tulip",
                        new FlowerBlock(StatusEffects.WEAKNESS, 9, FabricBlockSettings.copyOf(Blocks.RED_TULIP)));
        public static Block BABYLON_ORANGE_TULIP = registerBlock("babylon_orange_tulip",
                        new FlowerBlock(StatusEffects.WEAKNESS, 9, FabricBlockSettings.copyOf(Blocks.ORANGE_TULIP)));
        public static Block BABYLON_WHITE_TULIP = registerBlock("babylon_white_tulip",
                        new FlowerBlock(StatusEffects.WEAKNESS, 9, FabricBlockSettings.copyOf(Blocks.WHITE_TULIP)));
        public static Block BABYLON_PINK_TULIP = registerBlock("babylon_pink_tulip",
                        new FlowerBlock(StatusEffects.WEAKNESS, 9, FabricBlockSettings.copyOf(Blocks.PINK_TULIP)));
        public static Block BABYLON_OXEYE_DAISY = registerBlock("babylon_oxeye_daisy",
                        new FlowerBlock(StatusEffects.REGENERATION, 8, FabricBlockSettings.copyOf(Blocks.OXEYE_DAISY)));
        public static Block BABYLON_CORNFLOWER = registerBlock("babylon_cornflower",
                        new FlowerBlock(StatusEffects.JUMP_BOOST, 6, FabricBlockSettings.copyOf(Blocks.CORNFLOWER)));
        public static Block BABYLON_LILY_OF_THE_VALLEY = registerBlock("babylon_lily_of_the_valley",
                        new FlowerBlock(StatusEffects.POISON, 12, FabricBlockSettings.copyOf(Blocks.LILY_OF_THE_VALLEY)));
        public static Block BABYLON_WITHER_ROSE = registerBlock("babylon_wither_rose",
                        new WitherRoseBlock(StatusEffects.WITHER, FabricBlockSettings.copyOf(Blocks.WITHER_ROSE)));
        public static Block BABYLON_TORCHFLOWER = registerBlock("babylon_torchflower",
                        new FlowerBlock(StatusEffects.NIGHT_VISION, 5, FabricBlockSettings.copyOf(Blocks.TORCHFLOWER)));
        public static Block BABYLON_SUNFLOWER = registerBlock("babylon_sunflower",
                        new TallFlowerBlock(FabricBlockSettings.copyOf(Blocks.SUNFLOWER)));
        public static Block BABYLON_LILAC = registerBlock("babylon_lilac",
                        new TallFlowerBlock(FabricBlockSettings.copyOf(Blocks.LILAC)));
        public static Block BABYLON_ROSE_BUSH = registerBlock("babylon_rose_bush",
                        new TallFlowerBlock(FabricBlockSettings.copyOf(Blocks.ROSE_BUSH)));
        public static Block BABYLON_PEONY = registerBlock("babylon_peony",
                        new TallFlowerBlock(FabricBlockSettings.copyOf(Blocks.PEONY)));
        public static Block BABYLON_PITCHER_PLANT = registerBlock("babylon_pitcher_plant",
                        new TallPlantBlock(FabricBlockSettings.copyOf(Blocks.PITCHER_PLANT)));
        public static Block BABYLON_PINK_PETALS = registerBlock("babylon_pink_petals",
                        new FlowerbedBlock(FabricBlockSettings.copyOf(Blocks.PINK_PETALS)));

        // Garden plants of Mesopotamia. Decorative only; each has a few texture variants.
        public static Block BABYLON_IRIS = registerBlock("babylon_iris",
                        new FlowerBlock(StatusEffects.SATURATION, 7, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_CROCUS = registerBlock("babylon_crocus",
                        new FlowerBlock(StatusEffects.REGENERATION, 8, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_MADONNA_LILY = registerBlock("babylon_madonna_lily",
                        new FlowerBlock(StatusEffects.POISON, 12, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_NARCISSUS = registerBlock("babylon_narcissus",
                        new FlowerBlock(StatusEffects.WEAKNESS, 9, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_FLAX = registerBlock("babylon_flax",
                        new FlowerBlock(StatusEffects.JUMP_BOOST, 6, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_CALENDULA = registerBlock("babylon_calendula",
                        new FlowerBlock(StatusEffects.FIRE_RESISTANCE, 4, FabricBlockSettings.copyOf(Blocks.POPPY)));
        public static Block BABYLON_LOTUS = registerWaterPlant("babylon_lotus",
                        new ModLilyPadBlock(FabricBlockSettings.copyOf(Blocks.LILY_PAD)));
        public static Block BABYLON_BOXWOOD_BUSH = registerBlock("babylon_boxwood_bush",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_MYRTLE_BUSH = registerBlock("babylon_myrtle_bush",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_TAMARISK_BUSH = registerBlock("babylon_tamarisk_bush",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_FAN_PALM = registerBlock("babylon_fan_palm",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_SWORD_FERN = registerBlock("babylon_sword_fern",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_MAIDENHAIR_FERN = registerBlock("babylon_maidenhair_fern",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_DRACAENA = registerBlock("babylon_dracaena",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_RED_DRACAENA = registerBlock("babylon_red_dracaena",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_ALOE = registerBlock("babylon_aloe",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_TARO = registerBlock("babylon_taro",
                        new PlantBlock(FabricBlockSettings.copyOf(Blocks.FERN)));
        public static Block BABYLON_REEDS = registerBlock("babylon_reeds",
                        new TallPlantBlock(FabricBlockSettings.copyOf(Blocks.LARGE_FERN)));
        public static Block BABYLON_HOLLYHOCK = registerBlock("babylon_hollyhock",
                        new TallFlowerBlock(FabricBlockSettings.copyOf(Blocks.ROSE_BUSH)));
        public static Block BABYLON_OLEANDER = registerBlock("babylon_oleander",
                        new TallFlowerBlock(FabricBlockSettings.copyOf(Blocks.ROSE_BUSH)));
        public static Block BABYLON_BANANA_PLANT = registerBlock("babylon_banana_plant",
                        new TallPlantBlock(FabricBlockSettings.copyOf(Blocks.LARGE_FERN)));
        public static Block BABYLON_YOUNG_DATE_PALM = registerBlock("babylon_young_date_palm",
                        new TallPlantBlock(FabricBlockSettings.copyOf(Blocks.LARGE_FERN)));
        public static Block BABYLON_IVY = registerBlock("babylon_ivy",
                        new ModVineBlock(FabricBlockSettings.copyOf(Blocks.VINE), false));
        public static Block BABYLON_GRAPEVINE = registerBlock("babylon_grapevine",
                        new ModVineBlock(FabricBlockSettings.copyOf(Blocks.VINE), false));
        public static Block BABYLON_HANGING_VINES = registerBlock("babylon_hanging_vines",
                        new ModVineBlock(FabricBlockSettings.create().mapColor(MapColor.DARK_GREEN).noCollision().breakInstantly()
                                        .nonOpaque().burnable().sounds(BlockSoundGroup.VINE)
                                        .pistonBehavior(PistonBehavior.DESTROY), true));
        public static Block BABYLON_HANGING_JASMINE = registerBlock("babylon_hanging_jasmine",
                        new ModVineBlock(FabricBlockSettings.create().mapColor(MapColor.DARK_GREEN).noCollision().breakInstantly()
                                        .nonOpaque().burnable().sounds(BlockSoundGroup.VINE)
                                        .pistonBehavior(PistonBehavior.DESTROY), true));

        // Potted versions. Putting one of the flowers above into a vanilla flower pot gives these;
        // like the vanilla potted flowers they have no item of their own.
        public static Block BABYLON_POTTED_DANDELION = registerBlockWithoutItem("babylon_potted_dandelion",
                        new FlowerPotBlock(BABYLON_DANDELION, FabricBlockSettings.copyOf(Blocks.POTTED_DANDELION)));
        public static Block BABYLON_POTTED_POPPY = registerBlockWithoutItem("babylon_potted_poppy",
                        new FlowerPotBlock(BABYLON_POPPY, FabricBlockSettings.copyOf(Blocks.POTTED_POPPY)));
        public static Block BABYLON_POTTED_BLUE_ORCHID = registerBlockWithoutItem("babylon_potted_blue_orchid",
                        new FlowerPotBlock(BABYLON_BLUE_ORCHID, FabricBlockSettings.copyOf(Blocks.POTTED_BLUE_ORCHID)));
        public static Block BABYLON_POTTED_ALLIUM = registerBlockWithoutItem("babylon_potted_allium",
                        new FlowerPotBlock(BABYLON_ALLIUM, FabricBlockSettings.copyOf(Blocks.POTTED_ALLIUM)));
        public static Block BABYLON_POTTED_AZURE_BLUET = registerBlockWithoutItem("babylon_potted_azure_bluet",
                        new FlowerPotBlock(BABYLON_AZURE_BLUET, FabricBlockSettings.copyOf(Blocks.POTTED_AZURE_BLUET)));
        public static Block BABYLON_POTTED_RED_TULIP = registerBlockWithoutItem("babylon_potted_red_tulip",
                        new FlowerPotBlock(BABYLON_RED_TULIP, FabricBlockSettings.copyOf(Blocks.POTTED_RED_TULIP)));
        public static Block BABYLON_POTTED_ORANGE_TULIP = registerBlockWithoutItem("babylon_potted_orange_tulip",
                        new FlowerPotBlock(BABYLON_ORANGE_TULIP, FabricBlockSettings.copyOf(Blocks.POTTED_ORANGE_TULIP)));
        public static Block BABYLON_POTTED_WHITE_TULIP = registerBlockWithoutItem("babylon_potted_white_tulip",
                        new FlowerPotBlock(BABYLON_WHITE_TULIP, FabricBlockSettings.copyOf(Blocks.POTTED_WHITE_TULIP)));
        public static Block BABYLON_POTTED_PINK_TULIP = registerBlockWithoutItem("babylon_potted_pink_tulip",
                        new FlowerPotBlock(BABYLON_PINK_TULIP, FabricBlockSettings.copyOf(Blocks.POTTED_PINK_TULIP)));
        public static Block BABYLON_POTTED_OXEYE_DAISY = registerBlockWithoutItem("babylon_potted_oxeye_daisy",
                        new FlowerPotBlock(BABYLON_OXEYE_DAISY, FabricBlockSettings.copyOf(Blocks.POTTED_OXEYE_DAISY)));
        public static Block BABYLON_POTTED_CORNFLOWER = registerBlockWithoutItem("babylon_potted_cornflower",
                        new FlowerPotBlock(BABYLON_CORNFLOWER, FabricBlockSettings.copyOf(Blocks.POTTED_CORNFLOWER)));
        public static Block BABYLON_POTTED_LILY_OF_THE_VALLEY = registerBlockWithoutItem("babylon_potted_lily_of_the_valley",
                        new FlowerPotBlock(BABYLON_LILY_OF_THE_VALLEY, FabricBlockSettings.copyOf(Blocks.POTTED_LILY_OF_THE_VALLEY)));
        public static Block BABYLON_POTTED_WITHER_ROSE = registerBlockWithoutItem("babylon_potted_wither_rose",
                        new FlowerPotBlock(BABYLON_WITHER_ROSE, FabricBlockSettings.copyOf(Blocks.POTTED_WITHER_ROSE)));
        public static Block BABYLON_POTTED_TORCHFLOWER = registerBlockWithoutItem("babylon_potted_torchflower",
                        new FlowerPotBlock(BABYLON_TORCHFLOWER, FabricBlockSettings.copyOf(Blocks.POTTED_TORCHFLOWER)));

        public static Block BABYLON_HAY_BALE = registerBlock("babylon_hay_bale",
                        new PillarBlock(FabricBlockSettings.copyOf(Blocks.HAY_BLOCK)));

        public static Block BABYLON_BIRCH_FENCE = registerBlock("babylon_birch_fence",
                        new TrunkPoleBlock(FabricBlockSettings.copyOf(Blocks.BIRCH_FENCE)));

        private static Block registerBlock(String name, Block block) {
                registerBlockItem(name, block);
                return Registry.register(Registries.BLOCK, new Identifier(BabylonMod.MOD_ID, name), block);
        }

        private static Block registerBlockWithoutItem(String name, Block block) {
                return Registry.register(Registries.BLOCK, new Identifier(BabylonMod.MOD_ID, name), block);
        }

        /** For plants that float: the item places the block on top of water, like a lily pad. */
        private static Block registerWaterPlant(String name, Block block) {
                Registry.register(Registries.ITEM, new Identifier(BabylonMod.MOD_ID, name),
                                new PlaceableOnWaterItem(block, new FabricItemSettings()));
                return Registry.register(Registries.BLOCK, new Identifier(BabylonMod.MOD_ID, name), block);
        }

        private static Item registerBlockItem(String name, Block block) {
                return Registry.register(Registries.ITEM, new Identifier(BabylonMod.MOD_ID, name),
                                new BlockItem(block, new FabricItemSettings()));
        }

        public static void registerModBlocks() {
                BabylonMod.LOGGER.info("Registering ModBlocks for " + BabylonMod.MOD_ID);
        }
}
