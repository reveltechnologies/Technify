package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.Vec3;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.media.BeamEffectSpec;
import com.reveltechnologies.revel_lib.api.world.DamageSpec;
import com.reveltechnologies.revel_lib.api.world.EntitySnapshot;
import com.reveltechnologies.revel_lib.api.world.RayFilter;
import com.reveltechnologies.revel_lib.api.world.RayHitResult;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
public final class TeslaCoilBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 100_000L;
    public static final long MAX_INSERT_PER_TICK = 1_000L;
    public static final int ZAP_INTERVAL_TICKS = 15;
    public static final int MAX_CHAIN_TARGETS = 12;
    public static final double CHAIN_HALF_EXTENT = 1.15;

    public static final ResourceId ELECTRIC_DAMAGE_TYPE = ResourceId.of(TechnifyMod.MOD_ID, "electric");
    public static final int ELECTRIC_FLASH_RGB = 0x4CE4FF;
    public static final int ARC_PRIMARY_RGB = 0x5CE8FF;
    public static final int ARC_CHAIN_RGB = 0x8AF4FF;

    private static final ResourceId SPARK_PARTICLE = ResourceId.minecraft("electric_spark");
    private static final ResourceId ZAP_SOUND = ResourceId.minecraft("entity.lightning_bolt.impact");

    private static final long[] THRESHOLDS = {0L, 200L, 2_000L, 10_000L, 35_000L, 75_000L};
    private static final double[] HALF_EXTENTS = {0.0, 0.75, 1.25, 1.75, 2.25, 2.75};
    private static final float[] DAMAGES = {0.0f, 1.0f, 1.75f, 2.5f, 3.25f, 4.0f};
    private static final long[] ZAP_COSTS = {0L, 40L, 70L, 110L, 160L, 220L};

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_POWER_LEVEL = "powerLevel";

    private long energy;
    private int powerLevel;
    private int tickCounter;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        boolean dirty = false;
        int nextLevel = computePowerLevel(energy);
        if (nextLevel != this.powerLevel) {
            this.powerLevel = nextLevel;
            dirty = true;
            if (world.getBlockState(pos).get(TeslaCoilBlock.POWER) != nextLevel) {
                world.setBlockStateProperty(pos, TeslaCoilBlock.POWER, nextLevel);
            }
        }

        if (nextLevel > 0) {
            tickCounter++;
            if (tickCounter % 10 == 0) {
                world.spawnParticle(SPARK_PARTICLE, pos.x() + 0.5, pos.y() + 1.08, pos.z() + 0.5, 0.0, 0.04, 0.0);
            }

            if (tickCounter % ZAP_INTERVAL_TICKS == 0) {
                double half = HALF_EXTENTS[nextLevel];
                float dmg = DAMAGES[nextLevel];
                long zapCost = ZAP_COSTS[nextLevel];

                Vec3 origin = Vec3.of(pos.x() + 0.5, pos.y() + 0.92, pos.z() + 0.5);
                Vec3 min = Vec3.of(origin.x() - half, origin.y() - 0.5, origin.z() - half);
                Vec3 max = Vec3.of(origin.x() + half, origin.y() + 2.5, origin.z() + half);

                List<EntitySnapshot> candidates = world.findLivingEntities(min, max);
                Set<Integer> hitIds = new HashSet<>();
                Deque<EntitySnapshot> chainQueue = new ArrayDeque<>();
                boolean zappedAny = false;

                for (EntitySnapshot target : candidates) {
                    if (energy < zapCost || hitIds.size() >= MAX_CHAIN_TARGETS) {
                        break;
                    }
                    if (!hasClearSight(world, origin, target.boundingCenter(), 0.45)) {
                        continue;
                    }
                    DamageSpec primaryDamage = DamageSpec.builder(ELECTRIC_DAMAGE_TYPE, dmg)
                            .hurtTintRgb(ELECTRIC_FLASH_RGB)
                            .build();
                    if (world.damageEntity(target.entityId(), primaryDamage)) {
                        energy -= zapCost;
                        dirty = true;
                        zappedAny = true;
                        hitIds.add(target.entityId());
                        chainQueue.add(target);
                        world.spawnBeamEffect(
                                origin,
                                target.boundingCenter(),
                                BeamEffectSpec.builder(BeamEffectSpec.Style.JAGGED)
                                        .colorRgb(ARC_PRIMARY_RGB)
                                        .width(0.06f)
                                        .durationTicks(6)
                                        .amplitude(0.22f)
                                        .trailParticle(SPARK_PARTICLE)
                                        .build()
                        );
                        world.spawnParticle(
                                SPARK_PARTICLE,
                                target.boundingCenter().x(),
                                target.boundingCenter().y(),
                                target.boundingCenter().z(),
                                0.0, 0.05, 0.0
                        );
                    }
                }

                float chainDamage = Math.max(1.0f, dmg * 0.75f);
                while (!chainQueue.isEmpty() && hitIds.size() < MAX_CHAIN_TARGETS) {
                    EntitySnapshot current = chainQueue.poll();
                    Vec3 c = current.boundingCenter();
                    Vec3 cMin = Vec3.of(c.x() - CHAIN_HALF_EXTENT, c.y() - CHAIN_HALF_EXTENT, c.z() - CHAIN_HALF_EXTENT);
                    Vec3 cMax = Vec3.of(c.x() + CHAIN_HALF_EXTENT, c.y() + CHAIN_HALF_EXTENT, c.z() + CHAIN_HALF_EXTENT);

                    for (EntitySnapshot neighbor : world.findLivingEntities(cMin, cMax)) {
                        if (hitIds.size() >= MAX_CHAIN_TARGETS) {
                            break;
                        }
                        if (hitIds.contains(neighbor.entityId())) {
                            continue;
                        }
                        if (!hasClearSight(world, c, neighbor.boundingCenter(), 0.0)) {
                            continue;
                        }
                        DamageSpec secondaryDamage = DamageSpec.builder(ELECTRIC_DAMAGE_TYPE, chainDamage)
                                .hurtTintRgb(ELECTRIC_FLASH_RGB)
                                .build();
                        if (world.damageEntity(neighbor.entityId(), secondaryDamage)) {
                            hitIds.add(neighbor.entityId());
                            chainQueue.add(neighbor);
                            world.spawnBeamEffect(
                                    c,
                                    neighbor.boundingCenter(),
                                    BeamEffectSpec.builder(BeamEffectSpec.Style.JAGGED)
                                            .colorRgb(ARC_CHAIN_RGB)
                                            .width(0.045f)
                                            .durationTicks(5)
                                            .amplitude(0.22f)
                                            .trailParticle(SPARK_PARTICLE)
                                            .build()
                            );
                            world.spawnParticle(
                                    SPARK_PARTICLE,
                                    neighbor.boundingCenter().x(),
                                    neighbor.boundingCenter().y(),
                                    neighbor.boundingCenter().z(),
                                    0.0, 0.05, 0.0
                            );
                        }
                    }
                }

                if (zappedAny) {
                    world.playSound(pos, ZAP_SOUND, 0.35f, 1.85f);
                }
            }
        }

        if (dirty) {
            world.markDirty(pos);
        }
    }

    private static boolean hasClearSight(WorldAccess world, Vec3 from, Vec3 to, double startOffset) {
        double dist = from.distanceTo(to);
        if (dist <= 0.1) {
            return true;
        }
        double rayDist = dist - startOffset - 0.15;
        if (rayDist <= 0.05) {
            return true;
        }
        Vec3 dir = to.subtract(from).normalize();
        Vec3 rayStart = startOffset > 0.0 ? from.add(dir.scale(startOffset)) : from;
        RayHitResult hit = world.raycast(rayStart, dir, rayDist, RayFilter.SOLID);
        return !hit.hit();
    }

    public static int computePowerLevel(long stored) {
        for (int i = 5; i >= 1; i--) {
            if (stored >= THRESHOLDS[i]) {
                return i;
            }
        }
        return 0;
    }

    public int getPowerLevel() {
        return powerLevel;
    }

    public float getCurrentDamage() {
        return DAMAGES[Math.max(0, Math.min(5, powerLevel))];
    }

    public String getRangeLabel() {
        return powerLevel <= 0 ? "OFFLINE" : (powerLevel + "x" + powerLevel);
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
    public long insert(long maxAmount, boolean simulate) {
        if (maxAmount <= 0L) {
            return 0L;
        }
        long accepted = Math.min(CAPACITY - energy, Math.min(maxAmount, MAX_INSERT_PER_TICK));
        if (!simulate && accepted > 0L) {
            energy += accepted;
        }
        return accepted;
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        return 0L;
    }

    @Override
    public boolean canInsert() {
        return true;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putInt(TAG_POWER_LEVEL, powerLevel);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.powerLevel = Math.max(0, Math.min(5, tag.getInt(TAG_POWER_LEVEL, computePowerLevel(this.energy))));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
