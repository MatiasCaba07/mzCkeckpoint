package com.mzcheckpoint.npc;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaModel;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.valdoria.Village;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Arco 3, parte F: el regreso a Valdoria. Etapas 70 a 72 de {@link Story}. El pueblo se destruye DE VERDAD: solo los bloques
 * que puso Valdoria ({@link Village}) y que siguen siendo los mismos; lo que construyó el jugador y los cofres, barriles y
 * demás contenedores quedan. Los muros se cortan de arriba hacia abajo para no dejar nada flotando. El fuego son fogatas,
 * que humean y no se propagan al bosque. Sin cuerpos ni nada gráfico. {@code /zeronpc restaurar} lo reconstruye.
 */
final class ValdoriaRuin {
    private ValdoriaRuin() {}

    private static final String LOCK = "ruina";
    /** A qué distancia de la plaza empieza la destrucción, y a cuál se ve por primera vez. */
    private static final int PREPARE = 220, SIGHT = 95, PLAZA = 14, ENTRANCE_X = -80, ENTRANCE_Z = 2;

    private static final String[][] FIRST = {
        {"", "Humo... No. No, no, no."},
        {"", "¿Alden? ¿Liria? ¡Daren! ¡Maelis!"},
        {"", "Nadie contesta. Llegué tarde. Están todos..."},
        {"", "No puedo respirar. No puedo mirar esto."}};
    private static final String[][] SECOND = {
        {"", "Las mismas casas. El mismo humo. No fue una pesadilla."},
        {"", "Volví unos pasos atrás, no unos días. No alcanza para salvarlos."},
        {"", "Serah... No la vi. Tengo que saber quién hizo esto."}};

    private static final Set<UUID> anchored = new HashSet<>();
    private static final Map<UUID, Integer> waking = new HashMap<>(), woke = new HashMap<>();
    private static final Map<String, BlockState> states = new HashMap<>();

    static void reset() {
        anchored.clear();
        waking.clear();
        woke.clear();
        CheckpointLock.unlock(LOCK);
    }

    static boolean inside(int stage) { return stage >= 70 && stage <= 72; }

    static void free(boolean anyoneInside) {
        if (!anyoneInside) {
            CheckpointLock.unlock(LOCK);
            anchored.clear();
        }
    }

    // ------------------------------------------------------------------ la historia

    /** Una vez por segundo, por cada jugador entre las etapas 70 y 72. */
    static void tick(MinecraftServer server, ServerLevel level, ServerPlayer p, int stage) {
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (site == null) return;
        double distance = Math.hypot(p.getX() - site.x(), p.getZ() - site.z());
        NpcData data = NpcStore.get(server);
        if (stage == 70 && distance > PREPARE) return;
        if (!data.ruined && !NpcStore.update(server, d -> d.ruined = true)) return;
        ruin(server, level, site);
        if (distance <= 130) smoke(level, site);
        if (stage == 72 || !able(p)) return;
        UUID id = p.getUUID();
        if (stage == 70) {
            if (distance <= SIGHT) arrive(server, level, site, p);
            return;
        }
        // tras reiniciar el servidor se vuelve a fijar el regreso en la entrada
        if (!anchored.contains(id) && !CheckpointLock.locked() && anchor(level, site, p)) anchored.add(id);
        if (anchored.contains(id)) CheckpointLock.lock(LOCK);
        if (MathersMansion.busy(p)) return;
        if (NpcStore.get(server).loop(id) == 0) {
            MathersMansion.start(p, FIRST, x -> MathersLoop.fall(server, x, 1));
            return;
        }
        if (woke.getOrDefault(id, 0) == 0) {
            int t = waking.merge(id, 1, Integer::sum);
            if (t == 5) MathersMansion.say(p, "", "La entrada... Todavía no miré. Return by Death.");
            if (t < 10) return;
            woke.put(id, 1);
            waking.remove(id);
            hint(p, "Camina hasta la plaza.");
            return;
        }
        if (distance <= PLAZA) MathersMansion.start(p, SECOND, x -> {
            if (!NpcStore.update(server, d -> {
                d.story(x.getUUID(), 72);
                d.loop(x.getUUID(), 0);
            })) return;
            anchored.remove(x.getUUID());
            CheckpointLock.unlock(LOCK);
            MathersArc3.keep(x);
            hint(x, Story.title(72));
        });
    }

