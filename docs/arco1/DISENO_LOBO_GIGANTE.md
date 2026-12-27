# El Lobo Gigante

Entidad nueva, separada de `Wolgarm` y de la Ballena. Modelo cúbico (~3 bloques de ancho, 3,5 de alto, 5 de largo), pelaje negro azulado, ojos y marcas brillantes. Todos los números son de partida y se ajustan jugando.

| Dato | Valor |
|---|---|
| Vida | 300; en grupo, +60 % por jugador extra |
| Arena | ~48×48 en la entrada del bosque |
| Barra | De jefe, con marcas en 66 % y 33 % |

## Ataques
| Ataque | Aviso | Cómo se evita | Fases |
|---|---|---|---|
| Embestida en línea | 1,2 s: agacha, gruñe, polvo en la línea | Paso lateral; contra un muro queda aturdido 2 s | 1–3 |
| Zarpazo en arco | 0,8 s: levanta la pata | Retroceder o ponerse detrás; escudo | 1–3 |
| Salto | 1,5 s: círculo en el suelo | Salir del círculo | 2–3 |
| Aullido de manada | 2 s: cabeza arriba | Golpear la cabeza lo interrumpe | 2 (máx. 2 Wolgarm) |
| Doble embestida | 1,2 s + 0,8 s | Dos esquives | 2–3 |
| Estela maldita | 1,5 s: marcas en el suelo | No pisar las zonas | 3 |
| Silencio | 2 s: el sonido se apaga; ojos visibles | Seguir los ojos; la gema de vigilancia suena en su dirección | 3 |

Sin daño inevitable ni muerte de un golpe con armadura de hierro. Siempre al menos 1,5 s de respiro tras un combo.

## Fases
1. **La cacería (100–66 %):** persigue, embiste, cambia de objetivo.
2. **La bestia (66–33 %):** derriba barricadas, llama manada, embestidas más anchas.
3. **La maldición (33–0 %):** marcas encendidas, estelas y silencio. Si el jugador tiene la maldición, las marcas de ambos brillan a la vez. Nadie lo explica.

## Los cristales y el jefe
En el código los cristales solo afectan a `Wolgarm`, `BlackWingedRat` y `Wagpig` (`CrystalService.isMabeast`). Un jefe de otra clase **los atraviesa sin desactivar nada**. Para romper un sector golpea uno de sus cristales: el sistema apaga ese perímetro por sus propias reglas.

Uso a favor del jugador: si embiste un cristal activo queda aturdido 4 s, pero el cristal se rompe. Decisión con costo.

## Apoyo de vecinos
Serah marca la siguiente embestida una vez por fase; Daren deja un cofre de suministros; Liria entrega un antídoto. No pelean.

## Recompensas
- **Colmillo maldito** (objeto único): al usarlo, Wolgarm y Wagpig a 16 bloques huyen 8 s; recarga 60 s.
- Pelaje de la bestia (material para el equipo de viaje).
- Ficha del bestiario, documento, reconocimiento.

## Estado y restauración
Guarda vida, fase, objetivo y daños de la arena mediante `RewindAware` más el estado de campaña. Al morir el jugador vuelve al punto de control previo al jefe. Al reiniciar el servidor, el combate empieza de cero y se reparan los bloques que la campaña rompió.
