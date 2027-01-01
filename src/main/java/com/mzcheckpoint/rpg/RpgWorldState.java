package com.mzcheckpoint.rpg;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/** Contenido de {@code <mundo>/mzcheckpoint/rpg.properties}. Sin clases de Minecraft. */
public final class RpgWorldState {
    public boolean enabled;
    public final Map<UUID, RpgProfile> profiles = new HashMap<>();

    public RpgProfile profile(UUID id) { return profiles.computeIfAbsent(id, k -> new RpgProfile()); }

    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("enabled", Boolean.toString(enabled));
        profiles.forEach((id, profile) -> profile.write(p, "player." + id + "."));
        return p;
    }

    public static RpgWorldState read(Properties p) {
        if (!"1".equals(p.getProperty("version"))) throw new IllegalArgumentException("versión desconocida");
        RpgWorldState s = new RpgWorldState();
        s.enabled = Boolean.parseBoolean(p.getProperty("enabled"));
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith("player.") || !key.endsWith(".xp")) continue;
            String id = key.substring("player.".length(), key.length() - ".xp".length());
            s.profiles.put(UUID.fromString(id), RpgProfile.read(p, "player." + id + "."));
        }
        return s;
    }
}
