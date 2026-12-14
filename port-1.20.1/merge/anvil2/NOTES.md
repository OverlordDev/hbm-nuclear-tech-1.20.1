# Anvil recipes batch 2 — remaining construction/recycling entries

Scope: every remaining `AnvilRecipes` construction/recycling entry in the original
(`src/main/java/com/hbm/inventory/recipes/anvil/AnvilRecipes.java`, lines 141–996) whose
inputs and outputs all exist in the port. Tiers, counts, chances and ore-dictionary tags are
preserved exactly. Smithing recipes (lines 61–132) are out of scope and unchanged.

Rule applied, matching the earlier batches: a direct (ComparableStack) input needs its item or
block item registered in the port; an ore-dictionary input needs its forge tag present in the
port. Entries failing either test stay absent. New recipes are appended after all previously
ported recipes (`registerRemainingConstruction`, called last), so existing first-match lookups
in game tests keep resolving to the original entries.

Result: 42 recipes added. Construction total 47 → 89 (`TOTAL_CONSTRUCTION` in
`AnvilRecipePortGameTests`, the only line changed there).

## Added (42)

| Count | Recipe(s) | Original lines | Tier | Notes |
|---:|---|---|---|---|
| 1 | Annihilator | 174–176 | 2 | 16 stone bricks, 16 firebrick, 8 iron, 8 copper |
| 7 | Deco blocks from ingots (aluminium, beryllium, lead, red copper, steel, titanium, tungsten) | 178–185 | 1, CONSTRUCTION overlay | 1 ingot → 4 blocks; platemetal entry skipped (block absent) |
| 1 | Combination furnace | 314–320 | 2 | KEY_LOG → `minecraft:logs` tag; KEY_BRICK → `minecraft:brick` item (see Deviations) |
| 1 | Autosaw | 403–410 | 2 | incl. vacuum tubes and sawblade |
| 1 | Brick chimney | 490–496 | 2 | vanilla bricks item for `brick_block` |
| 1 | Titanium armor plate | 534–536 | 2 | `forge:bolts/steel` tag |
| 1 | AJR armor plate ×2 | 537–539 | 3 | |
| 1 | DNT armor plate | 549–551 | 7 | direct items all exist as plain items (see Deviations) |
| 13 | Stamp conversions: wire+circuit for stone/iron/steel/titanium/obsidian (10), desh plate/wire/circuit (3) | 582–603 | 1/1/2/2/2/3 | plate stamps were already ported |
| 8 | Deco recycling (titanium, red copper, tungsten, aluminium, steel, rusty steel ×8 input, lead, beryllium) | 650–657 | 1 | 4 blocks → 1 ingot |
| 6 | RBMK recycling: absorber, reflector, control, control_auto, rod_reasim, research reactor | 871–880, 881–888, 893–904, 949–959 | 4 | research reactor input is `machine_reactor_small` (see Deviations); chances kept |
| 1 | Glyphid egg recycling | 976–982 | 1 | meat ×2, meat ×1 @0.5, bone @0.75, XP bottle @0.5 |

## Skipped — discrete entries (79)

### Construction (47)

| Count | Entry | Original lines | Reason absent in port |
|---:|---|---|---|
| 1 | Platemetal from iron plate | 178 | `platemetal` block not registered |
| 1 | Depth DNT | 187–189 | `depth_brick` / `depth_dnt` absent |
| 1 | Desh motor | 212–214 | no `forge:ingots/plastic` (ANY_PLASTIC) or `forge:ingots/desh` tag |
| 6 | Rockmill, steam pump, electric pump, oil burner, electric heater, heat exchanger | 226–232, 242–257, 280–303 | outputs absent (rockmill, oilburner, electric heater, heatex); all six also need a `forge:pipes/*` tag or the ANY_PLASTIC tag, neither of which exists |
| 3 | Stirling, steel stirling, steam engine | 330–355 | output blocks absent |
| 1 | Arc welder | 388–394 | `machine_transformer` block absent |
| 1 | Industrial boiler | 396–401 | output exists; blocked only by the missing ANY_PLASTIC ingot tag |
| 1 | Thresher | 412–418 | output block absent |
| 2 | Cooling towers (small, large) | 431–443 | outputs absent; large also needs `steel_scaffold` |
| 1 | Limp wings | 445–450 | `wings_limp` item absent |
| 1 | Deuterium tower | 461–470 | output exists; needs steel pipe tag, `steel_scaffold`, and a sour-gas fluid-dict ingredient the anvil cannot express |
| 2 | Large red pylon, substation | 472–488 | outputs absent; also ANY_CONCRETE tag and scaffold absent |
| 1 | Industrial chimney | 498–505 | output and `filter_coal` exist; blocked only by the missing ANY_CONCRETE tag |
| 2 | Yellow / vitrified barrels | 507–518 | barrel blocks absent; `nuclear_waste_vitrified` item is explicitly out of scope in the waste slice |
| 1 | Open demon core | 520–525 | `demon_core_open` absent (only the closed core exists) |
| 1 | Desh plate ×4 | 527–529 | output exists; no desh ingot tag, no ANY_PLASTIC dust tag |
| 3 | HEV, lunar and fau armor plates | 540–548 | HEV: no `forge:plates/durasteel` tag; lunar: weaponsteel plate tag, starmetal ingot and magtung fine wire all absent; fau: `ingot_meteorite_forged` and desh ingot tag absent |
| 1 | Doomsday missile | 553–559 | no ANY_HARDPLASTIC ingot tag and no pu239 billet tag (items exist) |
| 4 | Quartz, lapis, diamond, emerald dust → item | 159–162 | no dust tags for these four in the port (existing absence test kept) |
| 4 | Ammo stamps (9mm, .50, desh 9mm, desh .50) | 609–612 | stamp items absent; gunmetal/weaponsteel ingot tags also absent |
| 9 | Molds 16, 17, 22–28 | 614–622 | those mold variants are not in the port's `ItemMold` list |

