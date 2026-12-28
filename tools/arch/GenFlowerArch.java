import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import javax.imageio.ImageIO;

/**
 * Makes everything the lapis flower arch block draws with: the band of flowers bent over the
 * triple arch and the five arch, cut into one texture per block, and a model for each.
 *
 * Run from the project folder: java tools/arch/GenFlowerArch.java
 *
 * The two arch shapes and the order of their parts are repeated in FlowerArchBlock, and have to
 * stay the same in both.
 */
public class GenFlowerArch {
    static final int B = 32, N = 4000;
    static final String ASSETS = "src/main/resources/assets/babylonmod/";
    static final String BRICK = "babylonmod:block/lapis_brick_match_sandstone";

    /** Top row first. X is a part of the arch, O is the opening, a dot is ordinary wall. */
    static final String[] FIVE = { ".XXXXX.", "XXXXXXX", "XXOOOXX", "XXOOOXX", "XOOOOOX" };
    static final String[] TRIPLE = { ".XXX.", "XXXXX", "XXOXX", "XOOOX" };

    static BufferedImage flower, brick, daisy;
    static int part = 0;
    /** Set while drawing the arches whose band runs straight down at its ends instead of turning outward. */
    static boolean straight = false;
    /** Set while drawing the half of a straight ended arch to the viewer's right. */
    static boolean far = false;
    /** How far across the lapis brick is slid so its joints fall where the flower block's do. */
    static final int SLIDE = Integer.getInteger("slide", 31);
    /** Where the first daisy of the flower block sits in its texture. */
    static int daisyX, daisyY;
    /** What a block of a facade looks like until its arch is whole: unlike the glazed brick it is laid over. */
    static final String LOOSE = "babylonmod:block/glazed_bricks_animal_bottom";
    static StringBuilder states = new StringBuilder(), facadeStates = new StringBuilder();

