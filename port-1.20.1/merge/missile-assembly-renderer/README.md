# Missile assembly station renderer

The missile assembly station had no block entity renderer, so the machine model of the original `RenderMissileAssembly` was never drawn.

## Changes

- Copied `models/missile_assembly.obj`, `models/strut.obj`, `textures/models/missile_assembly.png` and `textures/models/strut.png` from the original.
- New `com.hbm.port.client.tesr.MissileAssemblyRenderer` (BER for `MissileAssemblyEntity`) drawing the machine model with the original orientation (north 180, west 270, south 0, east 90).
- Registered in `StaticMachineRenderers`.

## Assembled missile preview

The four part slots now build a `MissileStruct` that is drawn with the port's existing `MissilePronter` stacking logic (`CustomMissileRenderers.Assembled.renderStruct`), using the original transforms: `translate(0, 1.5, 0)`, `rotateZ(180)`, `translate(-height/2, 0, 0)`, `rotateX(-90)`, `rotateZ(-90)`.

The strut rack of the original is still not drawn.

## Validation

`MissileAssemblyGameTests`: 6 required tests passed. Full build passed. The look needs a manual client check (the client cannot start in this session).
