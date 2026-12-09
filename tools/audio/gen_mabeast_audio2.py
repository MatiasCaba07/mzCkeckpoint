"""Second batch: adds new events/files WITHOUT touching the first 41 (they are not regenerated).
Run from the project root after gen_mabeast_audio.py:  python3 tools/audio/gen_mabeast_audio2.py   (also writes the three DEMO files)."""
import json, os, subprocess, sys, wave
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mabeast_synth as S, mabeast_synth2 as S2

A = "src/main/resources/assets/mzcheckpoint"; OUT = A + "/sounds/mabeast"
R = lambda s: np.random.default_rng(s)
EVENTS = {
 "wolgarm.step_walk": (16, [(f"wolgarm_step_walk_{i}", (lambda i=i: S2.wolgarm_step(400 + i, False)), "Pisada suave de una pata acolchada con un roce de garra") for i in (1, 2, 3)]),
 "wolgarm.step_run":  (20, [(f"wolgarm_step_run_{i}", (lambda i=i: S2.wolgarm_step(410 + i, True)), "Pisada de carrera: golpe seco y arañazo de garras") for i in (1, 2, 3)]),
 "wolgarm.brush":     (12, [(f"wolgarm_brush_{i}", (lambda i=i: S2.wolgarm_brush(420 + i)), "Roce del pelaje con vegetacion") for i in (1, 2)]),
 "wolgarm.howl_answer": (40, [("wolgarm_howl_answer_1", lambda: S.wolgarm_howl(431, 1.6, 275, 1.35), "Respuesta de la manada: aullido mas corto y agudo"),
                              ("wolgarm_howl_answer_2", lambda: S.wolgarm_howl(432, 1.4, 295, 1.3), "Respuesta de la manada, variante")]),
 "wolgarm.howl_far":  (64, [("wolgarm_howl_far_1", lambda: S2.far(S.wolgarm_howl(121, 2.4, 210, 1.55), R(1)), "Aullido lejano: apagado, con eco largo y fino"),
                            ("wolgarm_howl_far_2", lambda: S2.far(S.wolgarm_howl(122, 2.9, 185, 1.7), R(2)), "Aullido lejano grave")]),
 "wolgarm.alert":     (22, [("wolgarm_alert_1", lambda: S2.wolgarm_alert(441), "Gruñido-ladrido de advertencia al detectar una amenaza"),
                           ("wolgarm_alert_2", lambda: S2.wolgarm_alert(442), "Advertencia, variante")]),
 "rat.flap_fast":     (10, [("rat_flap_fast_1", lambda: S2.rat_flap_fast(451), "Cinco aleteos muy rapidos (huida)"),
                           ("rat_flap_fast_2", lambda: S2.rat_flap_fast(452), "Aleteos rapidos, variante")]),
 "rat.call":          (14, [(f"rat_call_{i}", (lambda i=i: S2.rat_call(460 + i, "call")), "Llamada a otras ratas: dos notas que suben") for i in (1, 2, 3)]),
 "rat.reply":         (14, [(f"rat_reply_{i}", (lambda i=i: S2.rat_call(470 + i, "reply")), "Respuesta: dos notas que bajan, mas graves") for i in (1, 2)]),
 "wagpig.step":       (20, [(f"wagpig_step_{i}", (lambda i=i: S2.pig_step(480 + i, False)), "Pisada pesada sobre el terreno") for i in (1, 2, 3)]),
 "wagpig.step_run":   (28, [(f"wagpig_step_run_{i}", (lambda i=i: S2.pig_step(490 + i, True)), "Pisada de embestida: golpe sordo y crujido de piedra") for i in (1, 2, 3)]),
 "wagpig.alert":      (24, [("wagpig_alert_1", lambda: S2.pig_alert(501), "Resoplido y gruñido previo a la embestida"),
                           ("wagpig_alert_2", lambda: S2.pig_alert(502), "Resoplido de amenaza, variante")]),
}
DEMO = {  # demo name -> ordered (label, event or file)
 "DEMO_WOLGARM": ["wolgarm_ambient_1", "wolgarm_ambient_2", "wolgarm_ambient_3", "wolgarm_alert_1", "wolgarm_alert_2", "wolgarm_growl_1", "wolgarm_growl_2", "wolgarm_growl_3",
                  "wolgarm_howl_1", "wolgarm_howl_2", "wolgarm_howl_3", "wolgarm_howl_answer_1", "wolgarm_howl_answer_2", "wolgarm_howl_far_1", "wolgarm_howl_far_2",
                  "wolgarm_attack_1", "wolgarm_attack_2", "wolgarm_attack_3", "wolgarm_hurt_1", "wolgarm_hurt_2", "wolgarm_hurt_3", "wolgarm_death_1", "wolgarm_death_2",
                  "wolgarm_step_walk_1", "wolgarm_step_walk_2", "wolgarm_step_walk_3", "wolgarm_step_run_1", "wolgarm_step_run_2", "wolgarm_step_run_3", "wolgarm_brush_1", "wolgarm_brush_2"],
 "DEMO_BLACK_WINGED_RAT": ["rat_ambient_1", "rat_ambient_2", "rat_ambient_3", "rat_ambient_4", "rat_call_1", "rat_call_2", "rat_call_3", "rat_reply_1", "rat_reply_2", "rat_alert_1", "rat_alert_2",
                  "rat_flap_1", "rat_flap_2", "rat_flap_fast_1", "rat_flap_fast_2", "rat_takeoff_1", "rat_hurt_1", "rat_hurt_2", "rat_death_1"],
 "DEMO_WAGPIG": ["wagpig_ambient_1", "wagpig_ambient_2", "wagpig_ambient_3", "wagpig_alert_1", "wagpig_alert_2", "wagpig_warn_1", "wagpig_warn_2", "wagpig_charge_1", "wagpig_charge_2",
                  "wagpig_impact_1", "wagpig_impact_2", "wagpig_hurt_1", "wagpig_hurt_2", "wagpig_death_1", "wagpig_step_1", "wagpig_step_2", "wagpig_step_3",
                  "wagpig_step_run_1", "wagpig_step_run_2", "wagpig_step_run_3"],
}


