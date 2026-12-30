"""Animaciones de Satella para el .bbmodel (rotaciones en grados por hueso, muestreadas como keyframes catmull-rom).
Las mismas formulas estan replicadas a mano en SatellaModel.setupAnim (Java). Huesos: ver SATELLA_RIG.md. Lado 'der' = derecha del personaje."""
import math
S = math.sin; TAU = 2 * math.pi
MECHONES = [f"mechon_{n}_{sd}" for sd in ("der", "izq") for n in "1234567"]
def _mech(ph, base=2.5):
    d = {}
    for sd, sg in (("der", 1), ("izq", -1)):
        for k, n in enumerate("1234567"): d[f"mechon_{n}_{sd}"] = {"rotation": (base * S(ph - 0.5 * k), 0, sg * 0.6 * base * S(ph - 0.5 * k + 1))}
    return d
def idle(t, T=4.0):                                        # reposo + respiracion
    ph = TAU * t / T; d = _mech(ph, 2.2)
    d.update({"raiz": {"position": (0, 0.35 * S(ph), 0)}, "torso": {"rotation": (0.9 * S(ph), 0, 0)}, "cabeza": {"rotation": (1.2 * S(ph - 0.6), 2.0 * S(ph), 0)},
              "capa": {"rotation": (1.5 * S(ph + 1.0), 0, 0)}, "ala_der": {"rotation": (0, 0, 1.6 * S(ph))}, "ala_izq": {"rotation": (0, 0, -1.6 * S(ph))},
              "brazo_der": {"rotation": (0, 0, 1.5 * S(ph))}, "brazo_izq": {"rotation": (0, 0, -1.5 * S(ph))}, "falda": {"rotation": (0.6 * S(ph + 0.5), 0, 0)}})
    return d
def walk(t, T=1.0, a=30.0, l=28.0, lean=0.0):             # caminar / correr
    ph = TAU * t / T; d = _mech(ph, 5.0 + a / 8)
    d.update({"raiz": {"position": (0, 0.25 * abs(S(ph)), 0)}, "torso": {"rotation": (lean, 3.0 * S(ph), 0)}, "cabeza": {"rotation": (-lean * .6, -3.0 * S(ph), 0)},
              "brazo_der": {"rotation": (a * S(ph), 0, 0)}, "brazo_izq": {"rotation": (-a * S(ph), 0, 0)},
              "antebrazo_der": {"rotation": (-(a * .4) * (1 + S(ph)) / 2, 0, 0)}, "antebrazo_izq": {"rotation": (-(a * .4) * (1 - S(ph)) / 2, 0, 0)},
              "pierna_der": {"rotation": (-l * S(ph), 0, 0)}, "pierna_izq": {"rotation": (l * S(ph), 0, 0)},
              "pie_der": {"rotation": (max(0.0, l * .3 * S(ph + math.pi)), 0, 0)}, "pie_izq": {"rotation": (max(0.0, l * .3 * S(ph)), 0, 0)},
              "capa": {"rotation": (lean * .8 + 5 + 3 * S(ph + 1), 0, 0)}, "ala_der": {"rotation": (0, 0, 4 + 3 * S(ph))}, "ala_izq": {"rotation": (0, 0, -4 - 3 * S(ph))},
              "falda": {"rotation": (-2.0 - lean * .4 + 1.5 * S(2 * ph), 0, 0)}})
    return d
def run(t): return walk(t, 0.6, 52.0, 44.0, 9.0)
def talk(t, T=1.6):                                        # hablar: cabeza que acompana la voz + gesto de manos
    ph = TAU * t / T; d = _mech(ph, 2.0)
    d.update({"torso": {"rotation": (1.0 * S(ph), 0, 0)}, "cabeza": {"rotation": (3.0 * S(2 * ph), 4.0 * S(ph), 2.0 * S(ph + 1))},
              "brazo_der": {"rotation": (-25 - 10 * S(2 * ph), 0, 12)}, "antebrazo_der": {"rotation": (-55 - 15 * S(2 * ph + 1), 0, 0)}, "mano_der": {"rotation": (8 * S(2 * ph), 0, 0)},
              "brazo_izq": {"rotation": (-10 - 4 * S(2 * ph + 2), 0, -6)}, "antebrazo_izq": {"rotation": (-30, 0, 0)}})
    return d
def look(t, T=6.0):                                        # mirar a distintos lados e inclinar la cabeza
    ph = TAU * t / T; d = _mech(ph, 1.5)
    d.update({"cabeza": {"rotation": (3.0 * S(2 * ph), 35.0 * S(ph), 6.0 * S(2 * ph + 1))}, "cuello": {"rotation": (0, 10.0 * S(ph), 0)}, "torso": {"rotation": (0, 4.0 * S(ph), 0)}})
    return d
def smooth(x): x = max(0.0, min(1.0, x)); return x * x * (3 - 2 * x)
def appear(t, T=3.0):                                      # aparicion: sube desde el suelo, abre el velo y levanta la cabeza (una vez)
    k = smooth(t / T); inv = 1 - k; d = _mech(TAU * t / T, 3.0 * inv)
    d.update({"raiz": {"position": (0, -8.0 * inv, 0)}, "cabeza": {"rotation": (22.0 * inv, 0, 0)}, "capa": {"rotation": (14.0 * inv, 0, 0)},
              "ala_der": {"rotation": (0, 0, 26.0 * inv)}, "ala_izq": {"rotation": (0, 0, -26.0 * inv)}, "brazo_der": {"rotation": (0, 0, 6.0 * inv)}, "brazo_izq": {"rotation": (0, 0, -6.0 * inv)}})
    return d
def authority(t, T=3.0):                                   # Autoridad: brazos abiertos, velo extendido, cabeza erguida (una vez)
    k = smooth(t / T); d = _mech(TAU * t / T, 4.0 * k)
    d.update({"raiz": {"position": (0, 1.2 * k, 0)}, "cabeza": {"rotation": (-8.0 * k, 0, 0)}, "torso": {"rotation": (-3.0 * k, 0, 0)},
              "brazo_der": {"rotation": (-20.0 * k, 0, -62.0 * k)}, "brazo_izq": {"rotation": (-20.0 * k, 0, 62.0 * k)}, "antebrazo_der": {"rotation": (-25.0 * k, 0, 0)}, "antebrazo_izq": {"rotation": (-25.0 * k, 0, 0)},
              "capa": {"rotation": (-8.0 * k, 0, 0)}, "ala_der": {"rotation": (0, 0, -30.0 * k)}, "ala_izq": {"rotation": (0, 0, 30.0 * k)}})
    return d
ANIMS = [("reposo", idle, 4.0, "loop", 16), ("caminar", walk, 1.0, "loop", 12), ("correr", run, 0.6, "loop", 12), ("hablar", talk, 1.6, "loop", 16),
         ("mirar", look, 6.0, "loop", 24), ("aparicion", appear, 3.0, "once", 12), ("autoridad", authority, 3.0, "once", 12)]
