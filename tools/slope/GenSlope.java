import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes the models, blockstates and item models of the slope blocks (see SlopeBlock).
 * Run from the repository root: java tools/slope/GenSlope.java
 *
 * To give another block slopes, add it to MATERIALS with the textures its own models use, run
 * this, and register <name>_slope and <name>_slope_upper in ModBlocks.
 *
 * Every model is written once for each of the four ways it can be turned, instead of being
 * turned by the blockstate. That keeps the texture on top lying the way it lies on the full
 * block next to it, which matters for brick floors laid in one direction.
 */
public class GenSlope {
    static final String ASSETS = "src/main/resources/assets/babylonmod/";

    /**
     * A block with slopes: its name, the textures of its top, sides and bottom, and how often
     * each of its numbered texture variants comes up. Variant 0 has no number, variant 3 is
     * the texture name with 3 on the end.
     */
    static final class Material {
        final String name, top, side, bottom;
        final int[] weights;

        Material(String name, String top, String side, String bottom, int... weights) {
            this.name = name;
            this.top = top;
            this.side = side;
            this.bottom = bottom;
            this.weights = weights;
        }

        String name() {
            return name;
        }

        String top() {
            return top;
        }

        String side() {
            return side;
        }

        String bottom() {
            return bottom;
        }

        int[] weights() {
            return weights;
        }
    }

    static final Material[] MATERIALS = {
            new Material("breccia_dull", "breccia_dull_top", "breccia_dull", "breccia_dull_bottom", 30, 15, 15, 15, 15, 15),
            new Material("breccia_bright", "breccia_bright_top", "breccia_bright", "breccia_bright_bottom", 30, 15, 15, 15, 15, 10),
            new Material("limestone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", 40, 5, 5, 10, 10, 5, 10, 15),
            new Material("baked_brick_floor_eastwest", "baked_brick_floor_eastwest", "sandstone", "baked_brick_floor_eastwest", 50, 20, 15, 15),
            new Material("baked_brick_floor_northsouth", "baked_brick_floor_northsouth", "sandstone", "baked_brick_floor_northsouth", 25, 25, 25, 25),
    };

    static final String[] SHAPES = { "straight", "inner", "outer" };

    public static void main(String[] args) throws Exception {
        for (Material material : MATERIALS) {
            String name = material.name();
            for (int v = 0; v < material.weights().length; v++) {
                String suffix = v == 0 ? "" : "" + v;
                write("models/block/slope/" + name + suffix + ".mtl",
                        "newmtl top\nmap_Kd babylonmod:block/" + material.top() + suffix
                                + "\nnewmtl side\nmap_Kd babylonmod:block/" + material.side() + suffix
                                + "\nnewmtl bottom\nmap_Kd babylonmod:block/" + material.bottom() + suffix + "\n");
                for (boolean upper : new boolean[] { false, true }) {
                    for (String shape : SHAPES) {
                        for (int turn = 0; turn < 4; turn++) {
                            String model = name + "_slope" + (upper ? "_upper" : "") + "_" + shape + turn * 90 + suffix;
                            write("models/block/slope/" + model + ".obj", obj(name + suffix, shape, upper, turn));
                            write("models/block/slope/" + model + ".json", "{\n  \"loader\": \"forge:obj\",\n  \"flip_v\": true,\n"
                                    + "  \"ambientocclusion\": true,\n  \"parent\": \"special-model-loader:builtin/obj\",\n"
                                    // Special Model Loader reads only a top-level "particle"; textures.particle is ignored
                                    + "  \"particle\": \"babylonmod:block/" + material.top() + suffix + "\",\n"
                                    + "  \"model\": \"babylonmod:models/block/slope/" + model + ".obj\",\n"
                                    + "  \"textures\": {\n    \"particle\": \"babylonmod:block/" + material.top() + suffix + "\"\n  }\n}\n");
                        }
                    }
                }
            }
            for (boolean upper : new boolean[] { false, true }) {
                String block = name + "_slope" + (upper ? "_upper" : "");
                write("blockstates/" + block + ".json", blockstate(block, material.weights()));
                write("models/item/" + block + ".json", "{ \"parent\": \"babylonmod:block/slope/" + block + "_straight0\" }\n");
            }
        }
    }

