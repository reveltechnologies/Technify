package com.reveltechnologies.technify.api.energy;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.block.EnergyCrossoverBlock;
import com.reveltechnologies.technify.block.EnergyCrossoverBlockEntity;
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
public final class EnergyNetwork {
    public static final int MAX_NODES = 1024;
    public static final long LAPIS_BLOCK_EXPLOSION_THRESHOLD = 100_000L;
    public static final float LAPIS_BLOCK_EXPLOSION_POWER = 4.0f;
    private static final Direction[] HORIZONTAL_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private EnergyNetwork() {
    }
    public static boolean isConduit(WorldAccess world, BlockPos pos) {
        ResourceId id = world.getBlockId(pos);
        if (ModBlocks.LAPIS_WIRE.equals(id)
                || ModBlocks.ENERGY_ROUTER.equals(id)
                || ModBlocks.ENERGY_CROSSOVER.equals(id)
                || ModBlocks.ENERGY_CUBE.equals(id)) {
            return true;
        }
        if (ModBlocks.ENERGY_SWITCH.equals(id)) {
            Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
            return beOpt.isPresent() && beOpt.get() instanceof EnergySwitchBlockEntity sw && !sw.isLocked();
        }
        return false;
    }

    public static Set<BlockPos> findConnectedWires(WorldAccess world, BlockPos start, int maxNodes) {
        Set<BlockPos> visited = new LinkedHashSet<>();
        if (!isConduit(world, start)) {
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
                if (!visited.contains(next) && isConduit(world, next) && canTraverseSystemEdge(world, current, next, dir)) {
                    visited.add(next);
                    queue.add(next);
                    if (visited.size() >= maxNodes) {
                        return visited;
                    }
                }
            }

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

    public static void tickNetworkIfLeader(WorldAccess world, BlockPos callerPos) {
        Set<BlockPos> networkPositions = findConnectedWires(world, callerPos, MAX_NODES);
        if (networkPositions.isEmpty()) {
            return;
        }

        BlockPos leader = findLeader(networkPositions);
        if (!callerPos.equals(leader)) {
            return;
        }

        List<BlockPos> conduitPositions = new ArrayList<>(networkPositions);
        List<EnergyStorage> generators = new ArrayList<>();
        List<EnergyStorage> storageBuffers = new ArrayList<>();
        List<EnergyStorage> activeConsumers = new ArrayList<>();
        Set<BlockPos> checkedEndpoints = new LinkedHashSet<>();

        for (BlockPos nodePos : conduitPositions) {
            if (ModBlocks.ENERGY_CUBE.equals(world.getBlockId(nodePos))) {
                Optional<EnergyStorage> capOpt = world.getCapability(nodePos, EnergyStorage.CAPABILITY_ID, Direction.UP);
                capOpt.ifPresent(storageBuffers::add);
            }
        }

        for (BlockPos nodePos : conduitPositions) {
            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = nodePos.relative(dir);
                if (networkPositions.contains(neighborPos) || !checkedEndpoints.add(neighborPos)) {
                    continue;
                }
                if (ModBlocks.ENERGY_SWITCH.equals(world.getBlockId(nodePos)) && !isSwitchOpenOnSide(world, nodePos, dir)) {
                    continue;
                }
                if (ModBlocks.ENERGY_ROUTER.equals(world.getBlockId(nodePos)) && !isRouterOpenOnSide(world, nodePos, dir)) {
                    continue;
                }
                if (ModBlocks.ENERGY_CROSSOVER.equals(world.getBlockId(nodePos)) && !isCrossoverOpenOnSide(world, nodePos, dir)) {
                    continue;
                }
                Optional<EnergyStorage> capOpt = world.getCapability(neighborPos, EnergyStorage.CAPABILITY_ID, dir.opposite());
                if (capOpt.isPresent()) {
                    EnergyStorage storage = capOpt.get();
                    boolean canIn = storage.canInsert();
                    boolean canOut = storage.canExtract();
                    if (canOut && !canIn) {
                        generators.add(storage);
                    } else if (canOut && canIn) {
                        storageBuffers.add(storage);
                    } else if (canIn) {
                        activeConsumers.add(storage);
                    }
                }
            }
        }

        long available = 0L;
        for (EnergyStorage gen : generators) {
            available += gen.extract(LapisWireBlockEntity.TRANSFER_RATE, true);
        }
        for (EnergyStorage buf : storageBuffers) {
            available += buf.extract(LapisWireBlockEntity.TRANSFER_RATE, true);
        }

        long transferred = 0L;
        // Pass 1: generators -> activeConsumers
        transferred += transferBetween(generators, activeConsumers);
        // Pass 2: storageBuffers -> remaining activeConsumers
        transferred += transferBetween(storageBuffers, activeConsumers);
        // Pass 3: remaining generators -> storageBuffers (Energy Cubes)
        transferred += transferBetween(generators, storageBuffers);
        // Pass 4: equalize energy between contacting/networked storage buffers
        transferred += equalizeStorage(storageBuffers);

        long visualAmount = Math.max(transferred, available);
        int visualLevel = visualAmount <= 0L ? 0 : computeVisualLevel(visualAmount, LapisWireBlockEntity.TRANSFER_RATE);

        for (BlockPos nodePos : conduitPositions) {
            Optional<BlockEntityInstance> beOpt = world.getBlockEntity(nodePos);
            if (beOpt.isEmpty()) {
                continue;
            }
            BlockEntityInstance be = beOpt.get();
            if (be instanceof LapisWireBlockEntity wire) {
                wire.setVisualLevel(visualLevel);
                if (world.getBlockState(nodePos).get(LapisWireBlock.ENERGY) != visualLevel) {
                    world.setBlockStateProperty(nodePos, LapisWireBlock.ENERGY, visualLevel);
                }
            } else if (be instanceof EnergySwitchBlockEntity sw) {
                sw.setVisualLevel(visualLevel);
            } else if (be instanceof EnergyRouterBlockEntity router) {
                router.setVisualLevel(visualLevel);
            } else if (be instanceof EnergyCrossoverBlockEntity cross) {
                cross.setVisualLevel(visualLevel);
            }
        }

        Set<BlockPos> adjacentLapisBlocks = new LinkedHashSet<>();
        for (BlockPos nodePos : conduitPositions) {
            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = nodePos.relative(dir);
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

    private static long equalizeStorage(List<EnergyStorage> buffers) {
        if (buffers.size() < 2) {
            return 0L;
        }
        long total = 0L;
        for (EnergyStorage buf : buffers) {
            total += buf.getEnergy();
        }
        long avg = total / buffers.size();
        long moved = 0L;
        for (EnergyStorage target : buffers) {
            long deficit = avg - target.getEnergy();
            if (deficit <= 0L) {
                continue;
            }
            long wants = target.insert(deficit, true);
            if (wants <= 0L) {
                continue;
            }
            for (EnergyStorage source : buffers) {
                if (source == target || wants <= 0L) {
                    continue;
                }
                long surplus = source.getEnergy() - avg;
                if (surplus <= 0L) {
                    continue;
                }
                long canPull = source.extract(Math.min(surplus, wants), true);
                if (canPull <= 0L) {
                    continue;
                }
                long accepted = target.insert(canPull, false);
                if (accepted > 0L) {
                    source.extract(accepted, false);
                    wants -= accepted;
                    moved += accepted;
                }
            }
        }
        return moved;
    }

    private static long transferBetween(List<EnergyStorage> sources, List<EnergyStorage> targets) {
        long moved = 0L;
        if (sources.isEmpty() || targets.isEmpty()) {
            return 0L;
        }
        for (EnergyStorage target : targets) {
            if (!target.canInsert()) {
                continue;
            }
            long wants = target.insert(LapisWireBlockEntity.TRANSFER_RATE, true);
            if (wants <= 0L) {
                continue;
            }
            for (EnergyStorage source : sources) {
                if (wants <= 0L) {
                    break;
                }
                if (!source.canExtract()) {
                    continue;
                }
                long canPull = source.extract(wants, true);
                if (canPull <= 0L) {
                    continue;
                }
                long accepted = target.insert(canPull, false);
                if (accepted > 0L) {
                    source.extract(accepted, false);
                    wants -= accepted;
                    moved += accepted;
                }
            }
        }
        return moved;
    }

    public static boolean hasLivePower(WorldAccess world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            Optional<BlockEntityInstance> beOpt = world.getBlockEntity(neighborPos);
            if (beOpt.isPresent()) {
                BlockEntityInstance be = beOpt.get();
                if (be instanceof LapisWireBlockEntity wire && wire.getVisualLevel() > 0) {
                    return true;
                }
                if (be instanceof EnergySwitchBlockEntity sw && !sw.isLocked() && sw.getVisualLevel() > 0) {
                    return true;
                }
                if (be instanceof EnergyRouterBlockEntity router && router.getVisualLevel() > 0) {
                    return true;
                }
                if (be instanceof EnergyCrossoverBlockEntity cross && cross.getVisualLevel() > 0) {
                    return true;
                }
            }
            Optional<EnergyStorage> capOpt = world.getCapability(neighborPos, EnergyStorage.CAPABILITY_ID, dir.opposite());
            if (capOpt.isPresent()) {
                EnergyStorage storage = capOpt.get();
                if (storage.getEnergy() > 0L || (storage.canExtract() && storage.extract(1L, true) > 0L)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int computeVisualLevel(long energy, long capacity) {
        if (energy <= 0L || capacity <= 0L) {
            return 0;
        }
        float ratio = Math.min(1.0f, Math.max(0.0f, (float) energy / (float) capacity));
        int scaled = Math.round(ratio * 15.0f);
        return Math.max(1, Math.min(15, scaled));
    }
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
            if (be instanceof LapisWireBlockEntity) {
                wireCount++;
            } else if (be instanceof EnergySwitchBlockEntity || be instanceof EnergyRouterBlockEntity || be instanceof EnergyCrossoverBlockEntity) {
                // Inline relays do not store energy
            } else if (be instanceof MonitorBlockEntity) {
                monitorCount++;
            } else if (be instanceof EnergyStorage storage) {
                if (storage.getCapacity() > 0L) {
                    totalEnergy += storage.getEnergy();
                    totalCapacity += storage.getCapacity();
                }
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

        int visualLevel = totalCapacity > 0L
                ? computeVisualLevel(totalEnergy, totalCapacity)
                : computeVisualLevel(generationPerTick, LapisWireBlockEntity.TRANSFER_RATE);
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
                || ModBlocks.ENERGY_ROUTER.equals(id)
                || ModBlocks.ENERGY_CROSSOVER.equals(id)) {
            return true;
        }
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        return beOpt.isPresent() && beOpt.get() instanceof EnergyStorage;
    }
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

        if (ModBlocks.ENERGY_CROSSOVER.equals(world.getBlockId(from))) {
            if (!isCrossoverOpenOnSide(world, from, dir)) {
                return false;
            }
        }

        if (ModBlocks.ENERGY_CROSSOVER.equals(world.getBlockId(to))) {
            if (!isCrossoverOpenOnSide(world, to, dir.opposite())) {
                return false;
            }
        }

        return true;
    }

    private static boolean isCrossoverOpenOnSide(WorldAccess world, BlockPos pos, Direction side) {
        Direction facing = world.getBlockState(pos).get(EnergyCrossoverBlock.FACING);
        return side == facing || side == facing.opposite();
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
