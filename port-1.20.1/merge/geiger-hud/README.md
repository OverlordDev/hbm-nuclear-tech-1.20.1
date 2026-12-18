# Geiger counter HUD and click loop

The original showed a radiation gauge at the bottom left whenever the player carried a geiger counter, and the counter item clicked every five ticks. The port only kept the right-click chat readout.

## Changes

- `com.hbm.port.overlay.GeigerHud` is the 1.20.1 port of `RenderScreenOverlay.renderRadCounter`, drawn in `RenderGuiOverlayEvent.Post` for the hotbar. It reuses the original `overlay_misc.png` (copied to the port resources): the 94x18 frame at `x = 16`, `y = height - 20`, the 74 px bar for 0..1000 RAD, the warning icon at 2.5/10/25 RAD/s of change, and the red `>1000 RAD/s` / `N RAD/s` / `<1 RAD/s` text sampled once per second like the original.
- The counter is detected in the main inventory and the offhand. The original armour `customGeiger` suppression belongs to the unported armour HUD layer, and the two config offsets default to zero and are not exposed.
- `GeigerCounterItem` now restores the original click loop in `inventoryTick` (every five ticks from `EntityRadiation.getRadBuf`) and plays `item.techBoop` on right click. The sound selection is `playGeigerSound`, split out for testing.

## Validation

`RadiationGameTests` checks the click selection (below 1 RAD only sample 1 can play, a 20 RAD buffer always plays sample 4) and the boop on use. The HUD itself is client rendering and was not inspected in a graphical client.
