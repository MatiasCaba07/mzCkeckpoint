package com.mzcheckpoint.npc;

import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.spirit.SpiritEntity;
import com.mzcheckpoint.spirit.SpiritService;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Arco 3, partes B a E: el despertar, Beatrice, la vida en la mansión, la charla con Roswaal y la salida. Etapas 60 a 70 de
 * {@link Story}. La parte A (la capital) va antes y todavía no existe; la F (volver a Valdoria) va después.
 */
public final class MathersArc3 {
    private MathersArc3() {}

    static final MathersMansion.Place
        LIBRARY = new MathersMansion.Place(168, 24, -312, 180F), YOU_LIBRARY = new MathersMansion.Place(168, 24, -309, 180F),
        CORRIDOR = new MathersMansion.Place(52, 24, -365, 90F), DINING = new MathersMansion.Place(41, 24, -370, 0F),
        EMILIA_TABLE = new MathersMansion.Place(43, 24, -369, 90F), REM_TABLE = new MathersMansion.Place(39, 24, -370, -90F),
        RAM_TABLE = new MathersMansion.Place(42, 24, -369, 90F), ROSWAAL_TABLE = new MathersMansion.Place(40, 24, -368, 180F);

    private static final String[][] LIBRARY_1 = {
        {"beatrice", "¿Y tú quién eres? Betty no recuerda haber invitado a nadie."},
        {"", "¿Por qué estoy aquí? ¿Cómo llegué otra vez a esta casa?"},
        {"beatrice", "Esa chica te trajo para que Betty te curara. De nada, supongo."},
        {"beatrice", "Y además apestas. Apestas a la Bruja."},
        {"", "¿Qué significa eso?"},
        {"beatrice", "Significa que te mantengas lejos de los libros."},
        {"", "Pero..."},
        {"beatrice", "Fuera."}};
    private static final String[][] GARDEN = {
        {"chica", "Perdona. Te traje hasta aquí sin preguntarte. Y gracias, de verdad."},
        {"chica", "Y otra cosa. En la capital te dije que me llamaba Satella. No era verdad."},
        {"emilia", "Me llamo Emilia."},
        {"chica", "Me ayudaste sin pedir nada a cambio. No estoy acostumbrada.", "ayuda=desinteres"},
        {"chica", "Querías un trato. Yo cumplo los míos: te traje con quien puede curarte.", "ayuda=trato"},
        {"", "¿Por qué me trajiste?"},
        {"emilia", "No podía dejarte ahí, después de lo que pasó con Elsa."}};
    private static final String[][] TASKS = {
        {"rem", "Si va a quedarse, puede ayudar. Hay que llevar provisiones al comedor."},
        {"", "¿Eso es todo?"},
        {"rem", "Para empezar. Rem prefiere ver cómo lo hace."}};
    private static final String[][] TASKS_DONE = {
        {"rem", "Las dejó en su sitio. Y ordenó las sillas sin que Rem lo pidiera."},
        {"", "Estaban torcidas."},
        {"rem", "...Sí. Lo estaban."}};
    private static final String[][] HOW_LONG = {
        {"ram", "¿Cuánto tiempo piensas quedarte?"},
        {"", "No lo sé."},
        {"ram", "Mala respuesta. Ram no confía en la gente sin fecha de salida."}};
    private static final String[][] LIBRARY_2 = {
        {"", "¿Qué es el olor de la Bruja? ¿Por qué algunos lo notan?"},
        {"beatrice", "Es una marca. La nota quien sabe qué está oliendo."},
        {"", "¿Se puede quitar? ¿Por qué ella cree que puedes curarme?"},
        {"beatrice", "Las heridas, sí. Lo otro no es una herida."},
        {"", "Entonces, ¿qué es?"},
        {"beatrice", "Es la última pregunta que Betty no va a responder. Fuera."}};
    private static final String[][] DINNER = {
        {"emilia", "Siéntate con nosotros. Cuéntales: tú has viajado bastante, ¿verdad?"},
        {"rem", "¿Cómo es la vida de un viajero?"},
        {"", "Se camina mucho y se recuerda poco."},
        {"ram", "Qué viajero tan práctico. Ni anécdotas tiene que cargar."},
        {"roswaal", "¿Y de todos esos caminos, ninguno te resulta familiar?"},
        {"?", "cena"},
        {"emilia", "Ya lo recordará. Primero que coma."}};
    private static final String[][] NIGHT = {
        {"roswaal", "¿Cómo te estás adaptando a la casa? ¿Volvió algún recuerdo? ¿De dónde vienes?"},
        {"", "No tengo memoria de nada anterior."},
        {"roswaal", "En la cena dijiste que algunos lugares te suenan. Si es esta casa, quiero saberlo.", "cena=contar"},
        {"roswaal", "¿Alguien te habló de cierto olor?"},
        {"", "Beatrice. Dijo que es el olor de la Bruja."},
        {"roswaal", "Existe. No lo tomes a la ligera: puede atraer peligro."},
        {"", "¿Puede quitarse?"},
        {"roswaal", "Todavía no conozco una solución. Voy a investigar."},
        {"roswaal", "Hay cosas que es mejor no perseguir cuando uno todavía desconoce su propio pasado."},
        {"roswaal", "Es todo por hoy."}};
    private static final String[][] OUTING = {
        {"emilia", "Hacía tiempo que no bajaba al pueblo sin prisa."},
        {"rem", "¿Es difícil? No saber quién era antes."},
        {"", "A veces. Como si me faltara el suelo."},
        {"rem", "Entonces Rem caminará despacio."},
        {"", "¿Sigue el olor?"},
        {"rem", "Sigue. Pero hoy Rem está mirando otra cosa."}};

