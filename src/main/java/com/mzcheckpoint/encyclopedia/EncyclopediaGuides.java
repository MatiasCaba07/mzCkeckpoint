package com.mzcheckpoint.encyclopedia;

import java.util.List;

/** Player manual inside the Encyclopedia: how to get and use every power. Always readable. */
public final class EncyclopediaGuides {
    private EncyclopediaGuides() { }

    /** {id, nombre}: entradas nuevas de la categoría Magia. */
    public static final String[][] ENTRIES = {
        {"guide_powers", "Guía: ranuras y comandos"},
        {"greed_lion", "Codicia: Corazón de León (Regulus)"},
        {"greed_cor", "Codicia: Cor Leonis"},
        {"greed_echidna", "Codicia: Memorias del Mundo"},
        {"mana_gate", "Magia: maná y puerta"},
        {"od", "Od: la vida como maná"},
        {"spells", "Hechizos"},
        {"spirits", "Espíritus y contratos"},
        {"protections", "Protecciones divinas"},
        {"stats", "Atributos entrenables"},
    };

    public static List<String> unlocked() {
        List<String> ids = new java.util.ArrayList<>();
        for (EncyclopediaCatalog.Entry e : EncyclopediaCatalog.of(EncyclopediaCatalog.Category.MAGIC)) ids.add(e.id());
        return ids;
    }

