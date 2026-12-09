"""Renders every Mabeast sound (original synthesis, see mabeast_synth.py) to OGG Vorbis, rewrites the mabeast.* entries of
sounds.json and writes tools/audio/mabeast_inventory.json. Run from the project root:  python3 tools/audio/gen_mabeast_audio.py"""
import json, os, subprocess, sys, wave
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mabeast_synth as S

A = "src/main/resources/assets/mzcheckpoint"
OUT = A + "/sounds/mabeast"

# event -> (attenuation_distance, [(file, generator, description)])
EVENTS = {
 "wolgarm.ambient": (20, [("wolgarm_ambient_1", lambda: S.wolgarm_breath(101, 0), "Exhalacion profunda con un gruñido grave debajo"),
                          ("wolgarm_ambient_2", lambda: S.wolgarm_breath(102, 1), "Dos resoplidos cortos y un retumbo de pecho"),
                          ("wolgarm_ambient_3", lambda: S.wolgarm_breath(103, 2), "Quejido gutural corto con aire")]),
 "wolgarm.growl":   (24, [("wolgarm_growl_1", lambda: S.wolgarm_growl(111, 1.5, (78, 66)), "Gruñido de amenaza sostenido, aspero, con capa oscura grave"),
                          ("wolgarm_growl_2", lambda: S.wolgarm_growl(112, 1.9, (70, 60), 0.65), "Gruñido largo y mas rugoso"),
                          ("wolgarm_growl_3", lambda: S.wolgarm_growl(113, 1.2, (92, 74), 0.45), "Gruñido corto y tenso")]),
 "wolgarm.howl":    (48, [("wolgarm_howl_1", lambda: S.wolgarm_howl(121, 2.4, 210, 1.55), "Aullido de manada: sube, sostiene con vibrato y se quiebra"),
                          ("wolgarm_howl_2", lambda: S.wolgarm_howl(122, 2.9, 185, 1.7), "Aullido largo y mas grave"),
                          ("wolgarm_howl_3", lambda: S.wolgarm_howl(123, 1.9, 240, 1.45), "Aullido corto, de llamada")]),
 "wolgarm.attack":  (20, [("wolgarm_attack_1", lambda: S.wolgarm_attack(131), "Mordisco: chasquido de mandibula y ladrido gutural"),
                          ("wolgarm_attack_2", lambda: S.wolgarm_attack(132), "Mordisco, variante"),
                          ("wolgarm_attack_3", lambda: S.wolgarm_attack(133), "Mordisco, variante")]),
 "wolgarm.hurt":    (20, [("wolgarm_hurt_1", lambda: S.wolgarm_hurt(141), "Aullido de dolor agudo y roto"),
                          ("wolgarm_hurt_2", lambda: S.wolgarm_hurt(142), "Aullido de dolor, variante"),
                          ("wolgarm_hurt_3", lambda: S.wolgarm_hurt(143), "Aullido de dolor, variante")]),
 "wolgarm.death":   (24, [("wolgarm_death_1", lambda: S.wolgarm_death(151), "Lamento que cae en tono, la voz se rompe y queda un ultimo aliento"),
                          ("wolgarm_death_2", lambda: S.wolgarm_death(152, 1.4), "Lamento mas corto")]),
 "rat.ambient":     (12, [("rat_ambient_1", lambda: S.rat_squeak(201, 0.14, 3300), "Chillido corto con vibrato rapido"),
                          ("rat_ambient_2", lambda: S.rat_croak(202), "Graznido seco y nasal"),
                          ("rat_ambient_3", lambda: S.rat_trill(203), "Trino ascendente de curiosidad"),
                          ("rat_ambient_4", lambda: S.rat_squeak(204, 0.11, 3900), "Chillido muy agudo y breve")]),
 "rat.alert":       (16, [("rat_alert_1", lambda: S.rat_alert(211), "Tres chillidos secos ascendentes"),
                          ("rat_alert_2", lambda: S.rat_alert(212, 0.46), "Tres chillidos, variante")]),
 "rat.flap":        (10, [("rat_flap_1", lambda: S.rat_flap(221, 2, 0.11), "Dos aleteos de membrana de cuero"),
                          ("rat_flap_2", lambda: S.rat_flap(222, 3, 0.1), "Tres aleteos rapidos")]),
 "rat.takeoff":     (14, [("rat_takeoff_1", lambda: S.rat_takeoff(231), "Despegue: aleteos que se aceleran y un chillido")]),
 "rat.hurt":        (14, [("rat_hurt_1", lambda: S.rat_hurt(241), "Chillido agudo de dolor"),
                          ("rat_hurt_2", lambda: S.rat_hurt(242), "Chillido de dolor, variante")]),
 "rat.death":       (14, [("rat_death_1", lambda: S.rat_death(251), "Chillido que cae en tono con temblor y aleteo final")]),
 "wagpig.ambient":  (20, [("wagpig_ambient_1", lambda: S.pig_breath(301), "Respiracion profunda y pesada con rastro de flema"),
                          ("wagpig_ambient_2", lambda: S.pig_snort(302), "Resoplido nasal"),
                          ("wagpig_ambient_3", lambda: S.pig_grunt(303), "Gruñido grave corto")]),
 "wagpig.warn":     (28, [("wagpig_warn_1", lambda: S.pig_warn(311), "Advertencia: resoplido y gruñido largo y rugoso"),
                          ("wagpig_warn_2", lambda: S.pig_warn(312, 1.2), "Advertencia, mas corta")]),
 "wagpig.charge":   (28, [("wagpig_charge_1", lambda: S.pig_charge(321), "Embestida: rugido que sube y cascos golpeando"),
                          ("wagpig_charge_2", lambda: S.pig_charge(322), "Embestida, variante")]),
 "wagpig.impact":   (24, [("wagpig_impact_1", lambda: S.pig_impact(331), "Impacto: golpe sordo, crujido y gruñido"),
                          ("wagpig_impact_2", lambda: S.pig_impact(332), "Impacto, variante")]),
 "wagpig.hurt":     (20, [("wagpig_hurt_1", lambda: S.pig_hurt(341), "Gruñido de dolor aspero"),
                          ("wagpig_hurt_2", lambda: S.pig_hurt(342), "Gruñido de dolor, variante")]),
 "wagpig.death":    (24, [("wagpig_death_1", lambda: S.pig_death(351), "Gemido grave que se apaga, jadeo con flema y golpe final")]),
}


