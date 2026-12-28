package com.palana.babylonmod.build;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The terrain brush: paints a gradient from sand through grass_four, grass_three and grass_two
 * to grass_one onto the ground, as a road with sand down the middle or as a river bank.
 *
 * <p>It keeps no record of what was painted before. By default a stroke only ever makes ground
 * sandier than it finds it, so the grass edge of a new road cannot cover the sand of an old one
 * however long ago the old one was painted. Within one stroke the same rule decides between
 * the many dabs that touch a block: the sandiest wins, which is what makes the bands follow the
 * line of the stroke.
 *
 * <p>In its third mode, grassify, it does the opposite: the mod's grass block down the middle
 * of the stroke, fading out through grass_one to grass_four, and by default only ever making
 * ground greener. That one is for the edge between the grassy plains and the desert.
 *
 * <p>Its fourth mode, detailing, is a thin road for touching up: a line one block wide and
 * one block of each grass to each side, using as much of the gradient as its level says.
 *
 * <p>Its fifth mode, blend, lays no gradient of its own. Every block within reach of the
 * stroke becomes the average of the ground round it, as the stroke found it, with some scatter,
 * so a hard edge between grass and sand turns into a fade and holes of sand in grass fill in.
 *
 * <p>It only paints over the five blocks of the gradient, the mod's grass block and its coarse
 * dirt, so paths, stone and buildings are safe from it.
 */
public final class GradientPainter {
    private static final int MAX_REMEMBERED = 40;
    /** A stroke that has had no dab for this many ticks is over, and the next dab starts a new one. */
    private static final int STROKE_GAP = 10;
    /** How far the ground may rise or fall from the height of the block the brush is on. */
    private static final int CLIMB = 8;
    /** Bands sandier than this one, grass_two, may not touch the plain grass block. */
    private static final int BUFFERED = 3;
    /** Changes blocks without letting their neighbours react. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    /** One sweep of the brush, from pressing the button to letting go. */
    private static final class Stroke {
        RegistryKey<World> dimension;
        /** The world as it was before the stroke. */
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        /** The band each column has been given so far, by x and z packed as in {@link HousePaint}. */
        final Map<Long, Integer> band = new HashMap<>();
        /** Blend: how sandy each column was before the stroke and the height of its ground, or {@link #NO_GROUND}. */
        final Map<Long, int[]> found = new HashMap<>();
        BlockPos last;
        int lastTick;
    }

    private static final int[] NO_GROUND = { -1, 0 };
    /** Blend: how many steps the brush fades out in towards its edge. */
    private static final int STRENGTHS = 8;

    private static final Map<UUID, ArrayDeque<Stroke>> REMEMBERED = new ConcurrentHashMap<>();

    private GradientPainter() {
    }

    public static void forgetAll() {
        REMEMBERED.clear();
    }

