package com.autobreeder.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CooldownManager {
    private final Map<UUID, Integer> cooldowns = new HashMap<>();

    public boolean isOnCooldown(UUID uuid) {
        return cooldowns.containsKey(uuid);
    }

    public int remaining(UUID uuid) {
        return cooldowns.getOrDefault(uuid, 0);
    }

    public void set(UUID uuid, int ticks) {
        if (ticks <= 0) {
            cooldowns.remove(uuid);
        } else {
            cooldowns.put(uuid, ticks);
        }
    }

    public void tick() {
        Iterator<Map.Entry<UUID, Integer>> iterator = cooldowns.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int next = entry.getValue() - 1;
            if (next <= 0) {
                iterator.remove();
            } else {
                entry.setValue(next);
            }
        }
    }

    public void clear() {
        cooldowns.clear();
    }

    public int size() {
        return cooldowns.size();
    }

    public Set<UUID> snapshotKeys() {
        return new HashSet<>(cooldowns.keySet());
    }
}