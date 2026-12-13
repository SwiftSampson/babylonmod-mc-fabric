package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.build.GradientSettings;
import com.palana.babylonmod.build.HouseNetworking;
import com.palana.babylonmod.item.HouseWandItem;
import com.palana.babylonmod.item.TerrainBrushItem;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * The terrain brush's settings, and the client side of the brush itself: while the use button
 * is held it tells the server where the brush is every tick. Opened by using the brush on the
 * air (see HouseSettingsScreen, which listens for that). The values are kept in a file in the
 * config folder and sent to the server whenever they change or a world is joined.
 *
 * The screen has one page for each mode, and for each a second page: the grid of which blocks
 * each band of the gradient leaves alone.
 */
public class TerrainBrushScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("babylonmod_terrain_brush.properties");
    private static final String[] BAND = { "sand", "grass_four", "grass_three", "grass_two", "grass_one" };
    private static final int CELL_WIDTH = 44, CELL_HEIGHT = 20, LABEL_WIDTH = 78;

    private static GradientSettings current = GradientSettings.DEFAULT;
    private static boolean useHeld;

    private final int[] v;
    private boolean protectPage;

    public TerrainBrushScreen() {
        super(Text.literal("Terrain Brush Settings"));
        v = current.values().clone();
    }

    /** Called once from the client initializer. */
    public static void register() {
        load();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> send());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean held = client.player != null && client.currentScreen == null && client.player.isCreative()
                    && client.player.getMainHandStack().getItem() instanceof TerrainBrushItem && client.options.useKey.isPressed();
            if (held && ClientPlayNetworking.canSend(HouseNetworking.TERRAIN_PAINT)) {
                BlockPos aim = HouseWandItem.aim(client.player);
                if (aim != null) {
                    PacketByteBuf buf = PacketByteBufs.create();
                    buf.writeBlockPos(aim);
                    buf.writeBoolean(!useHeld);
                    ClientPlayNetworking.send(HouseNetworking.TERRAIN_PAINT, buf);
                    useHeld = true;
                    return;
                }
            }
            if (!held) {
                useHeld = false;
            }
        });
    }

    private boolean river() {
        return v[GradientSettings.MODE] == GradientSettings.RIVER;
    }

    @Override
    protected void init() {
        if (protectPage) {
            initProtect();
            return;
        }
        int left = width / 2 - 120;
        int y = height / 2 - 118;
        addDrawableChild(ButtonWidget.builder(Text.literal("Mode: " + (river() ? "river bank" : "road")), button -> {
            v[GradientSettings.MODE] = river() ? GradientSettings.ROAD : GradientSettings.RIVER;
            clearAndInit();
        }).dimensions(left, y, 240, 20).build());
        y += 22;
        if (river()) {
            y = slider(left, y, "Brush reach to each side", " blocks", 1, GradientSettings.MAX_BRUSH, GradientSettings.RIVER_BRUSH);
            for (int band = GradientSettings.BANDS - 1; band >= 1; band--) {
                y = slider(left, y, "Width of " + BAND[band], " blocks", 0, GradientSettings.MAX_WIDTH, GradientSettings.RIVER_WIDTH + band - 1);
            }
            y = slider(left, y, "Edge roughness", "", 0, GradientSettings.MAX_ROUGH, GradientSettings.RIVER_ROUGH);
            y = slider(left, y, "Look for the shore within", " blocks", GradientSettings.MIN_REACH, GradientSettings.MAX_REACH,
                    GradientSettings.RIVER_REACH);
        } else {
            addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Overall width", "%", 1,
                    GradientSettings.MAX_SCALE / GradientSettings.SCALE_STEP, GradientSettings.SCALE_STEP, v[GradientSettings.ROAD_SCALE],
                    value -> v[GradientSettings.ROAD_SCALE] = value));
            y += 22;
            y = slider(left, y, "Sand reach from the middle", " blocks", 0, GradientSettings.MAX_WIDTH, GradientSettings.ROAD_WIDTH);
            for (int band = 1; band < GradientSettings.BANDS; band++) {
                y = slider(left, y, "Width of " + BAND[band], " blocks", 0, GradientSettings.MAX_WIDTH, GradientSettings.ROAD_WIDTH + band);
            }
            y = slider(left, y, "Edge roughness", "", 0, GradientSettings.MAX_ROUGH, GradientSettings.ROAD_ROUGH);
        }
        int sandier = river() ? GradientSettings.RIVER_SANDIER : GradientSettings.ROAD_SANDIER;
        addDrawableChild(ButtonWidget.builder(sandierLabel(sandier), button -> {
            v[sandier] = 1 - v[sandier];
            button.setMessage(sandierLabel(sandier));
        }).dimensions(left, y, 240, 20).build());
        y += 22;
        addDrawableChild(ButtonWidget.builder(Text.literal("Blocks each band leaves alone..."), button -> {
            protectPage = true;
            clearAndInit();
        }).dimensions(left, y, 240, 20).build());
        y += 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close()).dimensions(width / 2 - 60, y, 120, 20).build());
    }

    private int slider(int left, int y, String label, String unit, int min, int max, int index) {
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, label, unit, min, max, v[index], value -> v[index] = value));
        return y + 22;
    }

    private Text sandierLabel(int index) {
        return Text.literal("Only ever make ground sandier: " + (v[index] != 0 ? "on" : "off"));
    }

    private int gridLeft() {
        return width / 2 - (LABEL_WIDTH + CELL_WIDTH * GradientSettings.BANDS) / 2 + LABEL_WIDTH;
    }

    private int gridTop() {
        return height / 2 - 60;
    }

    /** A grid: one row for each band the brush paints, one column for each block it might find there. */
    private void initProtect() {
        int protect = river() ? GradientSettings.RIVER_PROTECT : GradientSettings.ROAD_PROTECT;
        boolean sandier = v[river() ? GradientSettings.RIVER_SANDIER : GradientSettings.ROAD_SANDIER] != 0;
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            for (int existing = 0; existing < GradientSettings.BANDS; existing++) {
                int bit = GradientSettings.protectBit(band, existing);
                // The same block is never painted, and with "only sandier" on nor is anything sandier than the band.
                boolean always = existing == band || sandier && existing < band;
                ButtonWidget cell = ButtonWidget.builder(cellLabel(always, (v[protect] & bit) != 0), button -> {
                    v[protect] ^= bit;
                    button.setMessage(cellLabel(false, (v[protect] & bit) != 0));
                }).dimensions(gridLeft() + existing * CELL_WIDTH, gridTop() + band * (CELL_HEIGHT + 2), CELL_WIDTH - 2, CELL_HEIGHT).build();
                cell.active = !always;
                addDrawableChild(cell);
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), button -> {
            protectPage = false;
            clearAndInit();
        }).dimensions(width / 2 - 60, gridTop() + GradientSettings.BANDS * (CELL_HEIGHT + 2) + 10, 120, 20).build());
    }

    private static Text cellLabel(boolean always, boolean kept) {
        return Text.literal(always ? "-" : kept ? "keep" : "paint");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        if (!protectPage) {
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 132, 0xFFFFFF);
        } else {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal((river() ? "River bank" : "Road") + ": what each band does to the ground it finds"),
                    width / 2, gridTop() - 44, 0xFFFFFF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Ground that is already:"),
                    gridLeft() + CELL_WIDTH * GradientSettings.BANDS / 2, gridTop() - 28, 0xA0A0A0);
            for (int i = 0; i < GradientSettings.BANDS; i++) {
                String name = BAND[i].replace("grass_", "");
                context.drawCenteredTextWithShadow(textRenderer, Text.literal(name),
                        gridLeft() + i * CELL_WIDTH + CELL_WIDTH / 2 - 1, gridTop() - 12, 0xFFFFFF);
                context.drawTextWithShadow(textRenderer, Text.literal(name + " band"),
                        gridLeft() - LABEL_WIDTH, gridTop() + i * (CELL_HEIGHT + 2) + 6, 0xFFFFFF);
            }
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        current = new GradientSettings(v);
        save();
        send();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static void send() {
        if (ClientPlayNetworking.canSend(HouseNetworking.TERRAIN_SETTINGS)) {
            PacketByteBuf buf = PacketByteBufs.create();
            current.write(buf);
            ClientPlayNetworking.send(HouseNetworking.TERRAIN_SETTINGS, buf);
        }
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            properties.load(in);
            int[] values = GradientSettings.DEFAULT.values().clone();
            for (int i = 0; i < values.length; i++) {
                values[i] = Integer.parseInt(properties.getProperty("v" + i, "" + values[i]));
            }
            current = new GradientSettings(values);
        } catch (IOException | NumberFormatException e) {
            BabylonMod.LOGGER.warn("Could not read terrain brush settings, using the defaults", e);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        for (int i = 0; i < current.values().length; i++) {
            properties.setProperty("v" + i, "" + current.get(i));
        }
        try (OutputStream out = Files.newOutputStream(FILE)) {
            properties.store(out, "Babylon Mod terrain brush settings");
        } catch (IOException e) {
            BabylonMod.LOGGER.warn("Could not save terrain brush settings", e);
        }
    }
}
