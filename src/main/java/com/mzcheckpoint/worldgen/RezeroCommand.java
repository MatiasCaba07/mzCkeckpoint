package com.mzcheckpoint.worldgen;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;

/** /rezero tp|list|info for the RezeroMap regions. Reserved regions (Pleiades meadow and tunnel) are not listed: they have no generation. */
public final class RezeroCommand {
    private RezeroCommand() {}
    /** command name -> {group, construction used as the arrival reference}. */
    private static final Map<String, String[]> DEST = new LinkedHashMap<>();
    static {
        DEST.put("lugunica", new String[] {"royal_capital", "royal_capital"});
        DEST.put("augria", new String[] {"augria", "augria_capital"});
        DEST.put("pleiades", new String[] {"augria", "augria_tower_ice"});
        DEST.put("port_bloodsand", new String[] {"port_bloodsand", "port_bloodsand"});
        DEST.put("elven_city", new String[] {"elven_lake_city", "elven_lake_city"});
        DEST.put("mathers", new String[] {"mathers_group", "mathers"});
        DEST.put("sanctuary", new String[] {"sanctuary", "sanctuary_village_tomb"});
        DEST.put("great_tree", new String[] {"great_tree", "great_tree"});
        DEST.put("snow_forest", new String[] {"snow_forest", "sanctuary_snow_forest"});
    }

    /** Destinations of /rezero tp: the regions plus Priestella (its own city, not a region group). */
    private static java.util.List<String> tpNames() { java.util.List<String> l = new java.util.ArrayList<>(DEST.keySet()); l.add("priestella"); return l; }

