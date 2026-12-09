package com.mzcheckpoint.map;

import java.io.*;
import java.util.*;

/** Minimal lossless NBT reader and writer for the exporter (no Minecraft needed). */
public final class Nbt {
    private Nbt() {}
    public record Tag(int type, Object v) {}
    public record ListTag(int elem, List<Object> items) {}

    public static LinkedHashMap<String, Tag> read(byte[] b) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
        if (in.readByte() != 10) throw new IOException("la raiz no es un compound");
        in.readUTF();
        return compound(value(in, 10, 0));
    }

    @SuppressWarnings("unchecked")
    public static LinkedHashMap<String, Tag> compound(Object o) { return (LinkedHashMap<String, Tag>) o; }

    public static byte[] write(Map<String, Tag> root) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(10); out.writeUTF("");
        put(out, 10, root);
        return bytes.toByteArray();
    }

    private static Object value(DataInputStream in, int type, int depth) throws IOException {
        if (depth > 512) throw new IOException("NBT demasiado profundo");
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: { byte[] a = new byte[length(in)]; in.readFully(a); return a; }
            case 8: return in.readUTF();
            case 9: { int e = in.readByte(), n = in.readInt(); List<Object> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(value(in, e, depth + 1)); return new ListTag(e, l); }
            case 10: {
                LinkedHashMap<String, Tag> m = new LinkedHashMap<>();
                for (int t = in.readByte(); t != 0; t = in.readByte()) { String k = in.readUTF(); m.put(k, new Tag(t, value(in, t, depth + 1))); }
                return m;
            }
            case 11: { int[] a = new int[length(in)]; for (int i = 0; i < a.length; i++) a[i] = in.readInt(); return a; }
            case 12: { long[] a = new long[length(in)]; for (int i = 0; i < a.length; i++) a[i] = in.readLong(); return a; }
            default: throw new IOException("tipo NBT " + type);
        }
    }

    private static int length(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > 1 << 24) throw new IOException("longitud NBT " + n);
        return n;
    }

    private static void put(DataOutputStream out, int type, Object v) throws IOException {
        switch (type) {
            case 1 -> out.writeByte((Byte) v);
            case 2 -> out.writeShort((Short) v);
            case 3 -> out.writeInt((Integer) v);
            case 4 -> out.writeLong((Long) v);
            case 5 -> out.writeFloat((Float) v);
            case 6 -> out.writeDouble((Double) v);
            case 7 -> { byte[] a = (byte[]) v; out.writeInt(a.length); out.write(a); }
            case 8 -> out.writeUTF((String) v);
            case 9 -> { ListTag l = (ListTag) v; out.writeByte(l.elem()); out.writeInt(l.items().size()); for (Object o : l.items()) put(out, l.elem(), o); }
            case 10 -> { for (Map.Entry<String, Tag> e : compound(v).entrySet()) { out.writeByte(e.getValue().type()); out.writeUTF(e.getKey()); put(out, e.getValue().type(), e.getValue().v()); } out.writeByte(0); }
            case 11 -> { int[] a = (int[]) v; out.writeInt(a.length); for (int x : a) out.writeInt(x); }
            case 12 -> { long[] a = (long[]) v; out.writeInt(a.length); for (long x : a) out.writeLong(x); }
            default -> throw new IOException("tipo NBT " + type);
        }
    }
}
