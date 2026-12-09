package com.mzcheckpoint.garden;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Contract for Echidna (Backup 15: entity, model and first tea ceremony now exist in com.mzcheckpoint.echidna; trials are still NOT implemented):
 *  - stage (persisted per player by {@link GardenService}): 0 = never met, 1 = met, 2 = tea shared; trials/consequences will extend it;
 *  - the table is laid out for two (chair at dx -2 for the player, dx +2 for her; see {@link GardenPlan});
 *  - personality for the dialogue: courteous, curious, never raises her voice, hungers for knowledge ("Witch of Greed"); she calls the player by what
 *    their memories show, never lies, but does not say everything;
 *  - Return by Death integration: the Garden is damage-free; trials will read/write the player's {@code MemoryBook} (cycles, divergences) through the existing services.
 */
public final class EchidnaPrep {
    public static final int NOT_MET = 0, MET = 1, TEA_SHARED = 2;

    /** Hook replaced by {@code TeaCeremony} at start-up (echidna package). Default (if that class is absent): only atmosphere. */
    public static Arrival onArrive = EchidnaPrep::silentArrival;

    @FunctionalInterface
    public interface Arrival { void accept(ServerPlayer p, int visits, int stage); }

    /** Dialogue lines for the future entity, keyed by situation (Spanish; legacy, the live script is EchidnaDialogue). */
    public static final String[] GREETING_FIRST = {"Oh. Una visita. Hacía tanto que nadie cruzaba hasta aquí.", "Sientate. El te se enfria pero la curiosidad no."};
    public static final String[] GREETING_RETURN = {"Volviste. Y trajiste mas historia contigo.", "Cuentame lo que recuerdas; yo me ocupo de lo demas."};

    private static void silentArrival(ServerPlayer p, int visits, int stage) {
        p.displayClientMessage(Component.literal(visits <= 1 ? "El aire huele a hortensias. Hay dos tazas servidas y una silla esperando."
            : "La taza frente a la silla vacia todavia esta tibia."), true);
    }
}
