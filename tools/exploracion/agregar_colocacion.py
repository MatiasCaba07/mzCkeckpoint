#!/usr/bin/env python3
"""Añade el bloque "placement" a los sitios de ejemplo (corre DESPUÉS de generar_sitios_*.py, desde data/mzcheckpoint/explore).
Densidades bajas a propósito. Sin "placement" un sitio es solo manual."""
import json
BOSQUE = ["#minecraft:is_forest", "#minecraft:is_taiga", "minecraft:plains", "minecraft:meadow", "minecraft:grove"]
P = {
 "mansion_alder": dict(rarity="narrativo", unique=True, min_dist=1500, max_dist=4500, max_slope=3, biomes=BOSQUE),
 "capilla_manantial": dict(rarity="narrativo", unique=True, min_dist=1200, max_dist=4000, max_slope=4, biomes=BOSQUE + ["#minecraft:is_hill", "#minecraft:is_mountain"]),
 "refugio_cartografos": dict(rarity="narrativo", unique=True, min_dist=1000, max_dist=3500, max_slope=3, sink=12, entrance=[6, 0],
                             biomes=["#minecraft:is_hill", "#minecraft:is_mountain", "#minecraft:is_taiga", "#minecraft:is_forest"]),
 "casa_de_postas": dict(rarity="secundario", unique=False, max_instances=2, cell=1500, chance=35, min_dist=600, max_slope=3,
                        biomes=["minecraft:plains", "minecraft:meadow", "minecraft:savanna", "#minecraft:is_forest"],
                        palettes=[dict(wall="minecraft:stone_bricks", floor="minecraft:spruce_planks", ceiling="minecraft:spruce_planks"),
                                  dict(wall="minecraft:cobblestone", floor="minecraft:oak_planks", ceiling="minecraft:oak_planks")]),
 "taller_herbolario": dict(rarity="secundario", unique=False, max_instances=2, cell=1800, chance=30, min_dist=600, max_slope=3, sink=12, entrance=[7, 0],
                           biomes=["#minecraft:is_forest", "#minecraft:is_taiga", "minecraft:swamp", "minecraft:plains"],
                           palettes=[dict(wall="minecraft:mossy_stone_bricks", floor="minecraft:moss_block", ceiling="minecraft:mossy_stone_bricks"),
                                     dict(wall="minecraft:stone_bricks", floor="minecraft:rooted_dirt", ceiling="minecraft:stone_bricks")]),
}
for k, v in P.items():
    f = f"sites/{k}.json"; d = json.load(open(f))
    d["placement"] = v
    json.dump(d, open(f, "w"), ensure_ascii=False, indent=1)
