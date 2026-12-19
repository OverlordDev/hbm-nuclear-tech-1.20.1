# Weapon HUD: crosshair and ammo counter

The Sedna HUD layer was missing: the port stored each gun's crosshair settings but never drew them, and had no ammo counter.

## Changes

- `com.hbm.port.weapon.Crosshair` is the original enum with all 20 sprite rectangles in `textures/misc/overlay_misc.png`, plus a null-safe name lookup.
- `GunHudOverlay` now handles the CROSSHAIR overlay like `ItemGunBaseNT.renderHUD`: for a held `ItemGunBase` the vanilla crosshair is cancelled, the configured crosshair is drawn centred (32 px for the large variants), and it stays hidden while aiming when `hideCrosshair` is set.
- The ammo counter from `HUDComponentAmmoCounter` is drawn above the hotbar on the right: the current magazine's ammo icon (from its `BulletConfig`) and `amount / capacity`, with the infinite marker for magazines that never run out. The existing B92 charge bar is kept.
- Reload motion already exists in `GunAnimator`. As the first slice of the per-part Sedna animations, `GunPartAnimation` provides the testable spin math and `GunAnimator.partPose` rotates the minigun `Barrels` part around its local Z axis while the gun cycles, matching the original `ROTATE` transform. The remaining per-gun keyframe buses are still unported.

## Left-click mining

In the original, a gun fires on left click, so holding one never mines. This port fires on right click, so `GunBlockEvents` now cancels `PlayerInteractEvent.LeftClickBlock` (block and item use) while an `ItemGunBase` is in the main hand. The drill gun mines through its own fire path, not through left click, so it is unaffected.

## Validation

`Weapons1GameTests.crosshairTableMatchesOriginal` pins every sprite rectangle and the lookup rules, and the existing gun-config table now also asserts that every configured crosshair name exists in the port table.
