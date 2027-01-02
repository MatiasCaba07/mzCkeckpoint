#!/usr/bin/env python3
"""Data of the Mabeasts added after the first batch: drops, items, recipes, names, subtitles and Encyclopedia sheets (writes BeastSheets.java,
adds catalog, soul and NPC entries). Run from the project root after gen_beast_sounds.py (reads its subtitles). Safe to run again."""
import json, random
from PIL import Image, ImageDraw

A = "src/main/resources/assets/mzcheckpoint"; D = "src/main/resources/data/mzcheckpoint"; J = "src/main/java/com/mzcheckpoint"

# id: (es name, en name, sight radius, [(item, min, max)], [summary, behaviour, habitat, abilities, data])
BEASTS = {
 "horned_mouse": ("Ratón de un cuerno", "One-Horned Mouse", 12, [("minecraft:bone_meal", 0, 1)], [
  "Roedor pequeño con un cuerno en la frente. Inofensivo.",
  "Anda en grupos y huye de las personas y de los Wolgarm.",
  "Llanuras y bosques.",
  "Es muy rápido para su tamaño.",
  "Vida 4. Botín: a veces harina de hueso."]),
 "possum": ("Possum", "Possum", 16, [("minecraft:rabbit_hide", 0, 2)], [
  "Criatura pequeña de pelaje gris que se infla cuando se siente amenazada.",
  "No persigue a nadie. Si te acercas demasiado se infla temblando; si no retrocedes, suelta el aire de golpe.",
  "Bosques, en grupos.",
  "El estallido de aire empuja y hace poco daño. Retrocede al verlo crecer.",
  "Vida 10 · Daño 2. Botín: piel de conejo."]),
 "benescy": ("Benescy", "Benescy", 20, [("minecraft:gunpowder", 1, 2)], [
  "Criatura redonda de cuero oscuro con manchas que brillan y púas en el lomo.",
  "No persigue. Cuando te acercas sisea, humea y se hincha; si te alejas, se calma.",
  "Bosque oscuro y bosques ventosos.",
  "Explota y muere. La explosión hiere, pero nunca rompe bloques.",
  "Vida 8 · Daño de la explosión 8. Botín: pólvora (solo si la matas antes de que estalle)."]),
 "courtesan_bear": ("Oso cortesano (Oiranguma)", "Courtesan Bear (Oiranguma)", 20, [("mzcheckpoint:courtesan_flower", 1, 3), ("minecraft:leather", 1, 2)], [
  "Mabeast con forma de oso de pelaje negro que se para en dos patas, con antebrazos enormes cubiertos de musgo y flores parásitas, con un cuerno pequeño y garras como mazas.",
  "Se queda ovillado e inmóvil entre las flores. Ataca a quien se le acerca demasiado.",
  "Bosques floridos, praderas, cerezos y bosque oscuro.",
  "Camuflaje: parece un arbusto en flor. Fíjate en el cuerno.",
  "Vida 90 · Daño 10 · Armadura 5. Botín: flor parásita y cuero."]),
 "abonsconda": ("Abonsconda", "Abonsconda", 16, [("mzcheckpoint:abonsconda_scale", 1, 2), ("minecraft:spider_eye", 0, 1)], [
  "Serpiente de dos cabezas y escamas verde oscuro.",
  "Acecha pegada al suelo, se queda quieta si la miras y se lanza de cerca.",
  "Pantanos, manglares y cuevas húmedas.",
  "Muerde y se retira para volver a acechar.",
  "Vida 22 · Daño 4. Botín: escama de Abonsconda y a veces ojo de araña."]),
 "misfortune_bird": ("Ave del infortunio", "Misfortune Bird", 24, [("minecraft:feather", 1, 2), ("minecraft:ink_sac", 0, 1)], [
  "Ave oscura de cresta roja y ojos encendidos.",
  "Vigila a distancia. Si alguien se acerca, da la voz de alarma y se aleja en un vuelo corto.",
  "Llanuras, pantanos, colinas ventosas y bosque oscuro.",
  "Vuelos cortos y llamadas de alerta.",
  "Vida 8. Botín: plumas y a veces tinta."]),
 "horned_wolf": ('Lobo cornudo', 'Horned Wolf', 20, [('minecraft:bone', 1, 2), ('minecraft:leather', 0, 1)], [
  "Especie propia de ZeroCheckpoint. " + 'Lobo de montaña robusto, de pelaje gris y cuernos curvos.',
  'Caza en manada: si hieres a uno, acuden los demás.',
  'Colinas ventosas, picos de piedra y taiga, en la oscuridad.',
  'Ataque en grupo.',
  'Vida 30 · Daño 6. Botín: huesos y cuero.']),
 "thorn_deer": ('Ciervo de espinas', 'Thorn Deer', 20, [('minecraft:leather', 1, 3), ('minecraft:stick', 1, 3)], [
  "Especie propia de ZeroCheckpoint. " + 'Ciervo de astas irregulares, placas en el lomo y hojas entre el pelaje.',
  'Defiende su territorio: avisa antes de embestir y no se aleja de su zona.',
  'Bosques y taiga, en la oscuridad.',
  'Embestida.',
  'Vida 30 · Daño 6. Botín: cuero y palos.']),
 "frost_fox": ('Zorro de escarcha', 'Frost Fox', 20, [('minecraft:snowball', 1, 3), ('minecraft:rabbit_hide', 0, 1)], [
  "Especie propia de ZeroCheckpoint. " + 'Zorro blanco y gris de cola abundante y un cuerno pequeño. Inofensivo.',
  'Huye de las personas.',
  'Regiones nevadas.',
  'Muy veloz.',
  'Vida 12. Botín: bolas de nieve y piel de conejo.']),
 "swamp_toad": ('Sapo de pantano', 'Swamp Toad', 20, [('minecraft:slime_ball', 0, 2)], [
  "Especie propia de ZeroCheckpoint. " + 'Sapo grande de piel rugosa, ojos saltones y un cuerno.',
  'Se queda quieto y salta sobre lo que se acerca.',
  'Pantanos y manglares, en la oscuridad.',
  'Salto de emboscada. No se ahoga.',
  'Vida 18 · Daño 4. Botín: bolas de slime.']),
 "borer_mole": ('Topo perforador', 'Borer Mole', 20, [('minecraft:raw_iron', 0, 2), ('minecraft:leather', 0, 1)], [
  "Especie propia de ZeroCheckpoint. " + 'Topo musculoso de hocico reforzado y garras como palas.',
  'Avanza bajo tierra, donde no se le ve, y sale junto a su presa. No rompe bloques.',
  'Cuevas y colinas ventosas.',
  'Vigila la tierra que salta: por ahí viene.',
  'Vida 24 · Daño 5. Botín: a veces hierro en bruto y cuero.']),
 "river_biter": ('Mordedor de río', 'River Biter', 20, [('minecraft:cod', 1, 2), ('minecraft:leather', 0, 2)], [
  "Especie propia de ZeroCheckpoint. " + 'Cazador anfibio alargado, con cresta y hocico lleno de dientes.',
  'Acecha en el agua y se lanza sobre la orilla.',
  'Ríos, de noche.',
  'No se ahoga.',
  'Vida 32 · Daño 7. Botín: pescado y cuero.']),
 "lake_turtle": ('Tortuga de lago', 'Lake Turtle', 20, [('minecraft:turtle_scute', 0, 1), ('minecraft:seagrass', 1, 3)], [
  "Especie propia de ZeroCheckpoint. " + 'Tortuga enorme con caparazón lleno de púas y musgo.',
  'Tranquila de lejos; avisa y muerde si te quedas cerca.',
  'Lagunas de llanuras, bosques y pantanos.',
  'Armadura muy gruesa. No se ahoga.',
  'Vida 45 · Daño 6 · Armadura 12. Botín: a veces escudo de tortuga.']),
 "plains_runner": ('Corredor de las llanuras', 'Plains Runner', 20, [('minecraft:feather', 1, 3), ('minecraft:chicken', 1, 2)], [
  "Especie propia de ZeroCheckpoint. " + 'Depredador de dos patas, cresta roja y cola de contrapeso.',
  'Persigue a toda velocidad; si la caza se alarga, desiste.',
  'Llanuras y sabanas, en la oscuridad.',
  'Gran velocidad.',
  'Vida 28 · Daño 6. Botín: plumas y carne.']),
 "cliff_stalker": ('Acechador de riscos', 'Cliff Stalker', 20, [('minecraft:phantom_membrane', 0, 1), ('minecraft:bone', 0, 2)], [
  "Especie propia de ZeroCheckpoint. " + 'Bestia alada de los riscos, de piel como piedra y cuernos en el hocico.',
  'Acecha desde lo alto y salta sobre su presa.',
  'Picos y costas de piedra, en la oscuridad.',
  'No sufre daño por caídas.',
  'Vida 30 · Daño 6. Botín: a veces membrana.']),
 "ruin_lizard": ('Lagarto de las ruinas', 'Ruin Lizard', 20, [('minecraft:flint', 1, 2)], [
  "Especie propia de ZeroCheckpoint. " + 'Lagarto cubierto de placas que parecen escombros.',
  'Inmóvil se confunde con ruinas; ataca a quien se acerca demasiado.',
  'Selvas y tierras yermas, en la oscuridad.',
  'Camuflaje.',
  'Vida 24 · Daño 5 · Armadura 6. Botín: pedernal.']),
 "root_beetle": ('Escarabajo de raíz', 'Root Beetle', 20, [('mzcheckpoint:root_carapace', 1, 1)], [
  "Especie propia de ZeroCheckpoint. " + 'Escarabajo gigante de los bosques antiguos, con hongos en el caparazón.',
  'Lento y territorial.',
  'Taiga antigua y bosque oscuro.',
  'Muy resistente al daño y al empuje.',
  'Vida 50 · Daño 7 · Armadura 10. Botín: caparazón de raíz (escudo).']),
 "cave_spider": ('Araña de las cavernas', 'Cavern Spider', 20, [('minecraft:string', 1, 3), ('minecraft:spider_eye', 0, 1)], [
  "Especie propia de ZeroCheckpoint. " + 'Araña de patas largas con un cuerno en el centro.',
  'Caza en grupo y trepa paredes.',
  'Cuevas.',
  'Trepa.',
  'Vida 20 · Daño 4. Botín: hilo y ojo de araña.']),
 "ember_salamander": ('Salamandra de brasas', 'Ember Salamander', 20, [('mzcheckpoint:ember_gland', 0, 2)], [
  "Especie propia de ZeroCheckpoint. " + 'Salamandra de piel como basalto con grietas encendidas.',
  'Ataca en grupo.',
  'Deltas de basalto del Nether.',
  'Inmune al fuego; su mordida prende fuego.',
  'Vida 28 · Daño 5. Botín: glándula de brasas (cargas de fuego).']),
 "ash_crow": ('Cuervo de ceniza', 'Ash Crow', 20, [('minecraft:feather', 1, 3)], [
  "Especie propia de ZeroCheckpoint. " + 'Cuervo grande de plumas cenicientas con un cuerno en la frente.',
  'Vigila; da la alarma y vuela lejos si te acercas.',
  'Bosque oscuro, taiga y tierras yermas.',
  'Vuelos cortos.',
  'Vida 14. Botín: plumas.']),
 "sandworm": ("Gusano de arena (Sunamimizu)", "Sandworm (Sunamimizu)", 32, [("minecraft:leather", 2, 5), ("minecraft:sandstone", 1, 3)], [
  "Mabeast de las dunas de Augria: un gusano enorme, sin ojos y sin huesos.",
  "Percibe las vibraciones: agachado casi no te detecta. Avanza bajo la arena.",
  "Desiertos.",
  "Al alzarse marca un círculo en la arena y baja la boca sobre él: sal antes. No rompe bloques.",
  "Vida 300 · Daño 16. Botín: cuero y arenisca."]),
 "feathered_mole": ("Topo emplumado (Hanemogura)", "Feathered Mole (Hanemogura)", 32, [("minecraft:feather", 3, 8), ("minecraft:bone", 1, 3)], [
  "Mabeast excavador con muchas extremidades parecidas a alas. No es un dragón.",
  "Se acerca bajo tierra y emerge junto a su presa.",
  "Desiertos.",
  "Su cabeza es casi todo cuerno: si se lo rompes atacando de frente, muere.",
  "Vida 60 · Daño 8. Botín: plumas y huesos."]),
 "hungry_horse_king": ("Rey Caballo Hambriento (Gabaō)", "Hungry Horse King (Gabaō)", 40, [("mzcheckpoint:ember_gland", 3, 6), ("minecraft:bone", 4, 9)], [
  "Mabeast gigantesco de Augria: cuerno en lugar de cabeza, sin ojos y con la boca en el torso.",
  "Percibe sonidos y vibraciones. Agáchate y aléjate.",
  "Desiertos. Muy raro.",
  "Lo rodean pequeñas llamas, sus golpes prenden fuego y se regenera mientras no esté en llamas.",
  "Vida 180 · Daño 14. Botín: glándulas de brasas y huesos."]),
 "great_rabbit": ("Gran Conejo (Oosagi)", "Great Rabbit (Oousagi)", 16, [("minecraft:rabbit", 0, 1)], [
  "Una de las tres grandes mabestias: no es un conejo gigante, es un enjambre de conejos blancos con un cuerno.",
  "Siempre tiene hambre. Ataca a personas y animales y se sigue dividiendo mientras haya presas.",
  "No aparece por sí solo.",
  "Cuantos más queden vivos, más habrá. Nunca más de 24 a la vez.",
  "Vida 3 · Daño 2 cada uno."]),
 "crimson_scorpion": ("Escorpión Carmesí", "Crimson Scorpion", 40, [("minecraft:spider_eye", 2, 5), ("minecraft:glowstone_dust", 3, 8)], [
  "Escorpión gigantesco de coraza oscura y articulaciones encendidas, ligado a Shaula.",
  "Dispara una aguja de luz a distancia: primero traza la línea. Apártate.",
  "No aparece por sí solo.",
  "Su aguijón y sus agujas envenenan.",
  "Vida 260 · Daño 12. Botín: ojos de araña y polvo de piedra luminosa."]),
 "coffin_centipede": ("Ciempiés Ataúd", "Coffin Centipede", 24, [("minecraft:string", 2, 4), ("minecraft:bone", 1, 3)], [
  "Mabestia de muchas patas que carga el ataúd de Daphne.",
  "No ataca si la dejan en paz.",
  "No aparece por sí sola.",
  "Coraza dura.",
  "Vida 80 · Daño 6. Botín: hilo y huesos."]),
 "black_serpent": ("Serpiente Negra", "Black Serpent", 12, [], [
  "Una de las tres grandes mabestias. Nadie la ha visto: solo se la oye arrastrarse.",
  "No se puede combatir. Donde pasa quedan la enfermedad y una sombra negra: aléjate.",
  "No aparece por sí sola.",
  "Envenena y enferma a quien se acerque.",
  "Se retira sola a los pocos minutos."]),
}

