package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pruebas de la bolsa: capacidad, entrega parcial, códec versionado, datos ilegibles y conservación de objetos con Return by Death. */
public class BagSim {
    /** Destruye una parte con un golpe cortante enorme (la pérdida es inmediata en el modelo de First Aid). */
    static void lose(BodyState s, BodyPart p) { s.hit(p, 100, 0, true, true, new java.util.ArrayList<>()); }
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    static final ItemCodec<String> C = new ItemCodec<>() {
        public String encode(String i) { return "item/" + i; }
        public String decode(String t) { return t.startsWith("item/") ? t.substring(5) : null; }
    };

    public static void main(String[] a) {
        List<String> log = new ArrayList<>();

        // capacidad derivada de las vías: una entrada por vía, máximo 3
        Bag<String> bag = new Bag<>(C);
        ok(bag.deposit(BagSource.OFFHAND_ARM_LOSS, "escudo"), "entra");
        ok(!bag.deposit(BagSource.OFFHAND_ARM_LOSS, "antorcha"), "segunda en la misma vía: no entra (queda donde estaba)");
        ok(bag.deposit(BagSource.ARMOR_LEGGINGS, "grebas") && bag.deposit(BagSource.ARMOR_BOOTS, "botas"), "las otras dos vías entran");
        ok(bag.size() == 3 && BagSource.values().length == 3, "capacidad máxima 3");
        ok(!bag.deposit(null, "x") && !bag.deposit(BagSource.ARMOR_BOOTS, null), "argumentos inválidos no entran");

        // entrega parcial: lo que el destino no acepta se queda
        Set<String> accepts = new HashSet<>(Set.of("grebas"));
        Bag.Delivery d = bag.deliver(s -> true, accepts::contains, log::add);
        ok(d.delivered() == 1 && d.kept() == 2 && bag.size() == 2, "entrega parcial: 1 entregado, 2 conservados");
        ok(bag.contains(BagSource.OFFHAND_ARM_LOSS) && bag.contains(BagSource.ARMOR_BOOTS), "lo no entregado sigue en la bolsa");
        ok(log.size() == 2, "cada entrega fallida queda registrada: " + log);
        // solo se entregan las vías liberadas
        d = bag.deliver(s -> s == BagSource.ARMOR_BOOTS, i -> true, log::add);
        ok(d.delivered() == 1 && bag.contains(BagSource.OFFHAND_ARM_LOSS) && !bag.contains(BagSource.ARMOR_BOOTS), "solo la vía liberada");
        // un destino que lanza excepción no pierde el objeto
        d = bag.deliver(s -> true, i -> { throw new IllegalStateException("x"); }, log::add);
        ok(d.delivered() == 0 && bag.size() == 1, "excepción en la entrega: se conserva");

        // códec
        bag = new Bag<>(C); bag.deposit(BagSource.OFFHAND_ARM_LOSS, "escudo|con:raros"); bag.deposit(BagSource.ARMOR_BOOTS, "botas");
        String enc = bag.encode();
        Bag<String> back = Bag.decode(enc, C, log::add);
        ok(back.encode().equals(enc) && back.size() == 2 && "escudo|con:raros".equals(back.peek(BagSource.OFFHAND_ARM_LOSS)), "ida y vuelta, con separadores dentro del objeto");
        ok(Bag.decode(null, C, log::add).isEmpty() && Bag.decode("", C, log::add).isEmpty(), "vacío es vacío");

        // datos ilegibles: se conservan idénticos
        log.clear();
        String futuro = "2|1|offhand:AAAA";
        Bag<String> f = Bag.decode(futuro, C, log::add);
        ok(f.isUnreadable() && f.encode().equals(futuro) && !f.isEmpty(), "versión futura: texto conservado idéntico");
        ok(!f.deposit(BagSource.ARMOR_BOOTS, "botas"), "una bolsa ilegible no recibe objetos (quedan donde estaban)");
        ok(f.deliver(s -> true, i -> true, log::add).delivered() == 0, "ni entrega");
        for (String rota : new String[] {"1|2|offhand:AAAA", "1|1|xx:AAAA", "1|1|offhand", "1|1|offhand:!!!", "1|2|offhand:AAAA|offhand:AAAA", "1|9|a", "1|-1", "x"}) {
            Bag<String> r = Bag.decode(rota, C, log::add);
            ok(r.encode().equals(rota) && r.isUnreadable(), "estructura rota conservada: " + rota);
        }
        // un objeto ilegible dentro de una bolsa legible se conserva
        String raw = java.util.Base64.getEncoder().encodeToString("raro/forma-nueva".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String mix = "1|2|offhand:" + raw + "|boots:" + java.util.Base64.getEncoder().encodeToString("item/botas".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Bag<String> m = Bag.decode(mix, C, log::add);
        ok(!m.isUnreadable() && m.size() == 2 && m.peek(BagSource.OFFHAND_ARM_LOSS) == null, "objeto ilegible detectado");
        ok(m.encode().equals(mix), "se vuelve a escribir idéntico");
        d = m.deliver(s -> true, i -> true, log::add);
        ok(d.delivered() == 1 && d.kept() == 1 && m.size() == 1 && m.encode().contains(raw), "el ilegible no se entrega ni se pierde");

        // política de equipo A11
        BodyBalance b = BodyBalance.defaults();
        BodyState s = new BodyState(b);
        ArmorPolicy.Locked l = ArmorPolicy.locked(s, BodyPart.ARM_L);
        ok(!l.leggings() && !l.boots() && !l.offhand(), "cuerpo sano: nada bloqueado");
        lose(s, BodyPart.LEG_R);
        l = ArmorPolicy.locked(s, BodyPart.ARM_L);
        ok(l.leggings() && l.boots() && !l.offhand(), "pierna perdida: grebas y botas");
        s = new BodyState(b); lose(s, BodyPart.FOOT_L);
        l = ArmorPolicy.locked(s, BodyPart.ARM_L);
        ok(!l.leggings() && l.boots(), "pie perdido: solo botas");
        s = new BodyState(b); lose(s, BodyPart.ARM_L);
        l = ArmorPolicy.locked(s, BodyPart.ARM_L);
        ok(l.offhand() && !l.leggings() && !l.boots(), "brazo perdido: mano secundaria, el peto no depende de los brazos");
        ok(!ArmorPolicy.locked(s, BodyPart.ARM_R).offhand(), "otro brazo de mano secundaria: no bloqueado");

        // conservación con Return by Death: inventario + bolsa se restauran del mismo instante
        List<String> inv = new ArrayList<>(List.of("espada", "grebas", "botas", "escudo"));
        Bag<String> live = new Bag<>(C);
        String invSnap = String.join(",", inv), bagSnap = live.encode();           // punto de control (bolsa vacía)
        // lesión posterior: grebas y botas pasan a la bolsa
        inv.remove("grebas"); live.deposit(BagSource.ARMOR_LEGGINGS, "grebas");
        inv.remove("botas"); live.deposit(BagSource.ARMOR_BOOTS, "botas");
        ok(count(inv, live, "grebas") == 1 && count(inv, live, "botas") == 1, "mientras tanto cada objeto existe una sola vez");
        // muerte y restauración
        inv = new ArrayList<>(List.of(invSnap.split(",")));
        live = Bag.decode(bagSnap, C, log::add);
        ok(count(inv, live, "grebas") == 1 && count(inv, live, "botas") == 1 && count(inv, live, "espada") == 1 && count(inv, live, "escudo") == 1, "tras restaurar: sin pérdida ni duplicación");
        // checkpoint con bolsa no vacía (entrega parcial pendiente) también se conserva
        live = new Bag<>(C); inv = new ArrayList<>(List.of("espada")); live.deposit(BagSource.ARMOR_BOOTS, "botas");
        invSnap = String.join(",", inv); bagSnap = live.encode();
        final List<String> inv2 = inv; inv2.add("pico"); Bag.Delivery dd = live.deliver(s2 -> true, i -> { inv2.add(i); return true; }, log::add);
        ok(dd.delivered() == 1 && count(inv, live, "botas") == 1, "entrega normal");
        inv = new ArrayList<>(List.of(invSnap.split(","))); live = Bag.decode(bagSnap, C, log::add);
        ok(count(inv, live, "botas") == 1 && count(inv, live, "pico") == 0, "restaurar revierte la entrega sin duplicar");

        System.out.println("BagSim: " + checks + " comprobaciones OK");
    }

    static int count(List<String> inv, Bag<String> bag, String item) {
        int n = 0;
        for (String i : inv) if (i.equals(item)) n++;
        for (BagSource s : BagSource.values()) if (item.equals(bag.peek(s))) n++;
        return n;
    }
}
