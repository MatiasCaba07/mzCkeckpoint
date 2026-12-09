# Cómo compilar y qué mirar primero (ecosistema de las Mabeasts)

## Requisitos (faltan en este ZIP)
1. `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` y `libs/mzcheckpoint-1.4.0-classes.jar` (declarados `compileOnly` en `build.gradle`).
2. Red para que el wrapper descargue Gradle 9.9.3 y las dependencias de Loom/Fabric.
3. Java 21. Comando: `.\gradlew.bat clean build`

## Si hay errores de compilación, mirar primero (en este orden)
Solo el código nuevo de `ecosystem/` usa estas APIs; ninguna estaba usada en el resto del proyecto, por eso no están confirmadas:
| Archivo | Símbolo | Si falla, probar |
|---|---|---|
| EcoBlocks | `new CarpetBlock(Properties)` | `new CarpetBlock(props)` con otro constructor / usar `Block` + modelo carpet con `Shaped` como en GardenBlocks |
| EcoBlocks | `SoundType.MUD`, `SoundType.ROOTED_DIRT` | `SoundType.GRAVEL` |
| EcoBlocks | `CreativeModeTabs.NATURAL_BLOCKS` | `BUILDING_BLOCKS` (como SanctuaryBlocks) |
| EcosystemService | `Level#getBiome(BlockPos).is(TagKey / ResourceKey)` | `.value()` + `BiomeTags`, o `holder.is(...)` equivalente |
| EcosystemService | `BlockState#canSurvive(LevelReader, BlockPos)`, `isFaceSturdy(level,pos,Direction.UP)`, `hasProperty` | `isSolid()` / quitar la comprobación (solo estética) |
| EcosystemService | `Mob#getLookControl().setLookAt(Entity)` | borrar esa línea (solo el giro del Wagpig) |
| EcosystemService | `ParticleTypes.POOF`, `BlockTags.PLANKS/DOORS/FENCES/BEDS/CROPS/CANDLES`, `Blocks.DIRT_PATH/HAY_BLOCK` | quitar el nombre que falle (`humanMade` sigue funcionando con el resto) |
| EcosystemService | `BlockTags.BASE_STONE_OVERWORLD` | `BlockTags.MINEABLE_WITH_PICKAXE` |
Verificado como existente por uso previo en el proyecto: `getHeight`, `hasChunkAt`, `setBlock`, `sendParticles`, `playSound`, `getEntitiesOfClass`, `getEntities(null, AABB, pred)`, `EntityType#create(level, EntitySpawnReason.COMMAND)`, `setPos/setYRot`, `addFreshEntity`, `getNavigation().moveTo`, comandos (`Commands.hasPermission`, `sendSuccess/sendFailure`, `getPlayerOrException`).

## Pruebas sin Minecraft (ya ejecutadas aquí)
```
javac -d out src/main/java/com/mzcheckpoint/ecosystem/Eco{Model,Rules,Sites,Protection}.java tools/com/mzcheckpoint/ecosystem/EcoSim.java
java -cp out com.mzcheckpoint.ecosystem.EcoSim          # 49 OK
python3 tools/check_ecosystem_resources.py              # 12 bloques, 14 texturas, 0 problemas
python3 tools/art/gen_ecosystem_textures.py src/main/resources/assets/mzcheckpoint/textures/block   # regenera las texturas
```

## Primera prueba en juego (checklist)
1. Mundo nuevo, `/zerorealm status` (Santuario validado). Caminar por bosque/taiga: `/zeroeco` lista sitios cercanos (tipo y coordenadas); ir con `/tp`.
2. Guarida: hueco oscuro de ~3 bloques de radio, dos rastros de huellas (barro con huella arriba) que salen del borde y terminan en un árbol de corteza arañada con barro al pie.
3. Nido: borde de ramitas sobre la copa de un árbol alto o un borde de acantilado, forro de plumas negras, plumas sueltas debajo.
4. Territorio Wagpig: 3-5 rocas, tierra removida, surcos, charcos de barro de 2 bloques.
5. Eventos: acercarse 30-60 bloques: aullido lejano / plumas; con `/zerowitch scent 700` los avisos son más frecuentes y se ven partículas del rastro a ≤20 bloques.
6. Return by Death: morir cerca de un sitio y volver: los bloques siguen (no se rehacen ni se repiten), no aparecen manadas duplicadas, ~30 s sin eventos.
7. Hojas: comprobar que las hojas de un árbol con `clawed_log` no se caen con el tiempo.

## APIs sin verificar añadidas en la continuación (WhaleFinale / MapTreeFall)
`AttackBlockCallback.EVENT` y `UseBlockCallback.EVENT` (lambda que devuelve `InteractionResult`), `PlayerBlockBreakEvents.BEFORE`, `DataComponents.CUSTOM_DATA`/`CUSTOM_NAME`, `CustomData.of/contains`, `DamageSource#getDirectEntity/getEntity`, `Entity#fallDistance`, `Player#drop(ItemStack,boolean)`, `Inventory#add`, `ServerLevel#setChunkForced(int,int,boolean)`, `ServerLevel#getEntitiesOfClass`, `ParticleTypes.CRIMSON_SPORE/END_ROD/LAVA/LARGE_SMOKE`, `SoundEvents.WARDEN_HEARTBEAT/AMETHYST_BLOCK_CHIME`, `DamageSources#generic/genericKill`. Si alguno no compila, ajustar solo esa línea.

## Cinemáticas — APIs 1.21.11 sin verificar (nuevas)
`ModelPart.visible` / `ModelPart.y` (campos públicos) en LeviathanModel.assemble · `GuiGraphics.pose().pushMatrix()/popMatrix()/translate()/scale()` (Matrix3x2fStack) en SceneClient · `Registry.register(SOUND_EVENT)`/`SoundEvent.createVariableRangeEvent` en WhaleSounds · `PayloadTypeRegistry.playS2C().register` + `ServerPlayNetworking.canSend/send` con `SceneCamPayload` · `RegistryFriendlyByteBuf.writeUtf/readUtf/writeFloat/writeByte` · `MinecraftServer.getTickCount()` · `ParticleTypes.FLASH` · `Level#clip(ClipContext)` desde el cliente · `Commands.argument(..., StringArgumentType.word())`.
