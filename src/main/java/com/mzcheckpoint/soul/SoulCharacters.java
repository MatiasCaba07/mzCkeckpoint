package com.mzcheckpoint.soul;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.npc.CharacterNpc;
import com.mzcheckpoint.spirit.SpiritEntity;
import com.mzcheckpoint.witch.WitchModel;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/**
 * What Rem, Ram, Emilia, Reinhard, Puck and Beatrice notice, each according to what that character could know. Talk to them (right click);
 * spirits only answer their partner. Lines advance in order ({@code after}) and only when their condition holds. The world forgets them
 * on Return by Death (they are part of the rewindable layer): the characters do not remember, the player does.
 * The entities themselves are not modified. Lines are written for this mod, not quoted from the work.
 */
final class SoulCharacters {
    private SoulCharacters() {}

    private record Ctx(SoulReading soul, SoulProfile profile, int scent) {
        boolean saw(SoulObservation o) { return profile.observed().contains(o.name()); }
    }

    private record Line(String who, String id, String after, Predicate<Ctx> when, SoulObservation on, String text) {}

    private static final List<Line> LINES = new ArrayList<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private static void say(String who, String id, String after, Predicate<Ctx> when, String text) { LINES.add(new Line(who, id, after, when, null, text)); }
    /** A line said on the spot when an anomaly happens next to the character. */
    private static void at(String who, String id, SoulObservation on, String text) { LINES.add(new Line(who, id, null, c -> true, on, text)); }

    static {
        // Rem: notices the Witch's scent, not souls
        say("rem", "scent", null, c -> c.scent() >= 1, "Ese olor... No, disculpe. Rem solo se quedó pensando.");
        say("rem", "scent_strong", "scent", c -> c.scent() >= 3, "No voy a fingir que no lo huelo. Rem va a estar mirando.");
        say("rem", "worry", "scent", c -> c.soul().returns() >= 1 && c.soul().integrity() != SoulModel.Integrity.INTACT,
                "Huele a ella, y aun así es usted quien tiembla. Rem no entiende cuál de las dos cosas creer.");
        // Ram: sharp eyes, no interest in admitting she cares
        say("ram", "face", null, c -> c.soul().integrity() != SoulModel.Integrity.INTACT, "Tienes peor cara que de costumbre. Ram no creía que fuera posible.");
        say("ram", "factor", "face", c -> c.soul().factorTouched(), "Algo te rozó. No preguntes cómo lo sabe Ram; pregunta por qué sigues en pie.");
        say("ram", "grave", "face", c -> c.saw(SoulObservation.GRAVE_ECHO), "Miras los rincones como si ya te hubieran matado en uno. Qué hábito tan desagradable.");
        // Emilia: worried, asks, knows spirits
        say("emilia", "tired", null, c -> c.soul().integrity() != SoulModel.Integrity.INTACT, "¿Estás bien? No tienes que decir que sí solo porque te lo pregunto.");
        say("emilia", "curse", null, c -> c.soul().cursed(), "Hay algo atado a ti. No sé quitarlo yo sola, pero no voy a dejar que esperes.");
        say("emilia", "lights", "tired", c -> c.saw(SoulObservation.SPIRITS_SCATTER),
                "Los espíritus menores se apartaron de ti... No creo que sea porque les caigas mal. Parecían no saber qué hacer.");
        say("emilia", "mist", "tired", c -> c.soul().has(SoulModel.Mark.MIST_TOUCHED),
                "Desde la niebla hay cosas que no logro ordenar en mi cabeza. Si olvido algo tuyo, recuérdamelo.");
        // Reinhard: a knight's honesty; he does not see into souls
        say("reinhard", "concern", null, c -> c.soul().integrity() != SoulModel.Integrity.INTACT,
                "No sé qué te ocurre y no voy a inventarlo. Lo que sí puedo decirte es que no veo malicia en ti.");
        say("reinhard", "end", null, c -> c.soul().has(SoulModel.Mark.OWN_GRAVE),
                "Caminas como quien ya vio su final. Si hay algo contra lo que pueda levantar la espada, dímelo.");
        say("reinhard", "bond", "concern", c -> c.soul().has(SoulModel.Mark.BOND_BROKEN), "Te libraste de algo que te ataba. Se nota hasta en cómo respiras.");
        // Puck: reads what one feels; playful until he is not
        say("puck", "od", null, c -> c.profile().observed().size() >= 2, "Nya~, tu Od hace un ruidito raro. No te preocupes. Todavía.");
        say("puck", "quiet", "od", c -> c.soul().has(SoulModel.Mark.WEDGE_RESONANCE) || c.soul().has(SoulModel.Mark.TREE_ANOMALY),
                "Mm... Iba a decir algo y preferí no decirlo. Ten cuidado si las cosas se ponen raras, ¿sí?");
        at("puck", "lights", SoulObservation.LAGNA_SEARCHES, "Eso no te estaba saludando. Quédate cerca un rato.");
        // Beatrice: scholar; admits what she does not know in her own way
        say("beatrice", "od", null, c -> c.profile().observed().size() >= 2, "Tu Od está hecho un desorden, supongo. Betty no piensa ordenarlo por ti.");
        say("beatrice", "records", "od", c -> c.soul().returns() >= 1,
                "Hay cosas en ti que no cuadran con lo que te ha pasado, de hecho. Betty ha leído mucho y eso no estaba en ningún libro.");
        say("beatrice", "nothing", "records", c -> c.soul().stage() >= 3,
                "Puedes preguntar cuanto quieras. Betty no responde sobre lo que no sabe, supongo. Y sobre esto no sabe.");
        at("beatrice", "wedge", SoulObservation.WEDGE_2, "Suelta eso un momento, supongo. No está sonando: está contestando.");
        at("beatrice", "tree", SoulObservation.TREE_1, "Ese árbol no hace eso con nadie, de hecho. No te quedes debajo sin Betty.");
        at("beatrice", "mist", SoulObservation.MIST_RECORDS, "La niebla está revolviendo lo que quedó escrito, supongo. No confíes en lo que creas recordar aquí.");
    }

