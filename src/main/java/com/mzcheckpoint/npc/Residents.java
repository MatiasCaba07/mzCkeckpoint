package com.mzcheckpoint.npc;

import com.mzcheckpoint.npc.NpcProfile.Act;
import com.mzcheckpoint.npc.NpcProfile.Spot;
import com.mzcheckpoint.npc.NpcProfile.Stop;
import com.mzcheckpoint.npc.NpcProfile.Visit;
import com.mzcheckpoint.npc.ResidentScript.Voice;
import java.util.List;

/**
 * Los habitantes de Valdoria (nombres y voces PROPUESTOS, se pueden cambiar sin tocar los ids). Los puestos salen de
 * valdoria/Village: casas, puesto del mercado, puertas de los almacenes, graneros, huertas, corrales y cruces.
 */
final class Residents {
    private Residents() {}

    private static Act act(String animation, int ticks) { return new Act(animation, ticks); }
    private static Spot at(int x, int z, float yaw, Act... acts) { return new Spot(x, 1, z, yaw, List.of(acts)); }
    private static Stop from(int time, Spot... spots) { return new Stop(time, List.of(spots)); }

    private static final Act TALK = act("gesture", 44), NOD = act("nod", 18), SERVE = act("serve", 60), WIPE = act("wipe", 96),
        EXAMINE = act("examine", 80), INSPECT = act("inspect", 80), SNIFF = act("sniff", 56), GRIND = act("grind", 120),
        SORT = act("sort", 80), SHELVE = act("shelve", 72), READ = act("read", 200), COOK = act("cook", 120),
        HAMMER = act("hammer", 132), TONGS = act("tongs", 64), GUARD = act("guard", 160), LOOK = act("look", 100), SHIFT = act("shift", 60);

    // casas (un lugar libre junto a la mesa de cada una)
    private static final Spot HOUSE_WEST = at(-31, 17, 90.0F, NOD), HOUSE_SOUTH_A = at(-20, 36, 180.0F, NOD),
        HOUSE_SOUTH_B = at(-8, 35, 180.0F, NOD), HOUSE_SOUTH_C = at(17, 37, 90.0F, NOD), HOUSE_SOUTH_D = at(30, 33, 180.0F, NOD),
        HOUSE_NORTH_A = at(-36, -23, 0.0F, NOD), HOUSE_NORTH_B = at(-17, -15, 0.0F, NOD), HOUSE_NORTH_C = at(14, -46, 0.0F, NOD),
        HOUSE_NORTH_D = at(-9, -47, 0.0F, NOD), HOUSE_FAR = at(-7, 55, 180.0F, NOD);

    // lugares donde la gente se cruza
    private static final Spot STALL = at(9, 8, 180.0F, SERVE, WIPE, TALK), STALL_FRONT = at(9, 4, 0.0F, TALK, NOD),
        BENCH_NORTH = at(-8, -6, 0.0F, TALK, NOD), BENCH_EAST = at(8, -6, 0.0F, TALK, NOD), BENCH_SOUTH = at(-8, 6, 180.0F, TALK),
        WELL = at(0, 5, 180.0F, TALK), INN_TABLE = at(24, -12, -90.0F, TALK, NOD), INN_CORNER = at(29, -16, 90.0F, TALK),
        STORE_NORTH = at(38, -20, -90.0F, EXAMINE), STORE_SOUTH = at(25, 44, 0.0F, EXAMINE);

    private static NpcProfile person(String id, String name, String role, Spot home, List<Stop> routine, double pace, Voice voice) {
        return new NpcProfile(id, name, role, routine, home, 0, pace, new ResidentScript(name, voice));
    }

    private static NpcProfile child(String id, String name, Spot home, List<Stop> routine, Voice voice) {
        return new NpcProfile(id, name, "Niñez", routine, home, 0, 0.65, new ResidentScript(name, voice), 0.62F, null);
    }

    private static NpcProfile guard(String id, String name, Spot post, List<Stop> routine, Voice voice) {
        return new NpcProfile(id, name, "Guardia", routine, null, 14, 0.55, new ResidentScript(name, voice));
    }

    private static NpcProfile traveller(String id, String name, String role, int offset, List<Stop> routine, int arrive, int leave, Voice voice) {
        Spot road = at(-66, 3, -90.0F, NOD);
        return new NpcProfile(id, name, role, routine, INN_CORNER, 0, 0.5, new ResidentScript(name, voice), 1.0F,
            new Visit(3, offset, arrive, leave, road));
    }

