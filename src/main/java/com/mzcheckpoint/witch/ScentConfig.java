package com.mzcheckpoint.witch;

import java.io.StringReader;
import java.util.Properties;

/**
 * World configuration of the Witch's scent (pure). File: {@code <world>/mzcheckpoint/witch.properties}, created with the
 * defaults on the first start. Only ADAPTATION values live here (none of them is a rule of the canon).
 * Never throws; a bad or missing value falls back to its default; values are clamped.
 */
public final class ScentConfig {
    public final int freshHalfLifeMinutes;
    /** Random ambient manifestations (whispers, dark pulses, shadow figure, messages). NOT canon: OFF by default. */
    public final boolean ambientManifestations;

    public ScentConfig(int freshHalfLifeMinutes) { this(freshHalfLifeMinutes, false); }
    public ScentConfig(int freshHalfLifeMinutes, boolean ambientManifestations) {
        this.freshHalfLifeMinutes = ScentModel.clampHalfLife(freshHalfLifeMinutes);
        this.ambientManifestations = ambientManifestations;
    }

    public static ScentConfig defaults() { return new ScentConfig(ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN); }

    public static ScentConfig parse(String text) {
        Properties p = new Properties();
        try { if (text != null) p.load(new StringReader(text)); } catch (Exception ignored) { }
        int hl = ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN;
        try { hl = Integer.parseInt(p.getProperty("freshHalfLifeMinutes", "").trim()); } catch (NumberFormatException ignored) { }
        return new ScentConfig(hl, "true".equalsIgnoreCase(p.getProperty("ambientManifestations", "false").trim()));
    }

    public String toText() {
        return "# Olor de la Bruja (ZeroCheckpoint). Valores de ADAPTACION, no reglas del canon: ver OLOR_DE_LA_BRUJA.md\n"
            + "# freshHalfLifeMinutes (1-1440): minutos de juego en que el olor fresco de los ultimos regresos baja a la mitad.\n"
            + "# El canon no dice que el olor se disipe; el sedimento de cada regreso no se ve afectado por este valor.\n"
            + "freshHalfLifeMinutes=" + freshHalfLifeMinutes + "\n"
            + "# ambientManifestations (true/false): susurros, pulsos oscuros, figura de sombra y mensajes al azar. NO son canon (ver MANIFESTACIONES_M2.md); apagado por defecto.\n"
            + "ambientManifestations=" + ambientManifestations + "\n";
    }
}
