import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Writes models/block/nature/cypress_large.obj. Run from the repository root:
 * java tools/tree/GenCypressLarge.java
 *
 * The large cypress used to be the normal one's sixteen foliage cards scaled up, which made
 * its texture pixels nearly twice the size of everything round it. This builds it from cards
 * the size of the normal tree's instead, in more tiers and more to a tier, so the pixels match.
 * Each tier is a ring of cards that lean outwards towards the top, like the normal tree's, and
 * the cards take turns with the two sprigs of cypress_1 and of cypress_2.
 *
 * Those cards face outwards and a little down, and are drawn from that side only, so from
 * above none of them show. Each tier therefore also has four cards leaning the other way, in
 * towards the trunk like a cone, which face outwards and up.
 */
public class GenCypressLarge {
    /** The middle of the tree, where the trunk of the old model stood. */
    static final double CX = 0.543125, CZ = 0.543125;
    /** Each tier: height of its foot, its height, the width of a card, how far out the top edge and the foot are, cards. */
    static final double[][] TIERS = {
            { 0.565, 2.40, 1.16, 0.80, 0.28, 6 },
            { 1.700, 2.40, 1.16, 0.85, 0.30, 6 },
            { 2.850, 2.30, 1.10, 0.80, 0.28, 6 },
            { 4.000, 2.20, 1.00, 0.68, 0.24, 6 },
            { 5.100, 2.00, 0.90, 0.52, 0.18, 4 },
            { 6.100, 1.90, 0.82, 0.36, 0.13, 4 },
    };
    /** The cards of a tier that lean in towards the trunk, and how far from the middle their top edges stop. */
    static final int CONE_CARDS = 4;
    static final double CONE_TOP = 0.05;
    /** How much of its tier's reach the foot of the lowest cone has. */
    static final double LOWEST_CONE = 0.45;
    /** The upright cross at the very top: foot, height, width. */
    static final double TOP_FOOT = 7.40, TOP_HEIGHT = 1.772782, TOP_WIDTH = 0.78;
    /** The two sprigs side by side in each foliage texture, as the normal tree maps the first. */
    static final double[][] SPRIG = { { 0.015625, 0.475340 }, { 0.524660, 0.984375 } };

    static final StringBuilder out = new StringBuilder();
    static int vertices, uvs, normals, cards;

    public static void main(String[] args) throws IOException {
        out.append("# Written by tools/tree/GenCypressLarge.java\nmtllib cypress.mtl\n");
        for (int tier = 0; tier < TIERS.length; tier++) {
            double[] t = TIERS[tier];
            int count = (int) t[5];
            for (int k = 0; k < count; k++) {
                // Every other tier is turned half a step, so the cards of one cover the gaps of the next.
                double angle = 2 * Math.PI * (k + (tier % 2) * 0.5) / count;
                double nx = Math.cos(angle), nz = Math.sin(angle);
                card(CX + nx * t[4], CZ + nz * t[4], t[0], CX + nx * t[3], CZ + nz * t[3], t[0] + t[1], -nz, nx, t[2]);
            }
            for (int k = 0; k < CONE_CARDS; k++) {
                double angle = 2 * Math.PI * (k + (tier % 2) * 0.5 + 0.25) / CONE_CARDS;
                double nx = Math.cos(angle), nz = Math.sin(angle);
                // The lowest cone is pulled in, or it would hide the foot of the tree like a skirt.
                double foot = t[3] * (tier == 0 ? LOWEST_CONE : 1);
                card(CX + nx * foot, CZ + nz * foot, t[0], CX + nx * CONE_TOP, CZ + nz * CONE_TOP, t[0] + t[1], -nz, nx, t[2]);
            }
        }
        for (int k = 0; k < 4; k++) {
            double angle = Math.PI / 2 * k;
            card(CX, CZ, TOP_FOOT, CX, CZ, TOP_FOOT + TOP_HEIGHT, -Math.sin(angle), Math.cos(angle), TOP_WIDTH);
        }
        box(0.441725, 0, 0.441725, 0.644525, 0.564883, 0.644525, "Trunk.002");
        box(0.441725, 0.564883, 0.441725, 0.644525, 4.789883, 0.644525, "Trunk.003");
        Files.writeString(Path.of("src/main/resources/assets/babylonmod/models/block/nature/cypress_large.obj"), out.toString());
        System.out.println(cards + " foliage cards");
    }

