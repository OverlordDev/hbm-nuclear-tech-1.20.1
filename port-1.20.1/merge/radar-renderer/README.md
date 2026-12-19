# Radar renderer

`machine_radar` had no block entity renderer in the port, so the base and the rotating dish of the original `RenderRadar` were never drawn.

## Changes

- Copied `models/machines/radar.obj` and `textures/models/machines/radar_dish.png` (the base texture already existed).
- New `com.hbm.port.client.tesr.RadarRenderer` (BER for `RadarEntity`): draws `Base`, then rotates by the interpolated sweep angle (`prevRotation`..`rotation`, around -Y like the original) and draws `Dish` with its -0.125 offset.
- Registered in `StaticMachineRenderers`.

## Validation

`SatelliteGameTests`: 14 required tests passed. Full build passed. The look still needs a manual client check (the client cannot start in this session).
