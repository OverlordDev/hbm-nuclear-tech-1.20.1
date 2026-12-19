# Soyuz launch pad wheel direction

`SoyuzRenderer` rotated the four carriage wheels with `(j % 2 == 0 ? 1 : -1)`, while the original `RenderLaunchpadSoyuz` uses `(j % 2 == 0 ? -1 : 1)`. The wheels therefore spun the wrong way while the carriage moved.

The magnitude was already the original `carriage * 360 / PI`; only the sign was wrong. Fixed in place.

## Validation

`SoyuzGameTests`: 10 required tests passed. Full build passed. The visual result still needs a manual client check, which cannot run in this session (graphics init crashes).
