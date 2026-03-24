package com.ourcraftoncraft.dangerousstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

public class CrackPropagation {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final TagKey<Block> CRACKABLE_BLOCKS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("dangerousstone", "crackable_blocks"));
    private static final TagKey<Block> LOGS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("minecraft", "logs"));
    private static final TagKey<Block> LOGS_THAT_BURN = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("minecraft", "logs_that_burn"));

    // All 26 neighbors (including corners and edges)
    private static final List<BlockPos> NEIGHBOR_OFFSETS = new ArrayList<>();

    static {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        NEIGHBOR_OFFSETS.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
    }

    // Cardinal directions for air exposure check
    private static final Direction[] CARDINAL_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN
    };

    public enum ToolTier {
        WOOD,
        STONE,
        IRON,
        DIAMOND,
        NETHERITE,
        UNKNOWN
    }

    public static void start(ServerLevel level, BlockPos origin, ItemStack tool, Player player) {
        // Get tool tier
        ToolTier tier = detectToolTier(tool);
        double baseChance = getChanceForTier(tier);
        
        LOGGER.info("DangerousStone: Starting crack propagation at {} with tool tier {} (chance: {})", 
                origin, tier, baseChance);

        // BFS queue and visited set
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        int convertedCount = 0;
        int maxConverted = DSConfig.getMaxConvertedPerBreak();
        int maxDistance = DSConfig.getMaxDistance();

        // Start from origin's neighbors (origin block will be broken/air)
        List<BlockPos> initialNeighbors = getNeighbors(origin);
        Collections.shuffle(initialNeighbors, new java.util.Random(level.getRandom().nextLong()));
        int initialCandidates = 0;
        for (BlockPos neighbor : initialNeighbors) {
            if (level.isLoaded(neighbor)) {
                long neighborKey = neighbor.asLong();
                if (!visited.contains(neighborKey) && getManhattanDistance(origin, neighbor) <= maxDistance) {
                    BlockState neighborState = level.getBlockState(neighbor);
                    if (neighborState.is(CRACKABLE_BLOCKS)) {
                        initialCandidates++;
                        // WOOD SUPPORT CHECK for initial neighbors - skip this block if it has wood support
                        if (hasWoodSupport(level, neighbor)) {
                            LOGGER.info("DangerousStone: Skipping {} - has wood support", neighbor);
                            continue; // Skip this block, but continue checking others
                        }
                        if (isEligible(level, neighbor, visited, origin)) {
                            visited.add(neighborKey);
                            queue.offer(neighbor);
                            LOGGER.info("DangerousStone: Added initial neighbor {} to queue", neighbor);
                        } else {
                            LOGGER.info("DangerousStone: Neighbor {} not eligible", neighbor);
                        }
                    }
                }
            }
        }
        LOGGER.info("DangerousStone: Found {} crackable neighbors, {} added to queue", initialCandidates, queue.size());

        while (!queue.isEmpty() && convertedCount < maxConverted) {
            BlockPos current = queue.poll();

            // Check distance from origin
            if (getManhattanDistance(origin, current) > maxDistance) {
                continue;
            }

            // Check chunk safety
            if (!level.isLoaded(current)) {
                continue;
            }

            BlockState currentState = level.getBlockState(current);

            // Check if current block is crackable
            if (!currentState.is(CRACKABLE_BLOCKS)) {
                continue;
            }

            // WOOD SUPPORT CHECK - Skip this block if it has wood support
            if (hasWoodSupport(level, current)) {
                continue; // Skip this block, but continue with others
            }

            // Check air exposure (we already checked visited when adding to queue, so skip that check)
            if (!hasAirExposure(level, current, origin)) {
                LOGGER.info("DangerousStone: Block {} lacks air exposure (processing from queue)", current);
                continue;
            }

            // Roll chance based on tool tier
            double roll = level.getRandom().nextDouble();
            if (roll >= baseChance) {
                LOGGER.info("DangerousStone: Chance failed for {} (rolled {}, needed < {})", current, roll, baseChance);
                continue; // Chance failed, skip this block
            }
            LOGGER.info("DangerousStone: Chance passed for {} (rolled {}, needed < {})", current, roll, baseChance);

            // Transform block
            BlockState newState = transformBlock(currentState);
            if (newState != null && newState != currentState) {
                level.setBlock(current, newState, Block.UPDATE_ALL);
                convertedCount++;
                LOGGER.info("DangerousStone: Converted block at {} from {} to {} (count: {})", 
                        current, currentState.getBlock(), newState.getBlock(), convertedCount);

                // If transformed to gravel, cracked stone bricks, water, or lava, stop propagation from this block
                if (newState.is(Blocks.GRAVEL) || newState.is(Blocks.CRACKED_STONE_BRICKS) || 
                    newState.is(Blocks.WATER) || newState.is(Blocks.LAVA)) {
                    continue;
                }
            } else {
                // Block couldn't be transformed or already transformed
                continue;
            }

            // Get and shuffle neighbors
            List<BlockPos> neighbors = getNeighbors(current);
            Collections.shuffle(neighbors, new java.util.Random(level.getRandom().nextLong()));

            // Process neighbors
            for (BlockPos neighbor : neighbors) {
                long neighborKey = neighbor.asLong();

                // Skip if already visited
                if (visited.contains(neighborKey)) {
                    continue;
                }

                // Check distance
                if (getManhattanDistance(origin, neighbor) > maxDistance) {
                    continue;
                }

                // Check chunk safety
                if (!level.isLoaded(neighbor)) {
                    continue;
                }

                // Check if neighbor is crackable
                BlockState neighborState = level.getBlockState(neighbor);
                if (!neighborState.is(CRACKABLE_BLOCKS)) {
                    continue;
                }

                // WOOD SUPPORT CHECK for neighbor - skip this neighbor if it has wood support
                if (hasWoodSupport(level, neighbor)) {
                    continue; // Skip this neighbor, but continue checking others
                }

                // Check eligibility (pass origin so it's treated as air for exposure check)
                if (isEligible(level, neighbor, visited, origin)) {
                    visited.add(neighborKey);
                    queue.offer(neighbor);
                }
            }
        }
    }

    private static ToolTier detectToolTier(ItemStack stack) {
        if (stack.isEmpty()) {
            return ToolTier.UNKNOWN;
        }

        if (stack.getItem() instanceof TieredItem tieredItem) {
            Tier tier = tieredItem.getTier();
            if (tier == Tiers.WOOD) {
                return ToolTier.WOOD;
            } else if (tier == Tiers.STONE) {
                return ToolTier.STONE;
            } else if (tier == Tiers.IRON) {
                return ToolTier.IRON;
            } else if (tier == Tiers.DIAMOND) {
                return ToolTier.DIAMOND;
            } else if (tier == Tiers.NETHERITE) {
                return ToolTier.NETHERITE;
            }
        }

        return ToolTier.UNKNOWN;
    }

    private static double getChanceForTier(ToolTier tier) {
        return switch (tier) {
            case WOOD -> DSConfig.getChanceWood();
            case STONE -> DSConfig.getChanceStone();
            case IRON -> DSConfig.getChanceIron();
            case DIAMOND -> DSConfig.getChanceDiamond();
            case NETHERITE -> DSConfig.getChanceNetherite();
            case UNKNOWN -> DSConfig.getChanceUnknown();
        };
    }

    private static boolean hasWoodSupport(ServerLevel level, BlockPos pos) {
        // Check all 26 neighbors for wood/log blocks
        for (BlockPos offset : NEIGHBOR_OFFSETS) {
            BlockPos neighbor = pos.offset(offset);

            if (!level.isLoaded(neighbor)) {
                continue;
            }

            BlockState neighborState = level.getBlockState(neighbor);
            if (neighborState.is(LOGS) || neighborState.is(LOGS_THAT_BURN)) {
                return true; // Wood support found - hard stop
            }
        }

        return false;
    }

    private static boolean isEligible(ServerLevel level, BlockPos pos, Set<Long> visited, BlockPos origin) {
        // Check if already visited
        if (visited.contains(pos.asLong())) {
            LOGGER.info("DangerousStone: Block {} already visited", pos);
            return false;
        }

        // Check air exposure if required
        if (DSConfig.getRequireAirExposure()) {
            boolean hasAirExposure = false;
            for (Direction dir : CARDINAL_DIRECTIONS) {
                BlockPos adjacent = pos.relative(dir);
                // Treat origin position as air (it will be broken)
                if (adjacent.equals(origin)) {
                    hasAirExposure = true;
                    LOGGER.info("DangerousStone: Block {} has air exposure from origin", pos);
                    break;
                }
                if (level.isLoaded(adjacent) && level.getBlockState(adjacent).isAir()) {
                    hasAirExposure = true;
                    LOGGER.info("DangerousStone: Block {} has air exposure from {}", pos, adjacent);
                    break;
                }
            }
            if (!hasAirExposure) {
                LOGGER.info("DangerousStone: Block {} lacks air exposure", pos);
                return false;
            }
        }

        return true;
    }
    
    // Check air exposure without visited check (for blocks already in queue)
    private static boolean hasAirExposure(ServerLevel level, BlockPos pos, BlockPos origin) {
        if (!DSConfig.getRequireAirExposure()) {
            return true;
        }
        
        for (Direction dir : CARDINAL_DIRECTIONS) {
            BlockPos adjacent = pos.relative(dir);
            // Treat origin position as air (it will be broken)
            if (adjacent.equals(origin)) {
                return true;
            }
            if (level.isLoaded(adjacent) && level.getBlockState(adjacent).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static BlockState transformBlock(BlockState state) {
        // Stone -> Cobblestone -> Gravel
        if (state.is(Blocks.STONE)) {
            return Blocks.COBBLESTONE.defaultBlockState();
        } else if (state.is(Blocks.COBBLESTONE)) {
            return Blocks.GRAVEL.defaultBlockState();
        }
        
        // Andesite -> Cobblestone (same as stone)
        if (state.is(Blocks.ANDESITE)) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        
        // Tuff -> Gravel
        if (state.is(Blocks.TUFF)) {
            return Blocks.GRAVEL.defaultBlockState();
        }
        
        // Stone Brick variants -> Cracked Stone Bricks
        if (state.is(Blocks.STONE_BRICKS)) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        } else if (state.is(Blocks.MOSSY_STONE_BRICKS)) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        } else if (state.is(Blocks.CHISELED_STONE_BRICKS)) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        // Cracked stone bricks stop propagation (handled in caller)
        
        // Blue Ice -> Packed Ice -> Ice -> Water
        if (state.is(Blocks.BLUE_ICE)) {
            return Blocks.PACKED_ICE.defaultBlockState();
        } else if (state.is(Blocks.PACKED_ICE)) {
            return Blocks.ICE.defaultBlockState();
        } else if (state.is(Blocks.ICE)) {
            return Blocks.WATER.defaultBlockState();
        }
        // Water stops propagation (handled in caller)
        
        // Deepslate -> Cobbled Deepslate -> Magma -> Lava
        if (state.is(Blocks.DEEPSLATE)) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        } else if (state.is(Blocks.COBBLED_DEEPSLATE)) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        } else if (state.is(Blocks.MAGMA_BLOCK)) {
            return Blocks.LAVA.defaultBlockState();
        }
        // Lava stops propagation (handled in caller)
        
        // Gravel, water, and lava stop propagation (handled in caller)
        return null;
    }

    private static List<BlockPos> getNeighbors(BlockPos pos) {
        List<BlockPos> neighbors = new ArrayList<>(NEIGHBOR_OFFSETS.size());
        for (BlockPos offset : NEIGHBOR_OFFSETS) {
            neighbors.add(pos.offset(offset));
        }
        return neighbors;
    }

    private static int getManhattanDistance(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) + Math.abs(a.getZ() - b.getZ());
    }
}

