package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.registry.ModBlocks;

import java.util.Optional;

/**
 * Block entity for the Lightning Collector. Converts a vanilla copper lightning rod placed on top
 * into a Technify-retextured {@link CollectorRodBlock}, attracts lightning during thunderstorms
 * (when a rod is present and has sky access), stores a large burst of energy, slowly pushes it to
 * connected systems, and passively decays stored energy every tick regardless of usage.
 */
public final class LightningCollectorBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 100_000L;
    public static final long LIGHTNING_ENERGY_GAIN = 50_000L;
    public static final long MAX_EXTRACT_PER_TICK = 80L;
    public static final long PASSIVE_DECAY_PER_TICK = 10L;
    public static final int ROD_FLASH_DURATION_TICKS = 20;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_COOLDOWN = "storm_cooldown";
    private static final String TAG_FLASH = "rod_flash";
    private static final String TAG_BUILT_IN_ROD = "builtInRodSpawned";

    private static final ResourceId THUNDER_SOUND = ResourceId.minecraft("entity.lightning_bolt.thunder");
    private static final ResourceId SPARK_PARTICLE = ResourceId.minecraft("electric_spark");

    private static final Direction[] OUTPUT_SIDES = {
            Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private long energy;
    private int stormStrikeCooldown = 120;
    private int rodFlashTicks;
    private long lastOutputPerTick;
    private boolean builtInRodSpawned;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        boolean dirty = false;
        BlockPos rodPos = pos.relative(Direction.UP);
        boolean hasVanillaRod = world.isBlockRegistered(LightningCollectorBlock.VANILLA_LIGHTNING_ROD);
        ResourceId aboveId = world.getBlockId(rodPos);

        // Retexture player-placed vanilla copper lightning rod into the Technify collector rod
        if (hasVanillaRod && LightningCollectorBlock.VANILLA_LIGHTNING_ROD.equals(aboveId)) {
            world.setBlock(rodPos, ModBlocks.COLLECTOR_ROD);
            aboveId = ModBlocks.COLLECTOR_ROD;
        } else if (!hasVanillaRod) {
            // Legacy MC version without copper lightning rods: ensure built-in rod spawns when space is clear
            if (ModBlocks.COLLECTOR_ROD.equals(aboveId)) {
                builtInRodSpawned = true;
            } else if (!builtInRodSpawned && world.isAir(rodPos)) {
                world.setBlock(rodPos, ModBlocks.COLLECTOR_ROD);
                aboveId = ModBlocks.COLLECTOR_ROD;
                builtInRodSpawned = true;
                dirty = true;
            }
        }

        boolean hasRod = ModBlocks.COLLECTOR_ROD.equals(aboveId);

        // Handle lightning rod powered flash decay
        if (rodFlashTicks > 0) {
            rodFlashTicks--;
            dirty = true;
            if (rodFlashTicks == 0 && hasRod && world.getBlockState(rodPos).get(CollectorRodBlock.POWERED)) {
                world.setBlockStateProperty(rodPos, CollectorRodBlock.POWERED, false);
            }
        }

        // Attract lightning strikes during thunderstorms when a rod is mounted and can see the sky
        if (hasRod && world.isThundering() && world.canSeeSky(rodPos)) {
            stormStrikeCooldown--;
            dirty = true;
            if (stormStrikeCooldown <= 0) {
                world.spawnLightning(rodPos, true);
                onLightningHit(world, pos);
                stormStrikeCooldown = 200 + (int) Math.floorMod(world.getGameTime() * 31L + pos.hashCode(), 201);
            }
        }

        // Slowly push energy to adjacent systems and always apply passive decay
        lastOutputPerTick = 0L;
        if (energy > 0L) {
            long remainingBudget = Math.min(energy, MAX_EXTRACT_PER_TICK);
            long sentTotal = 0L;
            for (Direction side : OUTPUT_SIDES) {
                if (remainingBudget <= 0L || energy <= 0L) {
                    break;
                }
                BlockPos neighborPos = pos.relative(side);
                Optional<EnergyStorage> neighborCap =
                        world.getCapability(neighborPos, EnergyStorage.CAPABILITY_ID, side.opposite());
                if (neighborCap.isPresent()) {
                    EnergyStorage receiver = neighborCap.get();
                    if (receiver.canInsert()) {
                        long toSend = Math.min(remainingBudget, energy);
                        long accepted = receiver.insert(toSend, false);
                        if (accepted > 0L) {
                            energy -= accepted;
                            remainingBudget -= accepted;
                            sentTotal += accepted;
                        }
                    }
                }
            }
            lastOutputPerTick = sentTotal;
            energy = Math.max(0L, energy - PASSIVE_DECAY_PER_TICK);
            dirty = true;
        }

        int desiredStage = computeChargeStage(energy);
        if (world.getBlockState(pos).get(LightningCollectorBlock.CHARGE) != desiredStage) {
            world.setBlockStateProperty(pos, LightningCollectorBlock.CHARGE, desiredStage);
        }

        if (dirty) {
            world.markDirty(pos);
        }
    }

    public void onLightningHit(WorldAccess world, BlockPos pos) {
        energy = Math.min(CAPACITY, energy + LIGHTNING_ENERGY_GAIN);
        rodFlashTicks = ROD_FLASH_DURATION_TICKS;

        BlockPos rodPos = pos.relative(Direction.UP);
        if (ModBlocks.COLLECTOR_ROD.equals(world.getBlockId(rodPos))) {
            world.setBlockStateProperty(rodPos, CollectorRodBlock.POWERED, true);
        }

        world.playSound(rodPos, THUNDER_SOUND, 0.9f, 1.0f);
        for (int i = 0; i < 8; i++) {
            double ox = ((i % 3) - 1) * 0.25;
            double oy = 0.4 + (i % 4) * 0.2;
            double oz = ((i / 3) - 1) * 0.25;
            world.spawnParticle(SPARK_PARTICLE, rodPos.x() + 0.5 + ox, rodPos.y() + oy, rodPos.z() + 0.5 + oz, 0.0, 0.08, 0.0);
        }

        int desiredStage = computeChargeStage(energy);
        if (world.getBlockState(pos).get(LightningCollectorBlock.CHARGE) != desiredStage) {
            world.setBlockStateProperty(pos, LightningCollectorBlock.CHARGE, desiredStage);
        }
        world.markDirty(pos);
    }

    public static int computeChargeStage(long storedEnergy) {
        if (storedEnergy <= 0L) {
            return 0;
        }
        double ratio = (double) storedEnergy / (double) CAPACITY;
        if (ratio <= 0.25) {
            return 1;
        }
        if (ratio <= 0.50) {
            return 2;
        }
        if (ratio <= 0.75) {
            return 3;
        }
        return 4;
    }

    public static boolean hasRod(WorldAccess world, BlockPos pos) {
        BlockPos rodPos = pos.relative(Direction.UP);
        ResourceId aboveId = world.getBlockId(rodPos);
        return ModBlocks.COLLECTOR_ROD.equals(aboveId)
                || LightningCollectorBlock.VANILLA_LIGHTNING_ROD.equals(aboveId);
    }

    public static boolean canAttractLightning(WorldAccess world, BlockPos pos) {
        BlockPos rodPos = pos.relative(Direction.UP);
        return hasRod(world, pos) && world.canSeeSky(rodPos);
    }

    public long getLastOutputPerTick() {
        return lastOutputPerTick;
    }

    @Override
    public long getEnergy() {
        return energy;
    }

    @Override
    public long getCapacity() {
        return CAPACITY;
    }

    @Override
    public long insert(long amount, boolean simulate) {
        return 0L;
    }

    @Override
    public long extract(long amount, boolean simulate) {
        if (amount <= 0L || energy <= 0L) {
            return 0L;
        }
        long extracted = Math.min(energy, Math.min(amount, MAX_EXTRACT_PER_TICK));
        if (!simulate) {
            energy -= extracted;
        }
        return extracted;
    }

    @Override
    public boolean canInsert() {
        return false;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public long getGenerationPerTick(WorldAccess world, BlockPos pos) {
        return energy > 0L ? Math.min(energy, MAX_EXTRACT_PER_TICK) : 0L;
    }

    @Override
    public long getUsagePerTick(WorldAccess world, BlockPos pos) {
        return 0L;
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putInt(TAG_COOLDOWN, stormStrikeCooldown);
        tag.putInt(TAG_FLASH, rodFlashTicks);
        tag.putBoolean(TAG_BUILT_IN_ROD, builtInRodSpawned);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.stormStrikeCooldown = Math.max(1, tag.getInt(TAG_COOLDOWN, 120));
        this.rodFlashTicks = Math.max(0, tag.getInt(TAG_FLASH, 0));
        this.builtInRodSpawned = tag.getBoolean(TAG_BUILT_IN_ROD, false);
    }
}