    /** Comandos administrativos del mod: un jugador o nivel de administrador. */
    public static boolean allowed(CommandSourceStack s) {
        return (s.getServer() != null && s.getServer().isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(s);
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("rezero").requires(RezeroCommand::allowed);
            root.then(Commands.literal("list").executes(ctx -> list(ctx.getSource())));
            root.then(Commands.literal("info").then(Commands.argument("region", StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(DEST.keySet(), b))
                .executes(ctx -> info(ctx.getSource(), StringArgumentType.getString(ctx, "region")))));
            root.then(Commands.literal("tp")
                .then(Commands.literal("help").executes(ctx -> help(ctx.getSource())))
                .then(Commands.argument("region", StringArgumentType.word())
                    .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(tpNames(), b))
                    .executes(ctx -> tp(ctx.getSource(), StringArgumentType.getString(ctx, "region")))));
            root.then(Commands.literal("retry").then(Commands.argument("region", StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(DEST.keySet(), b))
                .executes(ctx -> retry(ctx.getSource(), StringArgumentType.getString(ctx, "region")))));
            root.then(com.mzcheckpoint.worldgen.priestella.PriestellaSurvey.command());
            root.then(com.mzcheckpoint.worldgen.priestella.PriestellaSite.command());
            root.then(com.mzcheckpoint.cave.CaveService.command());
            root.then(com.mzcheckpoint.valdoria.ValdoriaService.command());
            root.then(FloatingSweep.command());
            dispatcher.register(root);
        });
    }

    private static boolean ready(CommandSourceStack s) {
        if (!NaturalWorldgen.regionsActive(s.getServer())) { s.sendFailure(Component.literal("Este mundo no usa el preset RezeroMap (regiones).")); return false; }
        RegionLayout.ensure(s.getServer());
        return true;
    }

    /** Searches again for a region without a site (wider ring, new candidates, same rules). Can take up to 3 minutes. */
    private static int retry(CommandSourceStack s, String name) {
        String[] d = DEST.get(name);
        if (d == null) { s.sendFailure(Component.literal("Region desconocida (o reservada): " + name)); return 0; }
        if (!ready(s)) return 0;
        s.sendSuccess(() -> Component.literal("Buscando sitio para " + name + " (puede tardar hasta 3 minutos)..."), false);
        String msg = RegionLayout.retry(s.getServer(), d[0]);
        boolean ok = RegionLayout.placement(d[0]) != null;
        if (ok) s.sendSuccess(() -> Component.literal(msg), true); else s.sendFailure(Component.literal(msg));
        return ok ? 1 : 0;
    }

    private static int help(CommandSourceStack s) {
        s.sendSuccess(() -> Component.literal("Destinos: " + String.join(", ", tpNames()) + ". Usa /rezero tp <destino>, /rezero list, /rezero info <destino>, /rezero retry <destino> (busca sitio otra vez si una region quedo sin ubicar)."), false);
        return 1;
    }

    private static String state(String group) {
        if (RegionLayout.placement(group) == null) return "SIN SITIO valido: " + RegionLayout.reason(group);
        return RegionLayout.isGenerated(group) ? "generada" : "ubicada, aun sin generar";
    }

    private static int list(CommandSourceStack s) {
        if (!ready(s)) return 0;
        for (var e : DEST.entrySet()) {
            String[] d = e.getValue();
            var p = RegionLayout.placement(d[0]);
            String where = p == null ? "-" : "x=" + p.x() + " z=" + p.z();
            s.sendSuccess(() -> Component.literal(e.getKey() + " [" + dim(d[0]) + "] " + where + " :: " + state(d[0])), false);
        }
        var po = com.mzcheckpoint.worldgen.priestella.PriestellaSite.origin(s.getServer());
        s.sendSuccess(() -> Component.literal("priestella [overworld] " + (po == null ? "- :: sin Priestella en este mundo" : "x=" + po.x() + " z=" + po.z() + " :: ciudad propia")), false);
        return DEST.size() + 1;
    }

    private static int info(CommandSourceStack s, String name) {
        String[] d = DEST.get(name);
        if (d == null) { s.sendFailure(Component.literal("Region desconocida (o reservada): " + name)); return 0; }
        if (!ready(s)) return 0;
        var p = RegionLayout.placement(d[0]);
        var g = RegionLayout.groups().stream().filter(x -> x.name().equals(d[0])).findFirst().orElseThrow();
        String msg = name + ": dimension " + dim(d[0]) + ", huella " + g.w() + "x" + g.d() + ", " + state(d[0])
            + (p == null ? "" : ", esquina x=" + p.x() + " z=" + p.z() + ", construcciones: " + g.structures().size());
        var roads = RegionLayout.roadSegments(g);
        if (p != null && !roads.isEmpty()) {
            long skipped = roads.stream().filter(p.omitted()::contains).count();
            msg += ", tramos de camino: " + (roads.size() - skipped) + " colocados, " + skipped + " omitidos";
        }
        String text = msg;
        s.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static String dim(String group) { return group.equals("snow_forest") ? "nether (techo)" : "overworld"; }

    /** Priestella: the city centre (plaza) from PriestellaSite; works in RezeroMap worlds (far from the origin) and in the Priestella preset (0,0). */
    private static int tpPriestella(CommandSourceStack s) {
        var o = com.mzcheckpoint.worldgen.priestella.PriestellaSite.origin(s.getServer());
        if (o == null) { s.sendFailure(Component.literal("Este mundo no tiene Priestella (usa el preset RezeroMap o el de Priestella).")); return 0; }
        ServerPlayer player;
        try { player = s.getPlayerOrException(); } catch (Exception e) { s.sendFailure(Component.literal("Solo jugadores.")); return 0; }
        ServerLevel level = s.getServer().overworld();
        int x = o.x() + 3, z = o.z() + 40;                                   // same point /rezero priestella suggests
        for (int cx = (x >> 4) - 2; cx <= (x >> 4) + 2; cx++) for (int cz = (z >> 4) - 2; cz <= (z >> 4) + 2; cz++) level.getChunk(cx, cz, ChunkStatus.FULL, true);
        int y = safeY(level, x, z, false);
        if (y < 0) { s.sendFailure(Component.literal("No se encontro un suelo seguro en " + x + "," + z + ".")); return 0; }
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        player.hurtMarked = true;
        player.teleportTo(level, x + 0.5, y, z + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        int fy = y;
        s.sendSuccess(() -> Component.literal("Teletransportado a Priestella (overworld) x=" + x + " y=" + fy + " z=" + z + "; centro de la ciudad en x=" + o.x() + " z=" + o.z() + "."), true);
        return 1;
    }

    private static int tp(CommandSourceStack s, String name) {
        if (name.equals("priestella")) return tpPriestella(s);
        String[] d = DEST.get(name);
        if (d == null) { s.sendFailure(Component.literal("Destino desconocido o reservado: " + name + ". Usa /rezero tp help.")); return 0; }
        if (!ready(s)) return 0;
        ServerPlayer player;
        try { player = s.getPlayerOrException(); } catch (Exception e) { s.sendFailure(Component.literal("Solo jugadores.")); return 0; }
        var pl = RegionLayout.placement(d[0]);
        if (pl == null) { s.sendFailure(Component.literal("La region " + name + " no tiene un sitio valido todavia. " + RegionLayout.reason(d[0]) + " (usa /rezero retry " + name + ")")); return 0; }
        var g = RegionLayout.groups().stream().filter(x -> x.name().equals(d[0])).findFirst().orElseThrow();
        var st = g.structures().stream().filter(x -> x.id().equals(d[1])).findFirst().orElseThrow();
        boolean nether = g.nether();
        ServerLevel level = nether ? s.getServer().getLevel(net.minecraft.world.level.Level.NETHER) : s.getServer().overworld();
        if (level == null) { s.sendFailure(Component.literal("La dimension no esta disponible.")); return 0; }
        // arrival: 24 blocks west of the construction, in the middle of its side; the chunks around it (and the edge of the construction) are generated first
        int x = pl.x() + st.rx() - 24, z = pl.z() + st.rz() + st.sz() / 2;
        for (int cx = (x >> 4) - 2; cx <= (x >> 4) + 4; cx++) for (int cz = (z >> 4) - 2; cz <= (z >> 4) + 2; cz++)
            level.getChunk(cx, cz, ChunkStatus.FULL, true);   // blocks until generated; running the feature is part of FULL
        int y = safeY(level, x, z, nether);
        if (y < 0) { s.sendFailure(Component.literal("No se encontro un suelo seguro en " + x + "," + z + ".")); return 0; }
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        player.hurtMarked = true;
        player.teleportTo(level, x + 0.5, y, z + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        int fy = y;
        s.sendSuccess(() -> Component.literal("Teletransportado a " + name + " (" + dim(d[0]) + ") x=" + x + " y=" + fy + " z=" + z + "; la construccion empieza a 24 bloques al este."), true);
        return 1;
    }

    /** Standing position: solid block below, two free blocks above. Overworld: from the surface down. Nether roof: from above the structures down to the roof. */
    private static int safeY(ServerLevel level, int x, int z, boolean nether) {
        int top = nether ? 200 : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        int bottom = nether ? 128 : level.getMinY() + 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = top; y >= bottom; y--) {
            BlockState below = level.getBlockState(p.set(x, y - 1, z));
            if (below.blocksMotion() && level.getBlockState(p.set(x, y, z)).getCollisionShape(level, p).isEmpty()
                && level.getBlockState(p.set(x, y + 1, z)).getCollisionShape(level, p).isEmpty() && level.getFluidState(p.set(x, y, z)).isEmpty()) return y;
        }
        return -1;
    }
}
