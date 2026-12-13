package com.palana.babylonmod.client;

import java.util.Random;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.palana.babylonmod.BabylonMod;
import com.palana.babylonmod.block.custom.DryingLineHookBlock;
import com.palana.babylonmod.block.entity.DryingLineHookBlockEntity;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Draws the washing line from a hook to the hook it was joined to: a rope that
 * sags in the middle, hung with a mix of big sheets and small cloths. What hangs where comes from the line's seed, so it stays the same.
 */
public class DryingLineRenderer implements BlockEntityRenderer<DryingLineHookBlockEntity> {
    private static final Identifier ROPE = new Identifier(BabylonMod.MOD_ID, "block/drying_line/rope");
    private static final Identifier CLOTH = new Identifier(BabylonMod.MOD_ID, "block/drying_line/cloth");
    private static final Identifier CLOTH_BAND = new Identifier(BabylonMod.MOD_ID, "block/drying_line/cloth_band");
    /** where the rope ties onto a hook, inside the hook's block */
    private static final Vec3d TIE = new Vec3d(0.5, 0.625, 0.5);
    private static final float ROPE_R = 1 / 40f;

    /** washing colours, white most often; tinted onto a pale linen texture */
    private static final int[] COLOURS = {
            0xF4F1EA, 0xF4F1EA, 0xEDEAE2, 0xF4F1EA, 0xE4DED2, 0xD9CDB4, 0xC9D6DE, 0x86B8C2,
            0xB9B2CF, 0xC9C6C0, 0xD7A493, 0xE0C77E, 0xA9C2A4, 0x9AA7B8 };

