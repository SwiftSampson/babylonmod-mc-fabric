package com.palana.babylonmod.build;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.item.DecorWandItem;
import com.palana.babylonmod.item.DockWandItem;
import com.palana.babylonmod.item.FarmWandItem;
import com.palana.babylonmod.item.FoliageBrushItem;
import com.palana.babylonmod.item.HouseWandItem;
import com.palana.babylonmod.item.PlotBrushItem;
import com.palana.babylonmod.item.TerrainBrushItem;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Server side of the house wand: receives the settings a player picked on the settings screen. */
public final class HouseNetworking {
    public static final Identifier SETTINGS = new Identifier(BabylonMod.MOD_ID, "house_settings");

    /** Sent when the player presses Ctrl+Z with a wand in hand. */
    public static final Identifier UNDO = new Identifier(BabylonMod.MOD_ID, "house_undo");

    /** Client to server: the plot brush is held down over this block. */
    public static final Identifier PAINT = new Identifier(BabylonMod.MOD_ID, "house_paint");

    /** Server to client: a change to what the player has painted, for the overlay. */
    public static final Identifier PAINT_SYNC = new Identifier(BabylonMod.MOD_ID, "house_paint_sync");

    /** Client to server: what the player picked on the farm wand's settings screen. */
    public static final Identifier FARM_SETTINGS = new Identifier(BabylonMod.MOD_ID, "farm_settings");

    /** Client to server: what the player picked on the decor wand's settings screen. */
    public static final Identifier DECOR_SETTINGS = new Identifier(BabylonMod.MOD_ID, "decor_settings");

    /** Client to server: what the player picked on the terrain brush's settings screen. */
    public static final Identifier TERRAIN_SETTINGS = new Identifier(BabylonMod.MOD_ID, "terrain_settings");

    /** Client to server: the terrain brush is held down over this block. */
    public static final Identifier TERRAIN_PAINT = new Identifier(BabylonMod.MOD_ID, "terrain_paint");

    /** Client to server: what the player picked on the dock wand's settings screen. */
    public static final Identifier DOCK_SETTINGS = new Identifier(BabylonMod.MOD_ID, "dock_settings");

    /** Client to server: the terrain brush was clicked on this block with Ctrl held, for a door. */
    public static final Identifier TERRAIN_DOOR = new Identifier(BabylonMod.MOD_ID, "terrain_door");

    /** Client to server: what the player picked on the foliage tool's settings screen. */
    public static final Identifier FOLIAGE_SETTINGS = new Identifier(BabylonMod.MOD_ID, "foliage_settings");

    /** Client to server: the foliage tool is held down over this block. */
    public static final Identifier FOLIAGE_PAINT = new Identifier(BabylonMod.MOD_ID, "foliage_paint");

