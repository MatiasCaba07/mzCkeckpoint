"""Static checks for the Mabeast audio (no Minecraft needed). Run from the project root. Exit code 1 on any failure."""
import json, os, re, subprocess, sys
import numpy as np
A = "src/main/resources/assets/mzcheckpoint"; J = "src/main/java"
fails = []
def check(ok, what):
    print(("  OK   " if ok else "  FAIL ") + what)
    if not ok: fails.append(what)

sj = json.load(open(A + "/sounds.json"))
mb = {k: v for k, v in sj.items() if k.startswith("mabeast.")}
raw = open(A + "/sounds.json").read()
check(len(re.findall(r'^  "mabeast\.', raw, re.M)) == len(mb), "sin claves duplicadas en sounds.json (mabeast.*)")
files = [s["name"] for v in mb.values() for s in v["sounds"]]
check(len(files) == len(set(files)), f"sin archivos repetidos entre eventos ({len(files)} referencias)")
dur, rms, peak = {}, {}, {}
bad = []
for n in files:
    p = f"{A}/sounds/{n.split(':')[1]}.ogg"
    if not os.path.isfile(p): bad.append(("falta", n)); continue
    r = subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-f", "s16le", "-ac", "1", "-ar", "44100", "-"], capture_output=True)
    x = np.frombuffer(r.stdout, dtype="<i2").astype(np.float32) / 32768
    if r.returncode or len(x) < 1000 or not np.isfinite(x).all(): bad.append(("ilegible", n)); continue
    info = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=codec_name,channels,sample_rate", "-of", "csv=p=0", p], capture_output=True, text=True).stdout.strip()
    if info != "vorbis,44100,1": bad.append(("formato " + info, n))
    dur[n] = len(x) / 44100; peak[n] = 20 * np.log10(np.abs(x).max() + 1e-9); rms[n] = 20 * np.log10(np.sqrt(np.mean(x ** 2)) + 1e-9)
    if peak[n] > -1.0: bad.append(("satura", n))
check(not bad, f"{len(files)} OGG existen, decodifican, vorbis mono 44,1 kHz, sin saturar" + (f" -> {bad}" if bad else ""))
on_disk = {"mabeast/" + f[:-4] for f in os.listdir(A + "/sounds/mabeast") if f.endswith(".ogg")}
check(on_disk == {n.split(":")[1] for n in files}, "no hay OGG huerfanos ni referencias sin archivo")
check(all(s["name"].startswith("mzcheckpoint:mabeast/") for v in mb.values() for s in v["sounds"]), "todas las referencias son mzcheckpoint:mabeast/* (ninguna vanilla)")

src = open(J + "/com/mzcheckpoint/mabeast/MabeastSounds.java").read()
regs = re.findall(r'reg\("(mabeast\.[a-z_.]+)"\)', src)
check(len(regs) == len(set(regs)), f"sin IDs Java duplicados ({len(regs)})")
check(set(regs) == set(mb), f"IDs Java == claves de sounds.json ({len(mb)} eventos)")
fields = re.findall(r'\b([A-Z_]+) = reg\(', src)
others = "".join(open(os.path.join(J, "com/mzcheckpoint/mabeast", f)).read() for f in os.listdir(J + "/com/mzcheckpoint/mabeast") if f != "MabeastSounds.java")
unused = [f for f in fields if "MabeastSounds." + f not in others]
check(not unused, "cada evento registrado se usa en algun punto del codigo" + (f" -> sin uso: {unused}" if unused else ""))
check("SoundEvents." not in others and "SoundEvents." not in src, "el codigo de las Mabeasts no usa SoundEvents vanilla")
long_ = [n for n, d in dur.items() if d > 5.0]
check(not long_, "ningun sonido pasa de 5 s" + (f" -> {long_}" if long_ else ""))

# identity: spectral centroid and level of each species' voice events (ambient/hurt/death)
def centroid(n):
    p = f"{A}/sounds/{n}.ogg"
    x = np.frombuffer(subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-f", "s16le", "-ac", "1", "-ar", "44100", "-"], capture_output=True).stdout, dtype="<i2").astype(np.float32)
    s = np.abs(np.fft.rfft(x * np.hanning(len(x)))); f = np.fft.rfftfreq(len(x), 1 / 44100)
    return float((s * f).sum() / (s.sum() + 1e-9))
sp = {}
for sname in ("wolgarm", "rat", "wagpig"):
    vs = [n.split(":")[1] for n in files if f"mabeast/{sname}_" in n and any(k in n for k in ("hurt", "death", "ambient", "alert", "growl", "warn"))]
    sp[sname] = float(np.median([centroid(v) for v in vs]))
print("  centroide espectral mediano (Hz):", {k: round(v) for k, v in sp.items()})
check(sp["rat"] > 2 * sp["wolgarm"] and sp["wolgarm"] > sp["wagpig"] * 0.9, "las tres especies se separan en el espectro (rata aguda, Wagpig grave)")
print("  RMS por especie (dB):", {s: round(float(np.mean([v for n, v in rms.items() if f"mabeast/{s}_" in n])), 1) for s in sp})
print(f"\n{'FALLOS: ' + str(len(fails)) if fails else 'TODO OK'}")
sys.exit(1 if fails else 0)
