# Power3 merge notes

## Integration

- `com.hbm.port.block.power3.Power3Registration` subscribes to `FMLConstructModEvent`. Its synchronized `register(IEventBus)` guard also permits an explicit call during central integration. This slice requires no `HbmPort` change.
- Merge each `lang_<code>.json` object into `src/main/resources/assets/hbm/lang/<code>.json`. Each fragment includes nine block names, two bus tooltip lines and `death.attack.electricity`. Check for a duplicate death key if another slice adds electricity damage.
- Add `#hbm:power3_mineable` to `data/minecraft/tags/blocks/mineable/pickaxe.json` during integration. The isolated tag lists all nine blocks. Until merged, ordinary pickaxes lack this tag association for correct-tool harvesting. The drop tests exercise the loot tables directly.
- Copper, charger, meteor and Tesla use the port's Functional Blocks tab. The original hid the bus and the other four capacitor tiers. All nine have matching block items and self-drop loot tables with the vanilla explosion survival condition.

## Block behavior

`ModBlocks.java` lines 1579, 1842–1847, 2082 and 2085 supply the registration values. All nine use stone sound and zero block light. Strength below gives hardness and the original resistance argument, passed directly to 1.20.1 `strength`. The two Minecraft versions calculate explosions differently. Collision occupies a full cube except for the charger.

| ID | Port class | Strength | Behavior and HE |
| --- | --- | --- | --- |
| `capacitor_bus` | `Capacitor.Bus` / `Connector` | 5 / 10 | Piston placement, output texture and connection on one face, no storage or transfer |
| `capacitor_copper` | `Capacitor` | 5 / 10 | 1,000,000 nominal |
| `capacitor_gold` | `Capacitor` | 5 / 10 | 5,000,000 nominal |
| `capacitor_niobium` | `Capacitor` | 5 / 10 | 25,000,000 nominal |
| `capacitor_tantalium` | `Capacitor` | 5 / 10 | 150,000,000 nominal |
| `capacitor_schrabidate` | `Capacitor` | 5 / 10 | 50,000,000,000 nominal |
| `charger` | `Charger` / `Station` | 5 / 10 | Rear input, 20-tick extension, dynamic demand, zero stored HE |
| `meteor_battery` | `Block` with `ItemBlockLore` text | 15 / 360 | Fixed vertical pillar, passive, detected only by a Tesla immediately above |
| `tesla` | `Tesla` / `Coil` | 5 / 10 | Six inputs, 100,000 HE capacity, 5,000 HE per powered tick, radius 10 |

`MachineCapacitor` discards its power parameter. The five clicked-face models keep that number in `nominal` for traceability. They have no block entity, rate, persistent energy, GUI or network behavior. `MachineCapacitorBus` implements only the connection test. Its port uses a stateless block entity because the port inspects block entities for `IEnergyConnector`. The legacy tooltip mentions chaining, but the original class implements no forwarding.

`TileEntityCharger` scans the lower half of its block. Its rear-mounted box is 6 × 8 × 4 sixteenths, starting at Y = 4/16. It faces the placer. For each player it inspects the main hand, feet, legs, chest and head in order. Each battery requests the smaller of missing charge and charge rate. After warmup each receives at most `max(remaining / 5, 1)` HE, recalculated sequentially. The original one-HE minimum also applies if an earlier slot exhausted a small offer. The station returns the remainder. It has no inventory or GUI. The four-tick operation tail, piston sounds, hiss and magic critical particles follow the tile code.

`TileEntityTesla` refills from the pillar before paying the tick cost even with no targets. It tests line of sight and distance from `(x + 0.5, y + 1.75, z + 0.5)` to body centers. Damage is `clamp(maxHealth * 0.5, 3, 20) / candidateCount`. The original divisor includes every living entity in the initial AABB, including blocked and exempt candidates. Ocelots are skipped, creepers become charged, and players wearing four qualifying Faraday pieces take no damage. Electricity bypasses armor, resistance and enchantments through a local damage source. The existing sound catalog supplies `weapon.tesla` on successful damage.

## Mapping and limitations

- `UniNodespace` discovers adjacent `IEnergyReceiver` instances and `PowerNet` offers HE according to free capacity and receiver speed. This replaces the original explicit `TilePort` updates. Demand and transfer timing follow the port network tick order.
- `PowerReceiver` retains `muffled` and `tilted`. Tesla also preserves the empty `items` list and optional `name`. The original saves no coil HE, targets, charger demand, players or animation state. Forge block entity updates send targets and extension progress to chunk watchers in place of the old 100/50-block broadcasts. The station sends progress changes and a settling update.
- The port lacks the three original crab classes. Registry IDs `hbm:entity_taint_crab`, `hbm:entity_tesla_crab` and `hbm:entity_cyber_crab` select healing by 15, healing by 10 and immunity respectively when available. `ArmorUtil` name matching and positive `hfr_cladding` are supported. The missing legacy armor modification inventory cannot supply cladding. Line of sight uses the modern collider ray with fluids ignored.
- `CraftingManager.java` lines 709 and 840–841 provide Tesla (`CCC/PIP/WTW`) and both vertical charger recipes. Glowstone dust, steel ingot and copper coil make one. Glowstone block, steel block and copper torus make 16. Tesla uses copper coils, any plastic ingots, iron, planks and a transformer. Ore dictionary inputs use port tags. No capacitor or bus recipe exists in the original. The meteor recipe at line 377 (`MSM/MWM/MSM`, polished meteor, starmetal blocks, fine schrabidium wire) is omitted because `SA326.wireFine()` is unavailable.
- All 31 PNGs match original texture bytes. `charger_model.png` and `tesla_model.png` come from `textures/models/machines/charger.png` and `textures/models/tesla.png`. Forge OBJ meshes use converted origins, axes and materials. `RenderCapacitor`, `RenderCharger`, `RenderTesla` and `BeamPronter` provide the part transforms and beam parameters. Forge shading, item transforms and lightning blending may differ from legacy OpenGL. The full-bright amber lamp uses tinted white concrete at a fixed UV in place of untextured geometry. Headless verification checks data and server behavior. Client appearance has not been visually inspected.
- English fallback covers all French names and death text, Polish schrabidate, Russian bus and non-copper capacitor names, and French and Japanese bus descriptions. The original English left-shift prompt and meteor lore are literal strings.

## Verification

From `port-1.20.1`, remove `run/world` and run `.\gradlew.bat build runGameTestServer --console=plain`. See `TEST_OUTPUT.txt` for the recorded result. The ten `Power3GameTests` cover registration and drops, nominal tiers, bus faces, station bounds and input, warmup and slot distribution, coil power and NBT, meteor refill, Faraday checks and damage, shock targets, and crafting.
