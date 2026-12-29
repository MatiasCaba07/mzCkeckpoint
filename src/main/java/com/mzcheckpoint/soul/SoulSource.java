package com.mzcheckpoint.soul;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Something that can act on a living player's soul. Registered with {@link SoulService#addSource}; it is asked every 2 seconds for each
 * player that is alive and not spectating. This is where future systems (magic, Gates, Witch Factors, Authorities, spirit contracts,
 * blessings) plug in: they change the soul through {@link SoulService} and {@link SoulProfile} instead of keeping a parallel copy.
 */
@FunctionalInterface
public interface SoulSource {
    void sense(ServerPlayer player, ServerLevel level, SoulProfile soul, boolean exceptional);
}
