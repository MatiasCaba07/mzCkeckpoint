#!/usr/bin/env python3
"""Plan de worldgen de las regiones REZERO (solo lectura de los NBT; no modifica ninguno).

Subcomandos:
  analyze   lee los 1302 NBT y calcula, por region: cajas, solapes REALES de bloques entre regiones, suelo por columna,
            cobertura, rugosidad y celdas de 16x16. Salida: tools/worldgen_plan/{analisis.json, ground_cells.json.gz, ground_columns/*.npz}
  plan      planificador determinista por semilla (pruebas con terreno SINTETICO, ver aviso en el informe)
  clip      simula colocacion y recorte por chunk de las 13 regiones (anclas alineadas y no alineadas)
  restart   simula reinicios, eventos repetidos, perdida de cola y concurrencia
  all       analyze + plan + clip + restart

Definicion de "suelo" (documentada, es una heuristica): bloque natural de terreno (tierra, hierba, arena, grava, piedra,
arenisca, terracota lisa, nieve, barro...) de mayor Y de la columna. Coordenadas: piezas -> region (offset del manifiesto)
-> marco "relativo a Mathers" (posicion_relativa_a_mathers). Requiere numpy.
"""
import argparse, gzip, json, os, sys, time, itertools
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import auditar_nbt as A  # noqa: E402  (lector de NBT ya auditado)

OUT = os.path.join(ROOT, "tools", "worldgen_plan")
AIRS = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void"}
GROUND = {"minecraft:" + n for n in (
    "grass_block dirt coarse_dirt podzol rooted_dirt mud muddy_mangrove_roots sand red_sand gravel clay mycelium dirt_path farmland "
    "stone granite diorite andesite deepslate tuff sandstone red_sandstone terracotta snow_block powder_snow packed_ice ice "
    "netherrack soul_sand soul_soil basalt blackstone crimson_nylium warped_nylium end_stone").split()}


def manifest():
    return json.load(open(A.MANIFEST, encoding="utf-8"))["estructuras"]


def piece_path(pid):
    return os.path.join(A.STRUCT, pid.split(":", 1)[1].replace("/", os.sep) + ".nbt")


def load_piece(pid):
    d = A.read(piece_path(pid))
    P, S, _ = d["blocks"]
    names = np.array([e["Name"] for e in d["palette"]])
    air = np.isin(names, list(AIRS))
    gnd = np.isin(names, list(GROUND))
    return d["size"], P, S, air, gnd


def key(x, y, z):  # clave de voxel en el marco relativo a Mathers
    return ((x + 2048) << 34) | ((z + 2048) << 14) | (y + 1024)


def analyze_region(v, want_keys):
    W, H, D = v["dimensiones_xyz"]
    top = np.full((W, D), -1, np.int16)
    na = np.zeros((W, D), bool)
    ymin = np.full((W, D), 32767, np.int16)
    keys, nblocks, piece_boxes, internal_dup = [], 0, [], 0
    for q in v["piezas"]:
        size, P, S, air, gnd = load_piece(q["id"])
        ox, oy, oz = q["offset"]
        assert list(size) == list(q["size"]), q["id"]
        keep = ~air[S]
        P = P[keep]; S = S[keep]
        nblocks += len(P)
        x, y, z = P[:, 0] + ox, P[:, 1] + oy, P[:, 2] + oz
        assert x.min() >= 0 and z.min() >= 0 and x.max() < W and z.max() < D and y.max() < H, ("fuera de la caja", q["id"])
        na[x, z] = True
        np.minimum.at(ymin, (x, z), y.astype(np.int16))
        g = gnd[S]
        np.maximum.at(top, (x[g], z[g]), y[g].astype(np.int16))
        if want_keys:
            p = v["posicion_relativa_a_mathers"]
            keys.append(key(x + p[0], y + p[1], z + p[2]))
    if want_keys:
        k = np.concatenate(keys); u = np.unique(k); internal_dup = len(k) - len(u); keys = u
    return dict(W=W, H=H, D=D, top=top, na=na, ymin=ymin, nblocks=nblocks, keys=keys, internal_dup=internal_dup)


