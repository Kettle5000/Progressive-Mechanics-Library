# Progressive Mechanics Library

Progressive Mechanics Library (PML) is a Minecraft 1.20.1 / Forge library for mods that need finer control over combat damage. It attaches a reusable `DamageControl` calculation to every mixed-in `DamageSource`, records critical and sweeping attacks, exposes melee damage classification, reports armor and enchantment reduction, and provides a body-part-aware hurt event when First Aid is installed.

PML is intended as shared infrastructure for other mods. It does not add weapons, mobs, dimensions, or player progression of its own. The intended use is to let combat mods calculate and combine bonuses without replacing all of Minecraft's damage pipeline.

## What PML provides

- A `DamageControl` object for each `DamageSource`.
- Ordered flat and percentage damage modifiers.
- Direct weapon damage scaling for effects that must change the attack before vanilla calculations.
- Custom special damage reduction.
- Armor and enchantment reduction values captured for `LivingDamageEvent`.
- Critical-hit and sweeping-attack detection for player attacks.
- A damage-type tag for melee attacks.
- A `FirstAidHurtEvent` that identifies the First Aid body-part slot being damaged.
- Optional compatibility hooks for RLCraft/Trinkets and Baubles, Spartan Weaponry, and First Aid.

PML is built for Forge `1.20.1`. The mod ID is `pml`.

## Damage pipeline

PML mixes a `DamageControl` instance and combat metadata into Minecraft's `DamageSource`. For a standard damage event, use this order:

1. `LivingAttackEvent`
2. Modifiers in `LivingHurtEvent`
3. PML's final `LivingHurtEvent` calculation at `LOW` priority
4. Vanilla armor, absorption, enchantment, and resistance calculations
5. `LivingDamageEvent`

For First Aid, PML can also fire `FirstAidHurtEvent` while First Aid applies armor and enchantment calculations to an individual body-part slot.

The important rule is that PML finalizes its modifiers during `LivingHurtEvent`, before armor and enchantments. Armor and enchantment reduction are only reliably available by `LivingDamageEvent` or through PML/First Aid compatibility hooks.

## Core API

All public combat types are under:

- `com.kettle.pml.core.DamageControl`
- `com.kettle.pml.core.PMLDamageTypes`
- `com.kettle.pml.events.DamageHandler`
- `com.kettle.pml.util.AdvancedDamageSource`
- `com.kettle.pml.api.events.FirstAidHurtEvent`

### Accessing a damage source's control

Damage sources exposed by PML implement `AdvancedDamageSource`.

```java
import com.kettle.pml.core.DamageControl;
import com.kettle.pml.util.AdvancedDamageSource;

public static DamageControl getControl(net.minecraft.world.damagesource.DamageSource source) {
    if (source instanceof AdvancedDamageSource advanced) {
        return advanced.getDamageControl();
    }
    return null;
}
```

The static convenience method can also be used:

```java
DamageControl control = DamageHandler.getDamageControl(event.getSource());
```

Prefer the `instanceof` form in source code that only needs PML-enhanced damage sources. `DamageHandler.getDamageControl` is intended for broader integration code.

## Adding damage modifiers

Subscribe to `LivingHurtEvent` at normal priority or later in the damage pipeline, then add modifiers to the source's control.

```java
@SubscribeEvent
public void onLivingHurt(LivingHurtEvent event) {
    if (!(event.getSource() instanceof AdvancedDamageSource advanced)) {
        return;
    }

    DamageControl control = advanced.getDamageControl();
    if (control == null) {
        return;
    }

    control.addBaseFlatBonus(2.0F);
    control.addBasePercentBonus(0.10F);
    control.addFlatBonus(1.0F);
    control.addPercentBonus(0.25F);
}
```

PML calculates the final amount itself at `EventPriority.LOW`, so do not calculate and set the full result in a normal-priority listener unless that listener is intentionally meant to override PML's calculation.

The calculation order is:

