package com.mzcheckpoint.realm;

import java.io.StringReader;
import java.util.Properties;

/** Requirements of the Sanctuary (pure). Every value is clamped; a bad or missing value falls back to its default. */
public final class RealmConfig {
    public final int signsDeaths, hintsDeaths, hintsPlaces, reactionDeaths, reactionScentLevel, passDivergences, passSecrets;

    public RealmConfig(int signsDeaths, int hintsDeaths, int hintsPlaces, int reactionDeaths, int reactionScentLevel,
                       int passDivergences, int passSecrets) {
        this.signsDeaths = c(signsDeaths, 0, 1000);
        this.hintsDeaths = c(hintsDeaths, 0, 1000);
        this.hintsPlaces = c(hintsPlaces, 0, 1000);
        this.reactionDeaths = c(reactionDeaths, 0, 1000);
        this.reactionScentLevel = c(reactionScentLevel, 0, 4);
        this.passDivergences = c(passDivergences, 0, 1000);
        this.passSecrets = c(passSecrets, 0, 1000);
    }

    public static RealmConfig defaults() { return new RealmConfig(1, 5, 3, 10, 2, 1, 1); }

    private static int c(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    /** Never throws. Unknown keys are ignored. */
    public static RealmConfig parse(String text) {
        RealmConfig d = defaults();
        Properties p = new Properties();
        try { if (text != null) p.load(new StringReader(text)); } catch (Exception ignored) { }
        return new RealmConfig(
            num(p, "signsDeaths", d.signsDeaths), num(p, "hintsDeaths", d.hintsDeaths), num(p, "hintsPlaces", d.hintsPlaces),
            num(p, "reactionDeaths", d.reactionDeaths), num(p, "reactionScentLevel", d.reactionScentLevel),
            num(p, "passDivergences", d.passDivergences), num(p, "passSecrets", d.passSecrets));
    }

    private static int num(Properties p, String k, int def) {
        try { return Integer.parseInt(p.getProperty(k, "").trim()); } catch (NumberFormatException e) { return def; }
    }

    public String toText() {
        return "# Requisitos del Santuario de ZeroCheckpoint\n"
            + "# signsDeaths: muertes para las primeras senales\n" + "signsDeaths=" + signsDeaths + "\n"
            + "# hintsDeaths / hintsPlaces: muertes y lugares conocidos para los indicios del bosque\n"
            + "hintsDeaths=" + hintsDeaths + "\nhintsPlaces=" + hintsPlaces + "\n"
            + "# reactionDeaths / reactionScentLevel (0-4): la barrera reacciona\n"
            + "reactionDeaths=" + reactionDeaths + "\nreactionScentLevel=" + reactionScentLevel + "\n"
            + "# passDivergences / passSecrets: decisiones cambiadas y secretos necesarios para poder cruzar\n"
            + "passDivergences=" + passDivergences + "\npassSecrets=" + passSecrets + "\n";
    }
}
