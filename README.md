# Auto Breeder – Chest Feed System

Server-side Fabric mod for Minecraft Java Edition **26.2**.

## Features

- Automatically finds compatible adult animals.
- Uses vanilla `AnimalEntity.isBreedingItem()` rules, so mob-specific food validation is delegated to Minecraft.
- Searches a true **±3 X/Y/Z** cube: 7 × 7 × 7 = 343 block positions by default.
- Supports Chest, Trapped Chest, Barrel and Shulker Box.
- Combines food across multiple containers.
- Consumes exactly 2 valid food items per breeding operation.
- Per-mob 6000-tick default cooldown.
- Pair locking prevents one animal being used twice in the same cycle.
- Bounded processing with 4 pairs per scan cycle by default.
- Server-side only; no custom block or GUI.
- Configurable JSON file.
- Operator command interface.

## Minecraft / Fabric

- Minecraft: 26.2
- Fabric Loader: 0.19.3+
- Fabric API: 0.156.0+26.2
- Java: 25+
- Fabric Loom: 1.17-SNAPSHOT

The 26.2 Fabric example project currently uses the same Minecraft/Loader/Fabric API versions and Java 25 toolchain.

## Installation

Build the project and copy the resulting remapped JAR from `build/libs/` into the server's `mods/` directory together with Fabric API.

## Configuration

The file is:

`config/autobreeder.json`

```json
{
  "enabled": true,
  "scan_radius": 3,
  "partner_radius": 8,
  "scan_interval_ticks": 10,
  "cooldown_ticks": 6000,
  "container_cache_ticks": 20,
  "max_pairs_per_cycle": 4,
  "debug": false
}
```

The current implementation validates all numeric settings to sensible minimums.

## Commands

Operator level 2:

- `/autobreeder on`
- `/autobreeder off`
- `/autobreeder reload`
- `/autobreeder debug on`
- `/autobreeder debug off`
- `/autobreeder status`

## Food behavior

The resolver intentionally delegates food validation to vanilla `AnimalEntity.isBreedingItem(ItemStack)`. This avoids maintaining a fragile hard-coded list of foods for every animal.

A pair only consumes food when the same item stack is valid for both animals. The default transaction consumes exactly two items and can take them from different containers.

Examples:

- Chest A: 1 wheat + Chest B: 1 wheat → consumes 1 + 1.
- Chest: 64 wheat → consumes 2, leaving 62.

## Supported containers

- Chest
- Trapped Chest
- Barrel
- Shulker Box

Only loaded chunks are inspected. The scanner does not force-load chunks.

## Breeding behavior

The mod:

1. Finds a compatible vanilla breeding pair.
2. Reserves two valid food items.
3. Revalidates the pair and inventory.
4. Consumes exactly two items.
5. Sets vanilla love mode on both animals.
6. Applies an independent cooldown to each animal.

Cooldowns are memory-only and reset after a server restart.

## Performance

The default scan happens every 10 ticks and processes at most 4 pairs per cycle.

Approximate behavior:

- 10 mobs: usually a small candidate/pair workload.
- 50 mobs: bounded pair processing; partner lookup is the main cost.
- 100 mobs: still bounded to 4 successful pair attempts per scan cycle, but candidate collection and nearby partner queries can become noticeable.
- 200 mobs: work remains bounded per cycle for pair processing, but the current candidate collection uses the loaded world's animal entity query, so large heavily populated worlds can still make candidate filtering the main bottleneck.

The food cube is only scanned after a valid pair is found. Its maximum is 343 block positions per attempted pair.

## Known limitations

- Cooldowns reset after server restart.
- No persistent cooldown state is currently stored.
- The `container_cache_ticks` configuration is reserved for a future cache implementation; the current implementation prioritizes correctness and does not retain block-entity references.
- The transaction is protected by server-thread execution and performs a final inventory validation before mutation, but external automation modifying inventories in the same server tick can still race with the final mutation.
- Vanilla love mode is triggered rather than manually spawning offspring, preserving normal breeding behavior.

## Development

Use Java 25 and the Gradle wrapper supplied by the Fabric project template.

Build:

```bash
./gradlew clean build
```

Windows:

```powershell
gradlew.bat clean build
```

The remapped JAR will be in `build/libs/`.

## Testing

The code is structured so the food reservation, cooldown and pairing logic can be tested independently. In-game validation should cover:

- 2 cows + 2 wheat
- insufficient food
- food split across containers
- exact stack decrement
- 4-cow pair locking
- cooldown expiry
- destroyed container
- dead mob before commit
- 100/200 mob bounded processing

## License

MIT