    /** One dab of the brush on {@code pos}. {@code first} is true when the button has just been pressed. */
    public static void paint(ServerPlayerEntity player, ServerWorld world, BlockPos pos, boolean first) {
        GradientSettings settings = GradientSettings.of(player.getUuid());
        ArrayDeque<Stroke> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
        int tick = world.getServer().getTicks();
        Stroke stroke = list.peekFirst();
        if (first || stroke == null || stroke.dimension != world.getRegistryKey() || tick - stroke.lastTick > STROKE_GAP) {
            if (stroke != null && stroke.original.isEmpty()) {
                list.pollFirst(); // nothing came of the last one, so there is nothing to undo
            }
            stroke = new Stroke();
            stroke.dimension = world.getRegistryKey();
            list.addFirst(stroke);
            while (list.size() > MAX_REMEMBERED) {
                list.pollLast();
            }
        }
        // The brush is reported once a tick, so a quick sweep leaves gaps. Fill them in.
        BlockPos from = stroke.last == null || stroke.last.getSquaredDistance(pos) > 64 * 64 ? pos : stroke.last;
        stroke.last = pos;
        stroke.lastTick = tick;

        if (settings.blend()) {
            blend(world, stroke, settings, from, pos);
            return;
        }
        if (!settings.river() || settings.grassify()) {
            road(world, stroke, settings, from, pos);
            return;
        }
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(from.getSquaredDistance(pos))));
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            BlockPos at = new BlockPos((int) Math.round(from.getX() + (pos.getX() - from.getX()) * f),
                    (int) Math.round(from.getY() + (pos.getY() - from.getY()) * f),
                    (int) Math.round(from.getZ() + (pos.getZ() - from.getZ()) * f));
            if (!river(world, stroke, settings, at) && i == steps) {
                tell(player, "No sand or water within " + settings.get(GradientSettings.RIVER_REACH) + " blocks of the brush.");
            }
        }
    }

    /** Sand within its reach of the line from {@code a} to {@code b}, then the grass bands outside it. */
    private static void road(ServerWorld world, Stroke stroke, GradientSettings settings, BlockPos a, BlockPos b) {
        double[] edge = new double[GradientSettings.BANDS];
        double sum = 0.5; // so a reach of 0 is still a line of sand one block wide
        double[] width;
        double[] pairs = settings.roadPairs();
        sum += pairs[0] + pairs[1] + pairs[3];
        // A narrow road has narrow bands, and the full roughness would scatter them into each other.
        double rough = settings.roughness() * settings.get(GradientSettings.ROAD_SCALE) / 100.0;
        if (settings.grassify()) {
            // The first band that is switched on is a line one block wide at the least. The others
            // are left out if they have no width.
            sum = 0.5;
            boolean first = true;
            width = settings.grassWidths();
            for (int band = 0; band < GradientSettings.BANDS; band++) {
                if (width[band] >= 0 && (first || width[band] > 0)) {
                    sum += width[band];
                    edge[band] = sum;
                    first = false;
                } else {
                    edge[band] = -1;
                }
            }
            rough = settings.roughness() * settings.get(GradientSettings.GRASS_SCALE) / 100.0;
        }
        // Detailing: a line one block wide, or wider by its reach, and one block of each grass after it to each side.
        int level = settings.get(GradientSettings.DETAIL_LEVEL);
        int line = settings.get(GradientSettings.DETAIL_REACH);
        // How far the line itself reaches from the middle, and how wide each grass after it is.
        double core = 0.5, grass = 1;
        if (settings.detail()) {
            sum = level - 0.5 + line;
            // The spread takes width from the line and gives it to the grasses, up to an equal
            // share for every block of the gradient. A grass is never less than one block wide.
            grass = Math.max(1, 1 + settings.get(GradientSettings.DETAIL_SPREAD) / 100.0 * (sum / level - 1));
            core = sum - (level - 1) * grass;
            rough = settings.roughness();
        }
        int reach = (int) Math.ceil(sum + rough);
        double ax = a.getX(), az = a.getZ(), bx = b.getX(), bz = b.getZ();
        double lengthSq = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);

        for (int x = Math.min(a.getX(), b.getX()) - reach; x <= Math.max(a.getX(), b.getX()) + reach; x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) - reach; z <= Math.max(a.getZ(), b.getZ()) + reach; z++) {
                double along = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * (bx - ax) + (z - az) * (bz - az)) / lengthSq));
                double distance = Math.hypot(x - (ax + (bx - ax) * along), z - (az + (bz - az) * along));
                distance = Math.max(0, distance + noise(x, z) * rough);
                int nearY = (int) Math.round(a.getY() + (b.getY() - a.getY()) * along);
                if (settings.detail()) {
                    int band = GradientSettings.BANDS - level + (distance < core ? 0 : 1 + (int) Math.floor((distance - core) / grass));
                    if (band < GradientSettings.BANDS) {
                        apply(world, stroke, settings, x, z, nearY, band);
                    }
                    continue;
                }
                if (!settings.grassify()) {
                    int band = roadBand(pairs, distance, x, z);
                    if (band >= 0) {
                        apply(world, stroke, settings, x, z, nearY, band);
                    }
                    continue;
                }
                for (int band = 0; band < GradientSettings.BANDS; band++) {
                    if (distance < edge[band]) {
                        applyGrass(world, stroke, settings, x, z, nearY, band);
                        break;
                    }
                }
            }
        }
    }

    /**
     * Blend: every column within reach of the line from {@code a} to {@code b} becomes the
     * average of the ground round it, counted from 0 for sand to 5 for the grass block.
     *
     * <p>The average is always of the ground as the stroke found it, so holding the brush still
     * does not smooth any further; a second stroke does. Towards the edge of the brush the
     * change fades out, so the stroke leaves no seam. A column is done again whenever the
     * stroke comes nearer to it than before.
     */
    private static void blend(ServerWorld world, Stroke stroke, GradientSettings settings, BlockPos a, BlockPos b) {
        int radius = settings.get(GradientSettings.BLEND_RADIUS);
        int smooth = settings.get(GradientSettings.BLEND_SMOOTH);
        double scatter = settings.get(GradientSettings.BLEND_SCATTER) / 4.0;
        double ax = a.getX(), az = a.getZ(), bx = b.getX(), bz = b.getZ();
        double lengthSq = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);

        for (int x = Math.min(a.getX(), b.getX()) - radius; x <= Math.max(a.getX(), b.getX()) + radius; x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) - radius; z <= Math.max(a.getZ(), b.getZ()) + radius; z++) {
                double along = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * (bx - ax) + (z - az) * (bz - az)) / lengthSq));
                double distance = Math.hypot(x - (ax + (bx - ax) * along), z - (az + (bz - az) * along));
                if (distance > radius + 0.5) {
                    continue;
                }
                // Full strength over the inner part of the brush, fading out over the rest.
                int strength = (int) Math.ceil(Math.min(1, (radius + 0.5 - distance) / (radius * 0.4 + 0.5)) * STRENGTHS);
                long key = HousePaint.key(x, z);
                Integer given = stroke.band.get(key);
                if (given != null && given >= strength) {
                    continue;
                }
                int[] here = found(world, stroke, x, z, (int) Math.round(a.getY() + (b.getY() - a.getY()) * along));
                if (here == null) {
                    continue;
                }
                stroke.band.put(key, strength);
                double sum = 0, weight = 0;
                for (int dx = -smooth; dx <= smooth; dx++) {
                    for (int dz = -smooth; dz <= smooth; dz++) {
                        double d = Math.hypot(dx, dz);
                        int[] near = d > smooth + 0.5 ? null : found(world, stroke, x + dx, z + dz, here[1]);
                        if (near != null) {
                            double w = 1 - d / (smooth + 1.5);
                            sum += w * near[0];
                            weight += w;
                        }
                    }
                }
                double mean = sum / weight;
                // No scatter where the ground is all sand or all grass, so the brush leaves those as they are.
                double mixed = Math.min(1, Math.min(mean, GradientSettings.BANDS - mean));
                double target = mean + scatter * mixed * (0.6 * noise(x, z) + 0.8 * clump(x, z));
                int out = (int) Math.round(here[0] + (target - here[0]) * strength / STRENGTHS);
                out = Math.max(0, Math.min(GradientSettings.BANDS, out));
                BlockPos ground = new BlockPos(x, here[1], z);
                if (out == GradientSettings.BANDS && touchesSandy(world, x, z, here[1])) {
                    out = GradientSettings.BANDS - 1;
                }
                int existing = rank(world.getBlockState(ground));
                if (existing < 0) {
                    continue;
                }
                if (existing != out) {
                    set(world, stroke, ground, (out == GradientSettings.BANDS ? ModBlocks.GRASS_BLOCK : block(out)).getDefaultState());
                    if (out < BUFFERED) {
                        buffer(world, stroke, x, z, here[1], false);
                    }
                    // Short grass and other plants belong on the plain grass block only.
                    BlockState over = world.getBlockState(ground.up());
                    if (out < GradientSettings.BANDS && !over.isAir() && over.getFluidState().isEmpty()
                            && over.getCollisionShape(world, ground.up()).isEmpty()) {
                        set(world, stroke, ground.up(), Blocks.AIR.getDefaultState());
                    }
                }
                tuft(world, stroke, ground, settings.get(GradientSettings.BLEND_TUFTS));
            }
        }
    }

    /**
     * Short grass on a column whose ground is the grass block with nothing on it. The same
     * columns are picked every time, so going over a stroke again adds no more than the
     * percentage asks for.
     */
    private static void tuft(ServerWorld world, Stroke stroke, BlockPos ground, int percent) {
        if (world.getBlockState(ground).isOf(ModBlocks.GRASS_BLOCK) && world.getBlockState(ground.up()).isAir()
                && (noise(ground.getX() + 7919, ground.getZ() - 104729) + 1) * 50 < percent) {
            set(world, stroke, ground.up(), ModBlocks.BABYLON_SHORT_GRASS.getDefaultState());
        }
    }

    /**
     * Blend: how sandy a column was before the stroke, 0 to 5, and the height of its ground.
     * Null if it has no ground in reach or its ground is not one of the brush's blocks.
     */
    private static int[] found(ServerWorld world, Stroke stroke, int x, int z, int nearY) {
        long key = HousePaint.key(x, z);
        int[] found = stroke.found.get(key);
        if (found == null) {
            BlockPos ground = surface(world, x, z, nearY);
            found = NO_GROUND;
            if (ground != null) {
                BlockState before = stroke.original.get(ground);
                found = new int[] { rank(before != null ? before : world.getBlockState(ground)), ground.getY() };
            }
            stroke.found.put(key, found);
        }
        return found[0] < 0 ? null : found;
    }

    /** Whether one of the eight columns round this one is sand, grass_four or grass_three, which the grass block may not touch. */
    private static boolean touchesSandy(ServerWorld world, int x, int z, int nearY) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos ground = dx == 0 && dz == 0 ? null : surface(world, x + dx, z + dz, nearY);
                if (ground != null) {
                    int rank = rank(world.getBlockState(ground));
                    if (rank >= 0 && rank < BUFFERED) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** A number from -1 to 1 that changes smoothly over about three blocks, so scattered blocks come in small clumps. */
    private static double clump(int x, int z) {
        int ix = Math.floorDiv(x, 3), iz = Math.floorDiv(z, 3);
        double fx = (x - ix * 3) / 3.0, fz = (z - iz * 3) / 3.0;
        double near = corner(ix, iz) + (corner(ix + 1, iz) - corner(ix, iz)) * fx;
        double far = corner(ix, iz + 1) + (corner(ix + 1, iz + 1) - corner(ix, iz + 1)) * fx;
        return near + (far - near) * fz;
    }

    private static double corner(int ix, int iz) {
        return noise(ix + 40009, iz - 70001);
    }

    /**
     * The band of a road at {@code distance} from the middle of the stroke, or -1 beyond its
     * edge. {@code pairs} is {@link GradientSettings#roadPairs()}.
     *
     * <p>Where both grasses of a pair have a block or more of width they lie side by side.
     * Where one has less, the two are mixed across the whole pair instead, each column picking
     * one of them, with the pair's outermost grass more likely towards its own side. A column
     * picks the same way every time, and nearer the middle of the road it can only pick the
     * sandier of the two, so the many dabs of a stroke agree with each other.
     */
    private static int roadBand(double[] pairs, double distance, int x, int z) {
        double from = 0.5 + pairs[0]; // so a reach of 0 is still a line of sand one block wide
        if (distance < from) {
            return 0;
        }
        for (int pair = 0; pair < 2; pair++) {
            double width = pairs[1 + pair * 2], share = pairs[2 + pair * 2];
            if (distance < from + width) {
                // How far across the pair, counted from the side its outermost grass is on.
                double across = (distance - from) / width;
                if (pair == 1) {
                    across = 1 - across;
                }
                boolean outermost;
                if (share * width >= 1 && (1 - share) * width >= 1) {
                    outermost = across < share;
                } else {
                    double chance = share <= 0.5 ? 2 * share * (1 - across) : 1 - 2 * (1 - share) * across;
                    outermost = (noise(x * 31 + 17, z * 17 - 5) + 1) / 2 < chance;
                }
                return pair == 0 ? (outermost ? 1 : 2) : (outermost ? 4 : 3);
            }
            from += width;
        }
        return -1;
    }

    /**
     * The brush marks the outer edge of the bank. From there towards the nearest sand or water
     * go grass_one, grass_two, grass_three and grass_four, and whatever is left between them
     * and the shore becomes sand. False if there is no shore in reach.
     */
    private static boolean river(ServerWorld world, Stroke stroke, GradientSettings settings, BlockPos at) {
        if (isShore(world, at.getX(), at.getZ(), at.getY())) {
            return true; // the brush is on the beach itself
        }
        BlockPos shore = nearestShore(world, at, settings.get(GradientSettings.RIVER_REACH));
        if (shore == null) {
            return false;
        }
        double length = Math.hypot(shore.getX() - at.getX(), shore.getZ() - at.getZ());
        double ux = (shore.getX() - at.getX()) / length, uz = (shore.getZ() - at.getZ()) / length;
        // From the brush inwards: grass_one first, grass_four last.
        double[] edge = new double[GradientSettings.BANDS];
        double sum = 0;
        for (int band = GradientSettings.BANDS - 1; band >= 1; band--) {
            sum += settings.get(GradientSettings.RIVER_WIDTH + band - 1);
            edge[band] = sum;
        }
        double rough = settings.roughness();
        double side = settings.get(GradientSettings.RIVER_BRUSH) + 0.5;
        int reach = (int) Math.ceil(length + side) + 1;

        for (int x = at.getX() - reach; x <= at.getX() + reach; x++) {
            for (int z = at.getZ() - reach; z <= at.getZ() + reach; z++) {
                double dx = x - at.getX(), dz = z - at.getZ();
                double along = dx * ux + dz * uz;
                if (along < -0.5 || along > length + 1 || Math.abs(dx * uz - dz * ux) > side) {
                    continue;
                }
                double distance = Math.max(0, along + noise(x, z) * rough);
                int band = 0;
                for (int b = GradientSettings.BANDS - 1; b >= 1; b--) {
                    if (distance < edge[b]) {
                        band = b;
                        break;
                    }
                }
                int nearY = (int) Math.round(at.getY() + (shore.getY() - at.getY()) * Math.max(0, Math.min(1, along / length)));
                apply(world, stroke, settings, x, z, nearY, band);
            }
        }
        return true;
    }

    /** The nearest column to {@code at}, within {@code reach}, whose surface is sand or water. */
    private static BlockPos nearestShore(ServerWorld world, BlockPos at, int reach) {
        BlockPos best = null;
        double bestSq = Double.MAX_VALUE;
        for (int ring = 1; ring <= reach; ring++) {
            if (best != null && ring * (double) ring > bestSq) {
                break; // nothing in a wider ring can be nearer
            }
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring || dx * dx + dz * dz >= bestSq || dx * dx + dz * dz > reach * reach) {
                        continue;
                    }
                    BlockPos ground = surface(world, at.getX() + dx, at.getZ() + dz, at.getY());
                    if (ground != null && isShore(world.getBlockState(ground))) {
                        best = ground;
                        bestSq = dx * dx + dz * dz;
                    }
                }
            }
        }
        return best;
    }

    private static boolean isShore(ServerWorld world, int x, int z, int nearY) {
        BlockPos ground = surface(world, x, z, nearY);
        return ground != null && isShore(world.getBlockState(ground));
    }

    private static boolean isShore(BlockState state) {
        return !state.getFluidState().isEmpty() || state.isOf(ModBlocks.SAND) || state.isOf(Blocks.SAND);
    }

    /** Gives one column its band, if the rules allow it. */
    private static void apply(ServerWorld world, Stroke stroke, GradientSettings settings, int x, int z, int nearY, int band) {
        long key = HousePaint.key(x, z);
        Integer given = stroke.band.get(key);
        if (given != null && given <= band) {
            return; // this stroke has already made it at least as sandy
        }
        BlockPos ground = surface(world, x, z, nearY);
        if (ground == null) {
            return;
        }
        int existing = rank(world.getBlockState(ground));
        if (existing < 0 || existing == band) {
            return;
        }
        // What the stroke itself painted may always be made sandier. The rules are for the
        // ground as the stroke found it.
        if (given == null && existing < GradientSettings.BANDS
                && (settings.onlySandier() && existing < band || settings.keeps(band, existing))) {
            return;
        }
        set(world, stroke, ground, block(band).getDefaultState());
        stroke.band.put(key, band);
        if (band < BUFFERED) {
            buffer(world, stroke, x, z, ground.getY(), true);
        }
        // Short grass and other plants belong on the plain grass block only.
        BlockState over = world.getBlockState(ground.up());
        if (!over.isAir() && over.getFluidState().isEmpty() && over.getCollisionShape(world, ground.up()).isEmpty()) {
            set(world, stroke, ground.up(), Blocks.AIR.getDefaultState());
        }
    }

    /**
     * Gives one column its grassify band, if the rules allow it. Band 0 is the grass block, 4
     * is grass_four: the other way round from how sandy the block is.
     */
    private static void applyGrass(ServerWorld world, Stroke stroke, GradientSettings settings, int x, int z, int nearY, int band) {
        long key = HousePaint.key(x, z);
        Integer given = stroke.band.get(key);
        if (given != null && given <= band) {
            return; // this stroke has already made it at least as green
        }
        BlockPos ground = surface(world, x, z, nearY);
        if (ground == null) {
            return;
        }
        int target = GradientSettings.BANDS - band;
        BlockState found = world.getBlockState(ground);
        int existing = rank(found);
        if (existing < 0) {
            return;
        }
        // What the stroke itself painted may always be made greener. The rules are for the
        // ground as the stroke found it.
        if (existing == target || given == null && (settings.onlyGreener() && existing > target || settings.grassKeeps(band, existing))) {
            // Grass block that was there already and stays gets the short grass it is missing.
            tuft(world, stroke, ground, settings.get(GradientSettings.GRASS_TUFTS));
            return;
        }
        set(world, stroke, ground, (band == 0 ? ModBlocks.GRASS_BLOCK : block(target)).getDefaultState());
        stroke.band.put(key, band);
        BlockPos above = ground.up();
        BlockState over = world.getBlockState(above);
        if (band == 0) {
            // The same columns get short grass every time, so going over a stroke again adds no more.
            if (over.isAir() && (noise(x + 7919, z - 104729) + 1) * 50 < settings.get(GradientSettings.GRASS_TUFTS)) {
                set(world, stroke, above, ModBlocks.BABYLON_SHORT_GRASS.getDefaultState());
            }
        } else if (!over.isAir() && over.getFluidState().isEmpty() && over.getCollisionShape(world, above).isEmpty()) {
            // Short grass and other plants belong on the plain grass block only.
            set(world, stroke, above, Blocks.AIR.getDefaultState());
        }
    }

    /**
     * Turns the plain grass block into grass_one in the eight columns round a column that has
     * just been made sand, grass_four or grass_three. The grass block's overlay reaches too far
     * over those three to look right beside them, so it is never left touching one, even where
     * that means painting a block outside the width of the brush. {@code mark} records those
     * columns as painted by the stroke, which blend does not want.
     */
    private static void buffer(ServerWorld world, Stroke stroke, int x, int z, int nearY, boolean mark) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos ground = dx == 0 && dz == 0 ? null : surface(world, x + dx, z + dz, nearY);
                if (ground == null || !world.getBlockState(ground).isOf(ModBlocks.GRASS_BLOCK)) {
                    continue;
                }
                set(world, stroke, ground, ModBlocks.GRASS_ONE.getDefaultState());
                if (mark) {
                    stroke.band.putIfAbsent(HousePaint.key(x + dx, z + dz), GradientSettings.BANDS - 1);
                }
                // Short grass and other plants belong on the plain grass block only.
                BlockState over = world.getBlockState(ground.up());
                if (!over.isAir() && over.getFluidState().isEmpty() && over.getCollisionShape(world, ground.up()).isEmpty()) {
                    set(world, stroke, ground.up(), Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    /** How sandy a block is, 0 for sand to 4 for grass_one, 5 for ground with no sand in it, or -1 if the brush leaves it alone. */
    private static int rank(BlockState state) {
        for (int band = 0; band < GradientSettings.BANDS; band++) {
            if (state.isOf(block(band))) {
                return band;
            }
        }
        return state.isOf(ModBlocks.GRASS_BLOCK) || state.isOf(ModBlocks.COARSE_DIRT) ? GradientSettings.BANDS : -1;
    }

    private static Block block(int band) {
        return switch (band) {
            case 0 -> ModBlocks.SAND;
            case 1 -> ModBlocks.GRASS_FOUR;
            case 2 -> ModBlocks.GRASS_THREE;
            case 3 -> ModBlocks.GRASS_TWO;
            default -> ModBlocks.GRASS_ONE;
        };
    }

    /**
     * The top block of the ground in a column, looking up and down from {@code nearY}. Plants
     * and anything else that can be walked through do not count as ground; water does. Null if
     * the ground is more than {@link #CLIMB} blocks away, as under a wall or over a cliff.
     */
    private static BlockPos surface(ServerWorld world, int x, int z, int nearY) {
        BlockPos.Mutable pos = new BlockPos.Mutable(x, nearY, z);
        if (isOpen(world, pos)) {
            for (int i = 0; i < CLIMB; i++) {
                pos.move(0, -1, 0);
                if (!isOpen(world, pos)) {
                    return pos.toImmutable();
                }
            }
            return null;
        }
        for (int i = 0; i <= CLIMB; i++) {
            pos.move(0, 1, 0);
            if (isOpen(world, pos)) {
                return pos.down();
            }
        }
        return null;
    }

    private static boolean isOpen(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && state.getCollisionShape(world, pos).isEmpty();
    }

    /** The same number from -1 to 1 for a column every time, so going over a stroke again does not eat at its edges. */
    private static double noise(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h & 0xFFFF) / 32767.5 - 1;
    }

    private static void set(ServerWorld world, Stroke stroke, BlockPos pos, BlockState state) {
        stroke.original.putIfAbsent(pos, world.getBlockState(pos));
        world.setBlockState(pos, state, QUIET);
    }

    /**
     * Left click: a doorway of the chosen type in the house wall the brush is aimed
     * at, wherever up the wall that is (see {@link BrushDoor}). It counts as a stroke, so
     * Ctrl+Z takes it back, windows and all.
     */
    public static void door(ServerPlayerEntity player, ServerWorld world, BlockPos pos, int type) {
        BrushDoor.Result result = BrushDoor.at(world, pos, type);
        if (result.blocks() != null) {
            ArrayDeque<Stroke> list = REMEMBERED.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
            Stroke stroke = new Stroke();
            stroke.dimension = world.getRegistryKey();
            stroke.lastTick = world.getServer().getTicks() - STROKE_GAP - 1; // the next dab starts a stroke of its own
            list.addFirst(stroke);
            while (list.size() > MAX_REMEMBERED) {
                list.pollLast();
            }
            for (Map.Entry<BlockPos, BlockState> entry : result.blocks().entrySet()) {
                set(world, stroke, entry.getKey(), entry.getValue());
            }
        }
        tell(player, result.message());
    }

    /** Ctrl+Z: takes back the player's last stroke that changed anything. */
    public static void undoLast(ServerPlayerEntity player) {
        ArrayDeque<Stroke> list = REMEMBERED.get(player.getUuid());
        while (list != null && !list.isEmpty()) {
            Stroke stroke = list.pollFirst();
            ServerWorld world = player.getServer().getWorld(stroke.dimension);
            if (stroke.original.isEmpty() || world == null) {
                continue;
            }
            for (Map.Entry<BlockPos, BlockState> entry : stroke.original.entrySet()) {
                world.setBlockState(entry.getKey(), entry.getValue(), QUIET);
            }
            tell(player, "Stroke undone.");
            return;
        }
        tell(player, "No stroke to undo.");
    }

    private static void tell(ServerPlayerEntity player, String message) {
        player.sendMessage(Text.literal(message).formatted(Formatting.GOLD), true);
    }
}
