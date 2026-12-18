# Glyphid attack and render fix

Branch `fix/remaining-ore-hazards`, based on the assigned-item radiation commit.

## What was wrong

- `EntityGlyphid.customServerAiStep()` runs **after** `targetSelector` and `goalSelector` in the 1.20.1 `Mob.serverAiStep()` loop. The port called `navigation.moveTo(getTarget(), ...)` there, so every time `MeleeAttackGoal` stopped the navigation to attack, custom AI restarted the path. Result: visible stuttering in place instead of attacking.
- Player acquisition was done by a periodic scan: only every 100 ticks and only for `id % 3 > 0`. Fresh glyphids stayed passive for seconds, and stale targets lingered. `EntityGlyphidScout` had an extra non-original target reset every 60 ticks.
- `RenderGlyphid` passed `overlay = 0` into every mesh vertex and never called `LivingEntityRenderer.getOverlayCoords`, so the vanilla damage flash was ignored. `RenderGlyphidNuclear` also applied a near-zero vertex alpha while alive, effectively hiding the nuclear glyphid outside its death flash.

## Fix

- Added `HuntPlayerGoal` to `targetSelector` (priority 2, behind `HurtByTargetGoal`). It uses the original `findPlayerToAttack()` range/filter, keeps creative and spectator players immune, respects blindness and high-priority waypoints, and revalidates continuously.
- Removed the periodic scan and the scout's 60-tick reset. Removed the manual `moveTo(target)` call; `MeleeAttackGoal` now owns navigation to the player. Waypoint navigation only runs when there is no target, so tasks still work.
- Both renderers now pass the real overlay coordinates through `MobObjMesh.draw` for body, armour, jaw, legs, infestation pass and the nuclear mini-nuke. The nuclear renderer keeps opaque white while alive and only applies the original death flash after `deathTime > 0`.

## Validation

- `GlyphidAiFixGameTests` checks immediate acquisition, creative immunity, survival reacquisition, blindness, high-priority waypoints, path stability while targeting, the scout's 60-tick boundary and (added later) that an acquired living target survives leaving the 16-block search range.
- Existing `GlyphidGameTests` and `Glyphid2GameTests` regressions run alongside it.
- Client appearance was not manually inspected in a graphical client.

## Follow-up corrections

- `HuntPlayerGoal.tick()` used to re-resolve the target every 20 ticks. `findPlayerToAttack()` returns null outside the search range, so that cleared the target while it was alive and stopped `MeleeAttackGoal`. The goal now only drops a dead target and refuses to start while another target exists, matching the original rule that `findPlayerToAttack` runs only when `entityToAttack` is null.
- The renderer now passes `LivingEntityRenderer.getOverlayCoords(glyphid, 0F)`. The previous code used `partial` as `getWhiteOverlayProgress`, which no glyphid overrides and which could tint the model.
- The mock player in `GlyphidAiFixGameTests` is invulnerable and removed from both the level and the `PlayerList`, because the mock connection has no channel for damage or tick packets.
