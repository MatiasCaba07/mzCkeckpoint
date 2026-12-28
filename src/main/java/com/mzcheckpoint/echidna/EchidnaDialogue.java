package com.mzcheckpoint.echidna;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mzcheckpoint.soul.SoulModel;
import com.mzcheckpoint.soul.SoulReading;

/**
 * Echidna's script (pure Java, no Minecraft imports; tested by EchidnaSim). Personality: courteous, calm, never raises her voice; an insatiable
 * hunger for knowledge ("Witch of Greed"); she never lies but never says everything; gentle, slightly unsettling curiosity about the player's Return by Death.
 * Text is in Spanish and neutral in gender. Lines are written for this mod (they paraphrase her character, they do not quote the work).
 * {@code {n}} is replaced by the player's name. Expression/gesture ints are those of {@link com.mzcheckpoint.echidna.EchidnaEntity}.
 */
public final class EchidnaDialogue {
    private EchidnaDialogue() {}

    public static final int T_WHO = 1, T_WHY = 2, T_SCENT = 4, T_DEATH = 8, T_TRIALS = 16, T_SOUL = 32;

    /** One beat: she changes face/gesture and (optionally) speaks; {@code action} lines are stage directions (shown in italics). */
    public record Beat(int expr, int gesture, int gestureTicks, String text, boolean action, String voice, int speaker) {
        public Beat(int expr, int gesture, int gestureTicks, String text, boolean action, String voice) { this(expr, gesture, gestureTicks, text, action, voice, 0); }
        public Beat(int expr, int gesture, int gestureTicks, String text, boolean action) { this(expr, gesture, gestureTicks, text, action, null, 0); }
        /** True when the player's character says this line (speaker 1); its clip is in {@link VoiceTimings#PLAYER}. */
        public boolean byPlayer() { return speaker == 1; }
        /** Ticks to wait before the next beat. A voiced line waits for the real clip length (+ a short gap), so two clips never overlap. */
        public int hold() {
            if (text == null) return Math.max(20, gestureTicks + 6);
            int reading = Math.min(260, Math.max(24, 14 + (int) (text.length() * 1.7)));
            if (voice == null) return reading;
            int clip = byPlayer() ? VoiceTimings.PLAYER.getOrDefault(voice, 0) : VoiceTimings.ticks(voice);
            return Math.max(reading, clip + VoiceTimings.GAP_TICKS);
        }
    }

    /** {@code label}: short text of the menu button; {@code say}: what the player's character actually says (subtitle, and later the voice clip). */
    public record Opt(String label, String next, String say, String voice) {
        public Opt(String label, String next) { this(label, next, label, null); }
        public Opt(String label, String next, String say) { this(label, next, say, null); }
    }

    /** {@code after}: "menu", "wait_seat", "end_done", "end_leave", "end_wake" or the id of another node. */
    public record Node(String id, List<Beat> beats, String after) {}

    /** What the script knows about the player (read from the existing memory systems and the Garden file). */
    public record Ctx(long deaths, int scentLevel, String cause, int teaCount, boolean introDone, int topics, int stage, long divergences, SoulReading soul) {
        public Ctx(long deaths, int scentLevel, String cause, int teaCount, boolean introDone, int topics, int stage, long divergences) {
            this(deaths, scentLevel, cause, teaCount, introDone, topics, stage, divergences, SoulReading.NONE);
        }
    }

    public static final String[] IDS = {"greet_first", "greet_return", "invite", "pour", "intro", "welcome_back", "who", "why", "scent", "death", "trials", "soul",
        "closing", "leave_early", "dismount_note", "wake", "nudge_1", "nudge_2", "nudge_3"};