### Recycling (32)

| Count | Entry | Original lines | Reason absent in port |
|---:|---|---|---|
| 1 | Rare chunk ore → fragments | 636–648 | `chunk_ore` RARE item absent (all fragment outputs exist) |
| 2 | Asbestos deco, platemetal | 658–659 | `deco_asbestos` and `platemetal` blocks absent |
| 4 | Stirling / steel stirling (incl. meta-1 variants) | 677–732 | stirling blocks absent |
| 1 | Bat9000 | 733–739 | welded tcalloy plate item explicitly not ported |
| 10 | Deco computer, CRT, toasters (3), radiorecorder, tape recorder, pole top, satellite pole, filing cabinet | 741–846 | deco input blocks absent |
| 4 | Pile rods (Ra226Be, Po210Be, Zr, NU) | 848–863 | `pile_rod` output item absent (Zr/NU also lack billet tags) |
| 6 | RBMK moderator, control_mod, rod_reasim_mod, storage, rod_mod, boiler | 866–870, 887–892, 905–910, 918–922, 932–936, 937–942 | `block_graphite` absent (moderator/control_mod/rod_reasim_mod/rod_mod), `crate_steel` absent (storage), copper pipe absent (boiler) |
| 2 | Yellow / vitrified barrel recycling | 963–974 | barrel blocks absent |
| 2 | Fusion heater / hatch | 984–995 | heater block absent; both need copper/steel pipe items, which are absent |

## Skipped — loop expansions (84 counted, + ingot→plate remainder)

| Count | Loop | Original lines | Reason |
|---:|---|---|---|
| 7 | Pipe loop (iron, copper, aluminium, lead, steel, dura, rubber) | 194–199 | no autogen pipe items or `forge:pipes/*` tags in the port (`pipes_steel` is a different deprecated item) |
| 2 | Shell loop remainder (weaponsteel, saturnite) | 191–193 | shell items absent; the other four were ported earlier |
| 5 | Fine-wire loop remainder (carbon, schrabidium, zirconium, alloy, magtung) | 152–156 | fine wire items absent; the other seven were ported earlier |
| 40 | Fluid duct box/exhaust loop (5 groups × 8) | 561–571 | `fluid_duct_box` / `fluid_duct_exhaust` blocks absent (port has only the typed `fluid_duct` system) |
| 10 | Red cable box loop (5 × 2) | 573–576 | `red_cable_box` block absent |
| 20 | Siren track loop | 626–630 | `siren_track` items absent |
| remainder | Ingot→plate loop, all other materials | 143–150 | port has plate items/tags for the 7 already-ported materials only (polymer plate tag exists but there is no `forge:ingots/polymer` tag); original expansion is runtime ore-dictionary dependent and not counted |

The commented-out industrial generator recipe (original lines 420–429) is not a recipe and is
not counted. The `!enable528` branch is kept as in the earlier batches (rod and cooler were
already ported from it; the research-reactor entry joins them).

## Deviations

- `KEY_BRICK` (`ingotBrick` ore dictionary, combination furnace): the port's polymer-plate
  crafting recipe already translates this group to the direct item `minecraft:brick`
  (`plate_polymer_from_brick.json`), so the anvil entry does the same. `KEY_LOG` becomes the
  `minecraft:logs` tag, matching the earlier `KEY_PLANKS` → `minecraft:planks` translation.
- Research reactor input: the original field is `ModBlocks.reactor_research`, registered as
  `machine_reactor_small`; the port block item is `machine_reactor_small`, used here.
- The DNT armor plate is added although the fau plate *recipe* is skipped: every original
  input is a direct item reference and all three items exist as plain port items.
- `motor_desh` and welded plates: the motor_desh item exists (used as a direct output of the
  research-reactor recycling) but its construction recipe stays skipped for lack of tags;
  the bat9000 recycling stays skipped because `plate_welded_tcalloy` is not ported.
- Only the numeric constant `TOTAL_CONSTRUCTION` was changed in
  `AnvilRecipePortGameTests` (47 → 89), per the batch constraints; its descriptive comment
  still refers to the previous total.

## Verification

Deleted `run/world`, then ran `.\gradlew.bat build runGameTestServer --console=plain`:
BUILD SUCCESSFUL, all 1460 required game tests passed. Full output in `TEST_OUTPUT.txt`.
