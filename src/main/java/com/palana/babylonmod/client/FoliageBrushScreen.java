package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.build.FoliageSettings;
import com.palana.babylonmod.build.HouseNetworking;
import com.palana.babylonmod.item.FoliageBrushItem;
import com.palana.babylonmod.item.HouseWandItem;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * The foliage tool's settings, and the client side of the tool itself: while the use button is
 * held it tells the server where the brush is every tick. Opened by using the tool on the air
 * (see HouseSettingsScreen, which listens for that). The values are kept in a file in the
 * config folder and sent to the server whenever they change or a world is joined.
 */
public class FoliageBrushScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("babylonmod_foliage_tool.properties");
    private static final String[] TYPE = { "Single bushes", "Two side by side", "Two corner to corner", "Six block bushes" };

    private static final String[] PLANT = { "Ferns", "Dandelions and oxeye daisies", "Other flowers" };

    private static FoliageSettings current = FoliageSettings.DEFAULT;
    private static boolean useHeld;

    private final int[] v = current.values().clone();

    public FoliageBrushScreen() {
        super(Text.literal("Foliage Tool Settings"));
    }

    /** Called once from the client initializer. */
    public static void register() {
        load();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> send());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean held = client.player != null && client.currentScreen == null && client.player.isCreative()
                    && client.player.getMainHandStack().getItem() instanceof FoliageBrushItem && client.options.useKey.isPressed();
            if (held && ClientPlayNetworking.canSend(HouseNetworking.FOLIAGE_PAINT)) {
                BlockPos aim = HouseWandItem.aim(client.player);
                if (aim != null) {
                    PacketByteBuf buf = PacketByteBufs.create();
                    buf.writeBlockPos(aim);
                    buf.writeBoolean(!useHeld);
                    ClientPlayNetworking.send(HouseNetworking.FOLIAGE_PAINT, buf);
                    useHeld = true;
                    return;
                }
            }
            if (!held) {
                useHeld = false;
            }
        });
    }

    /**
     * The ` key + mouse wheel with the tool in hand: the reach of the brush, for bushes and for
     * plants and flowers. Hedges have no size. True if the wheel was used up here.
     */
    public static boolean scrollSize(double amount) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null || client.player == null || !client.player.isCreative()
                || !(client.player.getMainHandStack().getItem() instanceof FoliageBrushItem) || !TerrainBrushScreen.sizeKeyHeld()) {
            return false;
        }
        if (current.hedges()) {
            client.player.sendMessage(Text.literal("Hedges have no brush size"), true);
            return true;
        }
        int index = current.grass() ? FoliageSettings.GRASS_SIZE : current.plants() ? FoliageSettings.PLANT_SIZE : FoliageSettings.SIZE;
        int[] values = current.values().clone();
        values[index] += amount > 0 ? 1 : -1;
        current = new FoliageSettings(values);
        save();
        send();
        client.player.sendMessage(TerrainBrushScreen.sizeBar("Brush reach", current.get(index), " blocks",
                FoliageSettings.MIN[index], FoliageSettings.MAX[index]), true);
        return true;
    }

    private boolean plants() {
        return v[FoliageSettings.MODE] == FoliageSettings.PLANTS;
    }

    private boolean grass() {
        return v[FoliageSettings.MODE] == FoliageSettings.GRASS;
    }

    private boolean hedges() {
        return v[FoliageSettings.MODE] == FoliageSettings.HEDGES;
    }

    @Override
    protected void init() {
        int left = width / 2 - 120;
        int y = height / 2 - 100;
        addDrawableChild(ButtonWidget.builder(Text.literal("Mode: " + (grass() ? "add grass" : plants() ? "plants and flowers" : hedges() ? "hedges" : "bushes")), button -> {
            v[FoliageSettings.MODE] = (v[FoliageSettings.MODE] + 1) % 4;
            clearAndInit();
        }).dimensions(left, y, 240, 20).build());
        y += 24;
        if (grass()) {
            y = slider(left, y, "Brush size", " blocks", FoliageSettings.GRASS_SIZE);
        } else if (plants()) {
            y = slider(left, y, "Brush size", " blocks", FoliageSettings.PLANT_SIZE);
            y = slider(left, y, "Plants", "", FoliageSettings.PLANT_DENSITY);
            for (int kind = 0; kind < FoliageSettings.PLANT_KINDS; kind++) {
                y = slider(left, y, PLANT[kind], "", FoliageSettings.PLANT_KIND + kind);
            }
        } else if (hedges()) {
            y = toggle(left, y, FoliageSettings.HEDGE_DARK, "Foliage: ", "light", "dark");
            y = toggle(left, y, FoliageSettings.HEDGE_STRAIGHT, "Straight lines: ", "off", "on");
        } else {
            y = slider(left, y, "Brush size", " blocks", FoliageSettings.SIZE);
            y = slider(left, y, "Bushes", "", FoliageSettings.DENSITY);
            addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Light foliage", "%", 0, 10, 10, v[FoliageSettings.LIGHT],
                    value -> v[FoliageSettings.LIGHT] = value));
            y += 24;
            for (int type = 0; type < FoliageSettings.TYPES; type++) {
                y = slider(left, y, TYPE[type], "", FoliageSettings.TYPE + type);
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close()).dimensions(width / 2 - 60, y + 6, 120, 20).build());
    }

    private int slider(int left, int y, String label, String unit, int index) {
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, label, unit, FoliageSettings.MIN[index], FoliageSettings.MAX[index],
                v[index], value -> v[index] = value));
        return y + 24;
    }

    private int toggle(int left, int y, int index, String label, String off, String on) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label + (v[index] != 0 ? on : off)), button -> {
            v[index] = 1 - v[index];
            button.setMessage(Text.literal(label + (v[index] != 0 ? on : off)));
        }).dimensions(left, y, 240, 20).build());
        return y + 24;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 116, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        current = new FoliageSettings(v);
        save();
        send();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static void send() {
        if (ClientPlayNetworking.canSend(HouseNetworking.FOLIAGE_SETTINGS)) {
            PacketByteBuf buf = PacketByteBufs.create();
            current.write(buf);
            ClientPlayNetworking.send(HouseNetworking.FOLIAGE_SETTINGS, buf);
        }
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            properties.load(in);
            int[] values = FoliageSettings.DEFAULT.values().clone();
            for (int i = 0; i < values.length; i++) {
                values[i] = Integer.parseInt(properties.getProperty("v" + i, "" + values[i]));
            }
            current = new FoliageSettings(values);
        } catch (IOException | NumberFormatException e) {
            BabylonMod.LOGGER.warn("Could not read foliage tool settings, using the defaults", e);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        for (int i = 0; i < current.values().length; i++) {
            properties.setProperty("v" + i, "" + current.get(i));
        }
        try (OutputStream out = Files.newOutputStream(FILE)) {
            properties.store(out, "Babylon Mod foliage tool settings");
        } catch (IOException e) {
            BabylonMod.LOGGER.warn("Could not save foliage tool settings", e);
        }
    }
}
