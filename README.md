# DangerousStone

A Minecraft Forge mod for version 1.20.1 that adds dangerous crack propagation mechanics when breaking stone blocks. Cracks spread through neighboring stone and cobblestone blocks, transforming them into gravel, but are stopped by wood support structures.

## Features

- **Crack Propagation System**: When you break a stone block, cracks can spread to neighboring blocks
- **3D Neighbor Detection**: Uses all 26 neighbors (faces, edges, and corners) for realistic propagation
- **Wood Support Protection**: Wood/log blocks act as structural support and immediately stop crack propagation
- **Tool Tier Matters**: Better tools (Diamond/Netherite) prevent crack propagation, while lower-tier tools have higher chances
- **Block Transformation Chain**: Stone → Cobblestone → Gravel (gravel stops further propagation)
- **Configurable**: All propagation chances and limits are configurable via server config
- **Forge Events Only**: Uses only Forge events - no mixins, coremods, or bytecode injection

## How It Works

1. **Trigger**: Breaking a block in the `dangerousstone:trigger_blocks` tag (default: `minecraft:stone`) starts the propagation
2. **Neighbor Detection**: The system checks all 26 neighboring blocks (3D neighborhood)
3. **Wood Support Check**: Before any propagation, if any neighbor is a wood/log block, the entire chain stops immediately
4. **Eligibility**: Blocks must be in `dangerousstone:crackable_blocks` tag, not already visited, within max distance, and optionally have air exposure
5. **Chance Roll**: Based on the tool tier used, a random chance determines if the crack continues
6. **Transformation**: Eligible blocks transform: Stone → Cobblestone → Gravel
7. **Propagation**: The process continues from transformed blocks until termination conditions are met

## Tool Tier Propagation Chances

| Tool Tier | Default Continue Chance |
|-----------|------------------------|
| Wood      | 50%                    |
| Stone     | 35%                    |
| Iron      | 10%                    |
| Diamond   | 0%                     |
| Netherite | 0%                     |
| Unknown   | 10%                    |

*Better tools = safer mining!*

## Configuration

The mod uses Forge's server-side configuration system. Configuration file location: `config/dangerousstone-server.toml`

### Tool Tier Chances
- `chanceWood` (default: 0.50) - Chance for crack to continue with wood tools
- `chanceStone` (default: 0.35) - Chance for crack to continue with stone tools
- `chanceIron` (default: 0.10) - Chance for crack to continue with iron tools
- `chanceDiamond` (default: 0.00) - Chance for crack to continue with diamond tools
- `chanceNetherite` (default: 0.00) - Chance for crack to continue with netherite tools
- `chanceUnknown` (default: 0.10) - Chance for crack to continue with unknown/non-tiered tools

### Propagation Limits
- `maxConvertedPerBreak` (default: 24) - Maximum number of blocks that can be converted per break (1-1000)
- `maxDistance` (default: 6) - Maximum distance from original break point, measured as the sum of block differences in X, Y, and Z axes (1-100). For example, a distance of 6 means the crack can spread up to 6 blocks away when moving along the axes.

### Eligibility Rules
- `requireAirExposure` (default: true) - Require blocks to have at least one face touching air to be crackable

## Block Tags

### Trigger Blocks
Blocks that trigger crack propagation when broken. Default: `minecraft:stone`

Location: `data/dangerousstone/tags/blocks/trigger_blocks.json`

### Crackable Blocks
Blocks that can be transformed by crack propagation. Default: `minecraft:stone`, `minecraft:cobblestone`

Location: `data/dangerousstone/tags/blocks/crackable_blocks.json`

## Installation

1. Install Minecraft Forge 1.20.1-47.4.10 or later
2. Download the mod JAR file
3. Place it in your `mods` folder
4. Start the game/server

## Building from Source

### Prerequisites
- Java 17 or later
- Gradle (included via wrapper)

### Build Steps

1. Clone the repository:
```bash
git clone <repository-url>
cd DangerousStone
```

2. Build the mod:
```bash
./gradlew build
```

The built JAR will be in `build/libs/`

3. Run the development environment:
```bash
# Run client
./gradlew runClient

# Run server
./gradlew runServer
```

## Termination Conditions

Crack propagation stops when:
- Random chance fails (based on tool tier)
- Maximum converted blocks per break is reached
- Maximum distance from origin is exceeded
- No more eligible neighbors are found
- **Wood/log support is detected** (hard stop - immediate termination)

## Technical Details

- **Implementation**: Pure Forge events (`BlockEvent.BreakEvent`)
- **Algorithm**: Breadth-First Search (BFS) with randomized neighbor order
- **Performance**: Efficient visited tracking using `BlockPos.asLong()` keys
- **Chunk Safety**: All block access checks chunk loading status
- **No Mixins**: Uses only Forge's event system - no bytecode manipulation

## License

MIT License

## Credits

Developed by OurCraftOnCraft

## Version

1.0.0
