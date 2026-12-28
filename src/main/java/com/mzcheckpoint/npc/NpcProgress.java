package com.mzcheckpoint.npc;

import java.util.LinkedHashSet;
import java.util.Set;

/** Lo que un vecino sabe de un jugador. Todo esto retrocede con Return by Death; los recuerdos del jugador van aparte. */
public final class NpcProgress {
    public enum Quest { NONE, ACTIVE, DONE }

    public boolean met;
    /** Confianza de 0 a 3. */
    public int trust;
    public Quest quest = Quest.NONE;
    /** Objetivos ya cumplidos de la misión activa. */
    public final Set<String> objectives = new LinkedHashSet<>();
    /** Último día en que perdió confianza por un golpe. */
    public long hitDay = -1;
    /** Conversaciones terminadas; varía los saludos. */
    public int talks;
    /** Pedido en el taller ("" si no hay) y día en que se hizo. */
    public String order = "";
    public long orderDay;

    public NpcProgress copy() {
        NpcProgress c = new NpcProgress();
        c.met = met;
        c.trust = trust;
        c.quest = quest;
        c.objectives.addAll(objectives);
        c.hitDay = hitDay;
        c.talks = talks;
        c.order = order;
        c.orderDay = orderDay;
        return c;
    }

    public void trust(int delta) { trust = Math.max(0, Math.min(3, trust + delta)); }
}