    /** La única Beatrice de la historia; no se guarda con el mundo. */
    private static UUID beatrice;

    static void reset() { beatrice = null; }

    static boolean inside(int stage) { return stage >= 60 && stage <= 70; }

    static void start(ServerPlayer p, MinecraftServer server) {
        if (!advance(server, p, 60)) return;
        MathersMansion.teleport(p, server, MathersMansion.YOU_ROOM);
        keep(p); // morir en la mansión no debe devolver a la capital
        MathersMansion.say(p, "", "Esta habitación... No. No, no. ¿Me mataron y volví aquí? Tengo que salir.");
        hint(p, Story.title(60));
    }

    /** Fija el regreso donde está el jugador ahora. */
    static void keep(ServerPlayer p) { ZeroCheckpoint.anchor(p, p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F); }

    static void talk(ServerPlayer p, String key, int stage) {
        MinecraftServer server = p.level().getServer();
        if (stage == 61 && key.equals("emilia")) {
            walk(p, server);
            MathersMansion.start(p, GARDEN, x -> {
                if (!advance(server, x, 62)) return;
                MathersMansion.teleport(x, server, CORRIDOR);
                hint(x, "Rem tiene tareas para ti.");
            });
        } else if (stage == 62 && key.equals("rem")) MathersMansion.start(p, TASKS, x -> {
            if (advance(server, x, 63)) hint(x, "Lleva las provisiones al comedor (tercer piso, al oeste del despacho).");
        });
        else if (stage == 64 && key.equals("rem")) MathersMansion.start(p, TASKS_DONE, x -> {
            if (advance(server, x, 65)) hint(x, "Ram quiere hablar contigo.");
        });
        else if (stage == 65 && key.equals("ram")) MathersMansion.start(p, HOW_LONG, x -> {
            if (advance(server, x, 66)) hint(x, "Vuelve a la biblioteca: Beatrice tiene respuestas.");
        });
        else if (stage == 66 && key.equals("beatrice")) MathersMansion.start(p, LIBRARY_2, x -> {
            if (!advance(server, x, 67)) return;
            MathersMansion.teleport(x, server, CORRIDOR);
            hint(x, "La cena es al anochecer, en el comedor.");
        });
        else if (stage == 68 && key.equals("roswaal")) MathersMansion.start(p, NIGHT, x -> {
            if (advance(server, x, 69)) hint(x, "Emilia y Rem quieren salir. Habla con Emilia de día.");
        });
        else if (stage == 69 && key.equals("emilia")) {
            if (server.overworld().getDayTime() % 24000L < 12000L) outing(p, server);
            else MathersMansion.say(p, "emilia", "Ya es tarde. Mejor bajamos al pueblo mañana, de día.");
        } else MathersMansion.idle(p, key, stage);
    }

