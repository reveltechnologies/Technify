package com.reveltechnologies.technify.api.energy;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.block.EnergyRouterBlock;
import com.reveltechnologies.technify.block.EnergyRouterBlockEntity;
import com.reveltechnologies.technify.block.EnergySwitchBlock;
import com.reveltechnologies.technify.block.EnergySwitchBlockEntity;
import com.reveltechnologies.technify.block.LapisWireBlock;
import com.reveltechnologies.technify.block.LapisWireBlockEntity;
import com.reveltechnologies.technify.block.MonitorBlockEntity;
import com.reveltechnologies.technify.registry.ModBlocks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

/**
 * Discovers connected Lapis Wire networks (including 1-block vertical climbs like redstone dust),
 * transfers energy between adjacent providers/consumers, and equalizes energy across the system.
 */
public final class EnergyNetwork {
    public static final int MAX_NODES = 1024;
    public static final long LAPIS_BLOCK_EXPLOSION_THRESHOLD = 100_000L;
    public static final float LAPIS_BLOCK_EXPLOSION_POWER = 4.0f;
    private static final Direction[] HORIZONTAL_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private EnergyNetwork() {
    }

    /**
     * Traverses all connected Lapis Wire blocks starting from {@code start}, supporting both
     * direct orthogonal neighbors and redstone-style 1-block step-up / step-down climbs.
     */
    public static Set<BlockPos> findConnectedWires(WorldAccess world, BlockPos start, int maxNodes) {
        Set<BlockPos> visited = new LinkedHashSet<>();
        if (!isWire(world, start)) {
            return visited;
        }

        Queue<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty() && visited.size() < maxNodes) {
            BlockPos current = queue.poll();

            // Direct 6-way neighbors
            for (Direction dir : Direction.values()) {
                BlockPos next = current.relative(dir);
                if (!visited.contains(next) && isWire(world, next)) {
                    visited.add(next);
                    queue.add(next);
                    if (visited.size() >= maxNodes) {
                        return visited;
                    }
                }
            }

            // Redstone-style climbing: step up or step down 1 block across horizontal directions
            for (Direction dir : HORIZONTAL_DIRECTIONS) {
                BlockPos side = current.relative(dir);

                // Climb up onto an adjacent solid block if there is no solid block directly above current
                BlockPos upSide = side.relative(Direction.UP);
                if (!visited.contains(upSide) && !world.isBlockOpaque(current.relative(Direction.UP)) && isWire(world, upSide)) {
                    visited.add(upSide);
                    queue.add(upSide);
                    if (visited.size() >= maxNodes) {
                        return visited;
                    }
                }

                // Climb down off an edge if the side block is not opaque
                BlockPos downSide = side.relative(Direction.DOWN);
                if (!visited.contains(downSide) && !world.isBlockOpaque(side) && isWire(world, downSide)) {
                    visited.add(downSide);
                    queue.add(downSide);
                    if (visited.size() >= maxNodes) {
                        return visited;
                    }
                }
            }
        }

