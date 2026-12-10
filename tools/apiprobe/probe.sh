#!/usr/bin/env bash
# Sonda TEMPORAL de APIs: imprime las firmas reales (javap) de las clases de classes.txt para no usar APIs "sin verificar".
set -u
cd "$(dirname "$0")/../.."
JARS=$(find ~/.gradle/caches/fabric-loom -name '*.jar' -size +5M 2>/dev/null | grep -viE 'sources|intermediary-merged|\.tmp' | tr '\n' ':')
FAB=$(find ~/.gradle/caches/modules-2 -name 'fabric-rendering-v1*.jar' ! -name '*sources*' 2>/dev/null | head -1)
echo "== jars de Loom:"; echo "$JARS" | tr ':' '\n' | head -20
echo "== fabric rendering: $FAB"
[ -n "$FAB" ] && unzip -l "$FAB" | grep -E 'Event|Level|World' | awk '{print $4}' | head -40
CP="$JARS$FAB"
while read -r c; do
  [ -z "$c" ] && continue
  echo; echo "######## $c"
  javap -p -cp "$CP" "$c" 2>&1 | head -150
done < tools/apiprobe/classes.txt
echo; echo "######## ParticleTypes (campos de polvo/violeta)"; javap -p -cp "$CP" net.minecraft.core.particles.ParticleTypes 2>&1 | grep -E "DUST|PORTAL|ELECTRIC|END_ROD|FLASH|GLOW|SONIC|TRIAL"
echo "######## RenderPipelines"; javap -p -cp "$CP" net.minecraft.client.renderer.RenderPipelines 2>&1 | grep -iE "beacon|beam|eyes|entity|translucent|lightning|glint" | head -30