    private HouseNetworking() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SETTINGS, (server, player, handler, buf, responseSender) -> {
            HouseSettings settings = HouseSettings.read(buf);
            server.execute(() -> HouseSettings.set(player.getUuid(), settings));
        });

        ServerPlayNetworking.registerGlobalReceiver(FARM_SETTINGS, (server, player, handler, buf, responseSender) -> {
            FarmSettings settings = FarmSettings.read(buf);
            server.execute(() -> FarmSettings.set(player.getUuid(), settings));
        });

        ServerPlayNetworking.registerGlobalReceiver(DECOR_SETTINGS, (server, player, handler, buf, responseSender) -> {
            DecorSettings settings = DecorSettings.read(buf);
            server.execute(() -> DecorSettings.set(player.getUuid(), settings));
        });

        ServerPlayNetworking.registerGlobalReceiver(TERRAIN_SETTINGS, (server, player, handler, buf, responseSender) -> {
            GradientSettings settings = GradientSettings.read(buf);
            server.execute(() -> GradientSettings.set(player.getUuid(), settings));
        });

        ServerPlayNetworking.registerGlobalReceiver(DOCK_SETTINGS, (server, player, handler, buf, responseSender) -> {
            DockSettings settings = DockSettings.read(buf);
            server.execute(() -> DockSettings.set(player.getUuid(), settings));
        });

        ServerPlayNetworking.registerGlobalReceiver(FOLIAGE_SETTINGS, (server, player, handler, buf, responseSender) -> {
            FoliageSettings settings = FoliageSettings.read(buf);
            server.execute(() -> FoliageSettings.set(player.getUuid(), settings));
        });

        // The foliage tool, once a tick while the player holds the use button.
        ServerPlayNetworking.registerGlobalReceiver(FOLIAGE_PAINT, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            boolean first = buf.readBoolean();
            server.execute(() -> {
                double reach = HouseWandItem.RANGE + 8;
                if (player.isCreative() && player.getMainHandStack().getItem() instanceof FoliageBrushItem
                        && pos.getSquaredDistance(player.getPos()) <= reach * reach) {
                    FoliagePainter.paint(player, player.getServerWorld(), pos, first);
                }
            });
        });

        // The terrain brush, once a tick while the player holds the use button.
        ServerPlayNetworking.registerGlobalReceiver(TERRAIN_PAINT, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            boolean first = buf.readBoolean();
            server.execute(() -> {
                double reach = HouseWandItem.RANGE + 8;
                if (player.isCreative() && player.getMainHandStack().getItem() instanceof TerrainBrushItem
                        && pos.getSquaredDistance(player.getPos()) <= reach * reach) {
                    GradientPainter.paint(player, player.getServerWorld(), pos, first);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(TERRAIN_DOOR, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int type = Math.floorMod(buf.readVarInt(), BrushDoor.TYPES);
            server.execute(() -> {
                double reach = HouseWandItem.RANGE + 8;
                if (player.isCreative() && player.getMainHandStack().getItem() instanceof TerrainBrushItem
                        && pos.getSquaredDistance(player.getPos()) <= reach * reach) {
                    GradientPainter.door(player, player.getServerWorld(), pos, type);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(UNDO, (server, player, handler, buf, responseSender) -> server.execute(() -> {
            // Holding the farm wand it is the last field that goes, holding the decor wand the last
            // decorations, otherwise the last house.
            if (player.isCreative() && player.getMainHandStack().getItem() instanceof TerrainBrushItem) {
                GradientPainter.undoLast(player);
                return;
            }
            if (player.isCreative() && player.getMainHandStack().getItem() instanceof PlotBrushItem) {
                HousePaint.clear(player); // the brush builds nothing, so there is no house of its own to take back
                return;
            }
            if (player.isCreative() && player.getMainHandStack().getItem() instanceof FoliageBrushItem) {
                FoliagePainter.undoLast(player);
                return;
            }
            if (player.isCreative() && player.getMainHandStack().getItem() instanceof DockWandItem) {
                DockBuilder.undoLast(player);
                return;
            }
            if (player.isCreative() && player.getMainHandStack().getItem() instanceof DecorWandItem) {
                DecorBuilder.undoLast(player);
                return;
            }
            if (player.isCreative() && player.getMainHandStack().getItem() instanceof FarmWandItem) {
                FarmBuilder.undoLast(player);
            } else if (player.isCreative()) {
                HouseBuilder.undoLast(player);
            }
        }));

        // The plot brush, once a tick while the player holds the use button.
        ServerPlayNetworking.registerGlobalReceiver(PAINT, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            boolean erase = buf.readBoolean();
            server.execute(() -> {
                double reach = HouseWandItem.RANGE + 8;
                if (player.isCreative() && player.getMainHandStack().getItem() instanceof PlotBrushItem
                        && pos.getSquaredDistance(player.getPos()) <= reach * reach) {
                    HousePaint.paint(player, player.getServerWorld(), pos, erase);
                }
            });
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> HousePaint.resend(handler.player)));

        // Remembered houses and paint hold block positions of the world that was open.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            HouseBuilder.forgetAll();
            FarmBuilder.forgetAll();
            DecorBuilder.forgetAll();
            DockBuilder.forgetAll();
            GradientPainter.forgetAll();
            FoliagePainter.forgetAll();
            HousePaint.forgetAll();
        });
    }
}
