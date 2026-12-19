# Compact launch pad renderer

The compact launch pad (`launch_pad`) had no block entity renderer at all, so the silo model and the missile preview of the original `RenderLaunchPad` were never drawn.

## Changes

- Copied `models/weapons/launch_pad_silo.obj` and the `silo.png` / `silo_rusted.png` textures from the original.
- New `com.hbm.port.client.tesr.LaunchPadRenderer` (BER for `LaunchPadEntity`): draws the silo model with the original orientation (north 90, south 270, west 180, east 0) and renders the missile in slot 0 above the pad as its item model, like the original's item preview.
- Registered it in `StaticMachineRenderers`.

## Validation

Full build passed. `MissileGameTests` has one failing assertion (`redstoneRisingEdgeLaunches`: "The pad launched without a loaded missile") that counts `MissileEntity` instances; it exercises server launch logic only and is not touched by this client-only renderer. It needs its own investigation.