    private static Beat s(int expr, int gesture, int gt, String text) { return new Beat(expr, gesture, gt, text, false); }
    /** Spoken line: {@code voice} is the clip name under sounds/echidna/ceremony/. */
    private static Beat v(int expr, int gesture, int gt, String voice, String text) { return new Beat(expr, gesture, gt, text, false, voice); }
    /** Spoken line whose text has a dynamic value that the clip does not contain: voiced only when {@link VoiceTimings#PLAY_DYNAMIC}. */
    private static Beat vd(int expr, int gesture, int gt, String voice, String text) { return new Beat(expr, gesture, gt, text, false, VoiceTimings.PLAY_DYNAMIC ? voice : null); }
    /** New line that gets its voice automatically once its clip is listed in {@link VoiceTimings#CEREMONY}; until then it is text + subtitle only. */
    private static Beat n(int expr, int gesture, int gt, String clip, String text) { return new Beat(expr, gesture, gt, text, false, VoiceTimings.CEREMONY.containsKey(clip) ? clip : null); }
    /** A line the player's character says on his own while she talks. Voiced automatically once its clip is in {@link VoiceTimings#PLAYER}; until then text + subtitle. */
    private static Beat me(String clip, String text) { return new Beat(CONTENT, NONE, 0, text, false, VoiceTimings.PLAYER.containsKey(clip) ? clip : null, 1); }
    private static Beat act(int expr, int gesture, int gt, String text) { return new Beat(expr, gesture, gt, text, true); }

    private static final int SMILE = 0, OPEN = 1, CONTENT = 2, CURIOUS = 3, ENIGMA = 4;
    private static final int NONE = 0, WAVE = 1, SIP = 2, THINK = 3, LEAN = 4, NOD = 5, POUR = 6;

    public static int topicBit(String id) {
        return switch (id) { case "who" -> T_WHO; case "why" -> T_WHY; case "scent" -> T_SCENT; case "death" -> T_DEATH; case "trials" -> T_TRIALS; case "soul" -> T_SOUL; default -> 0; };
    }

    /** "minecraft:zombie_villager" -> "zombie villager". Empty stays empty. */
    public static String prettyCause(String c) {
        if (c == null) return "";
        int i = c.indexOf(':');
        return (i >= 0 ? c.substring(i + 1) : c).replace('_', ' ').replace('.', ' ').trim();
    }

    public static String menuPrompt(Ctx c) {
        return c.topics() == 0 ? "¿Qué te gustaría preguntarme?" : "¿Algo más que quieras saber?";
    }

    /** The choices on offer. Always at least "wake" (the way out). "closing" and "leave_early" are no longer offered (they were redundant with it); their nodes stay for old saves/tests. */
    public static List<Opt> options(Ctx c) {
        List<Opt> o = new ArrayList<>();
        o.add(new Opt("¿Quién eres?", "who", "Ok, ok, respira... Un jardín perfecto, una desconocida y té que nunca se enfría. Eso no pasa. ¿Quién eres tú, exactamente?", "who"));
        o.add(new Opt("¿Por qué me recibes?", "why", "Seguro que hay trampa. Siempre hay trampa. ¿Qué quieres de mí... y cuánto me va a costar?", "why"));
        o.add(new Opt("¿Notas algo extraño en mí?", "scent", "Dime que lo imagino. Siento que algo me persigue, como una sombra pegada a la espalda. ¿Tú también lo hueles?", "scent"));
        o.add(new Opt(c.deaths() > 0 ? "Hablemos de mis muertes" : "¿Qué sabes de mis muertes?", "death",
            c.deaths() > 0 ? "Muero, despierto, y todo sigue como si nada. Ya van varias veces. ¿Y tú sabes por qué a mí? Porque yo ni idea." : "Pregunta hipotética, nada raro: si alguien muriera y... volviera, ¿eso sería normal por aquí? Es por un amigo.",
            c.deaths() > 0 ? "death_again" : "death"));
        if ((c.topics() & (T_WHO | T_WHY)) == (T_WHO | T_WHY) || c.teaCount() > 0) o.add(new Opt("¿Qué son esas pruebas?", "trials", "¿Pruebas? Genial. Las pruebas siempre acaban con alguien llorando, y apuesto a que seré yo. ¿En qué consisten?", "trials"));
        if (c.soul().observations() > 0) o.add(new Opt("¿Qué ves en mi alma?", "soul", "Me están pasando cosas que no sé explicar. No en el cuerpo: más adentro. Tú miras todo con lupa. ¿Qué ves?"));
        o.add(new Opt("Despertar y volver al Santuario", "wake", "Esto es precioso, pero no puedo quedarme soñando. Tengo que despertar y arreglarlo todo. ¡Esta vez bien!", "wake"));
        return o;
    }