    static void register() {
        EncyclopediaSheets.putMagic("powers", "4AD2E0:3",
            "Cada habilidad que obtienes se coloca en una de tus 3 ranuras (teclas R, G y V).",
            "Cada habilidad tiene su tiempo de espera. Si la acción no se pudo realizar, la espera no empieza.",
            "Las dan las autoridades, la magia, los espíritus y algunas protecciones divinas.",
            "Return by Death hace retroceder esperas y recursos, pero no qué habilidades tienes.",
            "Pulsa K para abrir el Libro de la Vida y elegir habilidades sin comandos. H oculta la lista.");
        EncyclopediaSheets.putMagic("guide_powers", "4AD2E0:3",
            "Autoridades, magia, espíritus y varias protecciones se usan como habilidades. Las teclas R, G y V usan las 3 ranuras. Para elegir qué va en cada una: /zeropower ranura <1-3> <id>.",
            "Al recibir una habilidad nueva se coloca sola en la primera ranura libre. Con /zeropower info ves todo lo que tienes y sus identificadores.",
            "/zerosin otorgar sloth · /zerocodicia lionsheart (o corleonis, echidna) · /zeromagia aprender todos · /zeroespiritu despertar · /zerobendicion otorgar <nombre> · /zerostats.",
            "Los comandos funcionan siempre en un jugador; en servidor necesitas ser administrador. Return by Death devuelve recursos y esperas a como estaban, pero no te quita lo que ya obtuviste.",
            "Para probar rápido, en creativo no se gasta maná al conjurar.");
        EncyclopediaSheets.putMagic("greed_lion", "E9D08A:8",
            "Autoridad de la Codicia. Cuatro habilidades: Corazón de León, Pequeño Rey, Fase material y Congelar objetos.",
            "Corazón de León detiene tu tiempo: no recibes daño ni efectos. Dura entre 5 y 10 segundos; después el corazón se fuerza y te hace daño hasta que lo apagues con la misma tecla. Pequeño Rey deja una parte del corazón en la criatura que miras (6 bloques); cada parte cercana alarga el tiempo. Agachado, la recuperas. Fase material (con el corazón activo) suma daño y atraviesa paredes si la destrucción está permitida. Congelar objetos lanza a la criatura que miras o el objeto de tu mano (agachado, toda la pila).",
            "/zerosin otorgar greed (forma al azar: 30 % Corazón de León) o /zerocodicia lionsheart.",
            "Cada parte entregada te quita 1 punto de vida máxima. Un solo portador de Codicia por mundo al absorber el factor.",
            "Identificadores: greed.lions_heart, greed.little_king, greed.material_phase, greed.object_freeze.");
        EncyclopediaSheets.putMagic("greed_cor", "C0504D:6",
            "Autoridad de la Codicia que carga o reparte el peso de tus compañeros.",
            "Marcar aliado: mira a una criatura o jugador (16 bloques) y úsala; úsala otra vez para quitarlo. Cambio de base: el daño y los efectos malos de tus aliados pasan a ti. Segundo cambio: cada golpe se reparte entre todos.",
            "/zerocodicia corleonis, o 65 % de probabilidad al recibir la Codicia.",
            "Solo un cambio activo a la vez. Hasta 100 aliados; deben estar en tu dimensión.",
            "Identificadores: greed.cor_leonis, greed.base_shift, greed.second_shift.");
        EncyclopediaSheets.putMagic("greed_echidna", "B68CFF:7",
            "El libro del conocimiento. No reemplaza a Echidna ni a su Jardín.",
            "La habilidad Libro de la sabiduría lo hace aparecer o desaparecer. Con el libro en la mano: clic derecho sobre una criatura muestra su vida, armadura y efectos; Sobrecarga mental enloquece al que miras; Visión del peligro marca a quien te tiene de objetivo; Visión de la vida revela las criaturas cercanas.",
            "/zerocodicia echidna, o 5 % de probabilidad al recibir la Codicia.",
            "Quien no tenga esta autoridad y sostenga el libro se va enfermando.",
            "Identificadores: greed.book, greed.mental_overload, greed.vision_of_danger, greed.vision_of_life.");
        EncyclopediaSheets.putMagic("sloth", "6B3FA0:6",
            "Manos que nadie más ve. Hay tres variantes: 55 %, 40 % y 5 %. La de Manos invisibles permite además caminar sobre ellas.",
            "La habilidad de la mano las activa o las retira. Activas: clic izquierdo golpea y clic derecho agarra lo que miras. Con Manos invisibles, agáchate para caminar sobre las manos. Conceder dedos (solo Manos invisibles) presta golpe y agarre al jugador que miras; úsala otra vez para quitarlo.",
            "Atrapa el Factor de Bruja con la Caja del Sabio (8 huesos alrededor de un cofre de Ender) o usa /zerosin otorgar sloth.",
            "Con compatibilidad baja hay desventajas (/zerosin compatibilidad <n>). Sekhmet solo rompe plantas salvo /zerosin destruccion true.",
            "Identificadores: sloth.hand, sloth.strike, sloth.grasp, sloth.finger_grant.");
        EncyclopediaSheets.putMagic("witch_factors", "6B3FA0:7",
            "Cada factor es la autoridad de un Pecado. Por ahora hay Pereza y Codicia.",
            "El Campeón de seis brazos del Culto suelta al morir el factor de Pereza si nadie lo tiene; si ya está tomado, el de Codicia. Queda flotando en el lugar.",
            "Atrápalo con la Caja del Sabio y úsala sobre ti para absorberlo. Agachado, la caja lo vuelve a soltar.",
            "Un Pecado por jugador y un portador por Pecado en cada mundo. /zerosin liberar <pecado> lo suelta.",
            "La caja se fabrica con 8 huesos y un cofre de Ender.");
        EncyclopediaSheets.putMagic("mana_gate", "4AD2E0:5",
            "La puerta es por donde pasa tu maná. Cada hechizo gasta maná, lleva un tiempo de conjuro y desgasta la puerta.",
            "Usa la tecla del hechizo y espera a que termine el conjuro; recibir daño lo corta y usar la tecla otra vez lo cancela. El maná se recupera solo, mucho más rápido si estás agachado y quieto.",
            "Uno de cada cuatro jugadores nace con Shamak, Minya y Murak. Con 15, 40 y 80 conjuros exitosos aprendes los niveles siguientes. /zeromagia aprender <hechizo|todos>.",
            "Con 75 de desgaste la mitad de los hechizos fallan; con 100 la puerta queda destrozada. Recupera 1 punto cada 12 segundos; /zeromagia sanar la repara.",
            "Maná base 2000; el atributo Magia lo aumenta. La afinidad Yin abarata los hechizos.");
        EncyclopediaSheets.putMagic("od", "C0504D:4",
            "El Od es la energía vital que queda detrás del maná.",
            "Si te falta maná y estás agachado, el conjuro quema Od para cubrirlo: 1 de Od por cada 10 de maná. De pie, el conjuro simplemente se corta.",
            "Se abre junto con la puerta, al aprender tu primer hechizo.",
            "No se regenera solo: úsalo como último recurso.",
            "Máximo 200. /zeropower recurso permite cambiarlo.");
        EncyclopediaSheets.putMagic("spells", "7DB4FF:8",
            "Dieciséis hechizos. Niebla: Shamak (ceguera en área), El Shamak (más fuerte), Ul Shamak y Al Karum (agujeros negros), Ol Shamak (sella a un objetivo), Al Shamak (lo destierra 15 segundos).",
            "Cristal: Minya (tres estacas), El Minya (cadena de quince con estallido), Ul Minya (anillo que ata y remata). Gravedad: Murak (flotar), Vita y El Vita (peso y golpes de caída). Si no miras a nadie, la gravedad se aplica a ti; vuelve a usarla para apagarla.",
            "Teletransporte: vas donde miras, hasta 64 bloques; agachado traes a la criatura. Cruce de puertas: conjura y abre una puerta para entrar a tu sala privada; abre la de dentro para volver. E.M.M.: nada te daña. E.M.T.: anula la magia alrededor. Las dos gastan 50 de maná por segundo.",
            "Los agujeros negros y cráteres solo rompen bloques con /zerosin destruccion true, nunca en zonas protegidas.",
            "Identificadores: magic.<nombre>, por ejemplo magic.el_minya o magic.door_crossing.");
        EncyclopediaSheets.putMagic("spirits", "6CC070:6",
            "Un contrato con un espíritu te da un compañero que pelea contigo.",
            "Comunión busca un espíritu (100 de maná): menor, cuasi, normal o gran espíritu; a veces nadie responde. Invocar los llama o los retira. Artes espirituales les ordena atacar lo que miras. Contrato temporal trae espíritus menores por 3 minutos. Atributos: fuego quema, agua frena y te cura, viento empuja, tierra frena, yin ciega, yang debilita y te cura.",
            "/zeroespiritu despertar, o la protección de atraer espíritus. Puck y Beatrice: /zeroespiritu contrato puck (o beatrice), uno por mundo. Beatrice enseña Cruce de puertas, E.M.M. y E.M.T.",
            "Hasta 6 contratos. Suben de rango a los 15, 40 y 80 golpes. /zeroespiritu romper los deshace.",
            "Las protecciones de afinidad hacen más probable su atributo.");
        EncyclopediaSheets.putMagic("protections", "E9D08A:5",
            "Bendiciones de nacimiento. Casi todas actúan solas; algunas dan una habilidad para las ranuras.",
            "Comunes: montar animales, la nube de rayos, la comida asada, la telepatía, razonamiento de la sal, jugar en la arena, la jardinería, la niebla, conducir vehículos. Raras: juicio, rey del sabor, los lagos, la carrera veloz, entrenamiento, acertar flechas, esquivar flechas, la vegetación, la desintoxicación, la instrucción, los cielos llorosos, los cielos azules, los cielos nocturnos, los cielos nuevos, las corrientes de aire y las seis afinidades.",
            "Legendarias: las nubes, jugar con fuego, impulso aéreo, atraer espíritus, derramamiento de sangre, combate sin armas, dios de las armas, sol, la luna, la iniciativa, la segunda venida, la primera vista, la antimalignidad, manejo, las quemaduras del sol, evadir como el viento, correr con el viento. Divinas: Santo de la Espada, la hechicería, la usurpación, dios de la muerte, Od Lagna, la trisección, leer el viento.",
            "25 % de recibir una al entrar por primera vez; las siguientes son menos probables. Las divinas, salvo la trisección, son únicas por mundo.",
            "/zerobendicion otorgar <nombre> · quitar <nombre> · azar. El Santo de la Espada entrega la espada Reid; agachado y clic derecho la desenvaina cuando tienes un rival digno (en creativo, siempre).");
        EncyclopediaSheets.putMagic("stats", "E08A5A:4",
            "Seis atributos que crecen usando el cuerpo y la magia: Tenacidad, Fortaleza, Fuerza, Reflejos, Magia y Combate.",
            "Tenacidad: recibir daño (más vida). Fortaleza: bloquear (más armadura). Fuerza: pelear o romper a mano (puño, salto, caídas). Reflejos: correr (velocidad). Magia: gastar maná (más maná). Combate: pelear con arma (daño).",
            "Todos los jugadores los tienen. /zerostats los muestra.",
            "Máximo 100. No se pierden al morir. /zerostats fijar <atributo> <nivel> para probar.",
            "Entrenamiento e Instrucción doblan el progreso.");
    }
}
