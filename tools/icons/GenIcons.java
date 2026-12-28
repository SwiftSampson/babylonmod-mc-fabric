import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/**
 * Draws the 16x16 icons of the builder's brushes and wands into textures/item/tools/.
 *
 * Each icon is the same handle with a different head, so they read as one family and are told
 * apart by the head. A brush has a metal band under its head and a wand a gold one. The heads:
 * a patch of baked brick for the house plot brush, the sand-to-grass gradient for the road and
 * river brush, a clump of leaves for the foliage tool, a house for the house wand, a roofed
 * courtyard seen from above for the courtyard roof wand, rows of wheat for the farm wand, a
 * lapis vase for the decor wand, and a timber deck over water for the dock wand.
 *
 * Run from the repo root: java tools/icons/GenIcons.java
 * With a folder as its argument it also writes a sheet of them all there, eight times the size, to look at.
 */
public class GenIcons {
    static final Map<Character, Integer> COLOUR = new HashMap<>();
    static {
        // the handle and the band that holds the bristles
        COLOUR.put('o', 0x3A2716);
        COLOUR.put('h', 0x6B4A2B);
        COLOUR.put('H', 0x9A7040);
        COLOUR.put('f', 0x8C8C96);
        COLOUR.put('F', 0xC8C8D2);
        // baked brick and its mortar
        COLOUR.put('B', 0xB5622F);
        COLOUR.put('b', 0x8E4520);
        COLOUR.put('m', 0xE3B27C);
        // the gradient, sand to grass_one
        COLOUR.put('1', 0xEBD9A0);
        COLOUR.put('2', 0xCDC47C);
        COLOUR.put('3', 0xA9B462);
        COLOUR.put('4', 0x82A548);
        COLOUR.put('5', 0x57902F);
        // leaves
        COLOUR.put('d', 0x2C5A1C);
        COLOUR.put('g', 0x4A8A2C);
        COLOUR.put('G', 0x7CBB48);
        COLOUR.put('y', 0xB7D66A);
        // gold, the mud of a roof, a doorway, soil and wheat
        COLOUR.put('a', 0xE2B84A);
        COLOUR.put('A', 0xF6DE8A);
        COLOUR.put('t', 0xC9A06A);
        COLOUR.put('T', 0xA07A48);
        COLOUR.put('k', 0x2A1A10);
        COLOUR.put('u', 0x6A4526);
        COLOUR.put('W', 0xE6C24A);
        // lapis, timber and water
        COLOUR.put('L', 0x2F56B0);
        COLOUR.put('l', 0x7C9CE8);
        COLOUR.put('P', 0xB08450);
        COLOUR.put('p', 0x7E5A32);
        COLOUR.put('q', 0x3F76C8);
        COLOUR.put('Q', 0x8DBAF0);
    }

    /** The handle, shared by every icon. The head goes over the top right of it. */
    static final String[] HANDLE = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            ".......oFo......",
            "......oFfo......",
            ".....oHho.......",
            "....oHho........",
            "...oHho.........",
            "..oHho..........",
            ".oHho...........",
            ".ooo............" };

    /** A wand is the same handle with a gold band where the brush has its metal one. */
    static final String[] WAND = {
            ".......oAo......",
            "......oAao......" };

    static final String[] HOUSE = {
            "................",
            "......oooooooo..",
            ".....ottttttttto",
            ".....oBBBBBBBBBo",
            ".....oBkBBBBBkBo",
            ".....oBBBBBBBBBo",
            ".....oBBBkkkBBBo",
            ".....obbbkkkbbbo",
            "......ooooooooo." };

    static final String[] COURTYARD = {
            "................",
            "......ooooooooo.",
            ".....oBBBBBBBBBo",
            ".....oBtttttttBo",
            ".....oBTTTTTTTBo",
            ".....oBtttttttBo",
            ".....oBTTTTTTTBo",
            ".....oBBBBBBBBBo",
            "......ooooooooo." };

    static final String[] FARM = {
            "................",
            "......ooooooooo.",
            ".....oWuWuWuWuWo",
            ".....oWuWuWuWuWo",
            ".....o5u5u5u5u5o",
            ".....o5u5u5u5u5o",
            ".....o5u5u5u5u5o",
            ".....ouuuuuuuuuo",
            "......ooooooooo." };

    static final String[] DECOR = {
            "........oooo....",
            ".......oLLLLo...",
            "........oLLo....",
            ".......oLlLLo...",
            "......oLlLLLLo..",
            "......oaaaaaao..",
            "......oLlLLLLo..",
            ".......oLLLLo...",
            "........oooo...." };

    static final String[] DOCK = {
            "................",
            "......ooooooooo.",
            ".....oPpPPpPPpPo",
            ".....oPpPPpPPpPo",
            ".....oPpPPpPPpPo",
            ".....ooooooooooo",
            ".....oqqQqqqQqqo",
            ".....oQqqqQqqqQo",
            "......ooooooooo." };

    static final String[] PLOT = {
            "........ooooo...",
            ".......oBBmBBo..",
            "......oBBBmBBBo.",
            ".....ommmmmmmmo.",
            ".....oBmBBBmBBo.",
            ".....oBmBBBmBBo.",
            ".....ommmmmmmo..",
            "......obBBmBo...",
            ".......ooooo...." };

    static final String[] TERRAIN = {
            "..........oooo..",
            "........oo4455o.",
            ".......o334455o.",
            "......o2334455o.",
            ".....o12334455o.",
            ".....o1233445o..",
            ".....o123344o...",
            "......o1233o....",
            ".......oooo....." };

    static final String[] FOLIAGE = {
            ".........ooo....",
            ".......ooGyGoo..",
            "......oGyGgGGgo.",
            ".....oGgGdGyGgo.",
            ".....ogGyGgGdGo.",
            ".....oGdGgGyGgo.",
            ".....ogGgGdGgo..",
            "......odgGgdo...",
            ".......ooooo...." };

    public static void main(String[] args) throws Exception {
        File out = new File("src/main/resources/assets/babylonmod/textures/item/tools");
        out.mkdirs();
        String[] names = { "plot_brush", "terrain_brush", "foliage_brush", "house_wand", "courtyard_roof_wand", "farm_wand",
                "decor_wand", "dock_wand" };
        String[][] heads = { PLOT, TERRAIN, FOLIAGE, HOUSE, COURTYARD, FARM, DECOR, DOCK };
        BufferedImage sheet = new BufferedImage(4 * 136, 2 * 136, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < names.length; i++) {
            BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            draw(image, HANDLE, 0);
            if (names[i].endsWith("_wand")) {
                draw(image, WAND, 8);
            }
            draw(image, heads[i], 0);
            ImageIO.write(image, "png", new File(out, names[i] + ".png"));
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    int argb = image.getRGB(x / 8, y / 8);
                    sheet.setRGB(i % 4 * 136 + x, i / 4 * 136 + y, argb >>> 24 == 0 ? 0xFF8B8B8B : argb);
                }
            }
        }
        if (args.length > 0) {
            ImageIO.write(sheet, "png", new File(args[0], "icons_sheet.png"));
        }
    }

    static void draw(BufferedImage image, String[] rows, int top) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                Integer colour = COLOUR.get(rows[y].charAt(x));
                if (colour != null) {
                    image.setRGB(x, top + y, 0xFF000000 | colour);
                }
            }
        }
    }
}