    public DryingLineRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public void render(DryingLineHookBlockEntity be, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        BlockPos target = be.getTarget();
        World world = be.getWorld();
        if (target == null || world == null || !(world.getBlockState(target).getBlock() instanceof DryingLineHookBlock)) {
            return;
        }
        BlockPos origin = be.getPos();
        Vec3d a = TIE;
        Vec3d b = Vec3d.of(target.subtract(origin)).add(TIE);
        double horiz = Math.hypot(b.x - a.x, b.z - a.z);
        double len = a.distanceTo(b);
        double sag = 0.15 + 0.045 * len;

        var atlas = MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE));
        MatrixStack.Entry entry = matrices.peek();
        Line line = new Line(a, b, sag, world, origin, vc, entry.getPositionMatrix(), entry.getNormalMatrix());

        line.rope(atlas.apply(ROPE), Math.max(4, (int) Math.ceil(len * 3)));
        if (be.isBare() || horiz < 1.5) {
            return;
        }

        Random rnd = new Random(be.getSeed());
        Sprite plain = atlas.apply(CLOTH);
        Sprite banded = atlas.apply(CLOTH_BAND);
        double s = 0.3 + rnd.nextDouble() * 0.4;
        while (true) {
            boolean big = rnd.nextDouble() < 0.4;
            double w = big ? 0.9 + rnd.nextDouble() * 0.6 : 0.4 + rnd.nextDouble() * 0.45;
            double h = big ? 1.0 + rnd.nextDouble() * 0.6 : 0.45 + rnd.nextDouble() * 0.5;
            if (s + w > horiz - 0.3) {
                break;
            }
            int colour = COLOURS[rnd.nextInt(COLOURS.length)];
            Sprite sprite = rnd.nextDouble() < 0.3 ? banded : plain;
            // folded over the rope: a long side and a shorter one behind
            line.sheet(sprite, colour, s / horiz, (s + w) / horiz, w, h, 0.012);
            line.sheet(sprite, colour, s / horiz, (s + w) / horiz, w, h * (0.55 + rnd.nextDouble() * 0.3), -0.012);
            s += w + 0.05 + rnd.nextDouble() * 0.22;
            if (rnd.nextDouble() < 0.12) {
                s += 0.5 + rnd.nextDouble() * 0.8;
            }
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox(DryingLineHookBlockEntity be) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 128;
    }

    /** One line's curve plus everything needed to emit its quads. */
    private static final class Line {
        final Vec3d a, b;
        final double sag;
        final World world;
        final BlockPos origin;
        final VertexConsumer vc;
        final Matrix4f pose;
        final Matrix3f normal;
        /** horizontal, across the line */
        final Vec3d side;

        Line(Vec3d a, Vec3d b, double sag, World world, BlockPos origin, VertexConsumer vc, Matrix4f pose,
                Matrix3f normal) {
            this.a = a;
            this.b = b;
            this.sag = sag;
            this.world = world;
            this.origin = origin;
            this.vc = vc;
            this.pose = pose;
            this.normal = normal;
            Vec3d d = new Vec3d(b.x - a.x, 0, b.z - a.z);
            this.side = d.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : new Vec3d(-d.z, 0, d.x).normalize();
        }

        Vec3d at(double t) {
            return a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
        }

        int light(Vec3d p) {
            return WorldRenderer.getLightmapCoordinates(world, BlockPos.ofFloored(
                    origin.getX() + p.x, origin.getY() + p.y, origin.getZ() + p.z));
        }

        void rope(Sprite sp, int segments) {
            Vec3d up = new Vec3d(0, ROPE_R, 0);
            Vec3d across = side.multiply(ROPE_R);
            for (int i = 0; i < segments; i++) {
                Vec3d p0 = at((double) i / segments);
                Vec3d p1 = at((double) (i + 1) / segments);
                int l0 = light(p0), l1 = light(p1);
                float u0 = sp.getMinU(), u1 = sp.getFrameU(16), v0 = sp.getMinV(), v1 = sp.getFrameV(1);
                quad(p0.add(up), p1.add(up), p1.subtract(up), p0.subtract(up), u0, u1, v0, v1, 0xFFFFFF, l0, l1, side);
                quad(p0.add(across), p1.add(across), p1.subtract(across), p0.subtract(across), u0, u1, v0, v1,
                        0xFFFFFF, l0, l1, new Vec3d(0, 1, 0));
            }
        }

        void sheet(Sprite sp, int colour, double t0, double t1, double w, double h, double offset) {
            int cols = Math.max(2, (int) Math.ceil(w * 4));
            int rows = 3;
            Vec3d[][] grid = new Vec3d[cols + 1][rows + 1];
            for (int c = 0; c <= cols; c++) {
                double f = (double) c / cols;
                Vec3d top = at(t0 + (t1 - t0) * f).add(side.multiply(offset)).add(0, -0.01, 0);
                for (int r = 0; r <= rows; r++) {
                    double k = (double) r / rows;
                    grid[c][r] = top.add(0, -h * k, 0);
                }
            }
            for (int c = 0; c < cols; c++) {
                for (int r = 0; r < rows; r++) {
                    float u0 = sp.getFrameU(16.0 * c / cols), u1 = sp.getFrameU(16.0 * (c + 1) / cols);
                    float v0 = sp.getFrameV(16.0 * r / rows), v1 = sp.getFrameV(16.0 * (r + 1) / rows);
                    Vec3d p00 = grid[c][r], p10 = grid[c + 1][r], p11 = grid[c + 1][r + 1], p01 = grid[c][r + 1];
                    int lt = light(p00), lb = light(p01);
                    quadUV(p00, p10, p11, p01, u0, u1, v0, v1, colour, lt, lb, side);
                }
            }
        }

        /** a quad running along the rope: p0 p1 one edge, p3 p2 the other; light at start and end */
        void quad(Vec3d p0, Vec3d p1, Vec3d p2, Vec3d p3, float u0, float u1, float v0, float v1, int rgb,
                int l0, int l1, Vec3d n) {
            vertex(p0, u0, v0, rgb, l0, n);
            vertex(p1, u1, v0, rgb, l1, n);
            vertex(p2, u1, v1, rgb, l1, n);
            vertex(p3, u0, v1, rgb, l0, n);
        }

        /** a quad hanging down: p0 p1 the top edge, p3 p2 the bottom; light at top and bottom */
        void quadUV(Vec3d p0, Vec3d p1, Vec3d p2, Vec3d p3, float u0, float u1, float v0, float v1, int rgb,
                int lt, int lb, Vec3d n) {
            vertex(p0, u0, v0, rgb, lt, n);
            vertex(p1, u1, v0, rgb, lt, n);
            vertex(p2, u1, v1, rgb, lb, n);
            vertex(p3, u0, v1, rgb, lb, n);
        }

        void vertex(Vec3d p, float u, float v, int rgb, int light, Vec3d n) {
            vc.vertex(pose, (float) p.x, (float) p.y, (float) p.z)
                    .color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255)
                    .texture(u, v)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(light)
                    .normal(normal, (float) n.x, (float) n.y, (float) n.z)
                    .next();
        }
    }
}
