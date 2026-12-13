package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.build.FarmSettings;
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
 * The farm wand's settings. Opened by using the farm wand on the air (see HouseSettingsScreen,
 * which listens for that). The values are kept in a file in the config folder and sent to the
 * server whenever they change or a world is joined.
 */
public class FarmSettingsScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("babylonmod_farm_wand.properties");
    private static FarmSettings current = FarmSettings.DEFAULT;

    private int angle, lineWidth, gap, minAge, maxAge, coverage, grassOneChance, grassThreeChance;
    private boolean crops;

    public FarmSettingsScreen() {
        super(Text.literal("Farm Wand Settings"));
        angle = current.angle();
        lineWidth = current.lineWidth();
        gap = current.gap();
        crops = current.crops();
        minAge = current.minAge();
        maxAge = current.maxAge();
        coverage = current.coverage();
        grassOneChance = current.grassOneChance();
        grassThreeChance = current.grassThreeChance();
    }

    /** Called once from the client initializer. */
    public static void register() {
        load();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> send());
    }

    @Override
    protected void init() {
        int left = width / 2 - 120;
        int top = height / 2 - 112;
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top, "Line angle", " degrees",
                0, FarmSettings.MAX_ANGLE / FarmSettings.ANGLE_STEP, FarmSettings.ANGLE_STEP, angle, v -> angle = v));
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 24, "Dirt line width", " blocks",
                1, FarmSettings.MAX_WIDTH, lineWidth, v -> lineWidth = v));
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 48, "Grass between lines", " blocks",
                1, FarmSettings.MAX_WIDTH, gap, v -> gap = v));
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 72, "Grass that is grass_one with short grass", "%",
                0, 100, grassOneChance, v -> grassOneChance = v));
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 96, "Grass that is grass_three", "%",
                0, 100, grassThreeChance, v -> grassThreeChance = v));
        addDrawableChild(ButtonWidget.builder(cropsLabel(), button -> {
            crops = !crops;
            button.setMessage(cropsLabel());
        }).dimensions(left, top + 120, 240, 20).build());
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 144, "Youngest wheat age", "",
                0, FarmSettings.MAX_AGE, minAge, v -> minAge = v));
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 168, "Oldest wheat age", "",
                0, FarmSettings.MAX_AGE, maxAge, v -> maxAge = v));
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, top + 192, "Dirt with wheat on it", "%",
                0, 100, coverage, v -> coverage = v));
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(width / 2 - 60, top + 220, 120, 20).build());
    }

    private Text cropsLabel() {
        return Text.literal("Wheat on the dirt: " + (crops ? "on" : "off"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 128, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        // If the two ages were set the wrong way round, swap them.
        current = new FarmSettings(angle, lineWidth, gap, crops, Math.min(minAge, maxAge), Math.max(minAge, maxAge), coverage,
                grassOneChance, grassThreeChance);
        save();
        send();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static void send() {
        if (ClientPlayNetworking.canSend(HouseNetworking.FARM_SETTINGS)) {
            PacketByteBuf buf = PacketByteBufs.create();
            current.write(buf);
            ClientPlayNetworking.send(HouseNetworking.FARM_SETTINGS, buf);
        }
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            properties.load(in);
            FarmSettings d = FarmSettings.DEFAULT;
            current = new FarmSettings(
                    Integer.parseInt(properties.getProperty("angle", "" + d.angle())),
                    Integer.parseInt(properties.getProperty("lineWidth", "" + d.lineWidth())),
                    Integer.parseInt(properties.getProperty("gap", "" + d.gap())),
                    Boolean.parseBoolean(properties.getProperty("crops", "" + d.crops())),
                    Integer.parseInt(properties.getProperty("minAge", "" + d.minAge())),
                    Integer.parseInt(properties.getProperty("maxAge", "" + d.maxAge())),
                    Integer.parseInt(properties.getProperty("coverage", "" + d.coverage())),
                    Integer.parseInt(properties.getProperty("grassOneChance", "" + d.grassOneChance())),
                    Integer.parseInt(properties.getProperty("grassThreeChance", "" + d.grassThreeChance())));
        } catch (IOException | NumberFormatException e) {
            BabylonMod.LOGGER.warn("Could not read farm wand settings, using the defaults", e);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("angle", "" + current.angle());
        properties.setProperty("lineWidth", "" + current.lineWidth());
        properties.setProperty("gap", "" + current.gap());
        properties.setProperty("crops", "" + current.crops());
        properties.setProperty("minAge", "" + current.minAge());
        properties.setProperty("maxAge", "" + current.maxAge());
        properties.setProperty("coverage", "" + current.coverage());
        properties.setProperty("grassOneChance", "" + current.grassOneChance());
        properties.setProperty("grassThreeChance", "" + current.grassThreeChance());
        try (OutputStream out = Files.newOutputStream(FILE)) {
            properties.store(out, "Babylon Mod farm wand settings");
        } catch (IOException e) {
            BabylonMod.LOGGER.warn("Could not save farm wand settings", e);
        }
    }
}