    public static void main(String[] args) throws Exception {
        flower = ImageIO.read(new File(ASSETS + "textures/block/glazed_bricks_flower.png"));
        brick = ImageIO.read(new File(ASSETS + "textures/block/lapis_brick_match_sandstone.png"));
        cutDaisy();
        Files.createDirectories(Path.of(ASSETS + "textures/block/flower_arch"));
        Files.createDirectories(Path.of(ASSETS + "models/block/flower_arch"));

        write("models/block/flower_arch/cube.json", "{\n"
                + "  \"parent\": \"minecraft:block/block\",\n"
                + "  \"textures\": { \"particle\": \"" + BRICK + "\", \"side\": \"" + BRICK + "\" },\n"
                + "  \"elements\": [\n    {\n      \"from\": [0, 0, 0],\n      \"to\": [16, 16, 16],\n      \"faces\": {\n"
                + "        \"north\": { \"uv\": [0, 0, 16, 16], \"texture\": \"#face\", \"cullface\": \"north\" },\n"
                + "        \"south\": { \"uv\": [16, 0, 0, 16], \"texture\": \"#face\", \"cullface\": \"south\" },\n"
                + "        \"east\": { \"texture\": \"#side\", \"cullface\": \"east\" },\n"
                + "        \"west\": { \"texture\": \"#side\", \"cullface\": \"west\" },\n"
                + "        \"up\": { \"texture\": \"#side\", \"cullface\": \"up\" },\n"
                + "        \"down\": { \"texture\": \"#side\", \"cullface\": \"down\" }\n"
                + "      }\n    }\n  ]\n}\n");
        write("models/block/flower_arch/part_0.json", "{\n  \"parent\": \"babylonmod:block/flower_arch/cube\",\n"
                + "  \"textures\": { \"face\": \"" + BRICK + "\" }\n}\n");
        // The facade: the same band as a thin sheet a little in front of the wall behind it.
        write("models/block/flower_arch/panel.json", "{\n"
                + "  \"parent\": \"minecraft:block/block\",\n"
                + "  \"textures\": { \"particle\": \"" + BRICK + "\" },\n"
                + "  \"elements\": [\n    {\n      \"from\": [0, 0, 15.5],\n      \"to\": [16, 16, 15.5],\n      \"faces\": {\n"
                + "        \"north\": { \"uv\": [0, 0, 16, 16], \"texture\": \"#face\" }\n"
                + "      }\n    }\n  ]\n}\n");
        write("models/block/flower_arch/facade_0.json", "{\n  \"parent\": \"babylonmod:block/flower_arch/panel\",\n"
                + "  \"textures\": { \"face\": \"" + LOOSE + "\" }\n}\n");
        write("models/block/flower_arch/straight_0.json", "{\n  \"parent\": \"babylonmod:block/flower_arch/panel\",\n"
                + "  \"textures\": { \"face\": \"" + LOOSE + "\" }\n}\n");
        variants(0);

        BufferedImage five = arch(FIVE, 2.5, 2.5);
        BufferedImage triple = arch(TRIPLE, 1.5, 1.33);
        String body = states.toString();
        write("blockstates/lapis_flower_arch.json", "{\n  \"variants\": {\n" + body.substring(0, body.length() - 2) + "\n  }\n}\n");
        // The item shows the crown of the five arch.
        write("models/item/lapis_flower_arch.json", "{\n  \"parent\": \"babylonmod:block/flower_arch/part_20\"\n}\n");
        String facade = facadeStates.toString();
        write("blockstates/lapis_flower_arch_facade.json",
                "{\n  \"variants\": {\n" + facade.substring(0, facade.length() - 2) + "\n  }\n}\n");
        write("models/item/lapis_flower_arch_facade.json", "{\n  \"parent\": \"minecraft:item/generated\",\n"
                + "  \"textures\": { \"layer0\": \"babylonmod:block/flower_arch/facade_20\" }\n}\n");
        preview(triple, five);

        // The same two arches again with straight ends, as facades only, and the upright band that
        // carries on down from them.
        straight = true;
        part = 0;
        BufferedImage five2 = arch(FIVE, 2.5, 2.5);
        BufferedImage triple2 = arch(TRIPLE, 1.5, 1.33);
        write("blockstates/lapis_flower_arch_straight_facade.json", "{\n  \"variants\": {\n"
                + facade.substring(0, facade.length() - 2).replace("flower_arch/facade_", "flower_arch/straight_") + "\n  }\n}\n");
        write("models/item/lapis_flower_arch_straight_facade.json", "{\n  \"parent\": \"minecraft:item/generated\",\n"
                + "  \"textures\": { \"layer0\": \"babylonmod:block/flower_arch/straight_20\" }\n}\n");
        // The upright block: the flower block's own textures, every variant, turned a quarter turn
        // so that what was their left end is at the bottom.
        String name = "glazed_bricks_flower_vertical";
        int[] weights = { 40, 5, 5, 10, 10, 5, 10, 15 };
        BufferedImage[] upright = new BufferedImage[weights.length];
        StringBuilder models = new StringBuilder();
        for (int i = 0; i < weights.length; i++) {
            String tag = i == 0 ? "" : "" + i;
            BufferedImage flat = ImageIO.read(new File(ASSETS + "textures/block/glazed_bricks_flower" + tag + ".png"));
            upright[i] = new BufferedImage(B, B, BufferedImage.TYPE_INT_ARGB);
            for (int py = 0; py < B; py++) {
                for (int px = 0; px < B; px++) {
                    upright[i].setRGB(px, py, flat.getRGB(B - 1 - py, px));
                }
            }
            ImageIO.write(upright[i], "png", new File(ASSETS + "textures/block/" + name + tag + ".png"));
            write("models/block/walls/" + name + tag + ".json", "{\n  \"parent\": \"minecraft:block/cube_all\",\n"
                    + "  \"textures\": {\n    \"all\": \"babylonmod:block/" + name + tag + "\"\n  }\n}\n");
            models.append("      { \"model\": \"babylonmod:block/walls/").append(name).append(tag)
                    .append("\", \"weight\": ").append(weights[i]).append(i < weights.length - 1 ? " },\n" : " }\n");
        }
        write("blockstates/" + name + ".json", "{\n  \"variants\": {\n    \"\": [\n" + models + "    ]\n  }\n}\n");
        write("models/item/" + name + ".json", "{\n  \"parent\": \"babylonmod:block/walls/" + name + "\"\n}\n");
        previewStraight(new BufferedImage[] { triple2, five2 }, new double[] { 1.5, 2.5 }, new double[] { 1.33, 2.5 }, upright);
        System.out.println(part + " parts");
    }