# id: (es, en, lore es, lore en, colour, shape, recipe ingredients, result, count)
ITEMS = {
 "ember_gland": ("Glándula de brasas", "Ember Gland", "Todavía está tibia.", "It is still warm.", (236, 110, 30), "gem", ["mzcheckpoint:ember_gland", "minecraft:coal"], "minecraft:fire_charge", 3),
 "root_carapace": ("Caparazón de raíz", "Root Carapace", "Duro como el hierro.", "As hard as iron.", (82, 104, 68), "scale", ["mzcheckpoint:root_carapace"] + ["#minecraft:planks"] * 6, "minecraft:shield", 1),
 "courtesan_flower": ("Flor parásita", "Parasite Flower", "Crecía sobre un Oiranguma.", "It grew on an Oiranguma.", (232, 108, 162), "flower",
                      ["mzcheckpoint:courtesan_flower"], "minecraft:magenta_dye", 3),
 "abonsconda_scale": ("Escama de Abonsconda", "Abonsconda Scale", "Dura y flexible.", "Hard and flexible.", (70, 112, 96), "scale",
                      ["mzcheckpoint:abonsconda_scale"] * 3, "minecraft:turtle_scute", 1),
}

def jdump(path, o):
    json.dump(o, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)

def icon(name, col, shape):
    im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im); edge = tuple(int(c * 0.45) for c in col) + (255,); light = tuple(min(255, int(c * 1.3)) for c in col) + (255,)
    if shape == "flower":
        for x, y in ((8, 4), (4, 7), (12, 7), (6, 11), (10, 11)):
            d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=col + (255,), outline=edge)
        d.ellipse([6, 6, 10, 10], fill=(250, 204, 60, 255), outline=(150, 110, 20, 255))
    elif shape == "scale":
        d.polygon([(8, 1), (13, 5), (12, 11), (8, 14), (4, 11), (3, 5)], fill=col + (255,), outline=edge); d.line([(8, 3), (8, 12)], fill=light); d.line([(5, 6), (7, 8)], fill=light)
    elif shape == "claw":
        d.polygon([(2, 14), (5, 8), (9, 4), (14, 2), (12, 7), (8, 11)], fill=col + (255,), outline=edge); d.line([(5, 11), (12, 4)], fill=light)
    elif shape == "pelt":
        d.polygon([(2, 2), (6, 3), (10, 3), (14, 2), (12, 6), (12, 10), (14, 14), (10, 12), (6, 12), (2, 14), (4, 10), (4, 6)], fill=col + (255,), outline=edge)
        r = random.Random(name)
        for _ in range(26):
            im.putpixel((r.randint(5, 10), r.randint(4, 11)), r.choice([edge, light]))
    else:   # gem
        d.polygon([(8, 1), (13, 7), (8, 15), (3, 7)], fill=col + (255,), outline=edge); d.line([(8, 3), (5, 7)], fill=light)
    im.save(f"{A}/textures/item/{name}.png")

