package com.palana.babylonmod.client;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.palana.babylonmod.build.HouseNetworking;
import com.palana.babylonmod.build.HousePaint;
import com.palana.babylonmod.item.HouseWandItem;
import com.palana.babylonmod.item.PlotBrushItem;
import com.palana.babylonmod.item.TerrainBrushItem;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Client side of the plot brush. While the use button is held to paint, or the attack button to
 * rub out, it tells the server where the brush is every tick, and it draws the painted ground as a solid tint with a bright line round
 * the edge, so holes and the outline of the area are easy to see. It also draws the brush itself
 * under the crosshair before anything is painted.
 */
public final class HousePaintOverlay {
    /** Height of the tint above the ground block, enough not to flicker against it. */
    private static final float LIFT = 0.04f;
    private static final float EDGE = 0.12f;

    private static final Map<Long, Integer> paint = new HashMap<>();
    private static final Map<Long, Integer> kept = new HashMap<>();
    /** Where the brush is pointing this tick, or null. */
    private static BlockPos aim;

    private HousePaintOverlay() {
    }

    /** Called once from the client initializer. */
    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(HouseNetworking.PAINT_SYNC, (client, handler, buf, responseSender) -> {
            int kind = buf.readByte();
            int count = buf.readVarInt();
            Map<Long, Integer> columns = new HashMap<>();
            for (int i = 0; i < count; i++) {
                columns.put(buf.readLong(), buf.readInt());
            }
            client.execute(() -> {
                switch (kind) {
                    case HousePaint.ADD -> paint.putAll(columns);
                    case HousePaint.REMOVE -> paint.keySet().removeAll(columns.keySet());
                    case HousePaint.REPLACE -> {
                        paint.clear();
                        paint.putAll(columns);
                    }
                    case HousePaint.REPLACE_KEPT -> {
                        kept.clear();
                        kept.putAll(columns);
                    }
                    default -> {
                    }
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            paint.clear();
            kept.clear();
        }));

        // Up close a left click would break the block it lands on. With the brush it rubs paint out instead.
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> world.isClient && player.isCreative()
                && player.getMainHandStack().getItem() instanceof PlotBrushItem ? ActionResult.FAIL : ActionResult.PASS);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            aim = null;
            if (client.player == null || client.currentScreen != null || !client.player.isCreative()
                    || !(client.player.getMainHandStack().getItem() instanceof PlotBrushItem)) {
                return;
            }
            aim = HouseWandItem.aim(client.player);
            // The use button paints and the attack button rubs out.
            boolean erase = client.options.attackKey.isPressed();
            if (aim != null && (erase || client.options.useKey.isPressed()) && ClientPlayNetworking.canSend(HouseNetworking.PAINT)) {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeBlockPos(aim);
                buf.writeBoolean(erase);
                ClientPlayNetworking.send(HouseNetworking.PAINT, buf);
            }
        });

        WorldRenderEvents.LAST.register(HousePaintOverlay::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        // Not with the road and river brush: roads are laid right up to the doors, and the plots would be in the way.
        if (client.player == null || !(client.player.getMainHandStack().getItem() instanceof HouseWandItem)
                || client.player.getMainHandStack().getItem() instanceof TerrainBrushItem
                || (paint.isEmpty() && kept.isEmpty() && aim == null)) {
            return;
        }
        Vec3d camera = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        area(buffer, matrix, paint, 0.1f, 0.85f, 1.0f);
        area(buffer, matrix, kept, 1.0f, 0.55f, 0.1f);
        if (aim != null) {
            // The brush: the blocks one dab would cover, red while rubbing out.
            int radius = HouseSettingsScreen.brushSize();
            boolean erase = client.options.attackKey.isPressed();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz <= radius * radius + radius) {
                        float y = aim.getY() + 1 + LIFT * 2;
                        quad(buffer, matrix, aim.getX() + dx + 0.1f, aim.getZ() + dz + 0.1f, aim.getX() + dx + 0.9f, aim.getZ() + dz + 0.9f,
                                y, 1.0f, erase ? 0.25f : 1.0f, erase ? 0.2f : 1.0f, 0.45f);
                    }
                }
            }
        }

        Tessellator.getInstance().draw();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }

    /** A tint over every column, and a bright strip along each side that has no paint beyond it. */
    private static void area(BufferBuilder buffer, Matrix4f matrix, Map<Long, Integer> columns, float r, float g, float b) {
        for (Map.Entry<Long, Integer> column : columns.entrySet()) {
            int x = BlockPos.unpackLongX(column.getKey()), z = BlockPos.unpackLongZ(column.getKey());
            float y = column.getValue() + 1 + LIFT;
            quad(buffer, matrix, x, z, x + 1, z + 1, y, r, g, b, 0.38f);
            float top = y + LIFT / 2;
            if (!columns.containsKey(BlockPos.asLong(x - 1, 0, z))) {
                quad(buffer, matrix, x, z, x + EDGE, z + 1, top, 1.0f, 1.0f, 1.0f, 0.9f);
            }
            if (!columns.containsKey(BlockPos.asLong(x + 1, 0, z))) {
                quad(buffer, matrix, x + 1 - EDGE, z, x + 1, z + 1, top, 1.0f, 1.0f, 1.0f, 0.9f);
            }
            if (!columns.containsKey(BlockPos.asLong(x, 0, z - 1))) {
                quad(buffer, matrix, x, z, x + 1, z + EDGE, top, 1.0f, 1.0f, 1.0f, 0.9f);
            }
            if (!columns.containsKey(BlockPos.asLong(x, 0, z + 1))) {
                quad(buffer, matrix, x, z + 1 - EDGE, x + 1, z + 1, top, 1.0f, 1.0f, 1.0f, 0.9f);
            }
        }
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x0, float z0, float x1, float z1, float y,
            float r, float g, float b, float a) {
        buffer.vertex(matrix, x0, y, z0).color(r, g, b, a).next();
        buffer.vertex(matrix, x0, y, z1).color(r, g, b, a).next();
        buffer.vertex(matrix, x1, y, z1).color(r, g, b, a).next();
        buffer.vertex(matrix, x1, y, z0).color(r, g, b, a).next();
    }
}