```text
((baseDamage * weaponMultiplier) + baseFlatBonus)
* basePercentBonus
+ flatBonus
* percentBonus
- specialReduction
```

### Base weapon scaling

`SetWeaponDamage(float value)` multiplies the weapon/base damage portion.

```java
control.SetWeaponDamage(1.20F);
```

This means 20% scaling of the incoming base damage before PML's other bonuses. Multiple calls are multiplicative. Values below `0.1F` are clamped to `0.1F`.

Use this for effects that should regulate raw attack damage. It is not the normal API for a simple enchantment or ability bonus.

### Base flat and percentage bonuses

- `addBaseFlatBonus(float)` adds to the base damage group.
- `addBasePercentBonus(float)` adds to a base percentage multiplier that starts at `1.0`.

For example, `addBasePercentBonus(0.20F)` creates a base multiplier of `1.20F`.

These bonuses are calculated before `flatBonus` and `percentBonus`.

### Final flat and percentage bonuses

- `addFlatBonus(float)` adds points after base damage and base percentage modifiers.
- `addPercentBonus(float)` adds to a final percentage multiplier that starts at `1.0`.

For example:

```text
baseDamage = 10
weaponMultiplier = 1.20
baseFlat = 5
basePercent = 1.10
flat = 3
percent = 1.25
specialReduction = 2

((10 * 1.20 + 5) * 1.10 + 3) * 1.25 - 2
= 24.625
```

Because PML stores cumulative values on the `DamageSource`, the same source instance is the natural scope for all bonuses associated with that damage event.

### Special reduction

`setSpecialReduction(float)` replaces PML's special reduction value. `addSpecialReduction(float)` increases it.

```java
control.setSpecialReduction(4.0F);
```

Special reduction is subtracted from the final amount. It is applied during PML's `LivingHurtEvent` calculation and should be used carefully. In `LivingDamageEvent`, PML does not apply it a second time; manually account for it if your integration needs it in that stage.

The method is useful for a deliberate final mitigator, but flat armor/damage resistance APIs should usually be preferred for normal defense values.

## Reading the modifiers

`DamageControl` exposes getters for debugging and downstream calculations:

- `getBaseFlatBonus()`
- `getBasePercentBonus()`
- `getFlatBonus()`
- `getPercentBonus()`
- `getSpecialReduction()`
- `getArmorReduction()`
- `getEnchantmentReduction()`
- `getOriginalDamage()`
- `getOriginalAbsorption()`

`getArmorReduction()` and `getEnchantmentReduction()` are only reliable in `LivingDamageEvent`; they may be `0.0F` during `LivingHurtEvent` because vanilla has not performed those calculations yet.

### Reading armor and enchantment reductions

```java
@SubscribeEvent(priority = EventPriority.NORMAL)
public void onLivingDamage(LivingDamageEvent event) {
    if (!(event.getSource() instanceof AdvancedDamageSource advanced)) {
        return;
    }

    DamageControl control = advanced.getDamageControl();
    float armorReduction = control.getArmorReduction();
    float enchantmentReduction = control.getEnchantmentReduction();

    // Use these values to drive effects or debug balancing.
}
```

For First Aid, armor and enchantment reduction are instead reported for the body-part calculation by PML's mixin integration. `getDamagedSlot()` can identify the part currently associated with the source.

## Critical and sweeping attacks

PML tracks player critical hits and sweeping attacks created by the normal player attack method.

```java
boolean critical = PMLDamageTypes.isCritical(event.getSource());
boolean sweeping = PMLDamageTypes.isSweeping(event.getSource());
```

Use these checks inside `LivingHurtEvent` to apply separately scaled effects. A critical hit and a sweep can be compared through ordinary booleans; PML does not impose a bonus of its own for either state.

## Melee damage types

PML provides `PMLDamageTypes.IS_MELEE_ATTACK`, a `DamageType` tag at:

```text
pml:is_melee_attack
```