def add_lang(lang, add):
    p = f"{A}/lang/{lang}.json"; s = open(p, encoding="utf-8").read().rstrip(); old = json.loads(s)
    new = {k: v for k, v in add.items() if k not in old}
    if new:
        body = ",\n".join(f"  {json.dumps(k)}: {json.dumps(v, ensure_ascii=False)}" for k, v in new.items())
        open(p, "w", encoding="utf-8").write(s[:-1].rstrip() + ",\n" + body + "\n}\n")

def edit_once(p, anchor, addition, marker):
    s = open(p, encoding="utf-8").read()
    if marker not in s:
        assert anchor in s, (p, anchor)
        open(p, "w", encoding="utf-8").write(s.replace(anchor, anchor + addition, 1))

def main():
    es, en = {}, {}
    for i, (nes, nen, les, len_, col, shape, ing, res, count) in ITEMS.items():
        icon(i, col, shape)
        jdump(f"{A}/items/{i}.json", {"model": {"type": "minecraft:model", "model": f"mzcheckpoint:item/{i}"}})
        jdump(f"{A}/models/item/{i}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mzcheckpoint:item/{i}"}})
        jdump(f"{D}/recipe/{res.split(':')[1]}_from_{i}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ing, "result": {"id": res, "count": count}})
        es[f"item.mzcheckpoint.{i}"], en[f"item.mzcheckpoint.{i}"] = nes, nen
        es[f"item.mzcheckpoint.{i}.lore"], en[f"item.mzcheckpoint.{i}.lore"] = les, len_
    for i, (nes, nen, _, drops, _) in BEASTS.items():
        jdump(f"{D}/loot_table/entities/{i}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]} for item, lo, hi in drops]})
        es[f"entity.mzcheckpoint.{i}"], en[f"entity.mzcheckpoint.{i}"] = nes, nen
    for k, v in json.load(open("/tmp/beast_subs.json", encoding="utf-8")).items():
        es[k] = v; en[k] = k.split(".")[-2].replace("_", " ").title() + " " + {"ambient": "calls", "alert": "warns", "attack": "attacks", "hurt": "is hurt", "death": "dies", "step": "steps", "throw": "throws snow"}[k.split(".")[-1]]
    add_lang("es_es", es); add_lang("en_us", en)
    q = lambda s: json.dumps(s, ensure_ascii=False)
    lines = [f'        EncyclopediaSheets.put("bestiary/{i}", "{i}", {r},\n' + ",\n".join("            " + q(t) for t in tabs) + ");" for i, (_, _, r, _, tabs) in BEASTS.items()]
    open(f"{J}/encyclopedia/BeastSheets.java", "w", encoding="utf-8").write(
        "package com.mzcheckpoint.encyclopedia;\n\n/** Generated by tools/art/gen_beast_data.py: do not edit by hand. */\nfinal class BeastSheets {\n    private BeastSheets() { }\n\n"
        "    static void register() {\n" + "\n".join(lines) + "\n    }\n}\n")
    p = f"{J}/encyclopedia/EncyclopediaSheets.java"
    s = open(p, encoding="utf-8").read().replace("private static void put(String id, String model, int radius,", "static void put(String id, String model, int radius,")
    open(p, "w", encoding="utf-8").write(s)
    edit_once(p, "    static {\n        put(\"bestiary/wolgarm\"", "", "BeastSheets.register();")
    s = open(p, encoding="utf-8").read()
    if "BeastSheets.register();" not in s:
        open(p, "w", encoding="utf-8").write(s.replace('    static {\n        put("bestiary/wolgarm"', '    static {\n        BeastSheets.register();\n        put("bestiary/wolgarm"', 1))
    for i, (nes, *_) in BEASTS.items():
        edit_once(f"{J}/encyclopedia/EncyclopediaCatalog.java", '{"snow_blight", "Snow Blight"},', f' {{"{i}", {q(nes)}}},', f'{{"{i}",')
        edit_once(f"{J}/soul/SoulModel.java", '"orthrus", "snow_blight"', f', "{i}"', f'"{i}"')
        edit_once(f"{J}/npc/NpcService.java", '"orthrus", "snow_blight"', f', "{i}"', f'"{i}"')

if __name__ == "__main__":
    main()
