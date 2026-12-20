# Progress

## Phase 0: foundation. Done 2026-12-20

- Loader: Fabric Loader 0.20.1 with our own game provider, instead of the custom ASM patcher first planned.
- Packaged Windows build starts the official Windows 4.0.4 download to its welcome screen, using
  only its bundled Java. Game files were unchanged and saves go to a separate folder.
- Headless check: 26/26 floors, 100/100 two-hero fights, 20/20 real-time rooms, 4 weapon speeds.
- `balance.json` holds step, attack and wind-up times. Attack speeds are read from the online
  version's classes by `tools/extract_attack_speed.py`.

Not checked: playing a full run by hand, macOS, Linux.

### Things learned

- Fabric does not expose the game jar's manifest, so the loader publishes it as system properties.
- The bundled Java needs all of `java.se`; Mixin uses modules a trimmed one leaves out.
- The local model returned nothing for Tengu's timings. Checks on its work must also look for
  **missing** answers. `data/reference/online-enemy-timings.json` is therefore only a starting point.

## Next: Phase 1, real-time core