    private static void arrive(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        if (CheckpointLock.locked() || !level.hasChunk((site.x() + ENTRANCE_X) >> 4, (site.z() + ENTRANCE_Z) >> 4)) return;
        if (!NpcStore.update(server, d -> {
            d.story(p.getUUID(), 71);
            d.loop(p.getUUID(), 0);
        })) return;
        woke.remove(p.getUUID());
        int y = ground(level, site);
        p.teleportTo(site.x() + ENTRANCE_X + 0.5, y, site.z() + ENTRANCE_Z + 0.5);
        if (anchor(level, site, p)) anchored.add(p.getUUID());
        double x = site.x(), h = site.y(), z = site.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(100).cam(x - 90, h + 26, z + 20, x - 60, h + 34, z + 40).look(x - 20, h + 4, z, x, h + 2, z)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(110).cam(x + 34, h + 20, z + 40, x - 30, h + 18, z + 36).look(x, h + 3, z, x, h + 3, z - 10));
        s.add(new SceneScript.Shot(80).cam(x - 14, h + 3, z + 2, x - 8, h + 3, z + 1).look(x + 6, h + 3, z, x + 6, h + 2, z)
            .shake(0.0F, 0.2F));
        MathersMansion.send(p, s);
        hint(p, Story.title(71));
    }

    private static int ground(ServerLevel level, ValdoriaSite.Site site) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.x() + ENTRANCE_X, site.z() + ENTRANCE_Z);
    }

    private static boolean anchor(ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        if (!level.hasChunk((site.x() + ENTRANCE_X) >> 4, (site.z() + ENTRANCE_Z) >> 4)) return false;
        return ZeroCheckpoint.anchor(p, site.x() + ENTRANCE_X + 0.5, ground(level, site), site.z() + ENTRANCE_Z + 0.5, -90.0F, 0.0F);
    }

    private static void smoke(ServerLevel level, ValdoriaSite.Site site) {
        var random = level.getRandom();
        for (int i = 0; i < 24; i++) {
            double x = site.x() + random.nextInt(101) - 50, z = site.z() + random.nextInt(101) - 50;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, site.y() + 2 + random.nextInt(8), z, 8, 1.0, 1.5, 1.0, 0.02);
            if (i % 4 == 0) level.sendParticles(ParticleTypes.FLAME, x, site.y() + 1.2, z, 6, 0.6, 0.3, 0.6, 0.01);
        }
    }

    // ------------------------------------------------------------------ los bloques

    /** Arruina los chunks del pueblo que estén cargados y todavía enteros. */
    private static void ruin(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site) {
        List<ChunkPos> todo = loaded(level, site, false, NpcStore.get(server).ruinedChunks);
        if (todo.isEmpty()) return;
        // son cambios de la historia: Return by Death no los deshace
        BlockJournal.unrecorded(() -> todo.forEach(chunk -> destroy(level, site, chunk)));
        NpcStore.update(server, d -> todo.forEach(chunk -> d.ruinedChunks.add(chunk.toLong())));
    }

    /** Mientras sigue la historia: arruina lo que se cargue después y mantiene el humo. */
    static void keep(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site) {
        if (!NpcStore.get(server).ruined) return;
        ruin(server, level, site);
        smoke(level, site);
    }

    /** Devuelve el pueblo a como era, en los chunks cargados. Cuántos chunks reconstruyó. */
    static int restore(MinecraftServer server) {
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (site == null || NpcStore.get(server) == null) return 0;
        ServerLevel level = server.overworld();
        List<ChunkPos> done = loaded(level, site, true, NpcStore.get(server).ruinedChunks);
        BlockJournal.unrecorded(() -> done.forEach(chunk -> {
            for (Village.Block b : planned(site, chunk)) {
                BlockPos pos = new BlockPos(site.x() + b.x(), site.y() + b.y(), site.z() + b.z());
                BlockState now = level.getBlockState(pos);
                if (now.isAir() || leftover(now)) set(level, pos, state(b.state()));
            }
        }));
        NpcStore.update(server, d -> {
            d.ruined = false;
            done.forEach(chunk -> d.ruinedChunks.remove(chunk.toLong()));
        });
        return done.size();
    }

    private static List<ChunkPos> loaded(ServerLevel level, ValdoriaSite.Site site, boolean ruined, Set<Long> set) {
        List<ChunkPos> out = new ArrayList<>();
        int r = ValdoriaModel.VILLAGE;
        for (int cx = (site.x() - r) >> 4; cx <= (site.x() + r) >> 4; cx++)
            for (int cz = (site.z() - r) >> 4; cz <= (site.z() + r) >> 4; cz++)
                if (set.contains(new ChunkPos(cx, cz).toLong()) == ruined && level.getChunkSource().getChunkNow(cx, cz) != null)
                    out.add(new ChunkPos(cx, cz));
        return out;
    }

    /** Los bloques de Valdoria en ese chunk, dentro del pueblo (el plano usa chunks contados desde la plaza). */
    private static List<Village.Block> planned(ValdoriaSite.Site site, ChunkPos chunk) {
        List<Village.Block> out = new ArrayList<>();
        for (Village.Block b : Village.chunk(chunk.x - (site.x() >> 4), chunk.z - (site.z() >> 4)))
            if (Math.abs(b.x()) <= ValdoriaModel.VILLAGE && Math.abs(b.z()) <= ValdoriaModel.VILLAGE) out.add(b);
        return out;
    }

    private static void destroy(ServerLevel level, ValdoriaSite.Site site, ChunkPos chunk) {
        Map<Long, List<Village.Block>> columns = new HashMap<>();
        for (Village.Block b : planned(site, chunk))
            columns.computeIfAbsent(((long) b.x() << 32) | (b.z() & 0xffffffffL), k -> new ArrayList<>()).add(b);
        for (List<Village.Block> column : columns.values()) {
            column.sort(Comparator.comparingInt(Village.Block::y));
            int x = column.get(0).x(), z = column.get(0).z();
            // hasta qué altura queda en pie esta columna
            int cut = ValdoriaModel.hash(x, z, 91) % 6 == 0 ? 0 : (int) (ValdoriaModel.noise(x, z, 4, 92) * 5.5);
            int standing = 0;
            for (Village.Block b : column) {
                BlockState plan = state(b.state());
                BlockPos pos = new BlockPos(site.x() + b.x(), site.y() + b.y(), site.z() + b.z());
                BlockState now = level.getBlockState(pos);
                if (plan.isAir() || !plan.getFluidState().isEmpty() || b.y() < 0) continue;
                boolean original = now.getBlock() == plan.getBlock() && !(level.getBlockEntity(pos) instanceof Container);
                if (b.y() == 0) {
                    if (original && ValdoriaModel.hash(x, z, 93) % 5 == 0 && name(now).endsWith("_planks"))
                        set(level, pos, Blocks.COAL_BLOCK.defaultBlockState());
                    continue;
                }
                // se sostiene solo lo macizo apoyado, sin huecos, desde el suelo
                boolean keep = b.y() == standing + 1 && b.y() <= cut && !fragile(plan);
                if (keep) standing = b.y();
                if (!original) continue;
                set(level, pos, keep ? charred(now, x, b.y(), z) : Blocks.AIR.defaultBlockState());
            }
            rubble(level, site, x, z);
        }
    }

    /** Escombros y fogatas sobre el suelo, donde quedó libre. */
    private static void rubble(ServerLevel level, ValdoriaSite.Site site, int x, int z) {
        BlockPos pos = new BlockPos(site.x() + x, site.y() + 1, site.z() + z);
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).blocksMotion()) return;
        // el camino de la entrada queda libre
        if (Math.abs(z - ENTRANCE_Z) <= 2) return;
        int roll = ValdoriaModel.hash(x, z, 94) % 90;
        if (roll < 2) set(level, pos, state("campfire[lit=true,signal_fire=true]"));
        else if (roll < 7) set(level, pos, (roll < 4 ? Blocks.COBBLESTONE : roll < 6 ? Blocks.MOSSY_COBBLESTONE : Blocks.COAL_BLOCK).defaultBlockState());
    }

    private static boolean fragile(BlockState s) {
        String n = name(s);
        return !s.blocksMotion() || n.contains("glass") || n.contains("door") || n.contains("lantern") || n.endsWith("_wool")
            || n.endsWith("_bed") || n.startsWith("potted") || n.contains("leaves");
    }

    private static BlockState charred(BlockState s, int x, int y, int z) {
        int roll = ValdoriaModel.hash(x, z, 95 + y) % 10;
        String n = name(s);
        if (roll < 3 && n.endsWith("_planks")) return Blocks.COAL_BLOCK.defaultBlockState();
        if (roll < 4 && (n.endsWith("_log") || n.endsWith("_wood"))) return Blocks.BASALT.defaultBlockState();
        if (roll < 3 && n.endsWith("terracotta")) return Blocks.GRAY_TERRACOTTA.defaultBlockState();
        if (roll < 4 && n.equals("stone_bricks")) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return s;
    }

    /** Lo que deja la destrucción y la reconstrucción puede reemplazar. */
    private static boolean leftover(BlockState s) {
        return s.is(Blocks.COAL_BLOCK) || s.is(Blocks.BASALT) || s.is(Blocks.CAMPFIRE) || s.is(Blocks.COBBLESTONE)
            || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.GRAY_TERRACOTTA) || s.is(Blocks.CRACKED_STONE_BRICKS);
    }

    private static String name(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }

    private static BlockState state(String text) {
        return states.computeIfAbsent(text, t -> {
            try { return net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, t, false).blockState(); }
            catch (CommandSyntaxException e) { throw new IllegalStateException("[mzcheckpoint] bloque mal escrito: " + t, e); }
        });
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static boolean able(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && !p.level().getServer().isHardcore();
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }
}
