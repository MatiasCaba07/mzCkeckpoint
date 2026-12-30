package com.mzcheckpoint.campaign;

import com.mzcheckpoint.ZeroCheckpoint;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;

/**
 * PROVISIONAL: único punto que mira por reflexión Return by Death, sin modificar nada. Todas sus restauraciones están en
 * ZeroCheckpoint: "jobs" (restauración en curso), "sharedDeaths" (muerto en mundo compartido, sin reaparecer) y
 * "loopPending" (bucle de muertes sin atender). Exige la estructura completa de esa clase y de sus trabajos: un campo de
 * más, de menos o de otro tipo da UNKNOWN, y quien pregunta debe negarse a actuar.
 */
final class RbdProbe {
    private RbdProbe() {}

    enum State { IDLE, RESTORING, UNKNOWN }

    private static final Map<String, Class<?>> OWNER = Map.of("history", Map.class, "safePoints", Map.class,
        "sharedDeaths", Set.class, "shared", boolean.class, "deathLogs", Map.class, "loopPending", Set.class,
        "noSaveUntilTick", Map.class, "jobs", Map.class, "tickCounter", int.class);

    /** Estado respecto de un jugador. La restauración de otro no lo frena. */
    static State query(MinecraftServer server, UUID id) {
        if (!server.isSameThread()) return State.UNKNOWN;
        try {
            Class<?> job = null;
            for (Class<?> c : ZeroCheckpoint.class.getDeclaredClasses()) if (c.getSimpleName().equals("Job")) job = c;
            if (job == null || !matches(ZeroCheckpoint.class, OWNER)) return State.UNKNOWN;
            Class<?> checkpoint = field(job, "cp").getType();
            if (!checkpoint.getSimpleName().equals("Checkpoint")) return State.UNKNOWN;
            if (!matches(job, Map.of("player", UUID.class, "cp", checkpoint, "ops", List.class, "idx", int.class, "age", int.class,
                    "waited", int.class, "entitiesDone", boolean.class, "playerReapplied", boolean.class,
                    "playerReappliedSuccess", boolean.class))) return State.UNKNOWN;
            Type[] ops = arguments(field(job, "ops"));
            if (ops.length != 1 || !(ops[0] instanceof Class<?> op) || !op.getName().equals("com.mzcheckpoint.BlockJournal$Op"))
                return State.UNKNOWN;
            if (!Arrays.equals(arguments(field(ZeroCheckpoint.class, "jobs")), new Type[] {UUID.class, job})
                || !Arrays.equals(arguments(field(ZeroCheckpoint.class, "sharedDeaths")), new Type[] {UUID.class})
                || !Arrays.equals(arguments(field(ZeroCheckpoint.class, "loopPending")), new Type[] {UUID.class}))
                return State.UNKNOWN;

            Field instance = field(ZeroCheckpoint.class, "instance");
            if (!Modifier.isStatic(instance.getModifiers()) || instance.getType() != ZeroCheckpoint.class) return State.UNKNOWN;
            Object owner = instance.get(null);
            if (owner == null) return State.UNKNOWN;
            Map<?, ?> jobs = (Map<?, ?>) field(ZeroCheckpoint.class, "jobs").get(owner);
            Set<?> dead = (Set<?>) field(ZeroCheckpoint.class, "sharedDeaths").get(owner);
            Set<?> loops = (Set<?>) field(ZeroCheckpoint.class, "loopPending").get(owner);
            if (jobs == null || dead == null || loops == null) return State.UNKNOWN;
            for (Map.Entry<?, ?> e : jobs.entrySet()) {
                Object j = e.getValue();
                if (!job.isInstance(j) || !e.getKey().equals(field(job, "player").get(j))) return State.UNKNOWN;
                List<?> list = (List<?>) field(job, "ops").get(j);
                boolean blocks = list == null || field(job, "idx").getInt(j) >= list.size();
                // un trabajo terminado se quita en el mismo tick: si sigue ahí, la lectura no significa lo que se espera
                if (blocks && field(job, "entitiesDone").getBoolean(j) && field(job, "playerReapplied").getBoolean(j))
                    return State.UNKNOWN;
            }
            return jobs.containsKey(id) || dead.contains(id) || loops.contains(id) ? State.RESTORING : State.IDLE;
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.out.println("[mzcheckpoint] no se pudo leer el estado de Return by Death: " + e);
            return State.UNKNOWN;
        }
    }

    /** Los campos de instancia de la clase son exactamente los esperados, con esos tipos. */
    private static boolean matches(Class<?> owner, Map<String, Class<?>> expected) {
        Map<String, Class<?>> found = Arrays.stream(owner.getDeclaredFields())
            .filter(f -> !Modifier.isStatic(f.getModifiers()) && !f.isSynthetic())
            .collect(Collectors.toMap(Field::getName, Field::getType));
        return found.equals(expected);
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Type[] arguments(Field f) {
        return f.getGenericType() instanceof ParameterizedType p ? p.getActualTypeArguments() : new Type[0];
    }
}
