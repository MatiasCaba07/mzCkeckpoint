package com.mzcheckpoint.arsenal;

/** Implemented by {@code LivingEntity} through a mixin: how charged the next attack is. */
public interface TickerAccess {
    void mzcheckpoint$setAttackTicker(int ticks);
}