def main():
    os.makedirs(OUT, exist_ok=True)
    for f in os.listdir(OUT):
        if f.endswith(".ogg"): os.remove(os.path.join(OUT, f))        # the old files are replaced, not kept
    sj = json.load(open(A + "/sounds.json"))
    for k in [k for k in sj if k.startswith("mabeast.")]: del sj[k]
    inv = []
    for ev, (att, items) in EVENTS.items():
        entries = []
        for name, gen, desc in items:
            x = gen()
            assert np.isfinite(x).all(), name
            wav = f"/tmp/_mb_{name}.wav"
            with wave.open(wav, "wb") as w:
                w.setnchannels(1); w.setsampwidth(2); w.setframerate(S.SR); w.writeframes((x * 32767).astype("<i2").tobytes())
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-c:a", "libvorbis", "-q:a", "6", "-ar", "44100", "-ac", "1", f"{OUT}/{name}.ogg"], check=True)
            os.remove(wav)
            entries.append({"name": f"mzcheckpoint:mabeast/{name}", "stream": False, "attenuation_distance": att})
            inv.append({"event": "mabeast." + ev, "file": f"sounds/mabeast/{name}.ogg", "seconds": float(round(len(x) / S.SR, 2)),
                        "peak_db": float(round(20 * np.log10(np.abs(x).max()), 1)), "rms_db": float(round(20 * np.log10(np.sqrt(np.mean(x ** 2))), 1)), "description": desc})
        sj["mabeast." + ev] = {"sounds": entries}
    json.dump(sj, open(A + "/sounds.json", "w"), indent=2, ensure_ascii=False)
    json.dump(inv, open("tools/audio/mabeast_inventory.json", "w"), indent=1, ensure_ascii=False)
    print(len(inv), "files")


main()
