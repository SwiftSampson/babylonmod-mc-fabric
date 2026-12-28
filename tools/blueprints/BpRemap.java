import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Swaps blocks in Axiom blueprints (.bp files) for other blocks, by name.
 *
 * A blueprint is four bytes of magic, then three parts each with its length in front: a header,
 * a thumbnail picture, and the blocks as gzipped NBT. The blocks are stored in sections, each
 * with a palette of block states and an array of numbers pointing into it, so renaming a
 * palette entry changes every block of that kind and nothing else. The properties of a state
 * are kept as they are, so a block may only be swapped for one with the same properties.
 *
 * Presets of Axiom's stamp tool (.nbt files) hold whole blueprints inside them, and are done
 * the same way.
 *
 * Every file that changes is first copied to the backup folder, unless a copy is already there.
 *
 * Run: java tools/blueprints/BpRemap.java <blueprint folder> <backup folder> <old>=<new> ...
 * With no old=new pairs it only lists the blocks the blueprints use.
 *
 * drop:<block>=<property>,<property> takes those properties off every state of a block, for a
 * block that no longer has them.
 */
public class BpRemap {
    static final Map<String, String> SWAP = new LinkedHashMap<>();
    /** Properties to take off a block's states, for a block that has lost them. */
    static final Map<String, String[]> DROP = new LinkedHashMap<>();
    static final Map<String, Integer> SEEN = new TreeMap<>();
    static int swapped;

