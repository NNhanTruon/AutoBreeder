package com.autobreeder.core;

import com.autobreeder.AutoBreederMod;
import com.autobreeder.config.AutoBreederConfig;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AutoBreederManager {
    private AutoBreederConfig config;
    private final CooldownManager cooldowns = new CooldownManager();
    private long tickCounter;
    private long pairsProcessed;
    private long pairsSucceeded;

    public AutoBreederManager(AutoBreederConfig config) {
        this.config = config;
    }

    public void applyConfig(AutoBreederConfig config) {
        this.config = config;
    }

    public void onServerStarted(MinecraftServer server) {
        tickCounter = 0;
        cooldowns.clear();
        pairsProcessed = 0;
        pairsSucceeded = 0;
    }

    public void onServerStopping(MinecraftServer server) {
        cooldowns.clear();
    }

    public void tick(MinecraftServer server) {
        cooldowns.tick();

        if (!config.enabled) {
            return;
        }

        tickCounter++;
        if (tickCounter % config.scan_interval_ticks != 0) {
            return;
        }

        for (ServerWorld world : server.getAllLevels()) {
            processWorld(server, world);
        }
    }

    private void processWorld(MinecraftServer server, ServerWorld world) {
        Set<UUID> reservedMobs = new HashSet<>();
        int processed = 0;

        List<AnimalEntity> candidates = collectCandidates(server, world);

        for (AnimalEntity animal : candidates) {
            if (processed >= config.max_pairs_per_cycle) {
                break;
            }
            if (reservedMobs.contains(animal.getUUID())) {
                continue;
            }

            AnimalEntity partner = findPartner(world, animal, reservedMobs);
            if (partner == null) {
                continue;
            }

            reservedMobs.add(animal.getUUID());
            reservedMobs.add(partner.getUUID());

            processed++;
            pairsProcessed++;

            if (processPair(world, animal, partner)) {
                pairsSucceeded++;
            }
        }
    }

    private List<AnimalEntity> collectCandidates(MinecraftServer server, ServerWorld world) {
        List<AnimalEntity> result = new ArrayList<>();

        for (AnimalEntity animal : world.getEntitiesByClass(
                AnimalEntity.class,
                new Box(
                        world.getWorldBorder().getMinX(),
                        world.getBottomY(),
                        world.getWorldBorder().getMinZ(),
                        world.getWorldBorder().getMaxX(),
                        world.getTopY(),
                        world.getWorldBorder().getMaxZ()
                ),
                entity -> isCandidate(server, entity)
        )) {
            result.add(animal);
        }

        return result;
    }

    private boolean isCandidate(MinecraftServer server, AnimalEntity animal) {
        if (animal.isRemoved() || animal.isDead()) {
            return false;
        }
        if (animal.isBaby() || animal.isInLove()) {
            return false;
        }
        if (cooldowns.isOnCooldown(animal.getUUID())) {
            return false;
        }
        return hasNearbyPlayer(server, animal);
    }

    private boolean hasNearbyPlayer(MinecraftServer server, AnimalEntity animal) {
        final double maxDistanceSq = 128.0 * 128.0;
        for (var player : server.getPlayerList().getPlayers()) {
            if (player.level() == animal.level() && player.distanceToSqr(animal) <= maxDistanceSq) {
                return true;
            }
        }
        return false;
    }

    private AnimalEntity findPartner(ServerWorld world, AnimalEntity animal, Set<UUID> reserved) {
        double radius = config.partner_radius;
        Box box = animal.getBoundingBox().expand(radius);

        AnimalEntity nearest = null;
        double nearestSq = Double.MAX_VALUE;

        for (AnimalEntity other : world.getEntitiesByClass(
                AnimalEntity.class,
                box,
                candidate -> candidate != animal
                        && !reserved.contains(candidate.getUUID())
                        && !candidate.isRemoved()
                        && !candidate.isDead()
                        && !candidate.isBaby()
                        && !candidate.isInLove()
                        && !cooldowns.isOnCooldown(candidate.getUUID())
                        && animal.canBreedWith(candidate)
                        && animal.squaredDistanceTo(candidate) <= radius * radius
        )) {
            double distanceSq = animal.squaredDistanceTo(other);
            if (distanceSq < nearestSq) {
                nearestSq = distanceSq;
                nearest = other;
            }
        }

        return nearest;
    }

    private boolean processPair(ServerWorld world, AnimalEntity first, AnimalEntity second) {
        if (!validatePair(first, second)) {
            return false;
        }

        InventoryView food = ContainerScanner.scan(world, first, config.scan_radius);
        FoodReservation reservation = FoodReservation.find(
                food,
                stack -> FoodResolver.isValid(first, stack) && FoodResolver.isValid(second, stack)
        );

        if (reservation == null) {
            debug("No shared valid food for pair " + first.getUUID() + " / " + second.getUUID());
            return false;
        }

        if (!validatePair(first, second)) {
            return false;
        }

        if (!consumeReservation(reservation, food)) {
            debug("Food reservation failed; no breeding triggered");
            return false;
        }

        if (!validatePair(first, second)) {
            return false;
        }

        first.setLoveTicks(600);
        second.setLoveTicks(600);
        cooldowns.set(first.getUUID(), config.cooldown_ticks);
        cooldowns.set(second.getUUID(), config.cooldown_ticks);

        debug("Breeding pair: " + first.getType() + " " + first.getUUID()
                + " + " + second.getUUID());

        return true;
    }

    private boolean validatePair(AnimalEntity first, AnimalEntity second) {
        return !first.isRemoved()
                && !second.isRemoved()
                && !first.isDead()
                && !second.isDead()
                && !first.isBaby()
                && !second.isBaby()
                && !first.isInLove()
                && !second.isInLove()
                && !cooldowns.isOnCooldown(first.getUUID())
                && !cooldowns.isOnCooldown(second.getUUID())
                && first.canBreedWith(second)
                && first.squaredDistanceTo(second) <= config.partner_radius * config.partner_radius;
    }

    private boolean consumeReservation(FoodReservation reservation, InventoryView view) {
        for (FoodReservation.Entry entry : reservation.entries()) {
            InventoryView.Entry target = null;
            for (InventoryView.Entry candidate : view.entries()) {
                if (candidate.pos().equals(entry.pos()) && candidate.slot() == entry.slot()) {
                    target = candidate;
                    break;
                }
            }

            if (target == null) {
                return false;
            }

            var stack = target.inventory().getStack(target.slot());
            if (stack.isEmpty() || stack.getCount() < entry.count()) {
                return false;
            }
        }

        // Revalidate every slot before mutating any slot.
        for (FoodReservation.Entry entry : reservation.entries()) {
            for (InventoryView.Entry target : view.entries()) {
                if (target.pos().equals(entry.pos()) && target.slot() == entry.slot()) {
                    target.inventory().removeStack(target.slot(), entry.count());
                    target.inventory().markDirty();
                    break;
                }
            }
        }

        return true;
    }

    private void debug(String message) {
        if (config.debug) {
            AutoBreederMod.LOGGER.info("[debug] {}", message);
        }
    }

    public CooldownManager cooldowns() {
        return cooldowns;
    }

    public AutoBreederConfig config() {
        return config;
    }

    public long pairsProcessed() {
        return pairsProcessed;
    }

    public long pairsSucceeded() {
        return pairsSucceeded;
    }
}