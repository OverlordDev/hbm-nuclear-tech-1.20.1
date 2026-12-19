# Missile assembly station renderer

The missile assembly station had no block entity renderer, so the machine model of the original `RenderMissileAssembly` was never drawn.

## Changes

- Copied `models/missile_assembly.obj`, `models/strut.obj`, `textures/models/missile_assembly.png` and `textures/models/strut.png` from the original.
- New `com.hbm.port.client.tesr.MissileAssemblyRenderer` (BER for `MissileAssemblyEntity`) drawing the machine model with the original orientation (north 180, west 270, south 0, east 90).
- Registered in `StaticMachineRenderers`.

## Not ported yet

The assembled-missile preview and the strut rack of the original depend on the missile pronting system; the machine model is the visible part that was missing entirely.

## Validation

`MissileAssemblyGameTests`: 6 required tests passed. Full build passed. The look needs a manual client check (the client cannot start in this session).