def read_ogg(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-f", "s16le", "-ac", "1", "-ar", "44100", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype="<i2").astype(np.float32) / 32768


def write_wav(path, x):
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(S.SR); w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())


def main():
    sj = json.load(open(A + "/sounds.json"))
    inv = json.load(open("tools/audio/mabeast_inventory.json"))
    inv = [r for r in inv if not r.get("batch2")]
    for ev, (att, items) in EVENTS.items():
        entries = []
        for name, gen, desc in items:
            x = gen(); assert np.isfinite(x).all(), name
            write_wav("/tmp/_mb2.wav", x)
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", "/tmp/_mb2.wav", "-c:a", "libvorbis", "-q:a", "6", "-ar", "44100", "-ac", "1", f"{OUT}/{name}.ogg"], check=True)
            entries.append({"name": f"mzcheckpoint:mabeast/{name}", "stream": False, "attenuation_distance": att})
            inv.append({"event": "mabeast." + ev, "file": f"sounds/mabeast/{name}.ogg", "seconds": float(round(len(x) / S.SR, 2)),
                        "peak_db": float(round(20 * np.log10(np.abs(x).max()), 1)), "rms_db": float(round(20 * np.log10(np.sqrt(np.mean(x ** 2))), 1)),
                        "description": desc, "batch2": True})
        sj["mabeast." + ev] = {"sounds": entries}
    json.dump(sj, open(A + "/sounds.json", "w"), indent=2, ensure_ascii=False)
    json.dump(inv, open("tools/audio/mabeast_inventory.json", "w"), indent=1, ensure_ascii=False)
    # demos: every sound of the species in order, 0.7 s of silence between, whole file normalised to -3 dBFS peak (relative balance kept)
    os.makedirs("demos", exist_ok=True)
    for dn, names in DEMO.items():
        parts, idx, t = [], [], 0.0
        gap = np.zeros(int(0.7 * S.SR), dtype=np.float32)
        parts.append(np.zeros(int(0.4 * S.SR), dtype=np.float32)); t = 0.4
        for n in names:
            x = read_ogg(f"{OUT}/{n}.ogg"); idx.append((round(t, 2), n)); parts += [x, gap]; t += len(x) / S.SR + 0.7
        y = np.concatenate(parts); y = y * (10 ** (-3 / 20) / np.abs(y).max())
        write_wav(f"demos/{dn}.wav", y)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", f"demos/{dn}.wav", "-c:a", "libmp3lame", "-q:a", "2", f"demos/{dn}.mp3"], check=True)
        open(f"demos/{dn}_indice.txt", "w").write("\n".join(f"{s:7.2f} s  {n}" for s, n in idx) + "\n")
    print(sum(len(v[1]) for v in EVENTS.values()), "new files")


main()
