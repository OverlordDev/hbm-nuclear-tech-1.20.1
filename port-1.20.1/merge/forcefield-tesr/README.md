# Force field emitter renderer

`machine_forcefield` was a plain cube in the port, while the original is a TESR machine (`RenderMachineForceField` / `RenderForceField`). There was no client renderer for `ForceFieldEntity` at all.

## Changes

- Copied the original assets the renderer needs: `models/radar_base.obj`, `models/forcefield_top.obj`, `textures/models/forcefield_base.png`, `textures/models/forcefield_top.png` and `textures/models/machines/radar_base.png`.
- New `com.hbm.port.client.tesr.ForceFieldRenderer` (BER for `ForceFieldEntity`): draws the emitter base, the coloured wireframe field sphere while the field is on with health, power and no cooldown (radius/colour from the block entity, rotating like the original), then the top piece.
- The two `Tessellator` line families are emitted as `RenderType.lines()` vertices with the original `Vec3` rotation chain.
- Registered in `AnnihilatorClientSetup`; `ForceFieldBlock` now uses `ENTITYBLOCK_ANIMATED` so the static cube is not drawn in the world (the item model is unchanged).

The original binds `textures/models/radar_base.png`, which does not exist in its own assets; the port uses the shipped `textures/models/machines/radar_base.png`.

## Validation

`gradlew.bat build` passes. Client appearance cannot be checked in this session (the client crashes on graphics init), so the final look needs a manual check.
