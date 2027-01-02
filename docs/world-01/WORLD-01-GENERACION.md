# Generación

Orden por columna: base con ruido → regiones (elipses) → cordilleras → terrenos nivelados → colina de la cueva → ríos y lagos → caminos.

- **Agua:** siempre en y=62. Sin océanos.
- **Construcciones:** suelo nivelado bajo cada huella, transición de 300 bloques. Ningún camino ni agua entra en una huella.
- **Caminos:** polilíneas con altura por nodo. Cortan la montaña (pasos) y sobre agua se vuelven puente con pilares y pretil. Principal: piedra y faroles. Secundario: tierra. Santuario: sendero de musgo, sin faroles.
- **Biomas:** bosques, llanura, desierto, montaña, taiga, río y Priestella. Árboles, plantas y minerales son la decoración de esos biomas.
- **Progresiva:** solo se generan los chunks que se cargan.

## Lenguaje del archivo de atlas
`BASE`, `REGION`, `RIDGE`, `RIVER`, `LAKE`, `PATH`, `SITE`, `NETHER`, `VALDORIA`, `CUEVA`, `PRIESTELLA`, `RESERVE`. El formato de cada línea está comentado en el propio archivo.
