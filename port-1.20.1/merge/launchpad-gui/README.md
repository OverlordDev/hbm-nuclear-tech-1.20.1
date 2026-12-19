# Launch pad GUI

`LaunchPadScreen` was a hand-drawn grey panel with added coordinate fields, while the original (`GUILaunchPadLarge`) is a textured 176 x 236 panel.

## Changes

- Copied `textures/gui/weapon/gui_launch_pad_large.png` into the port resources.
- `renderBg` now blits the original texture and draws the original elements at their exact coordinates: the fuel/oxidizer indicators at (130/148, 23), the missile/power indicator at (112, 23), the 16 x 52 power bar at (107, 88), and the two tank gauges.
- The state text is centred at (34, 107) with the original per-state scale (0.5 / 0.6 / 0.8) and colours instead of the previous unscaled label at (34, 118).
- The two coordinate edit boxes and their buttons are removed: targeting uses the designator slot or the target stored on the pad, like the original.
- The original 3D missile preview is replaced by the missile item rendered through its own item model at the same anchor.

## Validation

`ClientGui2GameTests`: 9 required tests passed. Full build passed. The actual look still needs a manual check in a running client, which cannot start in this session (graphics init crashes).