    /** Una vez por segundo, por cada jugador en estas etapas. */
    static void tick(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p, int stage) {
        library(level, site, stage);
        boolean table = stage == 67 || stage == 68;
        MathersMansion.place(server, level, site, "emilia", table ? EMILIA_TABLE : CORRIDOR);
        MathersMansion.place(server, level, site, "rem", table ? REM_TABLE : MathersMansion.REM_ROOM);
        MathersMansion.place(server, level, site, "ram", table ? RAM_TABLE : MathersMansion.RAM_HALL);
        MathersMansion.place(server, level, site, "roswaal", stage == 67 ? ROSWAAL_TABLE : MathersMansion.ROSWAAL);
        if (MathersMansion.busy(p)) return;
        if (stage == 60 && MathersMansion.distance(p, site, MathersMansion.YOU_ROOM) > 4) {
            MathersMansion.teleport(p, server, YOU_LIBRARY);
            MathersMansion.start(p, LIBRARY_1, x -> {
                if (!advance(server, x, 61)) return;
                MathersMansion.teleport(x, server, CORRIDOR);
                hint(x, "La chica de cabello plateado quiere hablar contigo.");
            });
        } else if (stage == 63 && MathersMansion.distance(p, site, DINING) <= 6) {
            if (advance(server, p, 64)) hint(p, "Provisiones en su sitio. Avísale a Rem.");
        } else if (stage == 67 && MathersMansion.distance(p, site, DINING) <= 7 && level.getDayTime() % 24000L >= 12000L) {
            MathersMansion.start(p, DINNER, x -> {
                if (advance(server, x, 68)) hint(x, "Roswaal te espera en su despacho.");
            });
        }
    }

    private static void library(ServerLevel level, ValdoriaSite.Site site, int stage) {
        if (stage >= 67) return;
        int x = site.x() + LIBRARY.x(), z = site.z() + LIBRARY.z();
        if (!level.hasChunk(x >> 4, z >> 4) || beatrice != null && level.getEntity(beatrice) != null) return;
        SpiritEntity e = new SpiritEntity(SpiritService.BEATRICE, level);
        e.story = true;
        e.setInvulnerable(true);
        e.setPos(x + 0.5, site.y() + LIBRARY.y(), z + 0.5);
        if (level.addFreshEntity(e)) beatrice = e.getUUID();
    }

    /** Clic derecho sobre la Beatrice de la historia. */
    public static void beatrice(ServerPlayer p) {
        NpcData data = NpcStore.get(p.level().getServer());
        if (data != null && !p.isSpectator() && !MathersMansion.busy(p)) talk(p, "beatrice", data.story(p.getUUID()));
    }

    /** El paseo: cámara sobre el jardín, delante de la entrada. */
    private static void walk(ServerPlayer p, MinecraftServer server) {
        ValdoriaSite.Site site = NpcSites.mathers(server);
        if (site == null) return;
        ServerLevel level = server.overworld();
        double x = site.x() + 52, z = site.z() - 320;
        double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(200).cam(x - 14, y + 7, z + 14, x + 10, y + 5, z + 10).look(x, y + 2, z, x, y + 3, z - 20)
            .fade(1.0F, 0.0F));
        MathersMansion.send(p, s);
    }

    private static void outing(ServerPlayer p, MinecraftServer server) {
        ValdoriaSite.Site site = NpcSites.mathers(server);
        if (site == null) return;
        double x = site.x(), y = site.y(), z = site.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(100).cam(x + 30, y + 22, z + 55, x + 10, y + 14, z + 30).look(x, y + 2, z, x, y + 2, z)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(120).cam(x - 12, y + 6, z + 20, x + 12, y + 5, z + 16).look(x, y + 2, z, x, y + 2, z));
        MathersMansion.send(p, s);
        MathersMansion.start(p, OUTING, done -> {
            if (advance(server, done, 70)) hint(done, Story.title(70));
        });
    }

    private static boolean advance(MinecraftServer server, ServerPlayer p, int stage) {
        return NpcStore.update(server, d -> d.story(p.getUUID(), stage));
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }
}
