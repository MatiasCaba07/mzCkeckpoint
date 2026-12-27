package com.mzcheckpoint.dialogue;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.dialogue.Conversation.Choice;
import com.mzcheckpoint.dialogue.Conversation.Line;
import com.mzcheckpoint.dialogue.Conversation.Node;

/** Pure tests of the shared conversation engine. */
public class ConversationSim {
    static int fails = 0, ok = 0;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }

    static final class Fake implements Conversation.Content, Conversation.Out {
        final List<String> log = new ArrayList<>();
        int finished;
        public String greeting() { return "hola"; }
        public Node node(String id) {
            return switch (id) {
                case "hola" -> new Node(List.of(Line.npc("Buenas.")), Conversation.MENU);
                case "tema" -> new Node(List.of(Line.npc("Sobre eso.")), Conversation.MENU);
                case "chau" -> new Node(List.of(Line.npc("Adios.")), Conversation.END);
                default -> null;
            };
        }
        public List<Choice> choices() { return List.of(new Choice("tema", "Un tema"), new Choice("chau", "Me voy")); }
        public String prompt() { return "?"; }
        public void line(Line l) { log.add(l.text()); }
        public void menu(String p, List<Choice> c) { log.add("MENU"); }
        public void nodeStarted(String id) { log.add("#" + id); }
        public void finished() { finished++; }
    }

    static void run(Conversation c, int ticks) { for (int i = 0; i < ticks; i++) c.tick(); }

    public static void main(String[] args) {
        Fake f = new Fake();
        Conversation c = new Conversation(f, f);
        check(c.choose("tema") == null, "no se elige antes de empezar");
        c.start(); run(c, 400);
        check(c.phase() == Conversation.Phase.MENU && f.log.contains("MENU"), "saludo y menu");
        check(c.choose("otro") == null, "opcion no ofrecida rechazada");
        check(c.choose("tema") != null && c.choose("tema") == null, "no se elige dos veces");
        run(c, 600);
        check(c.phase() == Conversation.Phase.MENU && f.log.contains("Sobre eso."), "vuelve al menu");
        c.choose("chau"); run(c, 600);
        check(c.phase() == Conversation.Phase.DONE && f.finished == 1, "termina una sola vez");
        System.out.println("ok=" + ok + " fallas=" + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}
