# Pneumatic Storage Network for Forge 1.20.1

`com.hbm.port.block.pneumatic.PneumaticRegistration.register(IEventBus)` registers the blocks, items, shared entity and menu types, terminal messages and Functional Blocks entries. The guarded construct event calls it automatically. The client subscriber registers the screens and renderer.

## Merge steps

Merge the 13 entries in each `lang_<code>.json` into the corresponding `assets/hbm/lang/<code>.json`. French, Italian and Polish use the English fallback because their original files lack these keys. The other seven locales use the original values.

Include `#hbm:pneumatic1_mineable` in `minecraft:mineable/pickaxe` when combining the slice tags. All seven blocks require a correct tool. The slice tag by itself does not grant pickaxe drops.

## Block behavior

All names below use the `hbm` namespace. All seven use `PneumaticEntity`, `PneumaticMenu` and `PneumaticScreen`, selected by `PneumaticRegistration.Kind`. Strength lists hardness and explosion resistance. Pipe sounds use volume and pitch 0.85 each except for the paintable tube, which uses stone.

| Block | Block class and kind | Strength | Behavior |
|---|---|---|---|
| `pneumatic_tube` | `PneumaticBlock.Tube` / `TUBE` | 2 / 10 | Core spans 5/16 to 11/16 on each axis. Six possible arms. Configured inventory ports extend the outline. 15 ghost filters. |
| `pneumatic_tube_paintable` | `PneumaticBlock` / `PAINT` | 5 / 10 | Full cube with the same transport and filters. Copies a solid block's default state except grass and itself. Hand drill clears paint. Defuser toggles the overlay. |
| `pneumatic_storage_access` | `PneumaticBlock.Access` / `ACCESS` | 5 / 10 | Six facings. 48 virtual entries in 8 columns by 6 rows. Menu range 15 blocks. |
| `pneumatic_storage_clutter` | `PneumaticBlock` / `CLUTTER` | 5 / 10 | 54 slots in 9 columns by 6 rows. Uses normal item limits up to 64. Fills matching stacks before empty slots. |
| `pneumatic_storage_exporter` | `PneumaticBlock` / `EXPORTER` | 5 / 10 | 9 ghost requests and 9 extract-only outputs. Rising redstone edge by default or continuous. Partial, exact stack or whole request. Failed slots wait 10 ticks. Forced requests bypass delays. |
| `pneumatic_storage_importer` | `PneumaticBlock` / `IMPORTER` | 5 / 10 | 9 insert-only automation slots. Initial delay 1 tick. Offers the entire eligible stack and waits 100 ticks after zero acceptance. |
| `pneumatic_storage_mono` | `PneumaticBlock` / `MONO` | 5 / 10 | 3 manually assigned types, 100,000 items each. A type stays locked while its count is positive. Each menu count uses two 16-bit fields. |

## Air and transport

Both storage types and sending tubes hold 4,000 mB of typed AIR. Pressure starts at 1 PU. Settings 1 through 5 give ranges of 10, 25, 100, 250 and 1,000 blocks respectively. Changing pressure clears the tank. Storage requires positive fill and consumes `floor(fill * 9 / 4000) + 1` mB each active tick. Storage range is measured from the requesting machine. Tube range is measured between inventories.

Use the screwdriver to cycle the source and shift-screwdriver to cycle the destination. The ports cannot share a face. Sending tubes accept AIR on other faces at `clamp((4000 - fill) / 25, 1, 100)`. The default stops sending under redstone power. A staggered attempt runs every 5 ticks, tries up to 5 receivers and spends 50 mB on success. Mass budget is 64, with `max(1, 64 / maxStackSize)` per item. The sound cooldown is 20 ticks, volume 0.25 and pitch 0.9 to 1.1. The autocrafter accepts one item per destination slot per insertion pass.

Source order is forward, reverse or random. Receiver order is round robin or random. Both ends apply their filters, initially blacklists. Right-click cycles matching modes including exact, wildcard, bedrock grade where applicable and item tags. No separate dye channel was found in the source.

## Menus, drops and crafting

The access screen measures 210 by 251 pixels. The 176 by 251 panel starts at x=34. The sidebar is 32 by 122. The grid begins at (42,17) and inventory rows start at y=169 with hotbar y=227. The other menus use a 12-block range. The terminal supports scrolling, search, tooltip search, default focus and sorting by count, ID, localized name or internal name. Left-click transfers a stack, right-click transfers one and shift-click moves between storage and player inventory. The server resolves stable per-menu IDs and sends changes in groups of up to 48 with 64-bit totals.

Storage block loot requires a player. Bulk packs types and amounts. Clutter reads `CRATE_KEEP_CONTENTS` from `hbm-crates.toml` through config events, default true. Disabled retention or packed NBT over 6,000 compressed bytes ejects the contents on survival harvest. AIR is excluded from packed drops. The importer and exporter eject physical items only. Tube filters are virtual.

`CRC` uses cast copper plates around rubber or biorubber for 8 tubes, or welded copper plates for 24. `SAS / A A / SAS` uses steel plates at S and tubes at A for 4 paintable tubes. `CraftingManager.java` lines 575–577 contain these three recipes. No recipes were found for the five storage blocks.

## Port differences and verification

- `PneumaticNetwork` traverses loaded neighbors and linked pneumatic anchors per operation. Live discovery replaces UniNodespace monitors, 10-tick endpoint registration and 1,000 ms expiry. Large networks may cost more to scan, particularly with open terminals.
- Forge sided item handlers provide automation. `IFluidStandardReceiver` connects to the port's fluid network. Forge item tags replace ore dictionary names. Export requests use item identity and supported metadata, excluding arbitrary custom NBT. Storage and terminal operations preserve stack NBT.
- Whole requests reserve stock across duplicate filters before withdrawing. The original checked each demand separately. The port avoids partial fulfillment when duplicates exceed stock.
- RoR/RTTY exporter control and copy-tool integration lack counterparts in this port. The terminal uses Forge packets and client sorting. Baked model parts, paint overlays and a drawn gauge needle adapt the original rendering. Control hints use English literals. Client visuals have not been verified in game.
- The 15 block textures and 7 GUI textures match the original files byte-for-byte. The 12 GameTests cover registration and drops, shape and ports, paint and filters, AIR, clutter, bulk, importer, exporter, whole requests, terminal transactions, timed transport and crafting. `TEST_OUTPUT.txt` records the Gradle build and GameTest server run after deleting `run/world`.
