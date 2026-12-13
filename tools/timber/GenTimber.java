import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Draws the weathered timber textures for the bridge deck and jetty blocks.
 * Run from the repository root: java tools/timber/GenTimber.java
 */
public class GenTimber {
    static final int S = 32;
    static final String OUT = "src/main/resources/assets/babylonmod/textures/block/";
    // Sun-bleached grey for the boards, darker for the beams they sit on. The wood of the rest
    // of the world comes from the John Smith Legacy pack, so these borrow its look: gritty,
    // strong dark grain lines, cracks, nail heads and worn edges.
    static final double[] BOARD = { 163, 152, 136 }, BEAM = { 139, 127, 111 }, POLE = { 151, 139, 122 }, GAP = { 48, 41, 34 };
    /** Every variant gives the same board the same tone, so boards carry on from block to block. */
    static final double[] BOARD_TONE = { 0.05, -0.08, 0.0, -0.04 };

    public static void main(String[] args) throws Exception {
        for (int v = 0; v < 3; v++) {
            write("deck_planks" + (v == 0 ? "" : v), deck(new Random(100 + v), false));
        }
        write("deck_planks_seam", deck(new Random(200), true));
        write("deck_planks_side", side(new Random(300), false));
        write("deck_planks_end", side(new Random(400), true));
        write("deck_beam", timber(new Random(500), BEAM, false, 0.10));
        write("deck_beam_end", endGrain(new Random(600), BEAM));
        write("jetty_pole", timber(new Random(700), POLE, true, 0.12));
    }

    /** Grain along x that repeats every 32 pixels, so it tiles. */
    static double[] grain(Random r, double strength) {
        double[] g = new double[S];
        for (int k = 1; k <= 4; k++) {
            double amp = strength * r.nextDouble() / k, phase = r.nextDouble() * Math.PI * 2;
            for (int x = 0; x < S; x++) {
                g[x] += amp * Math.sin(x * k * Math.PI * 2 / S + phase);
            }
        }
        return g;
    }

    static void board(double[][][] img, Random r, int y0, int y1, double[] colour, double tone, double strength) {
        for (int y = y0; y < y1; y++) {
            double[] g = grain(r, strength);
            // Every few rows is a dark grain line the length of the board, as in the John Smith planks.
            double line = r.nextInt(4) == 0 ? -strength * 1.6 : (r.nextDouble() - 0.5) * strength * 1.2;
            double edge = y == y0 ? 0.07 : y == y1 - 1 ? -0.12 : 0;
            for (int x = 0; x < S; x++) {
                double f = 1 + tone + line + g[x] + edge + (r.nextDouble() - 0.5) * 0.09;
                // The sun has taken the colour out of the lighter wood and left it in the darker.
                double grey = (colour[0] + colour[1] + colour[2]) / 3, fade = Math.max(0, Math.min(1, (f - 0.9) * 2.5));
                for (int c = 0; c < 3; c++) {
                    img[y][x][c] = (colour[c] + (grey - colour[c]) * fade * 0.6) * f;
                }
            }
        }
        int height = y1 - y0;
        for (int n = r.nextInt(3) + (height > 12 ? 3 : 0); n > 0 && height >= 4; n--) { // cracks
            int cy = y0 + 1 + r.nextInt(height - 2), cx = r.nextInt(S), length = 4 + r.nextInt(11);
            for (int i = 0; i < length; i++) {
                int x = (cx + i) % S;
                double depth = i == 0 || i == length - 1 ? 0.8 : 0.6;
                for (int c = 0; c < 3; c++) {
                    img[cy][x][c] *= depth;
                    if (cy + 1 < y1 - 1) {
                        img[cy + 1][x][c] *= 1.06;
                    }
                }
                if (r.nextInt(6) == 0 && cy + 1 < y1 - 1 && cy - 1 > y0) {
                    cy += r.nextBoolean() ? 1 : -1;
                }
            }
        }
        if (height >= 5 && height <= 12) { // nail heads where the board crosses a joist
            for (int nx : new int[] { 4, 20 }) {
                int ny = y0 + 1 + r.nextInt(height - 3);
                for (int c = 0; c < 3; c++) {
                    img[ny][nx][c] = GAP[c] * 1.1;
                    img[ny][nx + 1][c] *= 0.8;
                    img[ny + 1][nx][c] *= 1.1;
                }
            }
        }
        if (height >= 5 && r.nextInt(3) == 0) { // a knot
            int kx = r.nextInt(S), ky = y0 + 2 + r.nextInt(height - 4);
            for (int dx = 0; dx < 2; dx++) {
                for (int c = 0; c < 3; c++) {
                    img[ky][(kx + dx) % S][c] *= 0.6;
                }
            }
            for (int c = 0; c < 3; c++) {
                img[ky - 1][kx][c] *= 0.82;
                img[ky + 1][(kx + 1) % S][c] *= 0.82;
            }
        }
    }

