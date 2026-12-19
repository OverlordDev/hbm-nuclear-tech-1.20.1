# Large launch pad renderer

The large launch pad was rendered by a static entry that drew only the `Pad` part of `launch_pad_erector.obj`, so the erector, its pivot/rope and the missile were invisible and nothing moved.

## Changes

- New `com.hbm.port.client.tesr.LaunchPadLargeRenderer` (BER for `LaunchPadLargeEntity`), ported from `RenderLaunchPadLarge`:
  - the pad base, oriented like the original (north 90, south 270, west 180, east 0);
  - per-form-factor pad, erector, pivot and rope parts with the original textures and offsets;
  - the animated erector angle and lift from the block entity;
  - the missile in slot 0 rendered as its item model while erected or ready to load.
- Copied the missing erector textures (`erector_abm/micro/v2/strong/huge.png`; atlas and pad already existed).
- Removed the static `launch_pad_large` entry and registered the dynamic renderer instead.

## Validation

`Missile3GameTests`: 11 required tests passed. Full build passed. The look still needs a manual client check (the client cannot start in this session).
