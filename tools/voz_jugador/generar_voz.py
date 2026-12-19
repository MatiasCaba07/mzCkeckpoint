#!/usr/bin/env python3
"""Genera la voz del jugador con Fish Audio y la deja como .ogg en assets/mzcheckpoint/sounds/player/.

Requisitos (nada de esto se guarda en el repo):
  - variable de entorno FISH_API_KEY con la clave
  - (opcional) FISH_VOICE_ID para cambiar la voz; por defecto VOZ_JUGADOR
  - ffmpeg instalado y acceso de red a api.fish.audio
Uso: FISH_API_KEY=... FISH_VOICE_ID=... python3 tools/voz_jugador/generar_voz.py [id ...]
SIN PROBAR: la API se escribio de la documentacion publica sin poder llamarla desde el entorno de Claude; si responde otro formato, ajustar `pedir()`.
"""
import json, os, subprocess, sys, urllib.request, tempfile, pathlib

RAIZ = pathlib.Path(__file__).resolve().parents[2]
SALIDA = RAIZ / "src/main/resources/assets/mzcheckpoint/sounds/player"
# Voces elegidas por el usuario (reference_id de Fish Audio; no son secretos)
VOZ_JUGADOR = "baac182fe6074139b40bbdcb0266d32f"
VOZ_ECHIDNA_NUEVOS = "d5676b0ce63348acb810b668ef388a78"  # solo para dialogos nuevos de Echidna
LINEAS = json.loads((pathlib.Path(__file__).parent / "lineas.json").read_text(encoding="utf-8"))

def pedir(texto, clave, voz):
    cuerpo = json.dumps({"text": texto, "reference_id": voz, "format": "wav", "latency": "normal"}).encode("utf-8")
    req = urllib.request.Request("https://api.fish.audio/v1/tts", data=cuerpo, method="POST",
                                 headers={"Authorization": f"Bearer {clave}", "Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=120) as r:
        return r.read()

def main():
    clave, voz = os.environ.get("FISH_API_KEY"), os.environ.get("FISH_VOICE_ID", VOZ_JUGADOR)
    if not clave:
        sys.exit("falta FISH_API_KEY")
    ids = [i for i in sys.argv[1:] if i in LINEAS] or [i for i in LINEAS if not i.startswith("_")]
    SALIDA.mkdir(parents=True, exist_ok=True)
    for i in ids:
        wav = pedir(LINEAS[i], clave, voz)
        with tempfile.TemporaryDirectory() as d:
            w = pathlib.Path(d) / f"{i}.wav"; w.write_bytes(wav)
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(w), "-ac", "1", "-ar", "32000", "-c:a", "libvorbis", "-q:a", "4", str(SALIDA / f"{i}.ogg")], check=True)
        print("ok", i)

if __name__ == "__main__":
    main()