    /**
     * What Echidna reads in the player's soul. She looks a little further each time, never says what she does not know and never
     * names the protagonist's origin. Text and subtitles only (no voice clips yet).
     */
    private static void soul(List<Beat> b, SoulReading r) {
        b.add(act(CURIOUS, LEAN, 40, "Echidna no te mira a los ojos, sino un poco más atrás."));
        if (r.depth() == 0) {
            b.add(n(CONTENT, NONE, 0, "soul_od_01", "Cada ser tiene su Od: lo que es suyo y de nadie más. No es el maná que se toma del mundo, ni la Puerta por la que pasa."));
            if (r.cursed()) b.add(n(CURIOUS, NONE, 0, "soul_od_02", "El tuyo está siendo bebido. Algo te mordió y sigue atado a ti. Encuéntralo antes de que termine."));
            else if (r.factorTouched()) b.add(n(CURIOUS, NONE, 0, "soul_od_03", "El tuyo está revuelto. Has estado cerca de algo que no debería habitar en una persona."));
            else b.add(n(SMILE, NONE, 0, "soul_od_04", "El tuyo, hoy, está en calma. Eso no significa que sea como los demás."));
        } else if (r.depth() == 1) {
            b.add(n(CONTENT, NONE, 0, "soul_lagna_01", "Cuando alguien muere, su alma vuelve a Od Lagna. Allí todo lo que fue se recibe, y de allí el mundo sigue fluyendo."));
            b.add(n(ENIGMA, THINK, 50, "soul_lagna_02", r.exceptional() && r.returns() > 0
                ? "El mundo no recuerda que te hayas ido. Tu alma, sí. Trae marcas de viajes que Od Lagna no tiene anotados."
                : "De tu alma no veo nada que Od Lagna no sepa ya. Todavía."));
        } else {
            if (r.gate() == SoulModel.Gate.FORCED) b.add(n(CURIOUS, NONE, 0, "soul_gate_01", "Tu Puerta está forzada. No la castigues más hasta que se cierre aquello que la empuja."));
            else b.add(n(CONTENT, NONE, 0, "soul_gate_02", "Tu Puerta está quieta. Es la parte de ti que menos me intriga."));
            if (r.exceptional()) {
                b.add(n(ENIGMA, NONE, 0, "soul_seal_01", "Lo que sí me intriga es el asiento de tu alma: está demasiado gastado para alguien recién llegado."));
                b.add(me("say_soul_a", "¿Gastado? Tengo la edad que tengo."));
                b.add(n(SMILE, NONE, 0, "soul_seal_02", "De eso estás seguro tú. Yo solo tengo una pregunta, y me gusta demasiado como para contestarla a la ligera."));
            } else b.add(n(SMILE, NONE, 0, "soul_plain_01", "Fuera de eso, tu alma es la tuya. No es poco."));
        }
    }

