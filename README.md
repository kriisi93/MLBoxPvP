# MLBoxPvP — Bánya NPC Bolt & Bánya-Mob Plugin (1.21.8 – 26.4)

Letisztult, nulla felesleges sallangot tartalmazó **BoxPvP** plugin **Paper / Purpur / Folia 1.21.8 – 26.4** szerverekre, teljes **HEX szín (`&#RRGGBB`, `#RRGGBB`, `<gradient>`)** támogatással és átlátható, szortírozott konfigurációkkal.

## Fő funkciók
1. **Bánya-specifikus NPC-k és 2 lépcsős GUI Bolt:**
   - `/mlbox npc spawn <bánya>` (pl. `lapis`, `coal`, `diamond`)
   - Jobb klikkre megnyílik a bánya kategória-menüje (**Kardok**, **Szettek & Páncélok**, **Csákányok**), azon belül pedig a nyersanyag-igény (pl. `64x Lapis Lazuli`, zöld/piros élő státusszal).
   - Saját csere hozzáadása 1 paranccsal a szerverről:
     `/mlbox trade add <bánya> <swords|armor|pickaxes> <id> <mennyiség> [ár_material]`
     *(Fő kéz = jutalom tárgy minden enchanttal/névvel/lore-ral, Másodkéz vagy `[ár_material]` = ár!)*
2. **Bányászásra spawnoló, élő HP-s Bánya-Mobok:**
   - Megadott számú kiütött bánya-blokk után lespawnol a bánya őrző mobja (alapból `20 HP`, feje felett élőben frissülő `❤ 14/20` kijelzővel), és megöléskor a bánya nyersanyagát dobja (pl. `10-20x Lapis Lazuli`).
   - Minden érték szerkeszthető `mines.yml`-ben **és** parancsokkal:
     - `/mlbox mob set lapis blocks 20`
     - `/mlbox mob set lapis hp 20`
     - `/mlbox mob set lapis drop LAPIS_LAZULI`
     - `/mlbox mob set lapis min 10` / `max 20`
     - `/mlbox mob set lapis name &#3b82f6&lLapis Őrző`
     - `/mlbox mob spawn lapis`

## Fordítás
```bash
gradle clean test jar
```
Kész fájl: `build/libs/MLBoxPvP-1.0.0.jar`
