package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.nio.charset.StandardCharsets;

/**
 * Bolsa: guarda intactos los objetos que el cuerpo ya no puede usar (mano secundaria de un brazo perdido, grebas y botas
 * sin pierna o pie). Reglas (política conservadora, decisión A11):
 *  - un objeto entra solo si hay lugar (una entrada por vía); si no entra, QUEDA DONDE ESTABA: nunca se borra ni se tira;
 *  - un objeto sale solo si el destino lo aceptó; si no lo aceptó, sigue en la bolsa (entrega parcial, con registro);
 *  - un texto guardado que no se puede leer (versión desconocida, objeto ilegible) se conserva tal cual y se vuelve a
 *    escribir idéntico: nunca se descarta ni se "repara" en silencio.
 */
public final class Bag<T> {

    public static final int VERSION = 1;

    private static final class Entry<T> {
        final BagSource source; final T item; final String raw;
        Entry(BagSource source, T item, String raw) { this.source = source; this.item = item; this.raw = raw; }
    }

    private final ItemCodec<T> codec;
    private final List<Entry<T>> entries = new ArrayList<>();
    /** Texto completo de una bolsa que no se pudo interpretar (versión desconocida o estructura rota). */
    private String unreadable;

    public Bag(ItemCodec<T> codec) { this.codec = Objects.requireNonNull(codec); }

    public int size() { return entries.size(); }
    public boolean isEmpty() { return entries.isEmpty() && unreadable == null; }
    public boolean isUnreadable() { return unreadable != null; }
    public boolean contains(BagSource s) { for (Entry<T> e : entries) if (e.source == s) return true; return false; }

    /** Objetos legibles de una vía (vacío si no hay o si el texto no se pudo leer). */
    public T peek(BagSource s) { for (Entry<T> e : entries) if (e.source == s) return e.item; return null; }

    /**
     * Intenta guardar un objeto. Devuelve false si NO se guardó (vía ya ocupada, bolsa ilegible o argumento inválido): en ese
     * caso el llamador debe dejar el objeto donde estaba.
     */
    public boolean deposit(BagSource source, T item) {
        if (source == null || item == null || unreadable != null || contains(source)) return false;
        String raw;
        try { raw = codec.encode(item); } catch (RuntimeException e) { return false; }
        if (raw == null) return false;
        entries.add(new Entry<>(source, item, raw));
        return true;
    }

    /** Resultado de una entrega. */
    public record Delivery(int delivered, int kept) {}

    /**
     * Entrega las vías que cumplen {@code release}. {@code give} devuelve true si el destino aceptó el objeto completo.
     * Lo que no se acepta se queda en la bolsa y se registra.
     */
    public Delivery deliver(Predicate<BagSource> release, Predicate<T> give, Consumer<String> log) {
        int ok = 0, kept = 0;
        if (unreadable != null) { log.accept("bolsa ilegible: se conserva intacta, no se entrega nada"); return new Delivery(0, 0); }
        for (int i = 0; i < entries.size(); ) {
            Entry<T> e = entries.get(i);
            if (!release.test(e.source)) { i++; continue; }
            if (e.item == null) { kept++; log.accept("entrada " + e.source.key() + " ilegible: se conserva sin tocar"); i++; continue; }
            boolean given;
            try { given = give.test(e.item); } catch (RuntimeException ex) { given = false; }
            if (given) { entries.remove(i); ok++; }
            else { kept++; log.accept("entrega parcial: " + e.source.key() + " no se pudo entregar; sigue en la bolsa"); i++; }
        }
        return new Delivery(ok, kept);
    }

    /** Texto versionado. Si la bolsa era ilegible devuelve exactamente el texto original. */
    public String encode() {
        if (unreadable != null) return unreadable;
        StringBuilder b = new StringBuilder();
        b.append(VERSION).append('|').append(entries.size());
        for (Entry<T> e : entries) {
            b.append('|').append(e.source.key()).append(':')
             .append(Base64.getEncoder().encodeToString((e.item != null ? codec.encode(e.item) : e.raw).getBytes(StandardCharsets.UTF_8)));
        }
        return b.toString();
    }

    /** Lee una bolsa. Nunca lanza ni descarta: lo ilegible se conserva. {@code log} recibe los avisos. */
    public static <T> Bag<T> decode(String text, ItemCodec<T> codec, Consumer<String> log) {
        Bag<T> bag = new Bag<>(codec);
        if (text == null || text.isEmpty()) return bag;
        try {
            String[] f = text.split("\\|", -1);
            if (f.length < 2 || Integer.parseInt(f[0]) != VERSION) throw new IllegalArgumentException("versión");
            int n = Integer.parseInt(f[1]);
            if (n < 0 || n != f.length - 2 || n > BagSource.values().length) throw new IllegalArgumentException("cantidad");
            List<Entry<T>> tmp = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int c = f[i + 2].indexOf(':');
                if (c < 0) throw new IllegalArgumentException("entrada");
                BagSource s = BagSource.fromKey(f[i + 2].substring(0, c));
                if (s == null) throw new IllegalArgumentException("vía desconocida");
                for (Entry<T> e : tmp) if (e.source == s) throw new IllegalArgumentException("vía repetida");
                String raw = new String(Base64.getDecoder().decode(f[i + 2].substring(c + 1)), StandardCharsets.UTF_8);
                T item = null;
                try { item = codec.decode(raw); } catch (RuntimeException e) { /* se conserva el texto */ }
                if (item == null) log.accept("objeto de la vía " + s.key() + " no se pudo leer; se conserva el texto original");
                tmp.add(new Entry<>(s, item, raw));
            }
            bag.entries.addAll(tmp);
        } catch (RuntimeException e) {
            bag.entries.clear();
            bag.unreadable = text;
            log.accept("bolsa no interpretable (" + e.getMessage() + "): se conserva el texto original sin cambios");
        }
        return bag;
    }
}