    public static Node node(String id, Ctx c) {
        List<Beat> b = new ArrayList<>();
        String after = "menu";
        boolean seen = (c.topics() & topicBit(id)) != 0;
        switch (id) {
            case "greet_first" -> {
                b.add(v(OPEN, WAVE, 70, "greet_first_01", "...Oh. Una visita."));
                b.add(v(CURIOUS, NONE, 0, "greet_first_02", "Hacía mucho que nadie cruzaba hasta aquí. Perdona la sorpresa: no suelo recibir invitados."));
                b.add(v(SMILE, NOD, 14, "greet_first_03", "Ven, siéntate. El té todavía está caliente."));
                after = "wait_seat";
            }
            case "greet_return" -> {
                b.add(v(OPEN, WAVE, 60, "greet_return_01", "Has vuelto."));
                b.add(v(SMILE, NONE, 0, "greet_return_02", "El té sigue caliente. Nunca se enfría cuando llegas tú, ¿te has fijado?"));
                after = "wait_seat";
            }
            case "invite" -> {
                b.add(v(SMILE, NOD, 14, "invite_01", "Siéntate, por favor. La silla de la izquierda es la tuya."));
                after = "wait_seat";
            }
            case "pour" -> {
                b.add(act(CONTENT, POUR, 60, "Echidna sirve el té en las dos tazas con un movimiento sereno."));
                b.add(v(SMILE, NONE, 0, c.introDone() ? "pour_02" : "pour_01", c.introDone() ? "Pruébalo. Siempre sabe a lo que más necesitas recordar."
                    : "Adelante, pruébalo. No hay nada en él que pueda dañarte. Aquí, nada puede."));
                b.add(me("say_pour", "Eso es justo lo que diría alguien que sí quiere hacerme daño."));
                b.add(act(CONTENT, SIP, 50, "Echidna da un sorbo sin apartar la vista de {n}."));
                after = c.introDone() ? "welcome_back" : "intro";
            }
            case "intro" -> {
                b.add(v(CONTENT, NONE, 0, "intro_01", "Permíteme presentarme. Me llamo Echidna."));
                b.add(me("say_intro", "¿Echidna? Qué nombre tan... tranquilizador. Seguro."));
                b.add(v(SMILE, NONE, 0, "intro_02", "Aquí no hay prisa, ni hambre, ni sueño. Solo este jardín, esta mesa y lo que quieras traer a ella."));
                b.add(n(SMILE, NONE, 0, "inter_intro", "Sí, tú. No mires atrás."));
                b.add(vd(CURIOUS, THINK, 50, "intro_03", "Y tú traes mucho, {n}. Lo noté en cuanto cruzaste la puerta."));
                b.add(v(ENIGMA, NONE, 0, "intro_04", "Hoy no te pediré nada. Pregunta lo que quieras: responderé lo que pueda. Lo que calle será porque no es el momento, nunca porque te mienta."));
            }
            case "welcome_back" -> {
                b.add(v(SMILE, NOD, 14, c.teaCount() == 0 ? "welcome_back_01" : "welcome_back_02", c.teaCount() == 0 ? "Seguimos donde lo dejamos." : "Otra vez a la mesa. Me alegra que lo conviertas en costumbre."));
                if (c.deaths() > 0) b.add(vd(CURIOUS, NONE, 0, "welcome_back_03", String.format(Locale.ROOT, "Tu cuenta ha crecido: ya van %d muertes. Cada una añade algo a lo que sé de ti.", c.deaths())));
                else b.add(v(CURIOUS, NONE, 0, "welcome_back_04", "Tu registro sigue limpio: ni una sola muerte. Es raro. Me intriga cuánto durará."));
            }
            case "who" -> {
                b.add(seen ? n(SMILE, NONE, 0, "react_who_again", "¿Otra vez? No me molesta repetirme.") : n(CONTENT, NONE, 0, "react_who", "Directo al grano. Me gusta."));
                if (!seen) {
                    b.add(v(CONTENT, NONE, 0, "who_01", "¿Quién soy? La Bruja de la Codicia. Así me llaman, y no me molesta: es exacto."));
                    b.add(n(SMILE, NOD, 14, "inter_who", "Sí. Así de simple."));
                    b.add(me("say_who_a", "¿Bruja de la Codicia? Perfecto. Nada preocupante."));
                    b.add(v(OPEN, NONE, 0, "who_02", "Quiero saber. Cómo funcionan las cosas, por qué la gente decide lo que decide. No puedo dejar de querer saberlo; es lo que soy."));
                    b.add(v(SMILE, LEAN, 40, "who_03", "Y tú eres, con diferencia, la historia más interesante que ha cruzado esa puerta en mucho tiempo."));
                    b.add(me("say_who_b", "¿La historia más interesante? Eso nunca es buena señal."));
                } else {
                    b.add(v(SMILE, NONE, 0, "who_repeat_01", "Ya te lo dije: soy quien no puede dejar de preguntar. Lo demás son detalles."));
                    b.add(v(ENIGMA, NONE, 0, "who_repeat_02", "Si buscas otra respuesta, tendrás que preguntar de otra manera."));
                }
            }
            case "why" -> {
                b.add(seen ? n(CURIOUS, NONE, 0, "react_why_again", "Sigues buscando la trampa. Respeto la constancia.") : n(SMILE, NONE, 0, "react_why", "Desconfías, y haces bien. Lo respeto."));
                if (!seen) {
                    b.add(v(CURIOUS, NONE, 0, "why_01", "¿Por qué te recibo? Porque la puerta se abrió para ti, y las de este lugar no se abren por casualidad."));
                    b.add(n(ENIGMA, NONE, 0, "inter_why", "Y eso ya dice mucho."));
                    b.add(v(ENIGMA, NONE, 0, "why_02", "Tu rastro llegó hasta mí antes que tú. Quien carga con lo que tú cargas no pasa inadvertido."));
                    b.add(me("say_why_a", "¿Mi rastro? ¿Dejo rastro? ¿Desde cuándo?"));
                    b.add(v(SMILE, NONE, 0, "why_03", "En cuanto a mis motivos: tengo curiosidad. Es mi única debilidad y mi única virtud."));
                    b.add(me("say_why_b", "Curiosidad. Claro. Todo empieza con curiosidad."));
                } else {
                    b.add(v(SMILE, NONE, 0, "why_repeat_01", "Sigue siendo la misma respuesta: la puerta se abrió y yo quise saber por qué."));
                }
            }
            case "scent" -> {
                b.add(seen ? n(CURIOUS, NONE, 0, "react_scent_again", "Ya me lo preguntaste. Lo que huelo cambia, y quizá por eso sigues preguntando.") : n(CONTENT, NONE, 0, "react_scent", "Ah, eso. Pensé que tardarías más en preguntarlo."));
                b.add(act(CURIOUS, THINK, 40, "Echidna inspira suavemente, como si el aire le hablara."));
                int lvl = Math.max(0, Math.min(4, c.scentLevel()));
                String line = switch (Math.max(0, Math.min(4, c.scentLevel()))) {
                    case 0 -> "No percibo nada raro en ti. Apenas el aire del bosque. Por ahora.";
                    case 1 -> "Hay algo en ti, muy tenue. Un olor viejo y dulce, como una flor que empieza a marchitarse.";
                    case 2 -> "El olor se ha vuelto firme. Alguien te sigue de cerca, aunque tú no la veas.";
                    case 3 -> "Cada vez es más difícil ignorarlo. Esa presencia te rodea como la humedad antes de la tormenta.";
                    default -> "Es abrumador. Debería preocuparte. A mí me fascina; ambas cosas pueden ser ciertas a la vez.";
                };
                b.add(v(c.scentLevel() >= 3 ? ENIGMA : CONTENT, NONE, 0, "scent_0" + (lvl + 1), line));
                b.add(n(CONTENT, NONE, 0, "inter_scent", "No te asustes. Todavía no."));
                b.add(v(SMILE, NONE, 0, "scent_06", "No es algo que yo traiga. Es tuyo, y lo que hagas con ello también."));
                b.add(me("say_scent", "Genial. Huelo a desgracia y nadie me avisó."));
            }
            case "death" -> {
                b.add(seen ? n(CURIOUS, NONE, 0, "react_death_again", "Vuelves a esto. Es natural: lo que duele se revisita.") : c.deaths() == 0 ? n(SMILE, NONE, 0, "react_death_none", "Una pregunta hipotética, claro. Por supuesto que sí.") : n(CONTENT, NOD, 14, "react_death", "Por fin lo dices en voz alta. Respira: aquí nadie te juzga."));
                if (c.deaths() == 0) {
                    b.add(v(CURIOUS, NONE, 0, "death_01", "Todavía no has muerto en este mundo. Si ocurre, vuelve: me interesará cómo lo cuentas."));
                    b.add(v(ENIGMA, NONE, 0, "death_02", "Y no hace falta que me expliques nada. Yo sé más de lo que digo."));
                    b.add(me("say_death_none", "Si todavía no pasó, prefiero no pensar en eso. Todavía."));
                } else {
                    b.add(act(CURIOUS, THINK, 50, "Echidna deja la taza y junta las manos, como quien hojea un libro."));
                    b.add(vd(CURIOUS, NONE, 0, "death_03", String.format(Locale.ROOT, "Has muerto %d veces. La cifra no me inquieta; sí la manera en que regresas: sin heridas, con la memoria intacta.", c.deaths())));
                    b.add(me("say_death_a", "¿Sin heridas? Eso es lo peor. Duele igual."));
                    b.add(n(CURIOUS, NONE, 0, "inter_death", "Mírate. Sigues aquí."));
                    b.add(v(ENIGMA, NONE, 0, "death_04", "Volver a empezar con todo lo aprendido... Hay quien daría el alma por un don así. Y quien lo llamaría condena. ¿Tú qué dirías?"));
                    String cause = prettyCause(c.cause());
                    if (!cause.isEmpty()) b.add(vd(OPEN, NONE, 0, "death_05", "La última vez, según tu registro, fue: " + cause + ". Lo recuerdas, ¿verdad? Yo también, ahora."));
                    if (c.divergences() > 0) b.add(vd(SMILE, NONE, 0, "death_06", String.format(Locale.ROOT, "Y has cambiado cosas: %d veces elegiste otro camino que antes. Eso sí es hermoso.", c.divergences())));
                    b.add(v(SMILE, NONE, 0, "death_07", "No te preguntaré cómo funciona. Solo te diré que lo que sufres no te hace menos valiente ni menos tú."));
                    b.add(me("say_death_b", "Gracias... creo que necesitaba oír eso."));
                }
            }
            case "trials" -> {
                b.add(seen ? n(ENIGMA, NONE, 0, "react_trials_again", "Insistes con las pruebas. La impaciencia también es una respuesta.") : n(CURIOUS, NONE, 0, "react_trials", "Las pruebas. Siempre vas directo a lo que más te asusta, ¿verdad?"));
                b.add(v(CURIOUS, NONE, 0, "trials_01", "¿Pruebas? Veo que ya has oído que las ofrezco."));
                b.add(v(ENIGMA, NONE, 0, "trials_02", "Me intriga ver cómo te enfrentas a lo que no puedes esquivar. Pero una prueba es un regalo que se entrega cuando el invitado está listo."));
                b.add(me("say_trials_a", "¿Prueba, regalo? Suenan igual de peligrosos."));
                b.add(me("say_trials_b", "Terminar el té primero. Eso sí puedo hacerlo."));
                b.add(v(SMILE, NOD, 14, c.teaCount() == 0 ? "trials_03" : "trials_04", c.teaCount() == 0 ? "Primero terminemos este té. Después, hablaremos." : "Aún no. Pero pronto. Sigue viniendo."));
            }
            case "soul" -> soul(b, c.soul());
            case "closing" -> {
                b.add(n(SMILE, NONE, 0, "react_closing", "Me alegra que lo hayas disfrutado, aunque te temblaran las manos."));
                b.add(vd(SMILE, NOD, 14, "closing_01", "Ha sido un placer, {n}. Pocas veces una conversación me deja con más hambre que antes."));
                b.add(act(CONTENT, SIP, 50, "Echidna apura su taza con calma."));
                b.add(v(ENIGMA, WAVE, 70, "closing_02", "Vuelve cuando quieras. El té seguirá caliente. Siempre lo está para ti."));
                after = "end_done";
            }
            case "leave_early" -> {
                b.add(n(CONTENT, NONE, 0, "react_leave", "Nadie te retiene aquí. Eso es lo raro de este lugar."));
                b.add(v(CURIOUS, NONE, 0, "leave_early_01", "¿Ya te vas? Qué lástima."));
                b.add(v(SMILE, WAVE, 60, "leave_early_02", "No pasa nada. El jardín no se va a ninguna parte."));
                after = "end_leave";
            }
            case "wake" -> {
                b.add(n(ENIGMA, NONE, 0, "react_wake", "Tienes prisa por volver. Eso dice mucho de ti."));
                b.add(n(SMILE, NOD, 14, "wake_01", "Entonces es hora de que despiertes."));
                b.add(v(ENIGMA, WAVE, 70, "closing_02", "Vuelve cuando quieras. El té seguirá caliente. Siempre lo está para ti."));
                after = "end_wake";
            }
            case "nudge_1" -> { b.add(n(SMILE, NONE, 0, "nudge_01", "No tengas prisa. El té no se enfría y yo no me canso de esperar.")); }
            case "nudge_2" -> { b.add(n(CURIOUS, LEAN, 40, "nudge_02", "Si no sabes por dónde empezar, empieza por lo que más miedo te da.")); }
            case "nudge_3" -> { b.add(n(ENIGMA, NONE, 0, "nudge_03", "Puedo seguir así toda la eternidad, ¿sabes? Pero me gustaría oír tu voz.")); }
            case "dismount_note" -> {
                b.add(v(CURIOUS, NONE, 0, "dismount_note_01", "¿Te has levantado? No hay problema. Tómate el tiempo que necesites; yo no me muevo de aquí."));
                b.add(v(SMILE, NOD, 14, "dismount_note_02", "Cuando quieras, vuelve a sentarte."));
                after = "wait_seat";
            }
            default -> { return null; }
        }
        return new Node(id, b, after);
    }
}
