package com.mzcheckpoint.npc;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Encargos opcionales de la mansión y la capital. Se aceptan o se rechazan en la misma conversación. El estado se guarda como
 * el de los vecinos de Valdoria (con el id "encargo_..."), así que Return by Death lo devuelve junto con el inventario.
 */
final class Errands {
    private Errands() {}

    /** {@code who}: quién lo pide (clave del personaje o nombre del vecino); {@code from}-{@code to}: etapas en que se ofrece. */
    record Errand(String id, String who, int from, int to, Predicate<ItemStack> wanted, int count, String what,
                  Item reward, int amount, String ask, String yes, String remind, String thanks) {
        String key() { return "encargo_" + id; }
    }

    static final String BAKER = "Panadera", CARRIER = "Aguador";

    static final List<Errand> ALL = List.of(
        new Errand("lena", "rem", 45, 69, s -> s.is(ItemTags.LOGS), 8, "troncos", Items.COOKED_BEEF, 4,
            "La cocina consume más leña de la que Rem calculó. Ocho troncos bastarían. Solo si tiene tiempo.", "Yo los consigo.",
            "Ocho troncos. Rem puede esperar, la cocina no tanto.", "Están secos. Rem preparó algo para usted, por las molestias."),
        new Errand("flores", "ram", 45, 69, s -> s.is(ItemTags.SMALL_FLOWERS), 5, "flores pequeñas", Items.GOLDEN_CARROT, 4,
            "El florero del pasillo está vacío y Ram no piensa salir por flores. Cinco. Tú sí.", "Está bien, voy.",
            "Cinco flores. Contar no es tan difícil.", "Aceptables. Toma, y no lo interpretes como gratitud."),
        new Errand("papel", "beatrice", 61, 69, s -> s.is(Items.PAPER), 6, "hojas de papel", Items.EXPERIENCE_BOTTLE, 6,
            "Betty necesita seis hojas de papel. No preguntes para qué, supongo.", "Las traigo.",
            "Seis hojas. Betty sabe contarlas.", "Servirán. Llévate eso y no toques nada al salir."),
        new Errand("trigo", BAKER, 51, 55, s -> s.is(Items.WHEAT), 6, "de trigo", Items.BREAD, 8,
            "El carro de harina no llegó. Con seis de trigo salvo la hornada. ¿Me echa una mano?", "Cuente conmigo.",
            "Seis de trigo, cuando pueda.", "¡Justo a tiempo! Llévese pan, que está caliente."),
        new Errand("carbon", CARRIER, 51, 55, s -> s.is(ItemTags.COALS), 4, "de carbón", Items.EMERALD, 3,
            "Hiervo el agua antes de venderla y me quedé sin fuego. ¿Me consigue cuatro de carbón?", "Lo intento.",
            "Cuatro de carbón. Aquí sigo.", "Con esto tiro hasta mañana. Lo justo es pagarle."),
        // de caza (bestiario): se ofrecen después del primer encargo del mismo personaje
        new Errand("colmillos", "ram", 45, 69, s -> is(s, "guiltylowe_fang"), 2, "colmillos de Guiltylowe", Items.EMERALD, 8,
            "Algo merodea el bosque de la mansión y Ram no piensa ensuciarse. Dos colmillos de Guiltylowe, como prueba.", "Iré a cazarlo.",
            "Dos colmillos. Procura volver entero, para no tener que limpiar.", "Vaya. Sigues con vida. Toma tu paga."),
        new Errand("petalos", "beatrice", 61, 69, s -> is(s, "courtesan_flower"), 3, "flores de Oiranguma", Items.EXPERIENCE_BOTTLE, 12,
            "Hay un oso que lleva flores parásitas encima. Betty quiere tres para sus estudios, supongo.", "Las conseguiré.",
            "Tres flores. Betty no piensa ir a buscarlas.", "Están enteras. Más de lo que Betty esperaba, en realidad."));

    private static boolean is(ItemStack s, String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("mzcheckpoint:" + id);
    }

    /** El primer encargo sin terminar de ese personaje en esta etapa. */
    static Errand of(NpcData data, ServerPlayer p, String who, int stage) {
        for (Errand e : ALL)
            if (e.who().equals(who) && stage >= e.from() && stage <= e.to() && state(data, p, e) != NpcProgress.Quest.DONE) return e;
        return null;
    }

    static NpcProgress.Quest state(NpcData data, ServerPlayer p, Errand e) {
        return data.copy().progress(e.key(), p.getUUID()).quest;
    }

    /** Ofrece, recuerda o cobra el encargo de ese personaje. false si no hay nada que tratar. */
    static boolean talk(ServerPlayer p, String who, int stage) {
        MinecraftServer server = p.level().getServer();
        NpcData data = NpcStore.get(server);
        if (data == null || MathersMansion.busy(p)) return false;
        Errand e = of(data, p, who, stage);
        if (e == null) return false;
        NpcProgress.Quest quest = state(data, p, e);
        if (quest == NpcProgress.Quest.NONE) {
            MathersMansion.start(p, new String[][] {{who, e.ask()}, {"?", e.key()}}, x -> {
                if (NpcStore.update(server, d -> d.progress(e.key(), x.getUUID()).quest = NpcProgress.Quest.ACTIVE))
                    x.displayClientMessage(Component.literal("Encargo aceptado: " + e.count() + " " + e.what()), true);
            }, x -> { });
            return true;
        }
        if (count(p, e) < e.count()) {
            MathersMansion.say(p, who, e.remind());
            return true;
        }
        if (!NpcStore.update(server, d -> d.progress(e.key(), p.getUUID()).quest = NpcProgress.Quest.DONE)) return true;
        take(p, e);
        // a quien le cayó bien cómo te presentaste, paga mejor
        boolean liked = e.who().equals("ram") && Choices.chose(server, p.getUUID(), "llegada=franco")
            || e.who().equals("rem") && Choices.chose(server, p.getUUID(), "llegada=formal");
        ItemStack stack = new ItemStack(e.reward(), liked ? e.amount() * 2 : e.amount());
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        MathersMansion.say(p, who, e.thanks());
        return true;
    }

    /** Los objetos con nombre son de la historia: no cuentan ni se entregan. */
    private static boolean counts(ItemStack s, Errand e) { return e.wanted().test(s) && !s.has(DataComponents.CUSTOM_NAME); }

    static int count(ServerPlayer p, Errand e) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (counts(s, e)) n += s.getCount();
        }
        return n;
    }

    private static void take(ServerPlayer p, Errand e) {
        int left = e.count();
        for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!counts(s, e)) continue;
            int used = Math.min(left, s.getCount());
            s.shrink(used);
            left -= used;
        }
    }
}
