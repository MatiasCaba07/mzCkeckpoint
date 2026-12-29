package com.mzcheckpoint.body;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.CRC32;

/**
 * Registro de suspensión persistido de un jugador (§6.10). {@code checkpoint} es el texto del punto de control (lo arma la
 * parte de Minecraft; aquí es opaco). El registro no se sobrescribe: solo cambia de fase y solo se borra con verificación.
 */
public final class SuspensionRecord {
    public static final int SCHEMA = 1;
    public static final String MAGIC = "mzcheckpoint-suspension";

    public enum Phase { SUSPENDIDO, RESTAURANDO }

    public final Phase phase;
    public final RestoreOutcome.Scope scope;
    public final String body;        // BodyState.encode() del checkpoint
    public final String bag;         // Bag.encode() del checkpoint
    public final String checkpoint;  // datos del punto de control (opaco)

    public SuspensionRecord(Phase phase, RestoreOutcome.Scope scope, String body, String bag, String checkpoint) {
        this.phase = phase; this.scope = scope; this.body = body == null ? "" : body;
        this.bag = bag == null ? "" : bag; this.checkpoint = checkpoint == null ? "" : checkpoint;
    }

    public SuspensionRecord withPhase(Phase p) { return new SuspensionRecord(p, scope, body, bag, checkpoint); }

    public String toText() {
        StringBuilder b = new StringBuilder();
        b.append(MAGIC).append('\n');
        b.append("schema=").append(SCHEMA).append('\n');
        b.append("phase=").append(phase.name()).append('\n');
        b.append("scope=").append(scope.name()).append('\n');
        b.append("body=").append(enc(body)).append('\n');
        b.append("bag=").append(enc(bag)).append('\n');
        b.append("checkpoint=").append(enc(checkpoint)).append('\n');
        CRC32 c = new CRC32(); c.update(b.toString().getBytes(StandardCharsets.UTF_8));
        b.append("crc=").append(Long.toHexString(c.getValue())).append('\n');
        return b.toString();
    }

    /** null si el texto está corrupto, cortado, es de otro esquema o no coincide el control. El archivo NO se toca. */
    public static SuspensionRecord fromText(String text) {
        try {
            if (text == null) return null;
            int i = text.lastIndexOf("crc=");
            if (i < 0 || !text.endsWith("\n")) return null;
            String head = text.substring(0, i);
            CRC32 c = new CRC32(); c.update(head.getBytes(StandardCharsets.UTF_8));
            if (!text.substring(i + 4).trim().equals(Long.toHexString(c.getValue()))) return null;
            String[] l = head.split("\n", -1);
            if (l.length != 8 || !l[0].equals(MAGIC) || !l[1].equals("schema=" + SCHEMA)) return null;
            Phase ph = Phase.valueOf(val(l[2], "phase="));
            RestoreOutcome.Scope sc = RestoreOutcome.Scope.valueOf(val(l[3], "scope="));
            return new SuspensionRecord(ph, sc, dec(val(l[4], "body=")), dec(val(l[5], "bag=")), dec(val(l[6], "checkpoint=")));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String val(String line, String p) { if (!line.startsWith(p)) throw new IllegalArgumentException(line); return line.substring(p.length()); }
    private static String enc(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    private static String dec(String s) { return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8); }
}
