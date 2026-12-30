package com.mzcheckpoint.npc;

import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.RegionPlanner;
import net.minecraft.server.MinecraftServer;

/**
 * Desde dónde se miden los puestos de cada vecino: la plaza de Valdoria o la del pueblo del territorio Mathers. La segunda
 * sale de dónde quedó ubicada la región; los números son posiciones dentro de la estructura, medidas sobre sus bloques.
 */
final class NpcSites {
    private NpcSites() {}

    /** Centro de la plaza y altura de su suelo dentro de la estructura «mathers» (que empieza en x+144 del grupo). */
    private static final int STRUCTURE_X = 144, PLAZA_X = 239, PLAZA_Y = 23, PLAZA_Z = 506;

    /** La plaza del pueblo Mathers, o null si este mundo no tiene la región. */
    static ValdoriaSite.Site mathers(MinecraftServer server) {
        if (!NaturalWorldgen.regionsActive(server)) return null;
        RegionLayout.ensure(server);
        RegionPlanner.Placement placed = RegionLayout.placement("mathers_group");
        if (placed == null || placed.y().get("mathers") == null) return null;
        return new ValdoriaSite.Site(placed.x() + STRUCTURE_X + PLAZA_X, placed.y().get("mathers") + PLAZA_Y, placed.z() + PLAZA_Z);
    }

    static boolean isMathers(NpcProfile profile) { return profile.id().startsWith("mathers_"); }

    static ValdoriaSite.Site of(MinecraftServer server, NpcProfile profile) {
        return isMathers(profile) ? mathers(server) : ValdoriaSite.get(server);
    }
}
