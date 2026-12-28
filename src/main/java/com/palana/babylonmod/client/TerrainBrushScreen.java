package com.palana.babylonmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.lwjgl.glfw.GLFW;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.block.ModBlocks;
import com.palana.babylonmod.build.BrushDoor;
import com.palana.babylonmod.build.GradientSettings;
import com.palana.babylonmod.build.HouseNetworking;
import com.palana.babylonmod.item.HouseWandItem;
import com.palana.babylonmod.item.TerrainBrushItem;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/**
 * The terrain brush's settings, and the client side of the brush itself: while the use button
 * is held it tells the server where the brush is every tick. Opened by using the brush on the
 * air (see HouseSettingsScreen, which listens for that). The values are kept in a file in the
 * config folder and sent to the server whenever they change or a world is joined.
 *
 * The screen has one page for each of the modes, and for each a second page: the grid of which blocks
 * each band of the gradient leaves alone.
 */
public class TerrainBrushScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("babylonmod_terrain_brush.properties");
    private static final String[] BAND = { "sand", "grass_four", "grass_three", "grass_two", "grass_one" };
    /** The bands of grassify, from the middle of the stroke out. */
    private static final String[] GRASS_BAND = { "grass_block", "grass_one", "grass_two", "grass_three", "grass_four" };
    /** What a grassify band may find on the ground, from the sandiest. */
    private static final String[] GROUND = { "sand", "four", "three", "two", "one", "grass" };
    private static final int CELL_WIDTH = 44, CELL_HEIGHT = 20, LABEL_WIDTH = 78;

    private static GradientSettings current = GradientSettings.DEFAULT;
    private static boolean useHeld;
    private static boolean doorHeld;
    /** The type of door a left click cuts, one of those in {@link BrushDoor}. */
    private static int doorType;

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
        // Up close a left click would break the block it lands on. With the brush it is a door click instead.
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
                world.isClient && brushHeld(player) ? ActionResult.FAIL : ActionResult.PASS);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean held = client.player != null && client.currentScreen == null && client.player.isCreative()
                    && client.player.getMainHandStack().getItem() instanceof TerrainBrushItem && client.options.useKey.isPressed();
            // Left click: a door in the house wall the brush is aimed at.
            boolean door = brushHeld(client.player) && client.currentScreen == null && client.options.attackKey.isPressed();
            if (door && !doorHeld) {
                BlockPos aim = HouseWandItem.aim(client.player);
                if (aim != null && ClientPlayNetworking.canSend(HouseNetworking.TERRAIN_DOOR)) {
                    PacketByteBuf buf = PacketByteBufs.create();
                    buf.writeBlockPos(aim);
                    buf.writeVarInt(doorType);
                    ClientPlayNetworking.send(HouseNetworking.TERRAIN_DOOR, buf);
                }
            }
            doorHeld = door;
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

    /**
     * The mouse wheel was turned in the world. With the brush in hand and left Ctrl held it
     * picks the type of door, and shows it over the hotbar. In detailing and grassify mode it
     * only does that while the brush is aimed at a house wall: anywhere else it changes how
     * much of the gradient the brush uses. True if the wheel was used up here and the hotbar
     * must stay where it is.
     */
    public static boolean scroll(double amount) {
        MinecraftClient client = MinecraftClient.getInstance();
        int mode = current.get(GradientSettings.MODE);
        if (scrollSize(amount)) {
            return true;
        }
        if (client.currentScreen != null || !doorClick(client.player)) {
            return false;
        }
        if (mode != GradientSettings.DETAIL && mode != GradientSettings.GRASS || aimedAtWall(client.player)) {
            doorType = Math.floorMod(doorType + (amount > 0 ? 1 : -1), BrushDoor.TYPES);
            client.player.sendMessage(Text.literal("Door type: " + BrushDoor.name(doorType)).formatted(Formatting.GOLD), true);
            return true;
        }
        int index = mode == GradientSettings.GRASS ? GradientSettings.GRASS_LEVEL : GradientSettings.DETAIL_LEVEL;
        int[] values = current.values().clone();
        values[index] += amount > 0 ? 1 : -1;
        current = new GradientSettings(values);
        save();
        send();
        client.player.sendMessage(levelBar(mode == GradientSettings.GRASS, current.get(index)), true);
        return true;
    }

    /**
     * The ` key + mouse wheel: the size of the brush in the mode it is in, which is the same
     * value as the first slider of the mode's settings page. True if the wheel was used up here.
     */
    private static boolean scrollSize(double amount) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null || !brushHeld(client.player) || !sizeKeyHeld()) {
            return false;
        }
        int index, step = 1, min, max;
        String label, unit = " blocks";
        switch (current.get(GradientSettings.MODE)) {
            case GradientSettings.DETAIL -> {
                if (InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL)) {
                    // With left Ctrl as well: how the brush is shared out between the blocks of the gradient.
                    index = GradientSettings.DETAIL_SPREAD;
                    label = "Gradient spread";
                    unit = "%";
                    step = 10;
                    min = 0;
                    max = 100;
                } else {
                    index = GradientSettings.DETAIL_REACH;
                    label = "Line reach to each side";
                    min = 0;
                    max = GradientSettings.MAX_DETAIL_REACH;
                }
            }
            case GradientSettings.BLEND -> {
                index = GradientSettings.BLEND_RADIUS;
                label = "Brush reach from the stroke";
                min = GradientSettings.MIN_BLEND_RADIUS;
                max = GradientSettings.MAX_BLEND_RADIUS;
            }
            case GradientSettings.RIVER -> {
                index = GradientSettings.RIVER_BRUSH;
                label = "Brush reach to each side";
                min = 1;
                max = GradientSettings.MAX_BRUSH;
            }
            default -> {
                index = current.get(GradientSettings.MODE) == GradientSettings.GRASS ? GradientSettings.GRASS_SCALE : GradientSettings.ROAD_SCALE;
                label = "Overall width";
                unit = "%";
                step = min = GradientSettings.SCALE_STEP;
                max = GradientSettings.MAX_SCALE;
            }
        }
        int[] values = current.values().clone();
        values[index] += amount > 0 ? step : -step;
        current = new GradientSettings(values);
        save();
        send();
        client.player.sendMessage(sizeBar(label, current.get(index), unit, min, max), true);
        return true;
    }

    /** Whether the ` key, left of 1, is held: with the mouse wheel it changes the size of a brush. */
    static boolean sizeKeyHeld() {
        return InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow().getHandle(), GLFW.GLFW_KEY_GRAVE_ACCENT);
    }

    /** What is shown over the hotbar while the size of a brush is changed: its name, the size, and a bar from its least to its most. */
    static Text sizeBar(String label, int value, String unit, int min, int max) {
        int lit = Math.round((value - min) * 12f / Math.max(1, max - min));
        MutableText bar = Text.literal(label + ": " + value + unit + "  ").formatted(Formatting.GOLD);
        bar.append(Text.literal("\u2588".repeat(lit)).styled(style -> style.withColor(0xE6D29A)));
        return bar.append(Text.literal("\u2588".repeat(12 - lit)).styled(style -> style.withColor(0x404040)));
    }

    /**
     * One square for each block of a mode's gradient, from the middle of the stroke out, lit if
     * the mode uses it at this level: sand to grass_one for detailing, the grass block to
     * grass_four for grassify.
     */
    private static Text levelBar(boolean grass, int level) {
        int[] colour = grass ? new int[] { 0x3F8A2A, 0x5F9A38, 0x86A84C, 0xA9B462, 0xC9C07A }
                : new int[] { 0xE6D29A, 0xC9C07A, 0xA9B462, 0x86A84C, 0x5F9A38 };
        String[] name = grass ? GRASS_BAND : BAND;
        int first = GradientSettings.BANDS - level;
        MutableText bar = Text.literal((grass ? "Grassify " : "Detailing ") + level * 100 / GradientSettings.BANDS + "%  ")
                .formatted(Formatting.GOLD);
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            int shown = band >= first ? colour[band] : 0x404040;
            bar.append(Text.literal("\u2588\u2588 ").styled(style -> style.withColor(shown)));
        }
        String last = name[GradientSettings.BANDS - 1];
        return bar.append(Text.literal(level == 1 ? " " + last + " only" : " " + name[first] + " to " + last).formatted(Formatting.WHITE));
    }

    /** Whether the brush is aimed at one of the bricks a house wall is made of. */
    private static boolean aimedAtWall(PlayerEntity player) {
        BlockPos aim = HouseWandItem.aim(player);
        if (aim == null) {
            return false;
        }
        BlockState state = player.getWorld().getBlockState(aim);
        return state.isOf(ModBlocks.BAKED_BRICK) || state.isOf(ModBlocks.BAKED_BRICKS_BOTTOM_DARK)
                || state.isOf(ModBlocks.BAKED_BRICKS_BOTTOM_FADE) || state.isOf(ModBlocks.BAKED_BRICKS_TOP_FADE_MUD_TOP)
                || state.isOf(ModBlocks.BAKED_BRICKS_TOP_FADE_STONE_TOP);
    }

    /** Whether this player has the brush in hand and may use it. */
    private static boolean brushHeld(PlayerEntity player) {
        return player != null && player.isCreative() && player.getMainHandStack().getItem() instanceof TerrainBrushItem;
    }

    /** Whether this player has the brush in hand with left Ctrl held, for the mouse wheel. */
    private static boolean doorClick(PlayerEntity player) {
        return brushHeld(player)
                && InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL);
    }

    private boolean blend() {
        return v[GradientSettings.MODE] == GradientSettings.BLEND;
    }

    private boolean detail() {
        return v[GradientSettings.MODE] == GradientSettings.DETAIL;
    }

    private boolean grassify() {
        return v[GradientSettings.MODE] == GradientSettings.GRASS;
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
        int y = height / 2 - (grassify() ? 130 : 118);
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Mode: " + (blend() ? "blend" : detail() ? "detailing" : grassify() ? "grassify" : river() ? "river bank" : "road")), button -> {
            v[GradientSettings.MODE] = (v[GradientSettings.MODE] + 1) % GradientSettings.MODES;
            clearAndInit();
        }).dimensions(left, y, 240, 20).build());
        y += 22;
        if (blend()) {
            y = slider(left, y, "Brush reach from the stroke", " blocks", GradientSettings.MIN_BLEND_RADIUS, GradientSettings.MAX_BLEND_RADIUS,
                    GradientSettings.BLEND_RADIUS);
            y = slider(left, y, "Smoothing reach", " blocks", 1, GradientSettings.MAX_SMOOTH, GradientSettings.BLEND_SMOOTH);
            y = slider(left, y, "Scatter", "", 0, GradientSettings.MAX_SCATTER, GradientSettings.BLEND_SCATTER);
            y = tufts(left, y, GradientSettings.BLEND_TUFTS);
            y += 30; // room for the two lines of help drawn in render
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close()).dimensions(width / 2 - 60, y, 120, 20).build());
            return;
        }
        if (detail()) {
            addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Gradient", "%", 1, GradientSettings.BANDS, 100 / GradientSettings.BANDS,
                    v[GradientSettings.DETAIL_LEVEL] * 100 / GradientSettings.BANDS, value -> v[GradientSettings.DETAIL_LEVEL] = value * GradientSettings.BANDS / 100));
            y += 22;
            y = slider(left, y, "Line reach to each side", " blocks", 0, GradientSettings.MAX_DETAIL_REACH, GradientSettings.DETAIL_REACH);
            addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Gradient spread", "%", 0, 10, 10,
                    v[GradientSettings.DETAIL_SPREAD], value -> v[GradientSettings.DETAIL_SPREAD] = value));
            y += 22;
            y = slider(left, y, "Edge roughness", "", 0, GradientSettings.MAX_ROUGH, GradientSettings.DETAIL_ROUGH);
            y += 30; // room for the two lines of help drawn in render
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close()).dimensions(width / 2 - 60, y, 120, 20).build());
            return;
        }
        if (grassify()) {
            initGrassify(left, y);
            return;
        }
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

    /** The grassify page: each band has a switch beside its width that leaves it out of the gradient. */
    private void initGrassify(int left, int y) {
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Overall width", "%", 1,
                GradientSettings.MAX_SCALE / GradientSettings.SCALE_STEP, GradientSettings.SCALE_STEP, v[GradientSettings.GRASS_SCALE],
                value -> v[GradientSettings.GRASS_SCALE] = value));
        // The gradient level, beside the overall width: the same thing left Ctrl + mouse wheel changes.
        addDrawableChild(ButtonWidget.builder(Text.literal(v[GradientSettings.GRASS_LEVEL] * 100 / GradientSettings.BANDS + "%"), button -> {
            v[GradientSettings.GRASS_LEVEL] = v[GradientSettings.GRASS_LEVEL] % GradientSettings.BANDS + 1;
            button.setMessage(Text.literal(v[GradientSettings.GRASS_LEVEL] * 100 / GradientSettings.BANDS + "%"));
        }).dimensions(left + 244, y, 30, 20).build());
        y += 22;
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            int bit = 1 << band;
            addDrawableChild(ButtonWidget.builder(onOff((v[GradientSettings.GRASS_OFF] & bit) == 0), button -> {
                v[GradientSettings.GRASS_OFF] ^= bit;
                button.setMessage(onOff((v[GradientSettings.GRASS_OFF] & bit) == 0));
            }).dimensions(left + 244, y, 30, 20).build());
            y = slider(left, y, band == 0 ? "grass_block reach from the middle" : "Width of " + GRASS_BAND[band], " blocks", 0,
                    GradientSettings.MAX_WIDTH, GradientSettings.GRASS_WIDTH + band);
        }
        y = slider(left, y, "Edge roughness", "", 0, GradientSettings.MAX_ROUGH, GradientSettings.GRASS_ROUGH);
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Short grass on grass_block", "%", 0, 10, 10,
                v[GradientSettings.GRASS_TUFTS], value -> v[GradientSettings.GRASS_TUFTS] = value));
        y += 22;
        addDrawableChild(ButtonWidget.builder(greenerLabel(), button -> {
            v[GradientSettings.GRASS_GREENER] = 1 - v[GradientSettings.GRASS_GREENER];
            button.setMessage(greenerLabel());
        }).dimensions(left, y, 240, 20).build());
        y += 22;
        addDrawableChild(ButtonWidget.builder(Text.literal("Blocks each band leaves alone..."), button -> {
            protectPage = true;
            clearAndInit();
        }).dimensions(left, y, 240, 20).build());
        y += 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close()).dimensions(width / 2 - 60, y, 120, 20).build());
    }

    private int tufts(int left, int y, int index) {
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, "Short grass on grass_block", "%", 0, 10, 10, v[index], value -> v[index] = value));
        return y + 22;
    }

    private static Text onOff(boolean on) {
        return Text.literal(on ? "on" : "off");
    }

    private Text greenerLabel() {
        return Text.literal("Only ever make ground greener: " + (v[GradientSettings.GRASS_GREENER] != 0 ? "on" : "off"));
    }

    private int slider(int left, int y, String label, String unit, int min, int max, int index) {
        addDrawableChild(new HouseSettingsScreen.IntSlider(left, y, label, unit, min, max, v[index], value -> v[index] = value));
        return y + 22;
    }

    private Text sandierLabel(int index) {
        return Text.literal("Only ever make ground sandier: " + (v[index] != 0 ? "on" : "off"));
    }

    /** How many kinds of ground the grid has a column for. */
    private int grounds() {
        return grassify() ? GradientSettings.GROUNDS : GradientSettings.BANDS;
    }

    private int gridLeft() {
        return width / 2 - (LABEL_WIDTH + CELL_WIDTH * grounds()) / 2 + LABEL_WIDTH;
    }

    private int gridTop() {
        return height / 2 - 60;
    }

    /** A grid: one row for each band the brush paints, one column for each block it might find there. */
    private void initProtect() {
        boolean grass = grassify();
        int protect = grass ? GradientSettings.GRASS_PROTECT : river() ? GradientSettings.RIVER_PROTECT : GradientSettings.ROAD_PROTECT;
        boolean sandier = !grass && v[river() ? GradientSettings.RIVER_SANDIER : GradientSettings.ROAD_SANDIER] != 0;
        boolean greener = grass && v[GradientSettings.GRASS_GREENER] != 0;
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            for (int existing = 0; existing < grounds(); existing++) {
                int bit = grass ? GradientSettings.grassProtectBit(band, existing) : GradientSettings.protectBit(band, existing);
                // What a band of grassify lays, counted like the ground: 5 for the grass block down to 1 for grass_four.
                int lays = grass ? GradientSettings.BANDS - band : band;
                // The same block is never painted. With "only sandier" on nor is anything sandier
                // than the band, and with "only greener" on nor is anything greener.
                boolean always = existing == lays || sandier && existing < band || greener && existing > lays;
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
            // Grassify has no room for another row, so its level is shown in place of the title.
            context.drawCenteredTextWithShadow(textRenderer, grassify() ? levelBar(true, v[GradientSettings.GRASS_LEVEL]) : title, width / 2,
                    height / 2 - (grassify() ? 144 : 132), 0xFFFFFF);
            if (blend()) {
                int y = height / 2 - 118 + 110 + 4;
                context.drawCenteredTextWithShadow(textRenderer, Text.literal("Sweep along a border to fade the grass into the sand"),
                        width / 2, y, 0xFFFFFF);
                context.drawCenteredTextWithShadow(textRenderer, Text.literal("A longer smoothing reach or a second stroke gives a wider fade"),
                        width / 2, y + 12, 0xA0A0A0);
            }
            if (detail()) {
                int y = height / 2 - 118 + 110 + 4;
                context.drawCenteredTextWithShadow(textRenderer, levelBar(false, v[GradientSettings.DETAIL_LEVEL]), width / 2, y, 0xFFFFFF);
                context.drawCenteredTextWithShadow(textRenderer, Text.literal("Left Ctrl + mouse wheel changes the gradient while painting"),
                        width / 2, y + 12, 0xA0A0A0);
            }
        } else {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal((grassify() ? "Grassify" : river() ? "River bank" : "Road") + ": what each band does to the ground it finds"),
                    width / 2, gridTop() - 44, 0xFFFFFF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Ground that is already:"),
                    gridLeft() + CELL_WIDTH * grounds() / 2, gridTop() - 28, 0xA0A0A0);
            for (int i = 0; i < grounds(); i++) {
                String name = grassify() ? GROUND[i] : BAND[i].replace("grass_", "");
                context.drawCenteredTextWithShadow(textRenderer, Text.literal(name),
                        gridLeft() + i * CELL_WIDTH + CELL_WIDTH / 2 - 1, gridTop() - 12, 0xFFFFFF);
            }
            for (int i = 0; i < GradientSettings.BANDS; i++) {
                String name = grassify() ? (i == 0 ? "grass" : GRASS_BAND[i].replace("grass_", "")) : BAND[i].replace("grass_", "");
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