    static void write(String file, String text) throws IOException {
        Files.write(Path.of(ASSETS + file), text.getBytes(StandardCharsets.UTF_8));
    }

    static void variants(int n) {
        String[] facing = { "north", "east", "south", "west" };
        for (int i = 0; i < 4; i++) {
            states.append("    \"facing=").append(facing[i]).append(",part=").append(n)
                    .append("\": { \"model\": \"babylonmod:block/flower_arch/part_").append(n).append("\"")
                    .append(i == 0 ? "" : ", \"y\": " + i * 90).append(" },\n");
            facadeStates.append("    \"facing=").append(facing[i]).append(",part=").append(n)
                    .append("\": { \"model\": \"babylonmod:block/flower_arch/facade_").append(n).append("\"")
                    .append(i == 0 ? "" : ", \"y\": " + i * 90).append(" },\n");
        }
    }

    static boolean isDaisy(int x, int y) {
        if (y < 8 || y >= 24) {
            return false;
        }
        int c = flower.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return r + g + b > 210 && r > 0.75 * b;
    }

    /** Lifts one daisy out of the flower block's texture. */
    static void cutDaisy() {
        double sx = 0, sy = 0;
        int n = 0;
        for (int y = 0; y < B; y++) {
            for (int x = 0; x < 16; x++) {
                if (isDaisy(x, y)) {
                    sx += x;
                    sy += y;
                    n++;
                }
            }
        }
        int cx = (int) Math.round(sx / n), cy = (int) Math.round(sy / n);
        daisyX = cx;
        daisyY = cy;
        daisy = new BufferedImage(13, 13, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 13; y++) {
            for (int x = 0; x < 13; x++) {
                int tx = cx - 6 + x, ty = cy - 6 + y;
                if (tx >= 0 && tx < 16 && ty >= 8 && ty < 24 && isDaisy(tx, ty)) {
                    daisy.setRGB(x, y, flower.getRGB(tx, ty));
                }
            }
        }
    }

    /** The band's own texture: the gold stripes of the flower block with plain lapis brick between them. */
    static int tex(double u, double t) {
        int v = Math.max(0, Math.min(B - 1, (int) ((1 - t) * B)));
        int x = ((int) Math.floor(u) % B + B) % B;
        if (!straight) {
            return (v < 8 || v >= 24 ? flower : brick).getRGB(x, v);
        }
        // Straight ends meet the upright flower block, which is the flower block turned on its end:
        // the same way up under both ends of the arch. So the band keeps the flower block's top
        // edge to the viewer's left all the way over, changing sides at the crown, and its bricks
        // are laid in the flower block's own staggered courses.
        if (far) {
            v = B - 1 - v;
        }
        return v < 8 || v >= 24 ? flower.getRGB(x, v) : brick.getRGB((x + SLIDE) % B, v < 16 ? v + 8 : v - 8);
    }

