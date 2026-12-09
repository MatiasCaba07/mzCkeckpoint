package com.mzcheckpoint.cult;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.cult.CultRules.SiteType;

/**
 * Original texts of the Witch Cult's Gospels and documents (Spanish; nothing copied from novels, scripts or anime dialogue). Pure Java, no Minecraft imports.
 * The Gospels reveal the cult progressively: volume I speaks in rumours (coarse direction, distance to 200), II gives rounder facts (50), III is precise (20).
 * Each reading ends with one dynamic "clue" page computed by the server from the real site registry (see CultService#clueFor) and adapts a passage to the reader's scent level.
 */
public final class GospelText {
    private GospelText() {}

    public enum Kind {
        GOSPEL_I("witch_gospel_1", 1), GOSPEL_II("witch_gospel_2", 2), GOSPEL_III("witch_gospel_3", 3),
        DOC_ORDERS("cult_orders", 1), DOC_LEDGER("cult_ledger", 2), DOC_MAP("cult_map", 3);
        public final String itemId; public final int volume;
        Kind(String id, int v) { itemId = id; volume = v; }
        public boolean isGospel() { return ordinal() < 3; }
        public static Kind byItem(String id) { for (Kind k : values()) if (k.itemId.equals(id)) return k; return null; }
    }

    public static String title(Kind k) {
        return switch (k) {
            case GOSPEL_I -> "Evangelio de la Ceniza";
            case GOSPEL_II -> "Evangelio de los Caminos";
            case GOSPEL_III -> "Evangelio de los Que Velan";
            case DOC_ORDERS -> "Orden de marcha";
            case DOC_LEDGER -> "Registro de depósito";
            case DOC_MAP -> "Plano tosco";
        };
    }

    private static final String[] SCENT = {
        "Nada te sigue todavía. Eso no durará: toda sombra aprende, con el tiempo, el camino hacia quien camina sin ella.",
        "Hay un rastro tenue en ti, como el humo de una vela apagada en un cuarto cerrado. Los que velan lo notan sólo si se quedan quietos.",
        "El olor se te ha pegado a la ropa. Los hermanos de la linde fruncirán la frente al cruzarse contigo, y algunos te seguirán un rato.",
        "Hueles a Ella. Quien lleva ese perfume no es un viandante: es una señal. Los de la capucha te reconocerán sin verte la cara.",
        "El aroma te precede y te sobrevive. Ya no eres visitante de este camino: eres su motivo. Que nadie vele sin saberlo."
    };

