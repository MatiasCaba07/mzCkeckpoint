package com.mzcheckpoint;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Player state that other systems want Return by Death to bring back. Each system registers how to take a
 * snapshot and how to apply it; the checkpoint only carries the opaque snapshots. Kept free of Minecraft
 * classes so it can be tested on its own. A participant that fails never stops the others.
 */
public final class PlayerStateRegistry<P> {
    private record Participant<P>(Function<P, Object> capture, BiConsumer<P, Object> restore) {}

    private final Map<String, Participant<P>> participants = new LinkedHashMap<>();

    /** The snapshot returned by {@code capture} must not change afterwards (copy your collections). */
    @SuppressWarnings("unchecked")
    public <S> void register(String id, Function<P, S> capture, BiConsumer<P, S> restore) {
        participants.put(id, new Participant<>(capture::apply, (p, s) -> restore.accept(p, (S) s)));
    }

    public Map<String, Object> capture(P player, BiConsumer<String, Throwable> onError) {
        Map<String, Object> out = new LinkedHashMap<>();
        participants.forEach((id, part) -> {
            try {
                Object s = part.capture().apply(player);
                if (s != null) out.put(id, s);
            } catch (Throwable t) {
                onError.accept(id, t);
            }
        });
        return out;
    }

    public void restore(P player, Map<String, Object> snapshot, BiConsumer<String, Throwable> onError) {
        participants.forEach((id, part) -> {
            Object s = snapshot.get(id);
            if (s == null) return;
            try {
                part.restore().accept(player, s);
            } catch (Throwable t) {
                onError.accept(id, t);
            }
        });
    }
}
