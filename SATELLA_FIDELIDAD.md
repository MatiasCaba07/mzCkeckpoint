# Satella — reproduccion de la imagen de referencia (modelo voxel)

Referencia: `tools/satella_referencia_2.png` (render Minecraft frontal). Generador: `tools/satella_voxel/crear_modelo.py`; vista previa/comparacion: `tools/satella_voxel/vista_voxel.py`.

## Rasgos documentados
- Capucha/pelo negro muy alto (cubo de cabeza de 8 u + masa de pelo que cubre la frente y el ojo derecho), un ojo violeta con brillo, sonrisa suave, piel clara.
- Mechones largos lavanda a ambos lados de la cara, hasta el pecho y algunos mas largos detras de los brazos.
- Capelo de hombros con borde escalonado y capa larga que se abre hasta el suelo, forro violeta oscuro en la parte baja.
- Cuello de encaje con gema oscura, escote de malla/encaje, hombros descubiertos, brazaletes y mangas negras con encaje, manos palidas.
- Vestido negro largo con pliegues y volado en el borde, botas negras.

## Proceso
Silueta por umbral contra el fondo → cajas por partes (grupos: Cabeza, Capucha, Cabello, Capa, Brazos, Vestido, Botas) con limites medidos en la imagen →
la textura se DIBUJA por codigo (ya no se copian pixeles de la imagen): cara con ojo/flequillo/sonrisa, collar de encaje, gema, malla, brazaletes, mangas con encaje, pliegues, forro de la capa y mechones; espalda y costados diseñados por mi (6 texels por unidad) → comparacion visual lado a lado → correccion (hueco de la cintura, caras traseras de los mechones).

## Limites (no reproducido)
- La imagen solo muestra el FRENTE: espalda y costados son diseño propio, no una reproduccion.
- Sin iluminacion/sombreado como la imagen; los detalles pequeños (encaje, ojo, volado del dobladillo, forma exacta del cuello) estan simplificados respecto a la imagen.
- El humo violeta y las particulas del fondo no se modelan.
- Altura 42 unidades (2,6 bloques) para conservar las proporciones de la imagen; no coincide con la hitbox actual del mod.
- No esta integrado al mod ni validado en Blockbench/Minecraft.

## v3 (3D real)
- Capucha con volumen: techo en picos, paredes laterales con forro violeta hacia la cara, pared trasera y la cara hundida dentro. Capa con panel trasero que se abre hacia atras, alas que se abren hacia adelante (escalera en x y z), hombreras escalonadas sobre los brazos, vestido con volado en tres escalones. 196 cubos, 8 texels por unidad.