    public static List<String> pages(Kind k, int scent, String clue) {
        List<String> p = new ArrayList<>();
        int s = CultRules.scentLevel(scent);
        switch (k) {
            case GOSPEL_I -> {
                p.add("EVANGELIO DE LA CENIZA\n\nQuien lee esto ya ha respirado algo que no era aire.\n\nNo preguntes quién escribe: la mano es de muchos y la tinta, de uno solo. Lo que sigue se dice bajo la capucha y no al sol.");
                p.add("Primera palabra\n\nEl mundo se repite como el pan que nadie parte. Sólo Ella recuerda el sabor de cada hogaza.\n\nLos que velamos no pedimos entender. Pedimos estar cerca cuando el recuerdo se vuelva a abrir.");
                p.add("Segunda palabra: el olor\n\n" + SCENT[s]);
                p.add("Tercera palabra\n\nSi encuentras un fuego sin dueño en la espesura, no lo apagues. Los hermanos de la linde cuidan las brasas para que el camino no se enfríe.\n\nSi lo apagas, alguien lo notará.");
                p.add(clue);
            }
            case GOSPEL_II -> {
                p.add("EVANGELIO DE LOS CAMINOS\n\nTres clases de caminantes hay bajo la capucha: los que cargan, los que guardan y los que guían.\n\nLos que guían llevan el borde de la manga rojo. No los confundas con los que sólo obedecen.");
                p.add("De las patrullas\n\nNunca más de cinco. Nunca por el mismo sendero dos noches. El que lleva el pliego camina en medio; el guía, delante; los demás, donde la sombra sea espesa.\n\nSi te cruzas con una y no te ven, no te creas a salvo: te vieron y esperan a que te acerques.");
                p.add("De los lugares\n\nEn los bosques altos hay claros donde se reúnen a leer. En los bosques de cedro y de musgo hay puertas pequeñas bajo las raíces. Nada de eso figura en ningún mapa de aldea.\n\nLas aldeas con cristales en el borde no son asunto nuestro. Que ardan sus faroles; no los tocamos.");
                p.add("Del olor\n\n" + SCENT[s]);
                p.add(clue);
            }
            case GOSPEL_III -> {
                p.add("EVANGELIO DE LOS QUE VELAN\n\nQuien lee la tercera página ya está dentro. Ya no hay manera cortés de salir.\n\nEsto es lo que se enseña a quien guarda una puerta: mira el suelo, cuenta tus pasos, nunca des la espalda a la escalera.");
                p.add("De los depósitos\n\nLo valioso se guarda donde nadie mira hacia abajo: una trampilla entre helechos, un tocón demasiado limpio, un tronco caído que nunca se pudre.\n\nLas bodegas sirven para esperar. Los archivos, para recordar. Las dos cosas son una sola oración.");
                p.add("Del guía y de la sombra\n\nSi el guía cae, el más antiguo toma la capucha. Si el más antiguo cae, la toma el que quede en pie. Un grupo sin guía no es un grupo: es una fila de personas asustadas.\n\nEnseña esto a los nuevos antes que los salmos.");
                p.add("Del olor\n\n" + SCENT[s] + "\n\nAnota la hora en que lo leíste. A Ella no le importa el reloj, pero a nosotros, sí.");
                p.add(clue);
            }
            case DOC_ORDERS -> {
                p.add("ORDEN DE MARCHA\n\nAl portador y a su escolta:\n\nSalir antes del alba por la linde del bosque. Marchar sin antorcha. No hablar con extraños; no detenerse en claros abiertos. El pliego no se abre hasta el relevo.");
                p.add("Contingencias\n\nSi alguien os sigue a distancia, no lo enfrentéis: desviad el rumbo y avisad al guía con la señal acordada.\n\nSi alguien os sigue y huele a la Bruja, no desviéis: avisad a todos. Esa persona ya sabe adónde vamos.");
                p.add(clue);
            }
            case DOC_LEDGER -> {
                p.add("REGISTRO DE DEPÓSITO\n\nEntradas: velas rojas, pergaminos sin firma, un barril de aceite, dos sacos de pan duro. Una caja de sal gris.\n\nSalidas: nada. Quien retire algo debe dejar su nombre; nadie ha dejado ninguno.");
                p.add("Observaciones del guardián\n\nLa trampilla vuelve a atascarse con la humedad. Se ha reforzado con tablas. Si alguien la abre sin conocerla, que no baje por la escalera de mano: que tosa fuerte. Alguien lo oirá.");
                p.add(clue);
            }
            case DOC_MAP -> {
                p.add("PLANO TOSCO\n\nUn trazo de carbón sobre papel gris: tres cruces unidas por una línea quebrada. Debajo, apuntado con prisa:\n\n«Si falta el tercero, nadie vuelve a buscarlo.»");
                p.add(clue);
            }
        }
        return p;
    }

    private static String where(SiteType t) {
        return switch (t) {
            case CAMP -> "un campamento oculto entre los árboles";
            case MEETING -> "un claro donde se reúnen a leer";
            case CELLAR -> "una bodega bajo una trampilla";
            case ARCHIVE -> "un archivo bajo tierra";
        };
    }

    /** Wording of the dynamic page for a site at (dx, dz) from the reader; precision grows with the volume. */
    public static String clue(Kind k, SiteType t, double dx, double dz) {
        int step = CultRules.clueStep(k.volume);
        int dist = CultRules.roundTo(Math.sqrt(dx * dx + dz * dz), step);
        if (dist < step) dist = step;
        String dir = CultRules.direction(dx, dz);
        return switch (k.volume) {
            case 1 -> "Lo que se rumorea\n\nMás allá de lo que recorrerías en una jornada, hacia el " + dir + ", dicen que hay lugares donde el culto se junta. Alguien habló de unos " + dist + " pasos. Nadie volvió a confirmarlo.";
            case 2 -> "Lo que se sabe\n\nHacia el " + dir + ", a unos " + dist + " pasos, hay " + where(t) + ". Los hermanos que lo cuidan rotan cada pocos días.";
            default -> "Lo que se ordena\n\nAl " + dir + ", a unos " + dist + " pasos exactos de donde lees, está " + where(t) + ". Entra por donde menos parezca una entrada.";
        };
    }

    public static String noClue(Kind k) {
        return switch (k.volume) {
            case 1 -> "Lo que se rumorea\n\nNo quedan rumores nuevos en este papel: todo lo que prometía ya te lo dijo, o ya no queda nada por decir cerca de aquí.";
            case 2 -> "Lo que se sabe\n\nLas líneas siguientes están tachadas. Lo que no ves en ellas, aún no ha sido construido para ti.";
            default -> "Lo que se ordena\n\nNada más. Quien guarda esta página sabe todo lo que Ella permitió.";
        };
    }
}
