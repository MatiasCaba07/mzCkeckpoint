Extractor de estructuras de REZERO MAP (lee el mundo, escribe NBT; nunca modifica el mundo).
Requiere python3, numpy, scipy y el mundo REZERO MAP. Orden: export.py -> check.py -> doc.py.
Ajustar al inicio de export.py: W (ruta del mundo), S y DEST (salida).
Limitacion: export.py usa tambien datos precalculados (carpeta out/ con *.npz y *.pkl de un escaneo previo del mundo, generados por scan.py) para los caminos del desierto y las estructuras vanilla. Hay que correr scan.py antes. No se probo en una maquina limpia.
Manifiesto resultante: ESTRUCTURAS_MANIFEST.json (raiz del proyecto).
