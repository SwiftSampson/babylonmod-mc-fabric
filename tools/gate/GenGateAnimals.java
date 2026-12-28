import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Makes everything the lapis gate border animal block draws with: the two gate border blocks side
 * by side with one of the Ishtar gate animals, drawn small, between their gold strips.
 *
 * Run from the project folder: java tools/gate/GenGateAnimals.java
 *
 * The order of the animals is repeated in GateBorderAnimalBlock, and has to stay the same in both.
 *
 * It also makes the lapis gate border lion block: a row of any length with a border at each end
 * and the glazed lions, full size, walking between them. The numbering of its parts is repeated in
 * GateBorderLionBlock.
 */
public class GenGateAnimals {
    static final int B = 32;
    static final String ASSETS = "src/main/resources/assets/babylonmod/";
    static final String PLAIN = "babylonmod:block/lapis_main";
    /** In the order the block steps through them. */
    static final String[] ANIMALS = { "dragon_white_left", "dragon_white_right", "dragon_gold_left", "dragon_gold_right",
            "auroch_white_left", "auroch_white_right", "auroch_gold_left", "auroch_gold_right" };
    /** The brick between the two gold strips, in pixels across the pair of blocks, and the room left around an animal. */
    static final int FROM = 17, TO = 49, MARGIN = 1;

