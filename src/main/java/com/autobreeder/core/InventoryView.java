package com.autobreeder.core;

import net.minecraft.inventory.Inventory;
import net.minecraft.util.math.BlockPos;

import java.util.List;

public final class InventoryView {
    public record Entry(BlockPos pos, Inventory inventory, int slot) {}

    private final List<Entry> entries;

    public InventoryView(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public List<Entry> entries() {
        return entries;
    }
}