    static void write(String path, String text) throws Exception {
        File file = new File(ASSETS + path);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    // ---- blockstates: the quarter turns vanilla stairs use, whose models also climb to the east

    static String blockstate(String block, int[] weights) {
        String[] facings = { "east", "south", "west", "north" };
        List<String> entries = new ArrayList<>();
        for (int f = 0; f < 4; f++) {
            for (String half : new String[] { "bottom", "top" }) {
                for (String shape : new String[] { "straight", "inner_left", "inner_right", "outer_left", "outer_right" }) {
                    boolean top = half.equals("top");
                    int turn = f * 90;
                    if (shape.endsWith("_left") && !top) {
                        turn += 270;
                    } else if (shape.endsWith("_right") && top) {
                        turn += 90;
                    }
                    turn %= 360;
                    String model = shape.equals("straight") ? "straight" : shape.substring(0, 5);
                    StringBuilder list = new StringBuilder();
                    for (int v = 0; v < weights.length; v++) {
                        // The right way up, the model already turned that way; upside down, the blockstate turns it.
                        list.append(v == 0 ? "" : ",\n").append("      { \"model\": \"babylonmod:block/slope/").append(block)
                                .append('_').append(model).append(top ? 0 : turn).append(v == 0 ? "" : "" + v).append('"');
                        if (top) {
                            list.append(", \"x\": 180");
                            if (turn != 0) {
                                list.append(", \"y\": ").append(turn);
                            }
                        }
                        list.append(", \"weight\": ").append(weights[v]).append(" }");
                    }
                    entries.add("    \"facing=" + facings[f] + ",half=" + half + ",shape=" + shape + "\": [\n" + list + "\n    ]");
                }
            }
        }
        return "{\n  \"variants\": {\n" + String.join(",\n", entries) + "\n  }\n}\n";
    }

    // ---- the models: before turning, all climb to the east, and a corner also climbs to the south

    static double height(String shape, boolean upper, double x, double z) {
        double climb = shape.equals("straight") ? x : shape.equals("inner") ? Math.max(x, z) : Math.min(x, z);
        return (upper ? 0.5 : 0) + climb / 2;
    }

    static final class Mesh {
        final StringBuilder v = new StringBuilder(), vt = new StringBuilder(), vn = new StringBuilder();
        final StringBuilder[] faces = { new StringBuilder(), new StringBuilder(), new StringBuilder() };
        /** Quarter turns clockwise seen from above, the way a blockstate's y turns a model. */
        final int turn;
        int count, normals;

        Mesh(int turn) {
            this.turn = turn;
        }

        /** Turns x and z about the middle of the block; with {@code vector} about the origin. */
        double[] turned(double[] p, boolean vector) {
            double x = p[0], z = p[2];
            for (int i = 0; i < turn; i++) {
                double was = x;
                x = vector ? -z : 1 - z;
                z = was;
            }
            double[] result = p.clone();
            result[0] = x;
            result[2] = z;
            return result;
        }

        /**
         * A face of three or four corners, given as it is before turning. Each corner is x, y,
         * z, u, v. {@code out} is roughly the way it faces. The top and the bottom take their
         * texture from where they end up, with north at the top of the texture.
         */
        void face(int material, double[] out, double[]... corners) {
            out = turned(out, true);
            double[][] c = new double[corners.length][];
            for (int i = 0; i < corners.length; i++) {
                c[i] = turned(corners[i], false);
                if (material != 1) {
                    c[i][3] = c[i][0];
                    c[i][4] = material == 0 ? 1 - c[i][2] : c[i][2];
                }
            }
            double[] a = c[0], b = c[1], d = c[2];
            double[] n = { (b[1] - a[1]) * (d[2] - a[2]) - (b[2] - a[2]) * (d[1] - a[1]),
                    (b[2] - a[2]) * (d[0] - a[0]) - (b[0] - a[0]) * (d[2] - a[2]),
                    (b[0] - a[0]) * (d[1] - a[1]) - (b[1] - a[1]) * (d[0] - a[0]) };
            double length = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            if (length < 1e-9) {
                return;
            }
            boolean flip = n[0] * out[0] + n[1] * out[1] + n[2] * out[2] < 0;
            double sign = flip ? -1 : 1;
            vn.append(String.format(Locale.ROOT, "vn %.4f %.4f %.4f\n", sign * n[0] / length, sign * n[1] / length, sign * n[2] / length));
            normals++;
            StringBuilder line = new StringBuilder("f");
            for (int i = 0; i < c.length; i++) {
                double[] p = c[flip ? c.length - 1 - i : i];
                v.append(String.format(Locale.ROOT, "v %.6f %.6f %.6f\n", p[0], p[1], p[2]));
                vt.append(String.format(Locale.ROOT, "vt %.6f %.6f\n", p[3], p[4]));
                count++;
                line.append(' ').append(count).append('/').append(count).append('/').append(normals);
            }
            faces[material].append(line).append('\n');
        }
    }

    static String obj(String mtl, String shape, boolean upper, int turn) {
        Mesh mesh = new Mesh(turn);
        double[] up = { 0, 1, 0 };
        if (shape.equals("straight")) {
            mesh.face(0, up, top(shape, upper, 0, 0), top(shape, upper, 0, 1), top(shape, upper, 1, 1), top(shape, upper, 1, 0));
        } else {
            mesh.face(0, up, top(shape, upper, 0, 0), top(shape, upper, 1, 1), top(shape, upper, 1, 0));
            mesh.face(0, up, top(shape, upper, 0, 0), top(shape, upper, 0, 1), top(shape, upper, 1, 1));
        }
        mesh.face(2, new double[] { 0, -1, 0 }, new double[] { 0, 0, 0, 0, 0 }, new double[] { 1, 0, 0, 0, 0 },
                new double[] { 1, 0, 1, 0, 0 }, new double[] { 0, 0, 1, 0, 0 });
        // The four sides, each from one corner of the block to the next.
        double[][] edges = { { 0, 0, 1, 0, 0, 0, -1 }, { 1, 0, 1, 1, 1, 0, 0 }, { 1, 1, 0, 1, 0, 0, 1 }, { 0, 1, 0, 0, -1, 0, 0 } };
        for (double[] e : edges) {
            double h0 = height(shape, upper, e[0], e[1]), h1 = height(shape, upper, e[2], e[3]);
            List<double[]> corners = new ArrayList<>();
            corners.add(new double[] { e[0], 0, e[1], 1, 0 });
            corners.add(new double[] { e[2], 0, e[3], 0, 0 });
            if (h1 > 0) {
                corners.add(new double[] { e[2], h1, e[3], 0, h1 });
            }
            if (h0 > 0) {
                corners.add(new double[] { e[0], h0, e[1], 1, h0 });
            }
            if (corners.size() >= 3) {
                mesh.face(1, new double[] { e[4], e[5], e[6] }, corners.toArray(new double[0][]));
            }
        }
        return "# A slope" + (shape.equals("straight") ? "" : ", " + shape + " corner") + ", turned " + turn * 90
                + " degrees. Written by tools/slope/GenSlope.java\nmtllib " + mtl + ".mtl\no slope\n" + mesh.v + mesh.vt + mesh.vn
                + "s off\nusemtl top\n" + mesh.faces[0] + "usemtl side\n" + mesh.faces[1] + "usemtl bottom\n" + mesh.faces[2];
    }

    static double[] top(String shape, boolean upper, double x, double z) {
        return new double[] { x, height(shape, upper, x, z), z, 0, 0 };
    }
}