def cells(top, W, D):
    cw, cd = -(-W // 16), -(-D // 16)
    med = np.full((cw, cd), -1, np.int16); cov = np.zeros((cw, cd), np.float32)
    for i in range(cw):
        for j in range(cd):
            blk = top[i * 16:(i + 1) * 16, j * 16:(j + 1) * 16]
            m = blk >= 0
            cov[i, j] = m.mean()
            if m.any(): med[i, j] = int(np.median(blk[m]))
    return med, cov


def cmd_analyze(a):
    t0 = time.time(); os.makedirs(os.path.join(OUT, "ground_columns"), exist_ok=True)
    M = manifest(); res, keysets, cellsout = {}, {}, {}
    claimed = {"mathers": 22, "sanctuary_village_tomb": 7, "sanctuary_snow_forest": 1, "petelgeuse_temple": 12, "royal_capital": 33, "great_tree": 4,
               "augria_tower_ice": 33, "augria_capital": 12, "augria_room_meadow": 11, "augria_room_tunnel": 23, "port_bloodsand": 21,
               "elven_lake_city": 25, "augria_roads": 11}
    for v in M:
        rid = v["id"]; placed = v["posicion_relativa_a_mathers"] is not None and v["dimension_original"] == "overworld"
        r = analyze_region(v, placed)
        top, na = r["top"], r["na"]; cov_cols = top >= 0
        W, D = r["W"], r["D"]
        vals = top[cov_cols]
        mode = int(np.bincount(vals).argmax()) if len(vals) else None
        pcts = [int(np.percentile(vals, p)) for p in (5, 25, 50, 75, 95)] if len(vals) else None
        med, cov = cells(top, W, D)
        cellsout[rid] = dict(w=int(med.shape[0]), d=int(med.shape[1]), median=med.T.flatten().tolist() if False else med.flatten().tolist())
        fp = np.zeros(med.shape, bool)
        for i in range(med.shape[0]):
            for j in range(med.shape[1]): fp[i, j] = na[i * 16:(i + 1) * 16, j * 16:(j + 1) * 16].any()
        np.savez_compressed(os.path.join(OUT, "ground_columns", rid + ".npz"), top=top, fp=fp)
        res[rid] = dict(
            dims=[W, r["H"], D], piezas=len(v["piezas"]), bloques_no_aire=r["nblocks"], origen_mathers=v["posicion_relativa_a_mathers"],
            dimension=v["dimension_original"], columnas_bbox=int(W * D), columnas_con_bloques=int(na.sum()), columnas_con_suelo=int(cov_cols.sum()),
            cobertura_suelo_pct=round(100 * cov_cols.sum() / (W * D), 2), cobertura_bloques_pct=round(100 * na.sum() / (W * D), 2),
            suelo_moda=mode, suelo_percentiles_5_25_50_75_95=pcts, suelo_citado_antes=claimed.get(rid),
            duplicados_internos_de_voxel=int(r["internal_dup"]), celdas16=[int(med.shape[0]), int(med.shape[1])],
            celdas_con_suelo=int((med >= 0).sum()))
        if placed: keysets[rid] = r["keys"]
        print(f"{rid:24s} piezas={len(v['piezas']):4d} bloques={r['nblocks']:9d} cobSuelo={res[rid]['cobertura_suelo_pct']:6.2f}% moda={mode} citado={claimed.get(rid)} dupInt={r['internal_dup']}", flush=True)
    real = {}
    for a1, b1 in itertools.combinations(keysets, 2):
        n = len(np.intersect1d(keysets[a1], keysets[b1], assume_unique=True))
        real[f"{a1}|{b1}"] = int(n)
    # solape 2D de huellas (columnas con bloques) en el marco de Mathers, para entender el entrelazado
    json.dump(dict(regiones=res, solapes_reales_voxel_no_aire=real, generado_s=round(time.time() - t0, 1)),
              open(os.path.join(OUT, "analisis.json"), "w"), indent=1, ensure_ascii=False)
    with gzip.open(os.path.join(OUT, "ground_cells.json.gz"), "wt") as f: json.dump(cellsout, f)
    print("\nSOLAPES REALES (voxeles no-aire coincidentes):")
    for k, n in real.items():
        if n: print(" ", k, n)
    print("pares comparados:", len(real), "| con solape real:", sum(1 for n in real.values() if n), "| s:", round(time.time() - t0, 1))


#  PARTE 2 -------------------------------------------------------------------------------------------------------------
import math, random, threading, queue, tempfile, hashlib, collections
M64 = (1 << 64) - 1

def sgn(v): v &= M64; return v - (1 << 64) if v >> 63 else v
def mix(z):  # port de SanctuaryLocation/LifausSite.mix (long con desbordamiento)
    z &= M64; z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & M64; z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & M64; return z ^ (z >> 31)
def jround(v): return math.floor(v + 0.5)
GOLD = 2.399963229728653

def ring(seed, i, salt, dmin, dspan):
    n = max(0, i); h = mix(seed ^ salt)
    ang = (h >> 11) * (1.0 / (1 << 53)) * 2 * math.pi + n * GOLD
    h2 = mix(h + 0x9E3779B97F4A7C15 * (n + 1)); dist = dmin + (sgn(h2) % dspan)
    return jround(math.cos(ang) * dist / 16.0) * 16, jround(math.sin(ang) * dist / 16.0) * 16

def sanct_candidate(seed, i):
    if i <= 0:  # compute(): angulo sin el termino i*GOLD, mismo h
        h = mix(seed ^ 0x5A4E524F43484B50); ang = (h >> 11) * (1.0 / (1 << 53)) * 2 * math.pi
        h2 = mix(h + 0x9E3779B97F4A7C15); dist = 1800 + (sgn(h2) % 1200)
        return jround(math.cos(ang) * dist / 16.0) * 16, jround(math.sin(ang) * dist / 16.0) * 16
    return ring(seed, i, 0x5A4E524F43484B50, 1800, 1200)
def lifaus_candidate(seed, i): return ring(seed, i, 0x4C49464155535F31, 4800, 400)

SANCT_TRIES, SANCT_R, SANCT_MARGIN = 48, 48, 160           # BarrierService.choose(seed, t, 48); radio DEFAULT_RADIUS
LIF_CANDS, LIF_CLEAR = 1500, 224                           # LifausSite.MAX_CANDIDATES, CLEAR_RADIUS
MIN_SANCT_SURV = 16     # el Santuario prueba 48 candidatos; la region solo se acepta si sobreviven >= 16 (Santuario/Lifaus rechazaran los que caigan dentro)
SPAWN_KEEP, UNIT_MARGIN, R_MAX_CORNER = 128, 96, 4800 - LIF_CLEAR - 100
MAX_CAND_INDEX, MAX_PROBES = 256, 48                       # limites duros: ningun bucle indefinido
WORLD_LIMIT = 28_000_000

# Unidades rigidas = regiones que SE COLOCAN juntas (posiciones relativas medidas, no inventadas). Decision de agrupacion: ver informe.
UNITS = [("royal_capital", ["royal_capital"]),
         ("augria", ["augria_roads", "augria_tower_ice", "augria_capital", "elven_lake_city", "port_bloodsand"]),
         ("mathers_group", ["mathers", "petelgeuse_temple"])]
HELD = {"great_tree": "modo mapa (decision 2)", "augria_room_meadow": "manifestacion", "augria_room_tunnel": "manifestacion",
        "sanctuary_village_tomb": "pendiente: Santuario NBT vs SanctuaryBuilder", "sanctuary_snow_forest": "pendiente: Nether Y=128 / Santuario"}

def unit_geometry(M, members):
    by = {v["id"]: v for v in M}
    ps = [by[m]["posicion_relativa_a_mathers"] for m in members]; ds = [by[m]["dimensiones_xyz"] for m in members]
    x0 = min(p[0] for p in ps); z0 = min(p[2] for p in ps); y0 = min(p[1] for p in ps)
    x1 = max(p[0] + d[0] for p, d in zip(ps, ds)); z1 = max(p[2] + d[2] for p, d in zip(ps, ds))
    W, D = x1 - x0, z1 - z0
    g = np.full((-(-W // 16), -(-D // 16)), -1, np.int32)      # perfil de suelo del conjunto, celdas de 16 (relativo a y0)
    cells = json.load(gzip.open(os.path.join(OUT, "ground_cells.json.gz"), "rt"))
    for m, p in zip(members, ps):
        c = cells[m]; med = np.array(c["median"], np.int32).reshape(c["w"], c["d"])
        for i, j in zip(*np.nonzero(med >= 0)):
            gi, gj = (p[0] - x0 + i * 16 + 8) // 16, (p[2] - z0 + j * 16 + 8) // 16
            if gi < g.shape[0] and gj < g.shape[1]: g[gi, gj] = max(g[gi, gj], med[i, j] + p[1] - y0)
    return dict(W=W, D=D, rel=(x0, y0, z0), ground=g)

# --- terreno SINTETICO (no es Minecraft): valida el algoritmo, NO predice tasas de exito reales -------------------------
def _h(seed, ix, iz, salt):
    v = (np.uint64(seed & M64) ^ np.uint64(salt)) + ix.astype(np.uint64) * np.uint64(0x9E3779B97F4A7C15) + iz.astype(np.uint64) * np.uint64(0xC2B2AE3D27D4EB4F)
    v ^= v >> np.uint64(33); v *= np.uint64(0xFF51AFD7ED558CCD); v ^= v >> np.uint64(33); return (v >> np.uint64(11)).astype(np.float64) / float(1 << 53)
def vnoise(seed, x, z, scale, salt):
    fx, fz = x / scale, z / scale; ix, iz = np.floor(fx).astype(np.int64), np.floor(fz).astype(np.int64); tx, tz = fx - ix, fz - iz
    tx, tz = tx * tx * (3 - 2 * tx), tz * tz * (3 - 2 * tz)
    a, b = _h(seed, ix, iz, salt), _h(seed, ix + 1, iz, salt); c, d = _h(seed, ix, iz + 1, salt), _h(seed, ix + 1, iz + 1, salt)
    return a + (b - a) * tx + (c - a) * tz + (a - b - c + d) * tx * tz
def synth_height(seed, x, z):
    flat = vnoise(seed, x, z, 3000.0, 11)                       # dominio de "llanura" de gran escala
    amp = np.where(flat > 0.55, 3.0, 45.0)
    h = 66 + (vnoise(seed, x, z, 400.0, 21) - 0.5) * 2 * amp + (vnoise(seed, x, z, 60.0, 31) - 0.5) * (amp * 0.3)
    oc = vnoise(seed, x, z, 2500.0, 41); h = np.where(oc < 0.22, 50 + (oc * 30), h); return np.round(h).astype(np.int64)
def synth_villages(seed, x0, z0, x1, z1, pad):
    out = []  # una aldea posible por celda de 544 con prob 0.25 (modelo del chequeo de aldeas de LifausSite)
    for cx in range((x0 - pad) // 544 - 1, (x1 + pad) // 544 + 2):
        for cz in range((z0 - pad) // 544 - 1, (z1 + pad) // 544 + 2):
            if _h(seed, np.array([cx]), np.array([cz]), 51)[0] < 0.25:
                vx = cx * 544 + int(_h(seed, np.array([cx]), np.array([cz]), 52)[0] * 544); vz = cz * 544 + int(_h(seed, np.array([cx]), np.array([cz]), 53)[0] * 544)
                if x0 - pad <= vx <= x1 + pad and z0 - pad <= vz <= z1 + pad: out.append((vx, vz))
    return out

TIER_A_P95, TIER_B_P95, TIER_B_MAX, TIER_B_ADJ, SOFT, MAX_WATER = 4, 10, 24, 0.35, 4, 0.02   # PARAMETROS DE DISENO (a calibrar en el juego)

def evaluate(seed, u, cx, cz):
    """Evalua un candidato (centro cx,cz). Devuelve (veredicto, razon, ay, frac_ajuste). Mismo orden barato->caro que haria Java."""
    W, D = u["W"], u["D"]; x0, z0 = cx - W // 2 // 16 * 16, cz - D // 2 // 16 * 16; x1, z1 = x0 + W, z0 + D
    far = max(math.hypot(a, b) for a in (x0, x1) for b in (z0, z1))
    if far > R_MAX_CORNER: return "X", "fuera del radio permitido (reserva de Lifaus)", None, None
    if max(abs(x0), abs(x1), abs(z0), abs(z1)) > WORLD_LIMIT: return "X", "borde del mundo", None, None
    nx, nz = min(max(0, x0), x1), min(max(0, z0), z1)
    if math.hypot(nx, nz) < SPAWN_KEEP: return "X", "spawn", None, None
    return ("P", "", (x0, z0, x1, z1), None)

def rect_circle(rect, cx, cz, r):
    x0, z0, x1, z1 = rect; nx, nz = min(max(cx, x0), x1), min(max(cz, z0), z1); return math.hypot(nx - cx, nz - cz) < r
def rect_rect(a, b, m): return a[0] < b[2] + m and b[0] < a[2] + m and a[1] < b[3] + m and b[1] < a[3] + m

PREPARED, PREP_WATER, PREP_P95, PREP_MAX = False, 0.10, 20, 45   # tier P: SOLO con generacion de terreno controlada (no implementada); parametros de diseno
def terrain_fit(seed, u, rect):
    x0, z0, x1, z1 = rect; xs = np.arange(x0 + 16, x1, 32); zs = np.arange(z0 + 16, z1, 32)
    X, Z = np.meshgrid(xs, zs, indexing="ij"); H = synth_height(seed, X, Z)
    wet = float((H < 63).mean())
    if wet > (PREP_WATER if PREPARED else MAX_WATER): return "X", f"agua {wet:.0%}", None, None
    gi = np.clip((X - x0) // 16, 0, u["ground"].shape[0] - 1); gj = np.clip((Z - z0) // 16, 0, u["ground"].shape[1] - 1)
    g = u["ground"][gi, gj]; known = g >= 0
    if known.sum() < 10: return "X", "sin perfil de suelo", None, None
    ay = int(np.median((H - g)[known])); d = np.abs(H - (ay + g))[known]
    p95, mx, adj = float(np.percentile(d, 95)), float(d.max()), float((d > SOFT).mean())
    if p95 <= TIER_A_P95: return "A", "ok natural", ay, adj
    if p95 <= TIER_B_P95 and mx <= TIER_B_MAX and adj <= TIER_B_ADJ: return "B", "ajuste controlado", ay, adj
    if PREPARED and wet <= PREP_WATER and p95 <= PREP_P95 and mx <= PREP_MAX: return "P", "zona preparada (terreno generado, sin demoler)", ay, adj
    return "X", f"relieve p95={p95:.0f} max={mx:.0f} columnas a ajustar={adj:.0%}", None, None

def plan_world(seed, units, suppress=False):
    sanct = [sanct_candidate(seed, i) for i in range(SANCT_TRIES)]; placed = []; out = {}
    for name, u in units:
        stats = collections.Counter(); bestB = None; chosen = None; probes = 0; idx = 0
        while idx < MAX_CAND_INDEX and probes < MAX_PROBES and chosen is None:         # DOBLE LIMITE DURO
            cx, cz = ring(seed, idx, mix(hash_name(name)) , 300, 3600); idx += 1
            v, why, rect, _ = evaluate(seed, u, cx, cz)
            if v == "X": stats[why] += 1; continue
            surv = sum(1 for sx, sz in sanct if not any(rect_circle(r2, sx, sz, SANCT_R + 16) for r2 in placed + [rect]))
            if surv < MIN_SANCT_SURV: stats["dejaria <16 candidatos al Santuario"] += 1; continue
            if any(rect_rect(rect, r2, UNIT_MARGIN) for r2 in placed): stats["otra region"] += 1; continue
            probes += 1
            vil = len(synth_villages(seed, *rect, 100))
            if vil and not suppress: stats["aldea"] += 1; continue
            t, why, ay, adj = terrain_fit(seed, u, rect)
            if t == "A": chosen = (rect, ay, adj, "A", vil); break
            if t in ("B", "P"):
                if bestB is None or adj < bestB[2]: bestB = (rect, ay, adj, t, vil)
                stats["tier B (reservado)"] += 1
            else: stats[why.split(" ")[0] if why.startswith("agua") else "relieve"] += 1
        if chosen is None and bestB is not None: chosen = bestB
        if chosen: placed.append(chosen[0]); out[name] = dict(estado="ubicacion_asignada", tier=chosen[3], rect=chosen[0], y_rel=chosen[1], ajuste=round(chosen[2], 3), aldeas_a_suprimir=chosen[4], candidatos=idx, sondeos=probes)
        else: out[name] = dict(estado="error", candidatos=idx, sondeos=probes, motivos=dict(stats.most_common()))
    return out

def hash_name(n): return int.from_bytes(hashlib.sha256(n.encode()).digest()[:8], "big")

def cmd_plan(a):
    global PREPARED; PREPARED = a.prepared
    M = manifest(); by = {n: unit_geometry(M, mem) for n, mem in UNITS}
    units = [(n, by[n]) for n, _ in UNITS]
    print("UNIDADES:", {n: (u["W"], u["D"]) for n, u in units}, "| retenidas:", list(HELD))
    seeds = [0, 1, -1, 42, 123456789, -987654321, 2**62 + 5, -(2**62) - 7] + [random.Random(7).randrange(-2**63, 2**63) for _ in range(0)]
    rr = random.Random(2026); seeds += [rr.randrange(-2**63, 2**63) for _ in range(a.seeds - len(seeds))]
    ok, fails, nondet, viol, probes, cands, tiers = collections.Counter(), collections.Counter(), 0, collections.Counter(), 0, 0, collections.Counter()
    vils = collections.Counter(); survs = []; t0 = time.time(); reasons = collections.defaultdict(collections.Counter); checked = collections.Counter()
    for sd in seeds:
        p1 = plan_world(sd, units, a.vanilla == 'suppress'); p2 = plan_world(sd, units, a.vanilla == 'suppress')
        if json.dumps(p1, sort_keys=True) != json.dumps(p2, sort_keys=True): nondet += 1
        sanct = [sanct_candidate(sd, i) for i in range(SANCT_TRIES)]; allr = [tuple(r["rect"]) for r in p1.values() if r["estado"] == "ubicacion_asignada"]
        survs.append(sum(1 for sx, sz in sanct if not any(rect_circle(r2, sx, sz, SANCT_R + 16) for r2 in allr))); lif = [lifaus_candidate(sd, i) for i in range(LIF_CANDS)]
        rects = []
        for n, r in p1.items():
            probes += r["sondeos"]; cands += r["candidatos"]
            if r["candidatos"] > MAX_CAND_INDEX or r["sondeos"] > MAX_PROBES: viol["limite de intentos excedido"] += 1
            if r["estado"] != "ubicacion_asignada":
                fails[n] += 1
                for k, c in r["motivos"].items(): reasons[n][k] += c
                continue
            ok[n] += 1; vils[n] += r.get('aldeas_a_suprimir', 0); tiers[(n, r["tier"])] += 1; rect = tuple(r["rect"]); rects.append((n, rect))
            for l in lif:
                checked["pares region-Lifaus"] += 1
                if rect_rect(rect, (l[0] - LIF_CLEAR, l[1] - LIF_CLEAR, l[0] + LIF_CLEAR, l[1] + LIF_CLEAR), 0): viol["Lifaus"] += 1
            if rect[0] <= 0 <= rect[2] and rect[1] <= 0 <= rect[3]: viol["spawn"] += 1
            if max(abs(c) for c in rect) > WORLD_LIMIT: viol["borde"] += 1
            if r["y_rel"] is None: viol["sin altura"] += 1
        for (n1, r1), (n2, r2) in itertools.combinations(rects, 2):
            checked["pares region-region"] += 1
            if rect_rect(r1, r2, 0): viol["solape entre regiones"] += 1
    n = len(seeds)
    res = dict(semillas=n, unidades=len(units), planes_ejecutados=2 * n, candidatos_evaluados=cands, sondeos_de_terreno=probes, comprobaciones=dict(checked),
               asignadas=dict(ok), aldeas_a_suprimir_total=dict(vils), candidatos_santuario_supervivientes=dict(min=min(survs), mediana=sorted(survs)[len(survs)//2], max=max(survs), de=SANCT_TRIES), errores=dict(fails), tiers={f"{k[0]}:{k[1]}": v for k, v in tiers.items()}, no_deterministas=nondet, violaciones=dict(viol),
               motivos_de_error={k: dict(v.most_common(4)) for k, v in reasons.items()}, segundos=round(time.time() - t0, 1),
               aviso="terreno SINTETICO: valida algoritmo, limites y protecciones; las tasas de exito NO predicen Minecraft")
    json.dump(res, open(os.path.join(OUT, f"resultados_plan_{a.vanilla}{'_prepared' if a.prepared else ''}.json"), "w"), indent=1, ensure_ascii=False); print(json.dumps(res, indent=1, ensure_ascii=False))

# --- recorte por chunk --------------------------------------------------------------------------------------------------
import zlib
def voxel_hash(x, y, z, st):
    v = (x.astype(np.uint64) * np.uint64(73856093)) ^ (y.astype(np.uint64) * np.uint64(19349663)) ^ (z.astype(np.uint64) * np.uint64(83492791)) ^ (st.astype(np.uint64) * np.uint64(2654435761))
    v ^= v >> np.uint64(29); v *= np.uint64(0xBF58476D1CE4E5B9); v ^= v >> np.uint64(32); return v

def load_unit_blocks(M, parts, anchor):
    """parts = [(region_id, (rx,ry,rz) posicion del origen de la region respecto al origen de la unidad)]. Devuelve piezas con coords absolutas."""
    by = {v["id"]: v for v in M}; out = []
    for rid, rel in parts:
        for q in by[rid]["piezas"]:
            size, P, S, air, gnd = load_piece(q["id"]); keep = ~air[S]; P = P[keep].astype(np.int64); S = S[keep]
            names = [e for e in range(len(air))]; crc = np.array([zlib.crc32(str(i).encode()) for i in range(len(air))], np.int64)
            ox, oy, oz = (q["offset"][i] + rel[i] + anchor[i] for i in range(3))
            out.append(dict(x=P[:, 0] + ox, y=P[:, 1] + oy, z=P[:, 2] + oz, st=S + 1, box=(ox, oz, ox + size[0] - 1, oz + size[2] - 1), id=q["id"]))
    return out

def chunk_digests(x, y, z, st):
    if len(x) == 0: return {}
    key = ((x >> 4) << 32) | ((z >> 4) & 0xFFFFFFFF); h = voxel_hash(x, y, z, st); o = np.argsort(key, kind="stable"); key, h = key[o], h[o]
    u, start = np.unique(key, return_index=True); sums = np.add.reduceat(h, start); cnt = np.diff(np.append(start, len(key)))
    return {(int(k >> 32), int(np.int64(k & 0xFFFFFFFF).astype(np.int32))): (int(c), int(sm)) for k, c, sm in zip(u, cnt, sums)}

def clip_chunks(pieces, bug=None):
    """Imita 'pegar en cada chunk SOLO lo que cae dentro de su caja' (lo que hara el adaptador). bug = mutacion para probar el verificador."""
    idx = collections.defaultdict(list)
    for i, pc in enumerate(pieces):
        x0, z0, x1, z1 = pc["box"]
        for cx in range(x0 >> 4, (x1 >> 4) + 1):
            for cz in range(z0 >> 4, (z1 >> 4) + 1): idx[(cx, cz)].append(i)
    if bug == "pieza perdida":   # quita una pieza que SI tiene bloques en ese chunk (si no, la mutacion seria inofensiva)
        for (cx, cz), lst in idx.items():
            pc = pieces[lst[0]]
            if ((pc["x"] >> 4 == cx) & (pc["z"] >> 4 == cz)).any(): idx[(cx, cz)] = lst[1:]; break
    world = {}
    for (cx, cz), lst in idx.items():
        xs, ys, zs, ss = [], [], [], []
        if not lst: continue
        for i in lst:
            pc = pieces[i]; hi = 16 if bug == "limite inclusivo (+1)" else 15; sh = 1 if bug == "desplazamiento 1 bloque" else 0
            m = (pc["x"] >= cx * 16) & (pc["x"] <= cx * 16 + hi) & (pc["z"] >= cz * 16) & (pc["z"] <= cz * 16 + 15)
            xs.append(pc["x"][m] + sh); ys.append(pc["y"][m]); zs.append(pc["z"][m]); ss.append(pc["st"][m])
        d = chunk_digests(np.concatenate(xs), np.concatenate(ys), np.concatenate(zs), np.concatenate(ss))     # lo que EL CHUNK RECIBE
        for k, v in d.items():
            c0, h0 = world.get(k, (0, 0)); world[k] = (c0 + v[0], (h0 + v[1]) & M64)      # acumula: un duplicado cambia cuenta y hash
    return world

def expected_digests(pieces):
    x = np.concatenate([p["x"] for p in pieces]); y = np.concatenate([p["y"] for p in pieces]); z = np.concatenate([p["z"] for p in pieces]); st = np.concatenate([p["st"] for p in pieces])
    return chunk_digests(x, y, z, st), len(x)

def scenarios(M):
    by = {v["id"]: v for v in M}
    sc = []
    for n, mem in UNITS:
        g = unit_geometry(M, mem); x0, y0, z0 = g["rel"]
        sc.append((n, [(m, (by[m]["posicion_relativa_a_mathers"][0] - x0, by[m]["posicion_relativa_a_mathers"][1] - y0, by[m]["posicion_relativa_a_mathers"][2] - z0)) for m in mem]))
    for h in HELD: sc.append((h + "(retenida)", [(h, (0, 0, 0))]))
    return sc

def cmd_clip(a):
    M = manifest(); rng = random.Random(99); res = dict(escenarios=[], mutaciones=[]); tot = collections.Counter(); t0 = time.time()
    for name, parts in scenarios(M):
        for tag, anchor in (("alineada", (160 * 16, 64, -90 * 16)), ("no alineada", (rng.randrange(-5000, 5000) | 1, rng.randrange(-20, 90), rng.randrange(-5000, 5000) | 1))):
            pcs = load_unit_blocks(M, parts, anchor); exp, n = expected_digests(pcs); got = clip_chunks(pcs)
            miss = [k for k in exp if k not in got]; extra = [k for k in got if k not in exp]; bad = [k for k in exp if k in got and got[k] != exp[k]]
            sdup = sum(1 for k in exp if k in got and got[k][0] > exp[k][0]); got_n = sum(v[0] for v in got.values())
            row = dict(unidad=name, ancla=tag, piezas=len(pcs), chunks=len(exp), bloques=n, bloques_colocados=got_n, chunks_faltantes=len(miss), chunks_sobrantes=len(extra), chunks_distintos=len(bad), chunks_con_bloques_duplicados=sdup)
            res["escenarios"].append(row); tot.update(piezas=len(pcs), chunks=len(exp), bloques=n, fallos=len(miss) + len(extra) + len(bad) + (n != got_n))
            print(f"{name:26s} {tag:11s} piezas={len(pcs):4d} chunks={len(exp):5d} bloques={n:9d} colocados={got_n:9d} falta={len(miss)} sobra={len(extra)} dif={len(bad)}", flush=True)
    # mutaciones: el verificador DEBE detectarlas
    name, parts = scenarios(M)[2]; pcs = load_unit_blocks(M, parts, (3, 64, 5)); exp, n = expected_digests(pcs)
    for bug in ("limite inclusivo (+1)", "desplazamiento 1 bloque", "pieza perdida"):
        got = clip_chunks(pcs, bug); diff = sum(1 for k in exp if got.get(k) != exp[k]) + sum(1 for k in got if k not in exp)
        res["mutaciones"].append(dict(bug=bug, detectada=diff > 0, chunks_afectados=diff)); print("MUTACION", bug, "->", "DETECTADA" if diff else "NO detectada (verificador inutil)", diff)
    res["totales"] = dict(tot); res["segundos"] = round(time.time() - t0, 1)
    json.dump(res, open(os.path.join(OUT, "resultados_clip.json"), "w"), indent=1); print("TOTALES", dict(tot), "fallos:", tot["fallos"], "s:", res["segundos"])

# --- reinicios, eventos repetidos, perdida de cola, concurrencia, persistencia atomica --------------------------------------
class AtomicStore:
    """Estado en <mundo>/mzcheckpoint/worldgen/: escribe tmp + fsync + replace, guarda .bak y un checksum. Mismo contrato que tendra Java."""
    def __init__(self, d): self.d = d; self.f = os.path.join(d, "state.json"); self.bak = self.f + ".bak"
    def save(self, done, crash_at=None):
        body = json.dumps(sorted(done)); doc = json.dumps(dict(v=1, sha=hashlib.sha256(body.encode()).hexdigest(), done=sorted(done))); tmp = self.f + ".tmp"
        with open(tmp, "w") as f:
            f.write(doc[:crash_at] if crash_at is not None else doc); f.flush(); os.fsync(f.fileno())
        if crash_at is not None: return                      # "crash" antes del rename: el .tmp queda truncado y se ignora
        if os.path.exists(self.f): os.replace(self.f, self.bak)
        os.replace(tmp, self.f)
    def load(self):
        for fn in (self.f, self.bak):
            try:
                d = json.load(open(fn)); body = json.dumps(d["done"])
                if hashlib.sha256(body.encode()).hexdigest() == d["sha"]: return set(map(tuple, d["done"]))
            except Exception: continue
        return set()

def cmd_restart(a):
    M = manifest(); rng = random.Random(5); res = {}; t0 = time.time(); fails = 0
    for name, parts in scenarios(M)[:3]:
        pcs = load_unit_blocks(M, parts, (rng.randrange(-3000, 3000) | 1, 64, rng.randrange(-3000, 3000) | 1)); exp, nb = expected_digests(pcs); chunks = sorted(exp); N = len(chunks)
        r = dict(chunks=N, bloques=nb)
        # 1) eventos repetidos y concurrentes: 8 hilos productores, cada chunk 1-3 veces; un consumidor (hilo "principal")
        q = queue.Queue(); lock = threading.Lock(); seen = set(); evs = [c for c in chunks for _ in range(rng.randint(1, 3))]; rng.shuffle(evs)
        def prod(part):
            for c in part:
                with lock:
                    if c in seen: continue
                    seen.add(c)
                q.put(c)
        ths = [threading.Thread(target=prod, args=(evs[i::8],)) for i in range(8)]
        [t.start() for t in ths]; [t.join() for t in ths]
        world, applied = {}, 0
        while not q.empty(): c = q.get(); world[c] = exp[c]; applied += 1
        r["eventos_repetidos"] = dict(eventos=len(evs), aplicados=applied, mundo_igual_al_esperado=world == exp, duplicados_aplicados=applied - N)
        fails += (world != exp) + (applied != N)
        # 2) reinicios aleatorios: cola en memoria se pierde; con y sin recheck en CHUNK_LOAD; persistencia cada 8 ticks; presupuesto 6 chunks/tick
        for strat in ("solo GENERATE", "GENERATE + recheck en CHUNK_LOAD"):
            d = tempfile.mkdtemp(); st = AtomicStore(d); world = {}; reapplied = 0; crashes = 0; generated = set(); done = set(); mem = collections.deque(); tick = 0
            order = chunks[:]; rng.shuffle(order); gi = 0
            while (gi < len(order) or mem) and tick < 200000:
                for _ in range(40):                                   # el jugador explora: se generan chunks
                    if gi < len(order): c = order[gi]; gi += 1; generated.add(c); mem.append(c)
                for _ in range(6):                                    # tick: procesa con presupuesto
                    if not mem: break
                    c = mem.popleft()
                    if c in done: continue
                    if rng.random() < 0.05: mem.append(c); continue   # chunk no disponible: se reencola, NO se marca hecho
                    if c in world: reapplied += 1
                    world[c] = exp[c]; done.add(c)
                tick += 1
                if tick % 8 == 0: st.save(done)
                if rng.random() < 0.02:                              # CRASH: se pierde la cola y lo no persistido; el mundo (chunks guardados) queda
                    crashes += 1; done = st.load(); mem.clear()
                    if strat != "solo GENERATE":                      # al reiniciar, CHUNK_LOAD vuelve a ver los chunks ya generados
                        for c in generated:
                            if c not in done: mem.append(c)
            if strat != "solo GENERATE":
                for c in generated:
                    if c not in done: world[c] = exp[c]; done.add(c)
            missing = sum(1 for c in chunks if c not in world); wrong = sum(1 for c in world if world[c] != exp[c])
            r[strat] = dict(ticks=tick, converge=tick < 200000, reinicios=crashes, chunks_sin_estructura=missing, chunks_incorrectos=wrong, reaplicaciones_idempotentes=reapplied)
            if strat != "solo GENERATE": fails += missing + wrong
        # 3) persistencia atomica: 300 caidas en puntos aleatorios de la escritura
        d = tempfile.mkdtemp(); st = AtomicStore(d); base = set(chunks[:50]); st.save(base); bad = 0
        for _ in range(300):
            nxt = base | set(rng.sample(chunks, 20)); st.save(nxt, crash_at=rng.randrange(1, 4000)); got = st.load()
            if got != base: bad += 1                                  # tras una caida a mitad de escritura debe verse el estado ANTERIOR intacto
            st.save(nxt); base = st.load()
        open(st.f, "w").write(open(st.f).read()[:50]); recov = st.load()  # archivo principal corrupto -> usa .bak
        r["persistencia"] = dict(caidas_simuladas=300, estados_corruptos=bad, recupera_de_bak_si_principal_corrupto=len(recov) > 0)
        fails += bad
        res[name] = r; print(name, json.dumps(r, ensure_ascii=False), flush=True)
    res["fallos_totales"] = fails; res["segundos"] = round(time.time() - t0, 1)
    json.dump(res, open(os.path.join(OUT, "resultados_restart.json"), "w"), indent=1, ensure_ascii=False); print("FALLOS (estrategia con recheck + resto):", fails)

if __name__ == "__main__":
    ap = argparse.ArgumentParser(); sp = ap.add_subparsers(dest="cmd", required=True)
    sp.add_parser("restart").set_defaults(f=cmd_restart)
    sp.add_parser("clip").set_defaults(f=cmd_clip)
    sp.add_parser("analyze").set_defaults(f=cmd_analyze)
    pp = sp.add_parser("plan"); pp.add_argument("--seeds", type=int, default=300); pp.add_argument("--prepared", action="store_true"); pp.add_argument("--vanilla", choices=["reject", "suppress"], default="reject"); pp.set_defaults(f=cmd_plan)
    a = ap.parse_args(); a.f(a)