    public static void main(String[] args) throws Exception {
        BufferedImage left = ImageIO.read(new File(ASSETS + "textures/block/lapis_gate_border_left.png"));
        BufferedImage right = ImageIO.read(new File(ASSETS + "textures/block/lapis_gate_border_right.png"));
        Files.createDirectories(Path.of(ASSETS + "textures/block/gate_animal"));
        Files.createDirectories(Path.of(ASSETS + "models/block/gate_animal"));

        write("models/block/gate_animal/half.json", "{\n"
                + "  \"parent\": \"minecraft:block/block\",\n"
                + "  \"textures\": { \"particle\": \"" + PLAIN + "\", \"side\": \"" + PLAIN + "\" },\n"
                + "  \"elements\": [\n    {\n      \"from\": [0, 0, 0],\n      \"to\": [16, 16, 16],\n      \"faces\": {\n"
                + "        \"north\": { \"uv\": [0, 0, 16, 16], \"texture\": \"#face\", \"cullface\": \"north\" },\n"
                + "        \"south\": { \"texture\": \"#side\", \"cullface\": \"south\" },\n"
                + "        \"east\": { \"texture\": \"#side\", \"cullface\": \"east\" },\n"
                + "        \"west\": { \"texture\": \"#side\", \"cullface\": \"west\" },\n"
                + "        \"up\": { \"texture\": \"#side\", \"cullface\": \"up\" },\n"
                + "        \"down\": { \"texture\": \"#side\", \"cullface\": \"down\" }\n"
                + "      }\n    }\n  ]\n}\n");

        // The animals are all drawn at one size: the largest at which every one of them fits.
        BufferedImage[] whole = new BufferedImage[ANIMALS.length];
        int[][] box = new int[ANIMALS.length][];
        double scale = 1;
        for (int i = 0; i < ANIMALS.length; i++) {
            whole[i] = new BufferedImage(2 * B, 2 * B, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = whole[i].createGraphics();
            for (int q = 0; q < 4; q++) {
                g.drawImage(ImageIO.read(new File(ASSETS + "textures/block/ishtar_gate/ishtar_gate_" + ANIMALS[i] + (q + 1) + ".png")),
                        q % 2 * B, q / 2 * B, null);
            }
            box[i] = box(whole[i]);
            scale = Math.min(scale, Math.min((TO - FROM - 2 * MARGIN) / (double) (box[i][2] - box[i][0]),
                    (B - 2 * MARGIN) / (double) (box[i][3] - box[i][1])));
            System.out.println(ANIMALS[i] + ": " + (box[i][2] - box[i][0]) + " x " + (box[i][3] - box[i][1]));
        }
        System.out.println("drawn at " + scale);

        StringBuilder states = new StringBuilder();
        String[] facing = { "north", "east", "south", "west" };
        BufferedImage sheet = new BufferedImage(4 * (2 * B + 4) * 5 + 20, 2 * (B + 4) * 5 + 20, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = sheet.createGraphics();
        sg.setColor(new Color(34, 34, 38));
        sg.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int i = 0; i < ANIMALS.length; i++) {
            BufferedImage pair = new BufferedImage(2 * B, B, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = pair.createGraphics();
            g.drawImage(left, 0, 0, null);
            g.drawImage(right, B, 0, null);
            draw(pair, whole[i], box[i], scale);
            sg.drawImage(pair, 10 + i % 4 * (2 * B + 4) * 5, 10 + i / 4 * (B + 4) * 5, 2 * B * 5, B * 5, null);
            for (int half = 0; half < 2; half++) {
                String name = "gate_animal/" + ANIMALS[i] + (half == 0 ? "_a" : "_b");
                ImageIO.write(pair.getSubimage(half * B, 0, B, B), "png", new File(ASSETS + "textures/block/" + name + ".png"));
                write("models/block/" + name + ".json", "{\n  \"parent\": \"babylonmod:block/gate_animal/half\",\n"
                        + "  \"textures\": { \"face\": \"babylonmod:block/" + name + "\" }\n}\n");
                for (int f = 0; f < 4; f++) {
                    states.append("    \"animal=").append(i).append(",facing=").append(facing[f]).append(",second=").append(half == 1)
                            .append("\": { \"model\": \"babylonmod:block/").append(name).append("\"")
                            .append(f == 0 ? "" : ", \"y\": " + f * 90).append(" },\n");
                }
            }
        }
        write("blockstates/lapis_gate_border_animal.json",
                "{\n  \"variants\": {\n" + states.substring(0, states.length() - 2) + "\n  }\n}\n");
        write("models/item/lapis_gate_border_animal.json",
                "{\n  \"parent\": \"babylonmod:block/gate_animal/" + ANIMALS[0] + "_a\"\n}\n");
        ImageIO.write(sheet, "png", new File("tools/gate/gate_animals_preview.png"));
        lions(left, right);
    }

    /**
     * The lion rows. A lion is two blocks long and the brick between the strips of a row is one
     * block shorter than the row, so a row an odd number of blocks long holds a whole number of
     * lions, each half a block out of step with the blocks. A row an even number long has half a
     * lion's length to spare, and its lions stand in the middle of it.
     *
     * Whatever the length, a row is made of four pictures: its left end, its right end, and the
     * two that take turns between them. Those are cut here from a row of five and a row of six.
     */
    static void lions(BufferedImage left, BufferedImage right) throws IOException {
        Files.createDirectories(Path.of(ASSETS + "textures/block/gate_lion"));
        Files.createDirectories(Path.of(ASSETS + "models/block/gate_lion"));
        BufferedImage plain = ImageIO.read(new File(ASSETS + "textures/block/lapis_main.png"));
        String[][] halves = { { "glazed_lion_left", "glazed_lion_right" }, { "glazed_lion_right_head", "glazed_lion_right_tail" } };
        String[] way = { "left", "right" }, length = { "odd", "even" }, role = { "l", "a", "b", "r" };
        String[] facing = { "north", "east", "south", "west" };
        StringBuilder states = new StringBuilder();
        BufferedImage[][] parts = new BufferedImage[2][8];
        for (int w = 0; w < 2; w++) {
            BufferedImage lion = new BufferedImage(2 * B, B, BufferedImage.TYPE_INT_ARGB);
            Graphics2D lg = lion.createGraphics();
            for (int h = 0; h < 2; h++) {
                lg.drawImage(ImageIO.read(new File(ASSETS + "textures/block/" + halves[w][h] + ".png")), h * B, 0, null);
            }
            for (int m = 0; m < 2; m++) {
                int n = 5 + m, count = (n - 1) / 2, first = FROM + m * B / 2;
                BufferedImage row = new BufferedImage(n * B, B, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = row.createGraphics();
                for (int i = 0; i < n; i++) {
                    g.drawImage(i == 0 ? left : i == n - 1 ? right : plain, i * B, 0, null);
                }
                for (int x = first; x < first + count * 2 * B; x++) {
                    for (int y = 0; y < B; y++) {
                        if (animal(lion, (x - first) % (2 * B), y)) {
                            row.setRGB(x, y, lion.getRGB((x - first) % (2 * B), y));
                        }
                    }
                }
                int[] from = { 0, 1, 2, n - 1 };
                for (int r = 0; r < 4; r++) {
                    int part = m * 4 + r;
                    String name = "gate_lion/" + way[w] + "_" + length[m] + "_" + role[r];
                    parts[w][part] = row.getSubimage(from[r] * B, 0, B, B);
                    ImageIO.write(parts[w][part], "png", new File(ASSETS + "textures/block/" + name + ".png"));
                    write("models/block/" + name + ".json", "{\n  \"parent\": \"babylonmod:block/gate_animal/half\",\n"
                            + "  \"textures\": { \"face\": \"babylonmod:block/" + name + "\" }\n}\n");
                    for (int f = 0; f < 4; f++) {
                        states.append("    \"facing=").append(facing[f]).append(",part=").append(part).append(",right=").append(w == 1)
                                .append("\": { \"model\": \"babylonmod:block/").append(name).append("\"")
                                .append(f == 0 ? "" : ", \"y\": " + f * 90).append(" },\n");
                    }
                }
            }
        }
        write("blockstates/lapis_gate_border_lion.json",
                "{\n  \"variants\": {\n" + states.substring(0, states.length() - 2) + "\n  }\n}\n");
        write("models/item/lapis_gate_border_lion.json", "{\n  \"parent\": \"babylonmod:block/gate_lion/left_odd_l\"\n}\n");

        // Rows of several lengths put together the way the block does it.
        int[] lengths = { 3, 5, 7, 4, 6, 1 };
        int k = 4;
        BufferedImage sheet = new BufferedImage(7 * B * k + 20, lengths.length * (B + 4) * k + 20, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = sheet.createGraphics();
        sg.setColor(new Color(34, 34, 38));
        sg.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int v = 0; v < lengths.length; v++) {
            int n = lengths[v];
            for (int i = 0; i < n; i++) {
                int part = (n % 2 == 1 && n > 1 ? 0 : 4) + (i == 0 ? 0 : i == n - 1 ? 3 : i % 2 == 1 ? 1 : 2);
                sg.drawImage(parts[v % 2][part], 10 + i * B * k, 10 + v * (B + 4) * k, B * k, B * k, null);
            }
        }
        ImageIO.write(sheet, "png", new File("tools/gate/gate_lions_preview.png"));
    }

    static void write(String file, String text) throws IOException {
        Files.write(Path.of(ASSETS + file), text.getBytes(StandardCharsets.UTF_8));
    }

    /** Whether a pixel is part of the animal and not the blue brick behind it. */
    static boolean animal(BufferedImage img, int x, int y) {
        if (x < 0 || y < 0 || x >= img.getWidth() || y >= img.getHeight()) {
            return false;
        }
        int c = img.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return r > 0.8 * b && r + g + b > 150;
    }

    /** The smallest box round the animal: {left, top, right, bottom}. */
    static int[] box(BufferedImage img) {
        int[] box = { img.getWidth(), img.getHeight(), 0, 0 };
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (animal(img, x, y)) {
                    box[0] = Math.min(box[0], x);
                    box[1] = Math.min(box[1], y);
                    box[2] = Math.max(box[2], x + 1);
                    box[3] = Math.max(box[3], y + 1);
                }
            }
        }
        return box;
    }

    /** Draws the animal small in the middle of the brick between the strips, over what is already there. */
    static void draw(BufferedImage pair, BufferedImage whole, int[] box, double scale) {
        int w = (int) Math.ceil((box[2] - box[0]) * scale), h = (int) Math.ceil((box[3] - box[1]) * scale);
        int x0 = FROM + (TO - FROM - w) / 2, y0 = (B - h + 1) / 2, fine = 6;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double r = 0, g = 0, b = 0;
                int hits = 0;
                for (int sy = 0; sy < fine; sy++) {
                    for (int sx = 0; sx < fine; sx++) {
                        int px = (int) (box[0] + (x + (sx + 0.5) / fine) / scale), py = (int) (box[1] + (y + (sy + 0.5) / fine) / scale);
                        if (animal(whole, px, py)) {
                            int c = whole.getRGB(px, py);
                            r += c >> 16 & 255;
                            g += c >> 8 & 255;
                            b += c & 255;
                            hits++;
                        }
                    }
                }
                if (hits == 0) {
                    continue;
                }
                double cover = hits / (double) (fine * fine);
                int under = pair.getRGB(x0 + x, y0 + y);
                int nr = (int) Math.round(r / hits * cover + (under >> 16 & 255) * (1 - cover));
                int ng = (int) Math.round(g / hits * cover + (under >> 8 & 255) * (1 - cover));
                int nb = (int) Math.round(b / hits * cover + (under & 255) * (1 - cover));
                pair.setRGB(x0 + x, y0 + y, 0xFF000000 | nr << 16 | ng << 8 | nb);
            }
        }
    }
}