By default, the tag contains:

- `minecraft:player_attack`
- `minecraft:mob_attack`
- `spartanweaponry:armor_piercing_melee`

Data packs can extend or replace the tag, depending on the tag implementation:

```json
{
  "replace": false,
  "values": [
    "your_mod:your_melee_damage_type"
  ]
}
```

Check it from a `DamageSource`:

```java
if (PMLDamageTypes.isMeleeAttack(event.getSource())) {
    // Apply a melee-only effect.
}
```

## First Aid integration

When First Aid is loaded, PML posts `FirstAidHurtEvent` before the armor calculation for an affected body-part slot.

```java
@SubscribeEvent
public void onFirstAidHurt(FirstAidHurtEvent event) {
    if (event.getDamagedSlot() != EquipmentSlot.HEAD) {
        return;
    }

    event.setAmount(event.getAmount() * 0.90F);
}
```

The event is cancelable.

Available values:

- `getEntity()` - the `Player` receiving damage.
- `getSource()` - the original `DamageSource`.
- `getAmount()` / `setAmount(float)` - the amount entering the body-part calculation.
- `getDamagedSlot()` - the First Aid/armor slot associated with the body part.

PML first posts this event from First Aid's armor application path, then applies armor and enchantment calculations. It is intended for body-part-specific rules rather than replacing PML's normal `DamageControl` calculation.

## Optional compatibility behavior

PML detects several optional mods and may change or integrate combat behavior:

- **First Aid** - adds body-part-aware damage event handling and tracks slot-specific armor/enchantment reductions.
- **Spartan Weaponry** - routes weapon-trait damage through PML damage control and fixes armor-piercing behavior in First Aid damage processing.
- **Trinkets and Baubles / Curios** - supports an RLCraft poison-stone tweak.
- **Bountiful Baubles** - detected for compatibility state, though no public README-level API is added for it.

Optional integrations are configuration- or presence-gated. Third-party mods should also use `ModList` or their own API guards instead of assuming an optional mod class is present.

## Configuration

PML creates `pmlconfig.toml` in the common config directory.

| Option | Default | Purpose |
| --- | --- | --- |
| `RLCraft Tweaks` | `false` | Enables PML's RLCraft-oriented compatibility behavior. |
| `debug` | `false` | Logs final damage and bonus values during PML's damage calculation. |

The config tracks loaded-module state at runtime, including First Aid, Bountiful Baubles, Trinkets and Baubles, and Spartan Weaponry.

## Mod integration guidelines

- Call PML in `LivingHurtEvent` rather than overriding the source with a new `DamageSource`.
- Add modifiers once per damage event. PML stores state on the source and may reuse that source for subsequent First Aid damage processing.
- Keep PML's calculation at normal or above priority; PML applies it at `LOW`.
- Use `getArmorReduction()` and `getEnchantmentReduction()` only after armor and enchantments are processed.
- Use critical, sweeping, and melee checks to make conditional modifiers deterministic.
- Do not call `resetBonuses()` from a normal mod integration. It is a library lifecycle method and can invalidate state that PML or First Aid still needs.
- Avoid `setDamageControl(...)` unless the integration intentionally replaces all PML state for the source.
- Guard every optional API and mixin-dependent class with loading checks.
- Test both regular and First Aid damage pipelines; First Aid can change how one `DamageSource` and body-slot state is processed.

## Building PML

PML is a Forge Gradle project targeting Java 17.

```bash
./gradlew build
```

The built mod jar is written to `build/libs/`. Mod developers that consume PML should add the PML jar or published artifact to their dev environment and declare PML as a dependency or optional dependency according to their mod's supported configuration.

If PML is mandatory:

```toml
[[dependencies.yourmodid]]
    modId="pml"
    mandatory=true
    versionRange="[1.0.1,)"
    ordering="AFTER"
    side="BOTH"
```

If PML is optional, set `mandatory=false` and guard PML imports and event handlers accordingly.
