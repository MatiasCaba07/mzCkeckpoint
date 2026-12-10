#!/usr/bin/env python3
"""Solo medicion: arranca un mundo rezero_map y muestra los sitios de Augria evaluados. Usage: smoke_sites.py SERVER_DIR"""
import pathlib
exec(pathlib.Path(__file__).with_name("smoke_regions.py").read_text().split("# ---- 1.")[0].replace('"-Dmzcheckpoint.diag=true",', '"-Dmzcheckpoint.sites=true",'))
write_props("world", "mzcheckpoint\\:rezero_map")
t = time.time()
s = Server()
s.wait("FIN sitios", 200)
print("".join(l for l in s.lines if "SITIO " in l or "FIN sitios" in l))
print(f"segundos de servidor: {time.time() - t:.0f}")
s.stop()
