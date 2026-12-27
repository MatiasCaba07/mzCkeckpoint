# Gemas y protección

## Lo que ya existe
Cristal de protección (`protection_crystal`, receta: 4 amatistas, 4 lapislázuli, 1 diamante → 2). Perímetros rectangulares de 4, 8, 16 o 32 cristales, hasta 32 bloques entre cada uno. Activo: bloquea la aparición natural y por evento y el paso de las tres Mabeasts, y protege a aldeanos vanilla. Si falta un cristal, **todo ese perímetro** se apaga.

## Propuesta
| Función pedida | Solución |
|---|---|
| Protección y barrera | El cristal existente, sin copias |
| Vigilancia | **Gema nueva**: avisa y no bloquea |

**Gema de vigilancia:** bloque pequeño; detecta las tres Mabeasts y el jefe a 24 bloques; suena, brilla e indica la dirección en la barra de acción. Revisa cada 20 ticks y solo en chunks cargados. Receta propuesta: cristal de protección + cuarzo + ojo de araña (materiales vanilla; el mod no tiene un componente de Mabeast confirmado).

## Valdoria: sectores, no una muralla
Cuatro perímetros pequeños e independientes (plaza/posada, herboristería/biblioteca, herrería, casas), con calles libres entre ellos. Al empezar, a la plaza le faltan 4 puntos y algunos sectores ya están activos.

Por comprobar: que perímetros vecinos no se fusionen en uno mayor (el registro puede absorber cristales). Se verifica con `CrystalSim` antes de fijar distancias.

## Por qué hay ataque igual
1. Las calles no están protegidas: las bestias entran por ahí y van por el jugador.
2. Sectores incompletos o viejos, que el jugador puede reparar.
3. El Lobo Gigante no es una de las especies que el cristal detiene: rompe cristales y el perímetro cae por sus propias reglas.
4. Las oleadas se generan fuera de los perímetros activos.

No se desactiva nada por código ni se cambia cómo funcionan los cristales del jugador.

## Registro al generar el pueblo
Los bloques puestos por worldgen pueden no avisar al registro: el servicio de pueblo llama a `CrystalService.notifyChanged` cuando los chunks cargan.
