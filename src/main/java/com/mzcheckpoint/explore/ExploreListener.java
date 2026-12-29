package com.mzcheckpoint.explore;

import net.minecraft.server.level.ServerPlayer;

/**
 * Integration points for other systems (quests, Od Lagna, cinematics, the Cult...). Register with {@link ExploreService#LISTENERS}. Every method has an empty default and runs
 * on the server thread, ONLY the first time the player discovers that thing (or when a reward is first handed over). Nothing is implemented on top of these yet.
 */
public interface ExploreListener {
    default void onSiteEntered(ServerPlayer p, SiteDef site) { }
    default void onRoomEntered(ServerPlayer p, SiteDef site, SiteDef.Room room) { }
    default void onClue(ServerPlayer p, SiteDef site, SiteDef.Clue clue) { }
    default void onSecret(ServerPlayer p, SiteDef site, SiteDef.Secret secret) { }
    default void onDoorOpened(SiteDef site, SiteDef.Door door) { }
}