    static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            try {
                if (hand != InteractionHand.MAIN_HAND || world.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS;
                if (!(entity instanceof CharacterNpc) && !(entity instanceof SpiritEntity)) return InteractionResult.PASS;
                if (entity instanceof SpiritEntity spirit && !p.getUUID().equals(spirit.owner())) return InteractionResult.PASS;
                long now = p.level().getServer().getTickCount();
                if (now < NEXT.getOrDefault(p.getUUID(), 0L)) return InteractionResult.PASS;
                Line line = next(p, key((LivingEntity) entity), null);
                if (line == null) return InteractionResult.PASS;
                NEXT.put(p.getUUID(), now + 60);
                speak(p, line);
                return InteractionResult.SUCCESS;
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] almas (personajes): " + t);
                return InteractionResult.PASS;
            }
        });
    }

    static void clear() { NEXT.clear(); }

    /** Characters standing close to the player comment on what has just happened, once per cycle each. */
    static void react(ServerPlayer p, SoulObservation o) {
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10.0),
                x -> x instanceof CharacterNpc || x instanceof SpiritEntity s && p.getUUID().equals(s.owner()))) {
            Line line = next(p, key(e), o);
            if (line != null) speak(p, line);
        }
    }

    private static String key(LivingEntity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); }

    private static Line next(ServerPlayer p, String who, SoulObservation on) {
        SoulProfile profile = SoulService.profile(p);
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        Ctx c = new Ctx(SoulService.reading(p), profile, b == null ? 0 : WitchModel.levelOf(b.scent()));
        for (Line l : LINES) {
            if (!l.who().equals(who) || l.on() != on || profile.wasTold(who + "." + l.id())) continue;
            if (l.after() != null && !profile.wasTold(who + "." + l.after())) continue;
            if (l.when().test(c)) return l;
        }
        return null;
    }

    private static void speak(ServerPlayer p, Line line) {
        SoulService.profile(p).tell(line.who() + "." + line.id());
        SoulService.observe(p, SoulObservation.OTHERS_NOTICE);
        String name = Character.toUpperCase(line.who().charAt(0)) + line.who().substring(1);
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, 2, name, line.text(), Math.min(200, 40 + line.text().length() * 2));
        p.sendSystemMessage(Component.literal(name + ": ").withStyle(ChatFormatting.AQUA).append(Component.literal(line.text()).withStyle(ChatFormatting.WHITE)));
    }
}
