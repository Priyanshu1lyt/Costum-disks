# Netherite Throwing Disc parity report

Source of truth: the compiled `Throwing-Discs-26_1-Damage-Command` jar (class files only, no source). Values were read
from the constant pools and the `DiscTier.<clinit>` bytecode. Nothing was compiled or run in this environment.

## Values copied from the Netherite disc

| Setting | Netherite value | Ability Discs default now |
|---|---|---|
| Throw speed | 1.1 blocks/tick | `throwSpeed = 1.1` |
| Range | 12 blocks | `throwRange = 12.0` |
| Max ricochets | 6 | `maxRicochets = 6` |
| Ricochet distance bonus | 4.0 | `ricochetDistanceBonus = 4.0` (new, applied on every bounce) |
| Return speed | 1.5 | `returnSpeed = 1.5` |
| Return acceleration | 0.16 | `returnAcceleration = 0.16` |
| Damage | 8.0 | `throwDamage = 8.0` |
| Player cooldown | none (only durability per throw) | all five cooldowns = 0 |

## Behaviour changes

* Effect and Healing used to fire when the *thrower caught* the disc and affected the thrower. They now fire when the
  disc hits another player and affect that player (the victim), like Thunder and Cage.
* Cage, Effect and Healing need a player hit. Thunder and Wind still also fire on a block hit.

## NOT done (be aware)

* **Durability.** Netherite has 2031 durability, 1 per throw, and is fire resistant. Not ported.
* **`returnBrake` (0.45)** exists in the Netherite config but its exact use in the return phase was not decoded.
* **Exact physics.** Throw/return/pierce details in `ThrownDisc` (hit box sizes, pressing buttons, gravity-free flight)
  were not decompiled line by line, so flight feel is close but not proven identical.
* **Textures/model.** Item textures are unchanged; the Netherite texture was not copied or recoloured.
* **Version mismatch.** The Throwing Discs jar targets 26.1 (Mojang mappings); this mod targets 1.21.11 (Yarn). Code
  could not be merged directly, only values ported.
* **Not compiled, not tested.** See README status. Expect to fix compile errors on the first build.
* If `config/abilitydiscs.json` already exists it overrides these defaults. Delete it once to regenerate.