    public static void main(String[] args) throws Exception {
        Path folder = Paths.get(args[0]), backup = Paths.get(args[1]);
        for (int i = 2; i < args.length; i++) {
            String[] pair = args[i].split("=");
            if (pair[0].startsWith("drop:")) {
                DROP.put(pair[0].substring(5), pair[1].split(","));
            } else {
                SWAP.put(pair[0], pair[1]);
            }
        }
        int changed = 0, files = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder, "*.{bp,nbt}")) {
            for (Path file : stream) {
                files++;
                byte[] before = Files.readAllBytes(file);
                swapped = 0;
                byte[] after = file.toString().endsWith(".nbt") ? preset(before) : blueprint(before);
                if (after == null) {
                    continue;
                }
                Files.createDirectories(backup);
                Path copy = backup.resolve(file.getFileName());
                if (!Files.exists(copy)) {
                    Files.copy(file, copy, StandardCopyOption.COPY_ATTRIBUTES);
                }
                Files.write(file, after);
                changed++;
                System.out.println("changed " + file.getFileName() + " (" + swapped + " palette entries)");
            }
        }
        System.out.println(changed + " of " + files + " files changed. Blocks in use"
                + (SWAP.isEmpty() && DROP.isEmpty() ? ":" : " before the change:"));
        SEEN.forEach((name, count) -> System.out.println("  " + name + "  (in " + count + " palettes)"));
    }

    /** A blueprint with its blocks swapped, or null if it has none of them. */
    static byte[] blueprint(byte[] all) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(all));
        int magic = in.readInt();
        byte[] header = part(in), thumbnail = part(in), blocks = part(in);
        byte[] rest = in.readAllBytes();

        DataInputStream nbt = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(blocks)));
        int type = nbt.readByte();
        String rootName = nbt.readUTF();
        int before = swapped;
        Object root = read(nbt, type, false);
        if (swapped == before) {
            return null;
        }
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(packed))) {
            out.writeByte(type);
            out.writeUTF(rootName);
            write(out, type, root);
        }
        ByteArrayOutputStream whole = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(whole);
        out.writeInt(magic);
        out.writeInt(header.length);
        out.write(header);
        out.writeInt(thumbnail.length);
        out.write(thumbnail);
        out.writeInt(packed.size());
        out.write(packed.toByteArray());
        out.write(rest);
        return whole.toByteArray();
    }

    /**
     * A preset of Axiom's stamp tool with its blocks swapped, or null if it has none of them.
     * A preset is gzipped NBT, and holds a whole blueprint, as bytes, for each thing it stamps.
     */
    static byte[] preset(byte[] all) throws IOException {
        DataInputStream nbt = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(all)));
        int type = nbt.readByte();
        String rootName = nbt.readUTF();
        Object root = read(nbt, type, false);
        if (!inside(root)) {
            return null;
        }
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(packed))) {
            out.writeByte(type);
            out.writeUTF(rootName);
            write(out, type, root);
        }
        return packed.toByteArray();
    }

    /** Swaps the blocks of every blueprint held anywhere inside this NBT. True if any changed. */
    static boolean inside(Object nbt) throws IOException {
        boolean any = false;
        if (nbt instanceof NbtList) {
            for (Object item : ((NbtList) nbt).items) {
                any |= inside(item);
            }
        } else if (nbt instanceof Compound) {
            for (Map.Entry<String, Object> entry : ((Compound) nbt).values.entrySet()) {
                if (entry.getKey().equals("Blueprint") && entry.getValue() instanceof byte[]) {
                    byte[] after = blueprint((byte[]) entry.getValue());
                    if (after != null) {
                        entry.setValue(after);
                        any = true;
                    }
                } else {
                    any |= inside(entry.getValue());
                }
            }
        }
        return any;
    }

    static byte[] part(DataInputStream in) throws IOException {
        byte[] bytes = new byte[in.readInt()];
        in.readFully(bytes);
        return bytes;
    }

    /** A list keeps the type of its elements beside them, so an empty one can be written back as it was. */
    static final class NbtList {
        int type;
        final List<Object> items = new ArrayList<>();
    }

    /** A compound keeps the type of each of its values beside it. */
    static final class Compound {
        final Map<String, Integer> types = new LinkedHashMap<>();
        final Map<String, Object> values = new LinkedHashMap<>();
    }

    static Object read(DataInputStream in, int type, boolean inPalette) throws IOException {
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: {
                byte[] bytes = new byte[in.readInt()];
                in.readFully(bytes);
                return bytes;
            }
            case 8: return in.readUTF();
            case 9: {
                NbtList list = new NbtList();
                list.type = in.readByte();
                int count = in.readInt();
                for (int i = 0; i < count; i++) {
                    list.items.add(read(in, list.type, inPalette));
                }
                return list;
            }
            case 10: {
                Compound compound = new Compound();
                while (true) {
                    int valueType = in.readByte();
                    if (valueType == 0) {
                        break;
                    }
                    String key = in.readUTF();
                    Object value = read(in, valueType, key.equals("palette"));
                    // A palette entry is a compound straight inside a list called palette, with the block's name in it.
                    if (inPalette && key.equals("Name") && valueType == 8) {
                        SEEN.merge((String) value, 1, Integer::sum);
                        String replacement = SWAP.get(value);
                        if (replacement != null) {
                            value = replacement;
                            swapped++;
                        }
                    }
                    compound.types.put(key, valueType);
                    compound.values.put(key, value);
                }
                String[] drop = inPalette ? DROP.get(compound.values.get("Name")) : null;
                if (drop != null && compound.values.get("Properties") instanceof Compound) {
                    Compound properties = (Compound) compound.values.get("Properties");
                    for (String property : drop) {
                        if (properties.values.remove(property) != null) {
                            properties.types.remove(property);
                            swapped++;
                        }
                    }
                }
                return compound;
            }
            case 11: {
                int[] ints = new int[in.readInt()];
                for (int i = 0; i < ints.length; i++) {
                    ints[i] = in.readInt();
                }
                return ints;
            }
            case 12: {
                long[] longs = new long[in.readInt()];
                for (int i = 0; i < longs.length; i++) {
                    longs[i] = in.readLong();
                }
                return longs;
            }
            default: throw new IOException("Unknown NBT tag " + type);
        }
    }

    static void write(DataOutputStream out, int type, Object value) throws IOException {
        switch (type) {
            case 1: out.writeByte((Byte) value); break;
            case 2: out.writeShort((Short) value); break;
            case 3: out.writeInt((Integer) value); break;
            case 4: out.writeLong((Long) value); break;
            case 5: out.writeFloat((Float) value); break;
            case 6: out.writeDouble((Double) value); break;
            case 7: out.writeInt(((byte[]) value).length); out.write((byte[]) value); break;
            case 8: out.writeUTF((String) value); break;
            case 9: {
                NbtList list = (NbtList) value;
                out.writeByte(list.type);
                out.writeInt(list.items.size());
                for (Object item : list.items) {
                    write(out, list.type, item);
                }
                break;
            }
            case 10: {
                Compound compound = (Compound) value;
                for (Map.Entry<String, Object> entry : compound.values.entrySet()) {
                    int valueType = compound.types.get(entry.getKey());
                    out.writeByte(valueType);
                    out.writeUTF(entry.getKey());
                    write(out, valueType, entry.getValue());
                }
                out.writeByte(0);
                break;
            }
            case 11: {
                int[] ints = (int[]) value;
                out.writeInt(ints.length);
                for (int i : ints) {
                    out.writeInt(i);
                }
                break;
            }
            case 12: {
                long[] longs = (long[]) value;
                out.writeInt(longs.length);
                for (long l : longs) {
                    out.writeLong(l);
                }
                break;
            }
            default: throw new IOException("Unknown NBT tag " + type);
        }
    }
}