    /** Stains and bleached patches that take no notice of the boards. Repeats every 32 pixels. */
    static void weather(double[][][] img, Random r, double strength) {
        double[][] w = new double[S][S];
        for (int k = 0; k < 6; k++) {
            int fx = r.nextInt(3), fy = r.nextInt(3) + (fx == 0 ? 1 : 0);
            double amp = strength * (0.4 + r.nextDouble() * 0.6) / Math.max(1, fx + fy - 1), phase = r.nextDouble() * Math.PI * 2;
            for (int y = 0; y < S; y++) {
                for (int x = 0; x < S; x++) {
                    w[y][x] += amp * Math.sin((x * fx + y * fy) * Math.PI * 2 / S + phase);
                }
            }
        }
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                for (int c = 0; c < 3; c++) {
                    img[y][x][c] *= 1 + w[y][x];
                }
            }
        }
    }

    static void gapRow(double[][][] img, Random r, int y) {
        for (int x = 0; x < S; x++) {
            double f = 0.9 + r.nextDouble() * 0.2;
            for (int c = 0; c < 3; c++) {
                img[y][x][c] = GAP[c] * f;
            }
        }
    }

    /** The top of the deck: four boards running along x, or two with a heavy beam between them. */
    static double[][][] deck(Random r, boolean seam) {
        double[][][] img = new double[S][S][3];
        if (seam) {
            board(img, r, 0, 9, BOARD, BOARD_TONE[0], 0.07);
            gapRow(img, r, 9);
            board(img, r, 10, 21, BEAM, 0.04, 0.09);
            gapRow(img, r, 21);
            board(img, r, 22, 31, BOARD, BOARD_TONE[3], 0.07);
            gapRow(img, r, 31);
        } else {
            for (int b = 0; b < 4; b++) {
                board(img, r, b * 8, b * 8 + 7, BOARD, BOARD_TONE[b], 0.07);
                gapRow(img, r, b * 8 + 7);
            }
        }
        weather(img, new Random(seam ? 11 : 12), 0.05);
        return img;
    }

    /** The side of a deck block: the edge of the boards on top, the beams that carry them below. */
    static double[][][] side(Random r, boolean ends) {
        double[][][] img = new double[S][S][3];
        board(img, r, 0, 6, BOARD, -0.04, 0.06);
        if (ends) { // looking at the ends of the boards
            for (int b = 0; b < 4; b++) {
                for (int y = 0; y < 6; y++) {
                    for (int c = 0; c < 3; c++) {
                        img[y][b * 8 + 7][c] = GAP[c];
                        img[y][b * 8 + 3][c] *= 0.93;
                    }
                }
            }
        }
        gapRow(img, r, 6);
        board(img, r, 7, 19, BEAM, 0.02, 0.09);
        gapRow(img, r, 19);
        board(img, r, 20, 32, BEAM, -0.05, 0.09);
        weather(img, r, 0.05);
        return img;
    }

    static double[][][] timber(Random r, double[] colour, boolean upright, double strength) {
        double[][][] img = new double[S][S][3];
        board(img, r, 0, S, colour, 0, strength);
        weather(img, r, 0.06);
        if (upright) {
            double[][][] turned = new double[S][S][3];
            for (int y = 0; y < S; y++) {
                for (int x = 0; x < S; x++) {
                    turned[y][x] = img[x][y];
                }
            }
            return turned;
        }
        return img;
    }

    static double[][][] endGrain(Random r, double[] colour) {
        double[][][] img = new double[S][S][3];
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                double d = Math.hypot(x - 15.5, y - 15.5);
                double f = 0.96 + 0.07 * Math.sin(d * 1.9) + (r.nextDouble() - 0.5) * 0.05 - (d > 14 ? 0.08 : 0);
                for (int c = 0; c < 3; c++) {
                    img[y][x][c] = colour[c] * f;
                }
            }
        }
        return img;
    }

    static void write(String name, double[][][] img) throws Exception {
        BufferedImage out = new BufferedImage(S, S, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                int rgb = 0;
                for (int c = 0; c < 3; c++) {
                    rgb = rgb << 8 | (int) Math.max(0, Math.min(255, Math.round(img[y][x][c])));
                }
                out.setRGB(x, y, rgb);
            }
        }
        ImageIO.write(out, "png", new File(OUT + name + ".png"));
        System.out.println(name);
    }
}
