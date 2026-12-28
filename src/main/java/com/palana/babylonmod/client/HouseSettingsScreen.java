package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.IntConsumer;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.build.HouseNetworking;
import com.palana.babylonmod.build.HouseSettings;
import com.palana.babylonmod.item.DecorWandItem;
import com.palana.babylonmod.item.DockWandItem;
import com.palana.babylonmod.item.FoliageBrushItem;
import com.palana.babylonmod.item.FarmWandItem;
import com.palana.babylonmod.item.HouseWandItem;
import com.palana.babylonmod.item.PlotBrushItem;
import com.palana.babylonmod.item.TerrainBrushItem;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.MathHelper;

/**
 * The house wand's settings: sliders for wall height and for how many windows and doors a house
 * gets. Opened by using the wand on the air. The values are kept in a file in the config folder
 * and sent to the server whenever they change or a world is joined.
 */
public class HouseSettingsScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("babylonmod_house_wand.properties");
    private static HouseSettings current = HouseSettings.DEFAULT;
    private static boolean undoHeld;
    private static int useHeldTicks;

    private int baseHeight, windows, doors, mergeArea, sectionSize, courtyardChance, roofedChance, brushSize;

    public HouseSettingsScreen() {
        super(Text.literal("House Wand Settings"));
        baseHeight = current.baseHeight();
        windows = current.windows();
        doors = current.doors();
        mergeArea = current.mergeArea();
        sectionSize = current.sectionSize();
        courtyardChance = current.courtyardChance();
        roofedChance = current.roofedChance();
        brushSize = current.brushSize();
    }

    /** The ` key + mouse wheel with the plot brush in hand: its reach. True if the wheel was used up here. */
    public static boolean scrollSize(double amount) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null || client.player == null || !client.player.isCreative()
                || !(client.player.getMainHandStack().getItem() instanceof PlotBrushItem) || !TerrainBrushScreen.sizeKeyHeld()) {
            return false;
        }
        HouseSettings c = current;
        current = new HouseSettings(c.baseHeight(), c.windows(), c.doors(), c.mergeArea(), c.sectionSize(), c.courtyardChance(),
                c.roofedChance(), c.brushSize() + (amount > 0 ? 1 : -1));
        save();
        send();
        client.player.sendMessage(TerrainBrushScreen.sizeBar("Plot brush reach", current.brushSize(), " blocks around", 0, HouseSettings.MAX_BRUSH), true);
        return true;
    }

    /** How far the plot brush reaches, for drawing it. */
    static int brushSize() {
        return current.brushSize();
    }

    /** Called once from the client initializer. */
    public static void register() {
        load();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> send());
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            // The wands act on whatever block they are aimed at. Aimed at nothing, they open this.
            if (world.isClient && stack.getItem() instanceof HouseWandItem && player.isCreative()
                    && HouseWandItem.aim(player) == null && useHeldTicks == 0) {
                MinecraftClient.getInstance().setScreen(stack.getItem() instanceof TerrainBrushItem ? new TerrainBrushScreen()
                        : stack.getItem() instanceof FarmWandItem ? new FarmSettingsScreen()
                        : stack.getItem() instanceof FoliageBrushItem ? new FoliageBrushScreen()
                        : stack.getItem() instanceof DockWandItem ? new DockSettingsScreen()
                        : stack.getItem() instanceof DecorWandItem ? new DecorSettingsScreen() : new HouseSettingsScreen());
            }
            return TypedActionResult.pass(stack);
        });

        // Ctrl+Z with a wand in hand takes back the last house. Only with a wand, so the same
        // keys keep their meaning for other building tools the rest of the time.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean down = client.player != null && client.currentScreen == null && Screen.hasControlDown()
                    && InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_Z)
                    && client.player.getMainHandStack().getItem() instanceof HouseWandItem;
            if (down && !undoHeld && ClientPlayNetworking.canSend(HouseNetworking.UNDO)) {
                ClientPlayNetworking.send(HouseNetworking.UNDO, PacketByteBufs.empty());
            }
            undoHeld = down;
            // Sweeping the plot brush off the ground and over the sky must not pop the settings
            // open, so they only open on a fresh press of the use button.
            useHeldTicks = client.options.useKey.isPressed() ? useHeldTicks + 1 : 0;
        });
    }

    @Override
    protected void init() {
        int left = width / 2 - 120;
        int top = height / 2 - 112;
        addDrawableChild(new IntSlider(left, top, "Shortest section height", " blocks",
                HouseSettings.MIN_HEIGHT, HouseSettings.MAX_HEIGHT, baseHeight, v -> baseHeight = v));
        addDrawableChild(new IntSlider(left, top + 26, "Windows per house", "",
                0, HouseSettings.MAX_WINDOWS, windows, v -> windows = v));
        addDrawableChild(new IntSlider(left, top + 52, "Outside doors per house", "",
                0, HouseSettings.MAX_DOORS, doors, v -> doors = v));
        addDrawableChild(new IntSlider(left, top + 78, "Areas smaller than this join a neighbour", " blocks",
                0, HouseSettings.MAX_MERGE_AREA, mergeArea, v -> mergeArea = v));
        // The rest only shape houses made from painted ground.
        addDrawableChild(new IntSlider(left, top + 112, "Painted house: typical section size", " blocks",
                HouseSettings.MIN_SECTION, HouseSettings.MAX_SECTION, sectionSize, v -> sectionSize = v));
        addDrawableChild(new IntSlider(left, top + 138, "Painted house: chance of a courtyard", "%",
                0, 100, courtyardChance, v -> courtyardChance = v));
        addDrawableChild(new IntSlider(left, top + 164, "Painted house: chance a courtyard is roofed", "%",
                0, 100, roofedChance, v -> roofedChance = v));
        addDrawableChild(new IntSlider(left, top + 190, "Plot brush reach", " blocks around",
                0, HouseSettings.MAX_BRUSH, brushSize, v -> brushSize = v));
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(width / 2 - 60, top + 220, 120, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 128, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        current = new HouseSettings(baseHeight, windows, doors, mergeArea, sectionSize, courtyardChance, roofedChance, brushSize);
        save();
        send();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static void send() {
        if (ClientPlayNetworking.canSend(HouseNetworking.SETTINGS)) {
            PacketByteBuf buf = PacketByteBufs.create();
            current.write(buf);
            ClientPlayNetworking.send(HouseNetworking.SETTINGS, buf);
        }
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            properties.load(in);
            HouseSettings d = HouseSettings.DEFAULT;
            current = new HouseSettings(
                    Integer.parseInt(properties.getProperty("baseHeight", "" + d.baseHeight())),
                    Integer.parseInt(properties.getProperty("windows", "" + d.windows())),
                    Integer.parseInt(properties.getProperty("outsideDoors", "" + d.doors())),
                    Integer.parseInt(properties.getProperty("mergeArea", "" + d.mergeArea())),
                    Integer.parseInt(properties.getProperty("sectionSize", "" + d.sectionSize())),
                    Integer.parseInt(properties.getProperty("courtyardChance", "" + d.courtyardChance())),
                    Integer.parseInt(properties.getProperty("roofedChance", "" + d.roofedChance())),
                    Integer.parseInt(properties.getProperty("brushSize", "" + d.brushSize())));
        } catch (IOException | NumberFormatException e) {
            BabylonMod.LOGGER.warn("Could not read house wand settings, using the defaults", e);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("baseHeight", "" + current.baseHeight());
        properties.setProperty("windows", "" + current.windows());
        properties.setProperty("outsideDoors", "" + current.doors());
        properties.setProperty("mergeArea", "" + current.mergeArea());
        properties.setProperty("sectionSize", "" + current.sectionSize());
        properties.setProperty("courtyardChance", "" + current.courtyardChance());
        properties.setProperty("roofedChance", "" + current.roofedChance());
        properties.setProperty("brushSize", "" + current.brushSize());
        try (OutputStream out = Files.newOutputStream(FILE)) {
            properties.store(out, "Babylon Mod house wand settings");
        } catch (IOException e) {
            BabylonMod.LOGGER.warn("Could not save house wand settings", e);
        }
    }

    /** A slider that moves in whole numbers. */
    static final class IntSlider extends SliderWidget {
        private final String label, unit;
        private final int min, max, step;
        private final IntConsumer onChange;

        IntSlider(int x, int y, String label, String unit, int min, int max, int value, IntConsumer onChange) {
            this(x, y, label, unit, min, max, 1, value, onChange);
        }

        /** With a step, the slider counts from min to max and the number it stands for is that times the step. */
        IntSlider(int x, int y, String label, String unit, int min, int max, int step, int value, IntConsumer onChange) {
            super(x, y, 240, 20, Text.empty(), (value / step - min) / (double) (max - min));
            this.step = step;
            this.label = label;
            this.unit = unit;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        private int number() {
            return (min + (int) Math.round(MathHelper.clamp(value, 0.0, 1.0) * (max - min))) * step;
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label + ": " + number() + unit));
        }

        @Override
        protected void applyValue() {
            onChange.accept(number());
        }
    }
}
