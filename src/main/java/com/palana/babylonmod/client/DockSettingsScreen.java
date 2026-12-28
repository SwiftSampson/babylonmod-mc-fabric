package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.build.DockSettings;
import com.palana.babylonmod.build.HouseNetworking;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

/**
 * The dock wand's settings. Opened by using the dock wand on the air (see HouseSettingsScreen,
 * which listens for that). The values are kept in a file in the config folder and sent to the
 * server whenever they change or a world is joined.
 */
public class DockSettingsScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("babylonmod_dock_wand.properties");
    /** In the order of the indexes in {@link DockSettings}. */
    private static final String[] KEYS = { "bothSides", "quayDepth", "maxDecks", "minLength", "maxLength",
            "maxDepth", "poles" };
    private static final String[] LABELS = { "Docks on both sides", "Quay depth", "Most decks each side",
            "Shortest deck", "Longest deck", "Deepest deck", "Poles" };
    private static final String[] UNITS = { "%", " blocks", "", " blocks", " blocks", " blocks", "%" };
    private static DockSettings current = DockSettings.DEFAULT;

    private final int[] values = current.values().clone();

    public DockSettingsScreen() {
        super(Text.literal("Dock Wand Settings"));
    }

    /** Called once from the client initializer. */
    public static void register() {
        load();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> send());
    }

    @Override
    protected void init() {
        int left = width / 2 - 120;
        int top = height / 2 - 96;
        for (int i = 0; i < values.length; i++) {
            int index = i;
            addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + i * 24, LABELS[i], UNITS[i],
                    DockSettings.MIN[i], DockSettings.MAX[i], values[i], v -> values[index] = v));
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(width / 2 - 60, top + values.length * 24 + 8, 120, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 112, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        current = new DockSettings(values);
        save();
        send();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static void send() {
        if (ClientPlayNetworking.canSend(HouseNetworking.DOCK_SETTINGS)) {
            PacketByteBuf buf = PacketByteBufs.create();
            current.write(buf);
            ClientPlayNetworking.send(HouseNetworking.DOCK_SETTINGS, buf);
        }
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            properties.load(in);
            int[] values = DockSettings.DEFAULT.values().clone();
            for (int i = 0; i < KEYS.length; i++) {
                values[i] = Integer.parseInt(properties.getProperty(KEYS[i], "" + values[i]));
            }
            current = new DockSettings(values);
        } catch (IOException | NumberFormatException e) {
            BabylonMod.LOGGER.warn("Could not read dock wand settings, using the defaults", e);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        int[] values = current.values();
        for (int i = 0; i < KEYS.length; i++) {
            properties.setProperty(KEYS[i], "" + values[i]);
        }
        try (OutputStream out = Files.newOutputStream(FILE)) {
            properties.store(out, "Babylon Mod dock wand settings");
        } catch (IOException e) {
            BabylonMod.LOGGER.warn("Could not save dock wand settings", e);
        }
    }
}
