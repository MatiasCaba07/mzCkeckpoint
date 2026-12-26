# Priestella: parque, comercios, astillero, estilos, refugios e interiores

Criterio propio donde las descripciones no daban medidas. **Sin compilar el mod y sin probar en el juego.**

- **Parque de la Ciudad**: en el distrito 4, alrededor de x=108, z=-188: césped, canteros de flores y fuente central.
- **Comercios**: distritos 1 y 2 con puestos de mercado en las parcelas libres, toldos (rojos en el 1, azules en el 2) y mostrador en la planta baja.
- **Estilos**: paleta de muros y techos por distrito; en el 1 se mezclan casas wafuu (madera oscura, ventanas de papel). 3 y 4 son residenciales, con césped y árbol en las parcelas libres.
- **Astillero**: plataforma sobre el lago, x 716..740, z -440..-412.
- **Refugios**: 100 (25 por distrito) bajo los anillos, sala de 9x9 con escalera desde la calle, baranda, farol verde, bancos, camastros y provisiones.
- **Interiores**: casas con puerta, escalera de mano hasta la última planta, luz, mostrador o mesa abajo y cama, librero y mesita arriba.

Pendiente o simplificado: no hay góndolas ni niños; todas las tiendas tienen el mismo mobiliario; las casas wafuu usan el mismo interior que las de piedra.

## Comprobado
`python3 tools/run_pure_tests.py Priestella`: 5/5 (geometría). Incluye: se llega a la última planta de las casas, se baja a los 100 refugios y están iluminados, la fuente no se derrama.
Los cambios en `PriestellaFeature.java` (puertas, escaleras de mano, flores, toldos) solo se revisaron a ojo.
