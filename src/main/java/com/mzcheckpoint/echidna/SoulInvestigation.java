package com.mzcheckpoint.echidna;

import static com.mzcheckpoint.echidna.EchidnaDialogue.CONTENT;
import static com.mzcheckpoint.echidna.EchidnaDialogue.CURIOUS;
import static com.mzcheckpoint.echidna.EchidnaDialogue.ENIGMA;
import static com.mzcheckpoint.echidna.EchidnaDialogue.LEAN;
import static com.mzcheckpoint.echidna.EchidnaDialogue.NOD;
import static com.mzcheckpoint.echidna.EchidnaDialogue.NONE;
import static com.mzcheckpoint.echidna.EchidnaDialogue.SMILE;
import static com.mzcheckpoint.echidna.EchidnaDialogue.THINK;
import static com.mzcheckpoint.echidna.EchidnaDialogue.act;
import static com.mzcheckpoint.echidna.EchidnaDialogue.me;
import static com.mzcheckpoint.echidna.EchidnaDialogue.n;

import java.util.List;

import com.mzcheckpoint.echidna.EchidnaDialogue.Beat;
import com.mzcheckpoint.echidna.EchidnaDialogue.Opt;
import com.mzcheckpoint.soul.SoulModel;
import com.mzcheckpoint.soul.SoulReading;

/**
 * Echidna's investigation of the player's soul (pure Java; text and subtitles, no voice clips yet). One step per tea and only with new
 * evidence: 1 observation, 2 hypothesis (and a question for the player), 3 contradiction; after that, open questions about whatever is new.
 * She never says what she cannot know and never names the protagonist's origin.
 */
final class SoulInvestigation {
    private SoulInvestigation() {}

    static void options(List<Opt> o, SoulReading r) {
        o.add(new Opt(r.stage() == 0 ? "¿Qué ves en mi alma?" : r.canAdvance() ? "Me ha pasado algo más" : "Sobre mi alma...", "soul",
                r.stage() == 0 ? "Me están pasando cosas que no sé explicar. No en el cuerpo: más adentro. Tú miras todo con lupa. ¿Qué ves?"
                        : "Sobre eso de mi alma que estabas mirando..."));
        if (r.stage() == 2 && r.choice() == 0) {
            o.add(new Opt("Quiero saber la verdad", "soul_want", "Sea lo que sea, quiero saberlo. No me lo endulces."));
            o.add(new Opt("Prefiero no saberlo aún", "soul_unwant", "Creo que todavía no quiero saberlo. Déjame ser yo un rato más."));
        }
    }

    static void look(List<Beat> b, SoulReading r) {
        if (!r.canAdvance()) { waiting(b, r); return; }
        switch (r.stage()) {
            case 0 -> observation(b, r);
            case 1 -> hypothesis(b, r);
            case 2 -> contradiction(b, r);
            default -> openQuestion(b, r);
        }
    }

    /** Nothing to add: she says what would be worth bringing her, instead of repeating herself. */
    private static void waiting(List<Beat> b, SoulReading r) {
        if (r.lookedThisVisit()) {
            b.add(n(SMILE, NONE, 0, "soul_wait_today", "Por hoy ya miré. Mirar dos veces seguidas solo me devolvería mis propias sospechas."));
            return;
        }
        b.add(n(CURIOUS, THINK, 40, "soul_wait_data", "Desde la última vez no traes nada que no haya visto. Una teoría sin datos nuevos es solo un cuento."));
        if (!r.has(SoulModel.Mark.BOND_BROKEN))
            b.add(n(ENIGMA, NONE, 0, "soul_hint_curse", "Si algo llega a atarse a ti y logras cortarlo, ven. Las ataduras rotas dejan formas muy claras."));
        else if (!r.factorTouched())
            b.add(n(ENIGMA, NONE, 0, "soul_hint_factor", "El Culto tiene figuras que cargan cosas que no deberían. Si sobrevives cerca de una, cuéntame qué sentiste."));
        else
            b.add(n(ENIGMA, NONE, 0, "soul_hint_places", "Hay lugares donde algo permanece. Presta atención a lo que sientas en ellos, y luego ven."));
    }

    private static void observation(List<Beat> b, SoulReading r) {
        b.add(act(CURIOUS, LEAN, 40, "Echidna no te mira a los ojos, sino un poco más atrás."));
        b.add(n(CONTENT, NONE, 0, "soul_od_01", "Cada ser tiene su Od: lo que es suyo y de nadie más. No es el maná que se toma del mundo, ni la Puerta por la que pasa."));
        if (r.cursed()) b.add(n(CURIOUS, NONE, 0, "soul_od_02", "El tuyo está siendo bebido. Algo te mordió y sigue atado a ti. Encuéntralo antes de que termine."));
        else if (r.od() == SoulModel.OdState.STIRRED) b.add(n(CURIOUS, NONE, 0, "soul_od_03", "El tuyo está revuelto. Has estado cerca de algo que no te dejó indiferente."));
        else b.add(n(SMILE, NONE, 0, "soul_od_04", "El tuyo, hoy, está en calma. Eso no significa que sea como los demás."));
        b.add(n(SMILE, NONE, 0, "soul_od_05", "Lo anoto como observación, no como conclusión. Trae más, y veremos qué forma tiene."));
    }

