package com.mzcheckpoint;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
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

    // ---- Additive API (decision D2 of DANO_LOCALIZADO_ETAPA1.md): report what happened instead of swallowing it.
    // The methods above keep their exact behaviour; nothing that exists today calls these.

    /** What a restore actually did, per participant. */
    public record Report(Set<String> restored, Set<String> failed, Set<String> missing) {
        public boolean clean() { return failed.isEmpty() && missing.isEmpty(); }
    }

    /** Like {@link #capture} but also tells which participants failed (their entry is simply absent from the map). */
    public Map<String, Object> captureReporting(P player, BiConsumer<String, Throwable> onError, Set<String> failedOut) {
        return capture(player, (id, t) -> { failedOut.add(id); onError.accept(id, t); });
    }

    /** Like {@link #restore} but returns the report. A participant with no snapshot entry is reported as {@code missing}. */
    public Report restoreReporting(P player, Map<String, Object> snapshot, BiConsumer<String, Throwable> onError) {
        return restoreOnly(player, snapshot, null, onError);
    }

    /**
     * Restores only the given participants ({@code null} = all), in registration order, and reports. Unknown ids in
     * {@code only} are reported as {@code missing}.
     */
    public Report restoreOnly(P player, Map<String, Object> snapshot, Set<String> only, BiConsumer<String, Throwable> onError) {
        Set<String> ok = new LinkedHashSet<>(), bad = new LinkedHashSet<>(), miss = new LinkedHashSet<>();
        if (only != null) for (String id : only) if (!participants.containsKey(id)) miss.add(id);
        participants.forEach((id, part) -> {
            if (only != null && !only.contains(id)) return;
            Object s = snapshot == null ? null : snapshot.get(id);
            if (s == null) { miss.add(id); return; }
            try {
                part.restore().accept(player, s);
                ok.add(id);
            } catch (Throwable t) {
                bad.add(id);
                onError.accept(id, t);
            }
        });
        return new Report(ok, bad, miss);
    }
}