    static final List<NpcProfile> ALL = List.of(
        // ---- comerciantes
        person("benita", "Benita", "Vendedora", HOUSE_SOUTH_C, List.of(
            from(800, STALL), from(9800, STORE_SOUTH, STALL), from(11800, BENCH_EAST), from(12900, HOUSE_SOUTH_C)), 0.5,
            new Voice("¡Buenas! Mira sin compromiso.", "Benita. Vendo lo que la huerta y el camino traen.",
                "Hoy hay de todo un poco.", "Vuelves justo cuando acomodé el puesto.", "Ya cerré. Mañana temprano abro.",
                "Aprendí a contar monedas antes que a leer.", "Acomodar, vender, regatear y volver a acomodar.",
                "¡A cubierto! ¡Dejen las cosas!", "Por ahora, nada que valga un chisme.", "¡Oye! Con las manos quietas.")),
        person("rufo", "Rufo", "Almacenero", HOUSE_NORTH_C, List.of(
            from(1200, STORE_NORTH, at(38, -17, -90.0F, SORT)), from(6200, STALL_FRONT, STORE_NORTH), from(11000, INN_TABLE),
            from(13600, HOUSE_NORTH_C)), 0.45,
            new Voice("Si buscas algo, pregunta antes de abrir barriles.", "Rufo. Llevo el almacén del este.",
                "Cuadran las cuentas. Buen día.", "Falta un saco. Siempre falta un saco.", "De noche no se cuenta nada bien.",
                "Heredé el almacén y las deudas. Las deudas ya no.", "Reviso lo que entra y lo que sale.",
                "¡Trabe las puertas! ¡Rápido!", "Nada. Y así me gusta.", "Eso no se hace.")),
        // ---- agricultores y ganadera
        person("tadeo", "Tadeo", "Agricultor", HOUSE_SOUTH_A, List.of(
            from(300, at(-30, 46, 0.0F, INSPECT, EXAMINE), at(23, 58, 0.0F, INSPECT)), from(6000, at(41, 52, 0.0F, EXAMINE)),
            from(8200, at(-30, 46, 0.0F, INSPECT)), from(11400, STALL_FRONT), from(12500, HOUSE_SOUTH_A)), 0.45,
            new Voice("Cuidado con los surcos.", "Tadeo. El trigo y yo nos entendemos.",
                "La tierra está buena.", "Si llueve, me ahorro el balde.", "La tierra descansa. Yo también.",
                "Marga y yo tenemos dos chicos que no se quedan quietos.", "Mirando que las plagas no se me adelanten.",
                "¡Los chicos adentro! ¡Ya!", "El trigo no trae noticias.", "¡Eh! ¿Qué te pasa?")),
        person("marga", "Marga", "Agricultora", HOUSE_SOUTH_A, List.of(
            from(500, at(23, 58, 0.0F, INSPECT, SNIFF)), from(5600, HOUSE_SOUTH_A, at(-20, 34, 0.0F, COOK)),
            from(8600, STALL_FRONT, at(23, 58, 0.0F, INSPECT)), from(12300, HOUSE_SOUTH_A)), 0.5,
            new Voice("Hola. ¿Viste a mis hijos por ahí?", "Soy Marga. Huerta, casa y dos torbellinos.",
                "Hay zanahorias para rato.", "Si ves a Nilo trepando algo, grítale.", "Los chicos ya deberían dormir.",
                "Nací en este pueblo. No conozco otro y no me hace falta.", "Sacando yuyos antes de la comida.",
                "¡Nilo! ¡Ada! ¡A casa!", "Nada nuevo, gracias al cielo.", "Que no te vean los chicos haciendo eso.")),
        person("petra", "Petra", "Ganadera", HOUSE_FAR, List.of(
            from(200, at(-63, 45, 0.0F, INSPECT, EXAMINE)), from(5000, at(52, 45, 0.0F, INSPECT)), from(8000, at(-48, 34, 180.0F, EXAMINE)),
            from(10600, at(-63, 45, 0.0F, INSPECT)), from(12000, INN_TABLE), from(13800, HOUSE_FAR)), 0.55,
            new Voice("Cierra la tranquera si la abres.", "Petra. Cuido los corrales.",
                "El pasto aguanta bien.", "Los corrales no se revisan solos.", "De noche duermo con un oído afuera.",
                "Prefiero los animales: dicen lo que quieren sin vueltas.", "Contando cercas, comederos y agua.",
                "¡Cierren los corrales!", "Sin novedad en los corrales.", "Los animales tienen mejores modales.")),
        // ---- artesanos
        person("elvira", "Elvira", "Tejedora", HOUSE_NORTH_B, List.of(
            from(1500, HOUSE_NORTH_B, at(-17, -13, 90.0F, SORT, GRIND)), from(6800, BENCH_NORTH), from(9000, HOUSE_NORTH_B),
            from(10800, STALL_FRONT), from(12400, HOUSE_NORTH_B)), 0.4,
            new Voice("Pasa, pero no pises el hilo.", "Elvira. Tejo, remiendo y opino.",
                "Buena luz para coser.", "Ese cuello necesita un remiendo.", "A esta hora los ojos ya no ayudan.",
                "Vestí a medio pueblo desde que era joven.", "Un manto que me encargaron antes del frío.",
                "¡Adentro, criaturas!", "No ha pasado nada que merezca una puntada.", "Qué falta de educación.")),
        person("bruno", "Bruno", "Carpintero", HOUSE_WEST, List.of(
            from(1000, at(-48, 34, 180.0F, HAMMER, EXAMINE)), from(4800, at(-31, 14, 90.0F, TONGS, EXAMINE)),
            from(7400, at(41, 52, 0.0F, HAMMER)), from(10400, at(33, 17, 180.0F, TALK, EXAMINE)), from(12100, INN_CORNER),
            from(14000, HOUSE_WEST)), 0.45,
            new Voice("¿Algo roto? Seguro que algo roto.", "Bruno. Madera, clavos y paciencia.",
                "Todo derecho, casi.", "Si cruje, me llaman.", "Sin luz no se corta.",
                "Mi padre hacía ruedas. Yo hago lo que se rompa.", "Arreglando cercas antes de que se caigan.",
                "¡Trabo lo que pueda! ¡Entren!", "Nada que clavar en el asunto.", "Vuelve a hacerlo y te cobro el diente.")),
        // ---- jóvenes, mayores y niños
        person("iker", "Iker", "Recadero", HOUSE_NORTH_D, List.of(
            from(900, STORE_NORTH, INN_TABLE, at(36, 13, -90.0F, TALK)), from(5200, STALL_FRONT, at(31, -33, 180.0F, TALK), STORE_SOUTH),
            from(9400, at(-30, -37, 180.0F, TALK), WELL, BENCH_EAST), from(12600, HOUSE_NORTH_D)), 0.65,
            new Voice("¡Voy apurado! Bueno, no tanto.", "Iker. Llevo recados de un lado a otro.",
                "Hoy di tres vueltas al pueblo.", "Si tienes un mensaje, yo lo llevo.", "Ya no hay recados. Menos mal.",
                "Algún día quiero ver la capital.", "Buscando a quien me toca avisarle algo.",
                "¡Yo aviso a los demás!", "Raro: hoy no llevo ningún chisme.", "¡Ay! ¿Y eso por qué?")),
        person("anselmo", "Anselmo", "Anciano", HOUSE_NORTH_A, List.of(
            from(2500, BENCH_NORTH), from(6400, HOUSE_NORTH_A), from(8800, BENCH_SOUTH, WELL), from(11200, INN_CORNER),
            from(13000, HOUSE_NORTH_A)), 0.35,
            new Voice("Siéntate, muchacho, que de pie cansas.", "Anselmo. He visto muchas cosechas.",
                "Buen sol para los huesos.", "La banca es de todos, pero la punta es mía.", "Vete a dormir, que la noche es larga.",
                "Fui guardia cuando el pueblo eran seis casas.", "Mirar. A mi edad, mirar es un oficio.",
                "Adentro, que yo no corro.", "Cuando pase algo, me enteraré. Siempre me entero.", "A los viejos no se les pega.")),
        child("nilo", "Nilo", HOUSE_SOUTH_A, List.of(
            from(1800, at(-12, 9, 0.0F, TALK), at(12, -9, 0.0F, INSPECT), WELL), from(6200, HOUSE_SOUTH_A),
            from(7600, at(-6, 10, 180.0F, TALK), BENCH_EAST, at(-22, 34, 0.0F, INSPECT)), from(11600, HOUSE_SOUTH_A)),
            new Voice("¡No estaba haciendo nada!", "Soy Nilo. Corro más rápido que Ada.",
                "¿Quieres ver un bicho?", "Estoy jugando a la guardia.", "Si mamá pregunta, estoy dormido.",
                "Cuando sea grande voy a tener una lanza.", "Explorando. Es un trabajo muy serio.",
                "¡Mamá!", "No sé nada. De verdad.", "¡Le voy a contar a mi mamá!")),
        child("ada", "Ada", HOUSE_SOUTH_A, List.of(
            from(2000, at(-39, -37, 180.0F, SNIFF, INSPECT), BENCH_NORTH), from(6200, HOUSE_SOUTH_A),
            from(7800, at(-10, 9, 0.0F, TALK), at(31, -33, 180.0F, TALK), WELL), from(11600, HOUSE_SOUTH_A)),
            new Voice("Hola. Mamá dice que salude.", "Me llamo Ada. Junto hojas bonitas.",
                "Liria me enseñó a oler la menta.", "Nilo hace trampa siempre.", "Tengo sueño, pero no se lo digas a nadie.",
                "Voy a saber todas las plantas del mundo.", "Buscando una hoja que me falta.",
                "¡Tengo miedo!", "Nada que yo sepa.", "¡Eso no se hace!")),
        // ---- guardias
        guard("hugo", "Hugo", at(-69, 4, 90.0F), List.of(
            from(0, at(-20, -1, 90.0F, LOOK), at(-60, 4, 90.0F, GUARD, SHIFT)), from(6000, at(6, -62, 180.0F, GUARD, LOOK), at(2, -20, 0.0F, SHIFT)),
            from(12000, at(-20, -1, 90.0F, LOOK), at(-45, 1, 90.0F, GUARD))),
            new Voice("Alto. Ah, pasa.", "Hugo, guardia. Sirvo con Serah.",
                "Todo en orden.", "Camino despejado hasta donde llego a ver.", "De noche, por los caminos con luz.",
                "Entré a la guardia por el sueldo. Me quedé por la gente.", "Ronda de caminos.",
                "¡A las casas! ¡Ya!", "Sin novedades que reportar.", "Última vez.")),
        guard("nadia", "Nadia", at(13, 64, 0.0F), List.of(
            from(0, at(13, 62, 0.0F, GUARD, LOOK), at(2, 24, 0.0F, SHIFT)), from(6000, at(64, -13, -90.0F, GUARD, LOOK), at(14, 2, -90.0F, SHIFT)),
            from(12000, at(0, 13, 0.0F, LOOK), at(-4, -12, 180.0F, GUARD))),
            new Voice("Buenas. Te estaba mirando venir.", "Nadia. Cubro el sur y el este.",
                "Tranquilo por ahora.", "Si ves huellas raras, avísame.", "No te alejes de los faroles.",
                "Serah me enseñó a no confiarme del silencio.", "Vigilando los accesos.",
                "¡Amenaza! ¡Busquen techo!", "Nada en los accesos.", "Baja eso o te bajo yo.")),
        // ---- viajeros
        traveller("ciro", "Ciro", "Mercader ambulante", 0, List.of(
            from(2000, STALL_FRONT, at(12, 8, 90.0F, SERVE, TALK)), from(7000, INN_TABLE), from(9000, STORE_NORTH, WELL)),
            2000, 11500,
            new Voice("¡Telas, especias, historias! Lo último es gratis.", "Ciro. Hoy aquí, mañana en el camino.",
                "Buen pueblo para descansar las piernas.", "Me quedo hasta que baje el sol.", "Ya debería estar en camino.",
                "Dormí bajo más techos ajenos que propios.", "Vendiendo un poco y comprando otro poco.",
                "¡Mis mercancías! Bueno, ¡primero yo!", "En el camino se oye de todo, pero aquí todavía nada.",
                "A un cliente no se lo golpea.")),
        traveller("lena", "Lena", "Peregrina", 1, List.of(
            from(3000, WELL, BENCH_SOUTH), from(5500, at(31, -33, 180.0F, TALK)), from(8000, INN_CORNER), from(10200, BENCH_NORTH)),
            3000, 11800,
            new Voice("Que tengas buen camino.", "Lena. Voy de paso.",
                "Este pozo tiene buena agua.", "Descanso un rato y sigo.", "No me gusta caminar de noche.",
                "Camino porque prometí hacerlo.", "Descansando los pies.",
                "¿Dónde me refugio?", "Acabo de llegar; no sé mucho.", "Que se te pase la mala hora.")));
}