    private static void hypothesis(List<Beat> b, SoulReading r) {
        b.add(n(CONTENT, NONE, 0, "soul_lagna_01", "Cuando alguien muere, su alma vuelve a Od Lagna. Allí se recibe lo que fue, y de allí el mundo sigue fluyendo."));
        if (r.exceptional() && r.returns() > 0) {
            b.add(n(CURIOUS, THINK, 50, "soul_hyp_01", "Mi hipótesis: tu alma trae marcas de cosas que el mundo no tiene anotadas como sucedidas."));
            b.add(me("say_soul_hyp", "¿Y eso qué significa? ¿Que estoy roto?"));
            b.add(n(CONTENT, NONE, 0, "soul_hyp_02", "Roto es algo que antes funcionaba de otra manera. Todavía no sé cómo funcionabas antes."));
        } else {
            b.add(n(CURIOUS, THINK, 50, "soul_hyp_03", "Mi hipótesis es modesta: tu alma responde a lo que vives, como cualquiera. Quiero ver hasta dónde."));
        }
        b.add(n(ENIGMA, NONE, 0, "soul_hyp_04", "Pero antes de seguir: si encuentro algo que no te guste, ¿quieres oírlo? Piénsalo."));
    }

    private static void contradiction(List<Beat> b, SoulReading r) {
        if (r.exceptional()) {
            b.add(n(CURIOUS, THINK, 50, "soul_con_01", "Algo no encaja. Un alma que vuelve tantas veces debería gastarse por los bordes. La tuya se gasta por el centro."));
            b.add(n(ENIGMA, NONE, 0, "soul_con_02", "Como si ese desgaste fuera anterior a tus regresos. Anterior a que yo te conociera, desde luego."));
            b.add(me("say_soul_con", "¿Anterior? Tengo la edad que tengo."));
            b.add(n(SMILE, NONE, 0, "soul_con_03", "De eso estás seguro tú. Yo acabo de perder una hipótesis que me gustaba mucho."));
        } else {
            b.add(n(CURIOUS, THINK, 50, "soul_con_04", "Esperaba encontrar algo extraño y encontré un alma que se defiende como puede. Me equivoqué, y es interesante."));
        }
        if (r.choice() == 2) b.add(n(SMILE, NOD, 14, "soul_con_05", "Pediste no saber. Guardaré el resto. No te mentiré: simplemente no lo diré."));
        else b.add(n(ENIGMA, NONE, 0, "soul_con_06", "Las preguntas que me quedan no las puedo responder desde esta mesa."));
    }

    private static void openQuestion(List<Beat> b, SoulReading r) {
        if (r.gate() == SoulModel.Gate.FORCED) {
            b.add(n(CURIOUS, NONE, 0, "soul_gate_01", "Primero lo urgente: tu Puerta está forzada. No la castigues hasta que se cierre aquello que la empuja."));
            return;
        }
        if (r.has(SoulModel.Mark.WEDGE_RESONANCE) && r.has(SoulModel.Mark.TREE_ANOMALY))
            b.add(n(ENIGMA, THINK, 50, "soul_q_two", "Un objeto te reconoce y un lugar te anota mal. Son dos anomalías distintas. No voy a fingir que sé si comparten raíz."));
        else if (r.has(SoulModel.Mark.WEDGE_RESONANCE))
            b.add(n(CURIOUS, THINK, 40, "soul_q_wedge", "Un objeto respondió a tu mano. Los objetos no suelen tener opinión sobre quién los sostiene."));
        else if (r.has(SoulModel.Mark.TREE_ANOMALY))
            b.add(n(CURIOUS, THINK, 40, "soul_q_tree", "Bajo ese árbol tu registro se comporta mal. No es tu alma la que cambia: es lo que queda escrito de ella."));
        else if (r.has(SoulModel.Mark.MIST_TOUCHED))
            b.add(n(CONTENT, NONE, 0, "soul_q_mist", "La niebla de la Ballena no arranca las páginas: las vuelve ilegibles. Es casi peor para quien quiere saber."));
        else if (r.has(SoulModel.Mark.OWN_GRAVE)) b.add(n(ENIGMA, LEAN, 40, "soul_q_grave", "Volviste a un sitio donde caíste en un tiempo que ya no ocurrió. ¿Cómo puede un lugar guardar lo que no pasó? No lo sé."));
        else if (r.has(SoulModel.Mark.FACTOR_TOUCHED)) b.add(n(CURIOUS, THINK, 40, "soul_q_factor", "Un Factor de Bruja te rozó. Lo que me pregunto no es qué te hizo, sino por qué no te hizo más."));
        else if (r.has(SoulModel.Mark.BOND_BROKEN)) b.add(n(CURIOUS, NONE, 0, "soul_q_bond", "Cortaste una atadura y ahora reconoces la siguiente. Tu alma aprende. No todas lo hacen."));
        else if (r.has(SoulModel.Mark.RETURNED_OFTEN)) b.add(n(ENIGMA, NONE, 0, "soul_q_returns", "Has vuelto muchas veces. No preguntaré cómo. Pregunto cuánto de ti llega completo cada vez."));
        else b.add(n(CURIOUS, NONE, 0, "soul_q_plain", "Traes datos nuevos. Ninguno contradice lo anterior, y eso, en tu caso, casi me decepciona."));
        if (r.blurred() > 0 && r.choice() != 2)
            b.add(n(ENIGMA, NONE, 0, "soul_q_blur", "Además, Od Lagna tiene anotaciones borrosas en este mundo. Ni siquiera aquello que todo lo recibe lo entiende todo."));
    }

    static void wants(List<Beat> b) {
        b.add(n(SMILE, NOD, 14, "soul_want_01", "Bien. Te diré lo que averigüe, incluido lo que no sepa. Eso último será, me temo, la mayor parte."));
    }

    static void doesNotWant(List<Beat> b) {
        b.add(n(CONTENT, NONE, 0, "soul_unwant_01", "Es una respuesta legítima, aunque a mí me cueste entenderla. Seguiré mirando y callaré lo que veo."));
    }
}