    /** One card from the middle of its foot to the middle of its top edge, {@code width} wide along (tx, tz), facing away from the trunk. */
    static void card(double fx, double fz, double fy, double ux, double uz, double uy, double tx, double tz, double width) {
        double h = width / 2;
        double[][] p = {
                { ux - tx * h, uy, uz - tz * h }, { ux + tx * h, uy, uz + tz * h },
                { fx + tx * h, fy, fz + tz * h }, { fx - tx * h, fy, fz - tz * h } };
        // The outward side is the one (tz, -tx) points to. Turn the card round if it faces the other way.
        double[] n = normal(p);
        if (n[0] * tz + n[2] * -tx < 0) {
            p = new double[][] { p[1], p[0], p[3], p[2] };
            n = normal(p);
        }
        // Which texture, which of its sprigs, and whether mirrored: a different mix on every card.
        int texture = (cards * 5 + cards / 3) % 3 == 0 ? 2 : 1;
        double[] u = SPRIG[(cards / 2 + cards) % 2];
        boolean mirror = cards % 3 == 1;
        double u0 = mirror ? u[0] : u[1], u1 = mirror ? u[1] : u[0];
        out.append("o Leaves.").append(String.format("%03d", cards)).append('\n');
        for (double[] v : p) {
            line("v", v);
        }
        line("vn", n);
        line("vt", u0, 0.999845);
        line("vt", u1, 0.999923);
        line("vt", u1, 0.000077);
        line("vt", u0, 0.000000);
        out.append("s 0\nusemtl Cypress_Leaves.00").append(texture).append("\nf");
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

    /** A box with the whole wood texture on every face, as the old model's trunk had. */
    static void box(double x0, double y0, double z0, double x1, double y1, double z1, String name) {
        double[][][] faces = {
                { { x0, y0, z1 }, { x0, y1, z1 }, { x0, y1, z0 }, { x0, y0, z0 } },
                { { x0, y0, z0 }, { x0, y1, z0 }, { x1, y1, z0 }, { x1, y0, z0 } },
                { { x1, y0, z0 }, { x1, y1, z0 }, { x1, y1, z1 }, { x1, y0, z1 } },
                { { x1, y0, z1 }, { x1, y1, z1 }, { x0, y1, z1 }, { x0, y0, z1 } },
                { { x0, y0, z0 }, { x1, y0, z0 }, { x1, y0, z1 }, { x0, y0, z1 } },
                { { x1, y1, z0 }, { x0, y1, z0 }, { x0, y1, z1 }, { x1, y1, z1 } } };
        out.append("o ").append(name).append('\n');
        for (double[][] face : faces) {
            for (double[] v : face) {
                line("v", v);
            }
            line("vn", normal(face));
        }
        line("vt", 0, 1);
        line("vt", 0, 0);
        line("vt", 1, 0);
        line("vt", 1, 1);
        out.append("s 0\nusemtl Wood\n");
        for (int face = 0; face < 6; face++) {
            out.append('f');
            for (int i = 1; i <= 4; i++) {
                out.append(' ').append(vertices + face * 4 + i).append('/').append(uvs + i).append('/').append(normals + face + 1);
            }
            out.append('\n');
        }
        vertices += 24;
        uvs += 4;
        normals += 6;
    }

    static void line(String kind, double... values) {
        out.append(kind);
        for (double value : values) {
            out.append(' ').append(String.format(Locale.ROOT, "%.6f", value));
        }
        out.append('\n');
    }
}