    /** Draws the whole front of an arch whose opening is a wide and b high from its middle, and cuts it into parts. */
    static BufferedImage arch(String[] rows, double a, double b) throws IOException {
        int wide = rows[0].length(), high = rows.length, above = high - 1;
        int w = wide * B, h = high * B;
        // Length along the middle of the band, from the foot of the arch up to its crown.
        double ma = a + 0.5, mb = b + 0.5;
        double[] len = new double[N + 1];
        for (int i = 1; i <= N; i++) {
            double p0 = Math.PI / 2 * (i - 1) / N, p1 = Math.PI / 2 * i / N;
            len[i] = len[i - 1] + Math.hypot(ma * (Math.cos(p1) - Math.cos(p0)), mb * (Math.sin(p1) - Math.sin(p0)));
        }
        double quarter = len[N], tiles = Math.round(quarter * 2) / 2.0;

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        boolean[][] band = new boolean[w][h];
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                double x = (px + 0.5) / B - wide / 2.0, y = above - (py + 0.5) / B, ax = Math.abs(x);
                boolean up = y >= 0;
                far = straight && x > 0;
                int c = brick.getRGB(px % B, py % B);
                if (up && ax * ax / (a * a) + y * y / (b * b) >= 1
                        && ax * ax / ((a + 1) * (a + 1)) + y * y / ((b + 1) * (b + 1)) < 1) {
                    double lo = 0, hi = 1;
                    for (int i = 0; i < 30; i++) {
                        double t = (lo + hi) / 2;
                        if (ax * ax / ((a + t) * (a + t)) + y * y / ((b + t) * (b + t)) > 1) {
                            lo = t;
                        } else {
                            hi = t;
                        }
                    }
                    double angle = Math.atan2(y / (b + lo), ax / (a + lo));
                    double along = len[(int) Math.min(N, Math.round(angle / (Math.PI / 2) * N))];
                    c = tex(along / quarter * tiles * B + (straight ? 0 : 4), lo);
                    band[px][py] = true;
                } else if (!up && ax >= a) {
                    // The square corner where the band turns to run along the wall.
                    double dx = ax - a, dy = -y;
                    c = straight ? tex(-dy * B, dx) : tex((dx < 1 - dy ? dy : dx) * B + 4, Math.min(dx, 1 - dy));
                    band[px][py] = true;
                }
                img.setRGB(px, py, c);
            }
        }

        // Daisies an even step apart, counted back from where the first daisy of the flower block
        // beside the corner sits, round the corner and up over the arch.
        double turn = 15 / 32.0, bend = Math.PI / 2 * turn;
        // Straight ends: on down to the first daisy of the upright block under the arch.
        double total = straight ? quarter + 1 + (B / 2 - 1 - daisyX) / (double) B : quarter + bend + (0.75 - turn);
        double count = Math.round(total / 0.5 * 2) / 2.0, step = total / count;
        Graphics2D g = img.createGraphics();
        System.out.println("opening " + a * 2 + " wide: daisies " + step * B + " pixels apart");
        for (int k = 1;; k++) {
            double s = total - k * step, x, y;
            if (s < -1e-6) {
                break;
            }
            if (s <= quarter) {
                double want = quarter - s;
                int j = 0;
                while (j < N && len[j] < want) {
                    j++;
                }
                double p = Math.PI / 2 * j / N;
                x = ma * Math.cos(p);
                y = mb * Math.sin(p);
            } else if (straight) {
                x = ma;
                y = quarter - s;
            } else if (s - quarter <= bend) {
                double p = (s - quarter) / turn;
                x = ma + turn - turn * Math.cos(p);
                y = -turn * Math.sin(p);
            } else {
                x = ma + turn + (s - quarter - bend);
                y = -turn;
            }
            // Down the straight ends the daisies stand in line with those of the upright block below.
            double nudge = straight && s > quarter ? (daisyY - B / 2) / (double) B : 0;
            stamp(g, x + nudge, y, wide, above);
            if (s > 1e-6) {
                stamp(g, -x + nudge, y, wide, above);
            }
        }

        for (int ri = high - 1; ri >= 0; ri--) {
            for (int ci = 0; ci < wide; ci++) {
                if (rows[ri].charAt(ci) != 'X') {
                    continue;
                }
                part++;
                int col = ci - wide / 2, row = above - 1 - ri;
                BufferedImage face = img.getSubimage(ci * B, ri * B, B, B);
                String name = "flower_arch/part_" + part;
                // The facade keeps the band and nothing else.
                BufferedImage sheet = new BufferedImage(B, B, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < B; y++) {
                    for (int x = 0; x < B; x++) {
                        if (band[ci * B + x][ri * B + y]) {
                            sheet.setRGB(x, y, face.getRGB(x, y));
                        }
                    }
                }
                String thin = "flower_arch/" + (straight ? "straight_" : "facade_") + part;
                ImageIO.write(sheet, "png", new File(ASSETS + "textures/block/" + thin + ".png"));
                write("models/block/" + thin + ".json", "{\n  \"parent\": \"babylonmod:block/flower_arch/panel\",\n"
                        + "  \"textures\": { \"face\": \"babylonmod:block/" + thin + "\" }\n}\n");
                if (straight) {
                    continue;
                }
                List<double[]> strips = row < 0 ? null : strips(a, b, col, row);
                variants(part);
                if (strips == null) {
                    ImageIO.write(face, "png", new File(ASSETS + "textures/block/" + name + ".png"));
                    write("models/block/" + name + ".json", "{\n  \"parent\": \"babylonmod:block/flower_arch/cube\",\n"
                            + "  \"textures\": { \"face\": \"babylonmod:block/" + name + "\" }\n}\n");
                    continue;
                }
                // A curved part: its face on the left half of the texture, plain brick on the right.
                BufferedImage both = new BufferedImage(2 * B, B, BufferedImage.TYPE_INT_ARGB);
                Graphics2D bg = both.createGraphics();
                bg.drawImage(face, 0, 0, null);
                bg.drawImage(brick, B, 0, null);
                ImageIO.write(both, "png", new File(ASSETS + "textures/block/" + name + ".png"));
                write("models/block/" + name + ".json", "{\n"
                        + "  \"loader\": \"forge:obj\",\n  \"flip_v\": true,\n"
                        + "  \"parent\": \"special-model-loader:builtin/obj\",\n"
                        + "  \"particle\": \"" + BRICK + "\",\n"
                        + "  \"model\": \"babylonmod:models/block/" + name + ".obj\",\n"
                        + "  \"textures\": {\n    \"particle\": \"" + BRICK + "\"\n  }\n}\n");
                write("models/block/" + name + ".mtl", "newmtl Material.001\nmap_Kd babylonmod:block/" + name + "\n");
                write("models/block/" + name + ".obj", obj(strips, a, b, col, row, part));
            }
        }
        return img;
    }

    static void stamp(Graphics2D g, double x, double y, int wide, int above) {
        int px = (int) Math.round((x + wide / 2.0) * B), py = (int) Math.round((above - y) * B);
        g.drawImage(daisy, px - 6, py - 6, null);
    }

    static double curve(double a, double b, double x) {
        return Math.abs(x) < a ? b * Math.sqrt(1 - x * x / (a * a)) : 0;
    }

    /**
     * The solid of a part as upright strips, each {left, right, bottom at left, bottom at right}
     * within the block, left being the viewer's left. Null if the part is a whole block.
     */
    static List<double[]> strips(double a, double b, int col, int row) {
        double x0 = col - 0.5, x1 = col + 0.5;
        if (Math.max(curve(a, b, x0), Math.max(curve(a, b, x1), col == 0 ? b : 0)) <= row + 1e-6) {
            return null;
        }
        TreeSet<Double> xs = new TreeSet<>();
        xs.add(x0);
        xs.add(x1);
        int steps = (int) Math.round(Math.PI / 2 * (a + b) / 2 / 0.2);
        for (int i = 0; i <= steps; i++) {
            double p = Math.PI / 2 * i / steps, y = b * Math.sin(p);
            if (y >= row - 1e-6 && y <= row + 1 + 1e-6) {
                xs.add(a * Math.cos(p));
                xs.add(-a * Math.cos(p));
            }
        }
        for (int edge = row; edge <= row + 1; edge++) {
            if (edge < b) {
                double x = a * Math.sqrt(1 - edge * edge / (b * b));
                xs.add(x);
                xs.add(-x);
            }
        }
        List<double[]> strips = new ArrayList<>();
        double last = Double.NaN;
        for (double x : xs) {
            if (x < x0 - 1e-9 || x > x1 + 1e-9) {
                continue;
            }
            if (!Double.isNaN(last) && x - last > 1e-4) {
                double g0 = clamp(curve(a, b, last) - row), g1 = clamp(curve(a, b, x) - row);
                if (g0 < 1 - 1e-6 || g1 < 1 - 1e-6) {
                    strips.add(new double[] { last - x0, x - x0, g0, g1 });
                }
            }
            if (Double.isNaN(last) || x - last > 1e-4) {
                last = x;
            }
        }
        return strips;
    }

    static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    static StringBuilder vs, vts, vns, fs;
    static int corners;

    /** The model of a curved part, facing north: its front is the z = 0 side and the viewer's left is x = 1. */
    static String obj(List<double[]> strips, double a, double b, int col, int row, int n) {
        vs = new StringBuilder();
        vts = new StringBuilder();
        vns = new StringBuilder();
        fs = new StringBuilder();
        corners = 0;
        double run = 0;
        for (double[] s : strips) {
            double h0 = s[0], h1 = s[1], g0 = s[2], g1 = s[3], X0 = 1 - h0, X1 = 1 - h1;
            for (int z = 0; z <= 1; z++) {
                quad(new double[][] { { X0, g0, z }, { X1, g1, z }, { X1, 1, z }, { X0, 1, z } },
                        new double[][] { face(h0, g0), face(h1, g1), face(h1, 1), face(h0, 1) }, 0, 0, z == 0 ? -1 : 1);
            }
            quad(new double[][] { { X0, 1, 0 }, { X1, 1, 0 }, { X1, 1, 1 }, { X0, 1, 1 } },
                    new double[][] { side(0, h0), side(0, h1), side(1, h1), side(1, h0) }, 0, 1, 0);
            if (g0 < 1e-6 && g1 < 1e-6) {
                quad(new double[][] { { X0, 0, 0 }, { X1, 0, 0 }, { X1, 0, 1 }, { X0, 0, 1 } },
                        new double[][] { side(0, h0), side(0, h1), side(1, h1), side(1, h0) }, 0, -1, 0);
                continue;
            }
            // The underside of the arch, facing into the opening.
            double length = Math.hypot(h1 - h0, g1 - g0);
            if (run + length > 1) {
                run = 0;
            }
            double xm = col - 0.5 + (h0 + h1) / 2, ym = row + (g0 + g1) / 2;
            quad(new double[][] { { X0, g0, 0 }, { X1, g1, 0 }, { X1, g1, 1 }, { X0, g0, 1 } },
                    new double[][] { side(0, run), side(0, run + length), side(1, run + length), side(1, run) },
                    xm / (a * a), -ym / (b * b), 0);
            run += length;
        }
        double[] first = strips.get(0), end = strips.get(strips.size() - 1);
        if (first[0] < 1e-6 && first[2] < 1 - 1e-6) {
            edge(1, first[2], 1);
        }
        if (end[1] > 1 - 1e-6 && end[3] < 1 - 1e-6) {
            edge(0, end[3], -1);
        }
        return "# Lapis flower arch, part " + n + ". Made by tools/arch/GenFlowerArch.java\n"
                + "mtllib part_" + n + ".mtl\no part_" + n + "\n" + vs + vts + vns + "usemtl Material.001\ns 0\n" + fs;
    }

    /** A flat end of the part, on the side where it meets the next block. */
    static void edge(double x, double from, int normal) {
        quad(new double[][] { { x, from, 0 }, { x, 1, 0 }, { x, 1, 1 }, { x, from, 1 } },
                new double[][] { side(0, from), side(0, 1), side(1, 1), side(1, from) }, normal, 0, 0);
    }

    static double[] face(double h, double y) {
        return new double[] { 0.002 + h * 0.496, y };
    }

    static double[] side(double across, double up) {
        return new double[] { 0.502 + across * 0.496, up };
    }

    static void quad(double[][] p, double[][] uv, double nx, double ny, double nz) {
        double ax = p[1][0] - p[0][0], ay = p[1][1] - p[0][1], az = p[1][2] - p[0][2];
        double bx = p[2][0] - p[0][0], by = p[2][1] - p[0][1], bz = p[2][2] - p[0][2];
        double cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;
        boolean flip = cx * nx + cy * ny + cz * nz < 0;
        double size = Math.sqrt(nx * nx + ny * ny + nz * nz);
        vns.append(String.format(Locale.ROOT, "vn %.4f %.4f %.4f\n", nx / size, ny / size, nz / size));
        int normal = corners / 4 + 1;
        fs.append("f");
        for (int i = 0; i < 4; i++) {
            int k = flip ? 3 - i : i;
            vs.append(String.format(Locale.ROOT, "v %.6f %.6f %.6f\n", p[k][0], p[k][1], p[k][2]));
            vts.append(String.format(Locale.ROOT, "vt %.6f %.6f\n", uv[k][0], uv[k][1]));
            corners++;
            fs.append(" ").append(corners).append("/").append(corners).append("/").append(normal);
        }
        fs.append("\n");
    }

    /** A copy with the opening blacked out, for the preview only. */
    static BufferedImage opened(BufferedImage img, double a, double b) {
        BufferedImage copy = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < img.getHeight(); py++) {
            for (int px = 0; px < img.getWidth(); px++) {
                double x = Math.abs((px + 0.5) / B - img.getWidth() / B / 2.0), y = img.getHeight() / B - 1 - (py + 0.5) / B;
                boolean open = y < 0 ? x < a : x * x / (a * a) + y * y / (b * b) < 1;
                copy.setRGB(px, py, open ? 0xFF0B0E1C : img.getRGB(px, py));
            }
        }
        return copy;
    }

    /** The straight ended arches with two of the upright blocks under each end. */
    static void previewStraight(BufferedImage[] arches, double[] a, double[] b, BufferedImage[] upright) throws IOException {
        int k = 4, gap = 24, x0 = gap;
        BufferedImage sheet = new BufferedImage((arches[0].getWidth() + arches[1].getWidth()) * k + 3 * gap,
                (arches[1].getHeight() + 2 * B) * k + 2 * gap, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(34, 34, 38));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int v = 0; v < 2; v++) {
            int w = arches[v].getWidth(), h = arches[v].getHeight() + 2 * B;
            BufferedImage all = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D ag = all.createGraphics();
            ag.drawImage(arches[v], 0, 0, null);
            for (int row = 0; row < 2; row++) {
                for (int col = 0; col < w / B; col++) {
                    ag.drawImage(col == 0 || col == w / B - 1 ? upright[(row * 3 + col + v) % upright.length] : brick, col * B, arches[v].getHeight() + row * B, null);
                }
            }
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    double x = Math.abs((px + 0.5) / B - w / B / 2.0), y = arches[v].getHeight() / B - 1 - (py + 0.5) / B;
                    if (y < 0 ? x < a[v] : x * x / (a[v] * a[v]) + y * y / (b[v] * b[v]) < 1) {
                        all.setRGB(px, py, 0xFF0B0E1C);
                    }
                }
            }
            g.drawImage(all, x0, sheet.getHeight() - gap - h * k, w * k, h * k, null);
            x0 += w * k + gap;
        }
        ImageIO.write(sheet, "png", new File("tools/arch/flower_arch_straight_preview.png"));
    }

    static void preview(BufferedImage three, BufferedImage five) throws IOException {
        int k = 4, gap = 24, top = 40;
        BufferedImage[] imgs = { opened(three, 1.5, 1.33), opened(five, 2.5, 2.5) };
        String[] names = { "Triple arch (3 across)", "Five arch (5 across)" };
        int w = five.getWidth() * k;
        BufferedImage sheet = new BufferedImage(2 * w + 3 * gap, (three.getHeight() + five.getHeight()) * k + 2 * top + 2 * gap,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(34, 34, 38));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        int y0 = gap / 2;
        for (int v = 0; v < 2; v++) {
            int iw = imgs[v].getWidth() * k, ih = imgs[v].getHeight() * k;
            for (int c = 0; c < 2; c++) {
                int x0 = gap + c * (w + gap);
                g.setColor(Color.WHITE);
                g.drawString(names[v] + (c == 1 ? "  (with block grid)" : ""), x0, y0 + 26);
                g.drawImage(imgs[v], x0, y0 + top, iw, ih, null);
                if (c == 1) {
                    g.setColor(new Color(255, 255, 255, 90));
                    for (int i = 0; i <= iw; i += B * k) {
                        g.drawLine(x0 + i, y0 + top, x0 + i, y0 + top + ih);
                    }
                    for (int i = 0; i <= ih; i += B * k) {
                        g.drawLine(x0, y0 + top + i, x0 + iw, y0 + top + i);
                    }
                }
            }
            y0 += ih + top + gap;
        }
        ImageIO.write(sheet, "png", new File("tools/arch/flower_arch_preview.png"));
    }
}
