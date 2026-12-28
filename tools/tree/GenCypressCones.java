import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adds upward-facing foliage to the hand-made cypress models. Run from the repository root:
 * java tools/tree/GenCypressCones.java
 *
 * The foliage cards of those models lean outwards towards the top, face outwards and a little
 * down, and are drawn from that side only, so from above none of them show and the tree looks
 * bare. For every tier of such cards this adds four that lean the other way, in towards the
 * trunk like a cone, as wide and as tall as the tier's own and turned an eighth of a turn from
 * them. The lowest cone is pulled in, or it would hide the foot of the tree like a skirt. They are written to the end of the file as objects named Cone, and any already there
 * are replaced, so it is safe to run again. cypress_large has its own generator.
 */
public class GenCypressCones {
    static final String[] MODELS = { "cypress", "cypress_small", "cypress_pot", "cypress_pot_small" };
    /** How far from the middle of the tree the top edge of a cone card stops. */
    static final double CONE_TOP = 0.05;
    /** How much of its tier's reach the foot of the lowest cone has. */
    static final double LOWEST_CONE = 0.45;
    static final double[][] SPRIG = { { 0.015625, 0.475340 }, { 0.524660, 0.984375 } };

    static StringBuilder out;
    static int vertices, uvs, normals, cards;

    public static void main(String[] args) throws IOException {
        for (String model : MODELS) {
            Path file = Path.of("src/main/resources/assets/babylonmod/models/block/nature/" + model + ".obj");
            String text = Files.readString(file);
            String end = text.contains("\r\n") ? "\r\n" : "\n";
            text = text.replace("\r\n", "\n");
            int old = text.indexOf("\no Cone.");
            if (old >= 0) {
                text = text.substring(0, old + 1);
            }
            if (!text.endsWith("\n")) {
                text += "\n";
            }
            // The leaning cards, by the heights of their foot and top edge.
            Map<String, List<double[][]>> tiers = new LinkedHashMap<>();
            List<double[]> quad = null;
            vertices = uvs = normals = cards = 0;
            for (String line : text.split("\n")) {
                String[] part = line.trim().split("\\s+");
                if (part[0].equals("o")) {
                    quad = part[1].startsWith("Leaves") ? new ArrayList<>() : null;
                } else if (part[0].equals("v")) {
                    vertices++;
                    if (quad != null) {
                        quad.add(new double[] { Double.parseDouble(part[1]), Double.parseDouble(part[2]), Double.parseDouble(part[3]) });
                        if (quad.size() == 4) {
                            double[][] edges = edges(quad);
                            if (Math.hypot(edges[0][0] - edges[1][0], edges[0][2] - edges[1][2]) > 0.05) {
                                tiers.computeIfAbsent(String.format(Locale.ROOT, "%.2f %.2f", edges[1][1], edges[0][1]), k -> new ArrayList<>()).add(edges);
                            }
                        }
                    }
                } else if (part[0].equals("vt")) {
                    uvs++;
                } else if (part[0].equals("vn")) {
                    normals++;
                }
            }
            out = new StringBuilder(text);
            double lowest = Double.MAX_VALUE;
            for (List<double[][]> tier : tiers.values()) {
                lowest = Math.min(lowest, tier.get(0)[1][1]);
            }
            for (List<double[][]> tier : tiers.values()) {
                // The trunk is midway between the top edges of the tier's cards.
                double cx = 0, cz = 0, reach = 0;
                for (double[][] edges : tier) {
                    cx += edges[0][0] / tier.size();
                    cz += edges[0][2] / tier.size();
                }
                for (double[][] edges : tier) {
                    reach += Math.hypot(edges[0][0] - cx, edges[0][2] - cz) / tier.size();
                }
                double[][] first = tier.get(0);
                if (first[1][1] == lowest) {
                    reach *= LOWEST_CONE;
                }
                double turn = Math.atan2(first[0][2] - cz, first[0][0] - cx) + Math.PI / 4;
                for (int k = 0; k < 4; k++) {
                    double nx = Math.cos(turn + k * Math.PI / 2), nz = Math.sin(turn + k * Math.PI / 2);
                    card(cx + nx * reach, cz + nz * reach, first[1][1], cx + nx * CONE_TOP, cz + nz * CONE_TOP, first[0][1], -nz, nx, first[0][3]);
                }
            }
            Files.writeString(file, out.toString().replace("\n", end));
            System.out.println(model + ": " + tiers.size() + " tiers, " + cards + " cards added");
        }
    }

    /** The middle of a card's top edge, with the edge's length after it, and the middle of its foot. */
    static double[][] edges(List<double[]> quad) {
        List<double[]> sorted = new ArrayList<>(quad);
        sorted.sort((a, b) -> Double.compare(b[1], a[1]));
        double[] a = sorted.get(0), b = sorted.get(1), c = sorted.get(2), d = sorted.get(3);
        return new double[][] {
                { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, Math.hypot(a[0] - b[0], a[2] - b[2]) },
                { (c[0] + d[0]) / 2, (c[1] + d[1]) / 2, (c[2] + d[2]) / 2 } };
    }

    /** One card from the middle of its foot to the middle of its top edge, {@code width} wide along (tx, tz), facing away from the trunk. */
    static void card(double fx, double fz, double fy, double ux, double uz, double uy, double tx, double tz, double width) {
        double h = width / 2;
        double[][] p = {
                { ux - tx * h, uy, uz - tz * h }, { ux + tx * h, uy, uz + tz * h },
                { fx + tx * h, fy, fz + tz * h }, { fx - tx * h, fy, fz - tz * h } };
        double[] n = normal(p);
        if (n[0] * tz + n[2] * -tx < 0) {
            p = new double[][] { p[1], p[0], p[3], p[2] };
            n = normal(p);
        }
        double[] u = SPRIG[cards % 2];
        boolean mirror = cards % 3 == 1;
        double u0 = mirror ? u[0] : u[1], u1 = mirror ? u[1] : u[0];
        out.append("o Cone.").append(String.format("%03d", cards)).append('\n');
        for (double[] v : p) {
            line("v", v);
        }
        line("vn", n);
        line("vt", u0, 0.999845);
        line("vt", u1, 0.999923);
        line("vt", u1, 0.000077);
        line("vt", u0, 0.000000);
        out.append("s 0\nusemtl Cypress_Leaves.00").append(cards % 3 == 2 ? 2 : 1).append("\nf");
        for (int i = 1; i <= 4; i++) {
            out.append(' ').append(vertices + i).append('/').append(uvs + i).append('/').append(normals + 1);
        }
        out.append('\n');
        vertices += 4;
        uvs += 4;
        normals++;
        cards++;
    }

    static double[] normal(double[][] p) {
        double ax = p[1][0] - p[0][0], ay = p[1][1] - p[0][1], az = p[1][2] - p[0][2];
        double bx = p[2][0] - p[0][0], by = p[2][1] - p[0][1], bz = p[2][2] - p[0][2];
        double x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
        double length = Math.sqrt(x * x + y * y + z * z);
        return new double[] { x / length, y / length, z / length };
    }

    static void line(String kind, double... values) {
        out.append(kind);
        for (double value : values) {
            out.append(' ').append(String.format(Locale.ROOT, "%.6f", value));
        }
        out.append('\n');
    }
}
