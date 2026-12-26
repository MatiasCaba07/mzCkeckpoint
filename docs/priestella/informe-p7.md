# Priestella P7: estudio del sitio

`/rezero survey priestella [x z]` (sin coordenadas usa 0 0). Solo lectura.

Comprueba en un círculo de radio 1756 (lago + 256 de margen): chunks en disco (tabla de los archivos de región, sin cargarlos), chunks cargados,
solape con las regiones de RezeroMap, Santuario y Gran Árbol del mundo del mapa, zona de la ballena, punto de aparición, jugadores y espacio en disco.

## Comprobado
- Prueba pura con archivos de región señuelo: cuenta los chunks correctos y no modifica nada.

## Sin comprobar
- El comando dentro del juego. El simulacro con estructuras señuelo en un mundo real queda pendiente.

## No incluido
- Reserva y estados `NONE → RESERVED → GENERATING → COMPLETE`, copia de seguridad y reversión: solo tienen sentido al colocar la ciudad completa,
  que aún no está autorizada.
- En un mundo donde ya se jugó cerca de x=0 z=0 el resultado será "NO apto"; es lo esperado.