        return visited;
    }

    /**
     * Runs one network equalization and transfer step if {@code callerPos} is the deterministic
     * leader of its connected wire network.
     */
    public static void tickNetworkIfLeader(WorldAccess world, BlockPos callerPos) {
        Set<BlockPos> networkPositions = findConnectedWires(world, callerPos, MAX_NODES);
        if (networkPositions.isEmpty()) {
            return;
        }

        BlockPos leader = findLeader(networkPositions);
        if (!callerPos.equals(leader)) {
            return;
        }

        List<WireNode> nodes = new ArrayList<>(networkPositions.size());
        long totalEnergy = 0L;
        long totalCapacity = 0L;

        for (BlockPos pos : networkPositions) {
            Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
            if (beOpt.isPresent() && beOpt.get() instanceof LapisWireBlockEntity wire) {
                nodes.add(new WireNode(pos, wire));
                totalEnergy += wire.getEnergy();
                totalCapacity += wire.getCapacity();
            }
        }

        if (nodes.isEmpty() || totalCapacity <= 0L) {
            return;
        }

        // 1. Collect adjacent non-wire energy endpoints (providers & consumers)
        List<EnergyStorage> providers = new ArrayList<>();
        List<EnergyStorage> consumers = new ArrayList<>();
        Set<BlockPos> checkedEndpoints = new LinkedHashSet<>();

        for (WireNode node : nodes) {
            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = node.pos.relative(dir);
                if (networkPositions.contains(neighborPos) || !checkedEndpoints.add(neighborPos)) {
                    continue;
                }
                Optional<EnergyStorage> capOpt = world.getCapability(neighborPos, EnergyStorage.CAPABILITY_ID, dir.opposite());
                if (capOpt.isPresent()) {
                    EnergyStorage storage = capOpt.get();
                    if (storage.canExtract()) {
                        providers.add(storage);
                    }
                    if (storage.canInsert()) {
                        consumers.add(storage);
                    }
                }
            }
        }

        // 2. Pull energy from adjacent providers into the wire network
        long freeSpace = totalCapacity - totalEnergy;
        if (freeSpace > 0L && !providers.isEmpty()) {
            for (EnergyStorage provider : providers) {
                if (freeSpace <= 0L) {
                    break;
                }
                long pulled = provider.extract(Math.min(freeSpace, LapisWireBlockEntity.TRANSFER_RATE), false);
                if (pulled > 0L) {
                    totalEnergy += pulled;
                    freeSpace -= pulled;
                }
            }
        }

        // 3. Push energy from the wire network into adjacent consumers
        if (totalEnergy > 0L && !consumers.isEmpty()) {
            long share = Math.max(1L, Math.min(totalEnergy, LapisWireBlockEntity.TRANSFER_RATE) / consumers.size());
            for (EnergyStorage consumer : consumers) {
                if (totalEnergy <= 0L) {
                    break;
                }
                long toPush = Math.min(totalEnergy, Math.max(share, LapisWireBlockEntity.TRANSFER_RATE));
                long accepted = consumer.insert(toPush, false);
                if (accepted > 0L) {
                    totalEnergy -= accepted;
                }
            }
        }

        // 4. Equalize total energy across all wire nodes and sync blockstate visual/light level
        int nodeCount = nodes.size();
        long basePerNode = totalEnergy / nodeCount;
        long remainder = totalEnergy % nodeCount;

        for (int i = 0; i < nodeCount; i++) {
            WireNode node = nodes.get(i);
            long target = basePerNode + (i < remainder ? 1L : 0L);
            if (node.entity.setStoredEnergyInternal(target)) {
                world.markDirty(node.pos);
            }
            int visualLevel = computeVisualLevel(totalEnergy, totalCapacity);
            int currentStateLevel = world.getBlockState(node.pos).get(LapisWireBlock.ENERGY);
            if (currentStateLevel != visualLevel) {
                world.setBlockStateProperty(node.pos, LapisWireBlock.ENERGY, visualLevel);
            }
        }

        // 5. Detonate adjacent vanilla Lapis Lazuli Blocks like TNT when system energy exceeds 100,000 E
        Set<BlockPos> adjacentLapisBlocks = new LinkedHashSet<>();
        for (WireNode node : nodes) {
            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = node.pos.relative(dir);
                if (!networkPositions.contains(neighborPos)
                        && LapisWireBlock.LAPIS_BLOCK.equals(world.getBlockId(neighborPos))) {
                    adjacentLapisBlocks.add(neighborPos);
                }
            }
        }
        if (!adjacentLapisBlocks.isEmpty()) {
            long systemEnergy = inspectSystem(world, callerPos).totalEnergy();
            if (systemEnergy > LAPIS_BLOCK_EXPLOSION_THRESHOLD) {
                for (BlockPos lapisPos : adjacentLapisBlocks) {
                    world.removeBlock(lapisPos);
                    world.explode(lapisPos, LAPIS_BLOCK_EXPLOSION_POWER, false, true);
                }
            }
        }
    }

    public static int computeVisualLevel(long energy, long capacity) {
        if (energy <= 0L || capacity <= 0L) {
            return 0;
        }
        float ratio = Math.min(1.0f, Math.max(0.0f, (float) energy / (float) capacity));
        int scaled = Math.round(ratio * 15.0f);
        return Math.max(1, Math.min(15, scaled));
    }

    /**
     * Traverses every connected Technify system block (wires, generators, consumers, monitors)
     * starting from {@code start}. Any system block placed individually forms its own 1-node system.
     */
    public static Set<BlockPos> findSystemBlocks(WorldAccess world, BlockPos start, int maxNodes) {
        Set<BlockPos> visited = new LinkedHashSet<>();
        if (!isSystemNode(world, start)) {
            return visited;
        }

        Queue<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty() && visited.size() < maxNodes) {
            BlockPos current = queue.poll();
            boolean currentIsWire = isWire(world, current);

            for (Direction dir : Direction.values()) {
                BlockPos next = current.relative(dir);
                if (!visited.contains(next) && canTraverseSystemEdge(world, current, next, dir)) {
                    visited.add(next);
                    queue.add(next);
                    if (visited.size() >= maxNodes) {
                        return visited;
                    }
                }
            }

            // Redstone-style vertical wire climbing
            if (currentIsWire) {
                for (Direction dir : HORIZONTAL_DIRECTIONS) {
                    BlockPos side = current.relative(dir);

                    BlockPos upSide = side.relative(Direction.UP);
                    if (!visited.contains(upSide) && !world.isBlockOpaque(current.relative(Direction.UP)) && isWire(world, upSide)) {
                        visited.add(upSide);
                        queue.add(upSide);
                        if (visited.size() >= maxNodes) {
                            return visited;
                        }
                    }

                    BlockPos downSide = side.relative(Direction.DOWN);
                    if (!visited.contains(downSide) && !world.isBlockOpaque(side) && isWire(world, downSide)) {
                        visited.add(downSide);
                        queue.add(downSide);
                        if (visited.size() >= maxNodes) {
                            return visited;
                        }
                    }
                }
            }
        }

        return visited;
    }

    /**
     * Collects a live telemetry snapshot of the energy system containing {@code origin}.
     */
    public static SystemSnapshot inspectSystem(WorldAccess world, BlockPos origin) {
        Set<BlockPos> nodes = findSystemBlocks(world, origin, MAX_NODES);
        if (nodes.isEmpty()) {
            return SystemSnapshot.EMPTY;
        }

        long totalEnergy = 0L;
        long totalCapacity = 0L;
        long generationPerTick = 0L;
        long usagePerTick = 0L;
        int wireCount = 0;
        int generatorCount = 0;
        int consumerCount = 0;
        int monitorCount = 0;

        for (BlockPos pos : nodes) {
            Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
            if (beOpt.isEmpty()) {
                continue;
            }
            BlockEntityInstance be = beOpt.get();
            if (be instanceof LapisWireBlockEntity wire) {
                wireCount++;
                totalEnergy += wire.getEnergy();
                totalCapacity += wire.getCapacity();
            } else if (be instanceof EnergySwitchBlockEntity repeater) {
                if (!repeater.isLocked()) {
                    totalEnergy += repeater.getStoredEnergy();
                    totalCapacity += EnergySwitchBlockEntity.CAPACITY;
                }
            } else if (be instanceof EnergyRouterBlockEntity router) {
                totalEnergy += router.getStoredEnergy();
                totalCapacity += EnergyRouterBlockEntity.CAPACITY;
            } else if (be instanceof MonitorBlockEntity) {
                monitorCount++;
            } else if (be instanceof EnergyStorage storage) {
                totalEnergy += storage.getEnergy();
                totalCapacity += storage.getCapacity();
                long gen = storage.getGenerationPerTick(world, pos);
                long use = storage.getUsagePerTick(world, pos);
                generationPerTick += gen;
                usagePerTick += use;
                if (storage.canExtract() && !storage.canInsert()) {
                    generatorCount++;
                } else if (storage.canInsert() && !storage.canExtract()) {
                    consumerCount++;
                } else {
                    if (gen > 0L) generatorCount++;
                    if (use > 0L) consumerCount++;
                }
            }
        }

        int visualLevel = computeVisualLevel(totalEnergy, totalCapacity);
        return new SystemSnapshot(
                totalEnergy,
                totalCapacity,
                generationPerTick,
                usagePerTick,
                nodes.size(),
                wireCount,
                generatorCount,
                consumerCount,
                monitorCount,
                visualLevel
        );
    }

    public static boolean isSystemNode(WorldAccess world, BlockPos pos) {
        ResourceId id = world.getBlockId(pos);
        if (ModBlocks.LAPIS_WIRE.equals(id)
                || ModBlocks.MONITOR.equals(id)
                || ModBlocks.ENERGY_SWITCH.equals(id)
                || ModBlocks.ENERGY_ROUTER.equals(id)) {
            return true;
        }
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        return beOpt.isPresent() && beOpt.get() instanceof EnergyStorage;
    }

    /**
     * Determines whether system traversal can step from {@code from} to {@code to} along {@code dir}.
     * Unlocked {@link EnergySwitchBlock}s only bridge along their Front/Back axis; when locked by
     * side redstone, traversal stops so both sides remain completely independent systems.
     */
    private static boolean canTraverseSystemEdge(WorldAccess world, BlockPos from, BlockPos to, Direction dir) {
        if (!isSystemNode(world, to)) {
            return false;
        }

        if (ModBlocks.ENERGY_SWITCH.equals(world.getBlockId(from))) {
            if (!isSwitchOpenOnSide(world, from, dir)) {
                return false;
            }
        }

        if (ModBlocks.ENERGY_SWITCH.equals(world.getBlockId(to))) {
            if (!isSwitchOpenOnSide(world, to, dir.opposite())) {
                return false;
            }
        }

        if (ModBlocks.ENERGY_ROUTER.equals(world.getBlockId(from))) {
            if (!isRouterOpenOnSide(world, from, dir)) {
                return false;
            }
        }

        if (ModBlocks.ENERGY_ROUTER.equals(world.getBlockId(to))) {
            if (!isRouterOpenOnSide(world, to, dir.opposite())) {
                return false;
            }
        }

        return true;
    }

    private static boolean isRouterOpenOnSide(WorldAccess world, BlockPos routerPos, Direction side) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(routerPos);
        if (beOpt.isPresent() && beOpt.get() instanceof EnergyRouterBlockEntity router) {
            return router.isOpenOnSide(side);
        }
        Direction facing = world.getBlockState(routerPos).get(EnergyRouterBlock.FACING);
        if (side == facing.opposite()) return true;
        if (side == facing) return world.getBlockState(routerPos).get(EnergyRouterBlock.OUT_FRONT);
        if (side == facing.counterClockWise()) return world.getBlockState(routerPos).get(EnergyRouterBlock.OUT_LEFT);
        if (side == facing.clockWise()) return world.getBlockState(routerPos).get(EnergyRouterBlock.OUT_RIGHT);
        return false;
    }

    private static boolean isSwitchOpenOnSide(WorldAccess world, BlockPos repeaterPos, Direction side) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(repeaterPos);
        if (beOpt.isPresent() && beOpt.get() instanceof EnergySwitchBlockEntity repeater) {
            if (repeater.isLocked()) {
                return false;
            }
            Direction facing = repeater.getFacing();
            return side == facing || side == facing.opposite();
        }
        Direction facing = world.getBlockState(repeaterPos).get(EnergySwitchBlock.FACING);
        boolean locked = world.getBlockState(repeaterPos).get(EnergySwitchBlock.LOCKED);
        return !locked && (side == facing || side == facing.opposite());
    }

    public record SystemSnapshot(
            long totalEnergy,
            long totalCapacity,
            long generationPerTick,
            long usagePerTick,
            int totalNodes,
            int wireCount,
            int generatorCount,
            int consumerCount,
            int monitorCount,
            int visualLevel
    ) {
        public static final SystemSnapshot EMPTY = new SystemSnapshot(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        public long netPerTick() {
            return generationPerTick - usagePerTick;
        }

        public float fillRatio() {
            if (totalCapacity <= 0L) {
                return 0.0f;
            }
            return Math.min(1.0f, Math.max(0.0f, (float) totalEnergy / (float) totalCapacity));
        }

        public int fillPercent() {
            return Math.round(fillRatio() * 100.0f);
        }
    }

    private static boolean isWire(WorldAccess world, BlockPos pos) {
        ResourceId id = world.getBlockId(pos);
        return ModBlocks.LAPIS_WIRE.equals(id);
    }

    private static BlockPos findLeader(Set<BlockPos> positions) {
        BlockPos best = null;
        for (BlockPos pos : positions) {
            if (best == null || comparePos(pos, best) < 0) {
                best = pos;
            }
        }
        return best;
    }

    private static int comparePos(BlockPos a, BlockPos b) {
        if (a.x() != b.x()) return Integer.compare(a.x(), b.x());
        if (a.y() != b.y()) return Integer.compare(a.y(), b.y());
        return Integer.compare(a.z(), b.z());
    }

    private record WireNode(BlockPos pos, LapisWireBlockEntity entity) {
    }
}
