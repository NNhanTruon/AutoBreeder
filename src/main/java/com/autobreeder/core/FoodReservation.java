package com.autobreeder.core;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

public final class FoodReservation {
    public record Entry(BlockPos pos, int slot, int count) {}

    private final List<Entry> entries;

    private FoodReservation(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public static FoodReservation find(InventoryView inventoryView, java.util.function.Predicate<ItemStack> valid) {
        List<Entry> entries = new ArrayList<>(2);
        int needed = 2;

        for (InventoryView.Entry entry : inventoryView.entries()) {
            ItemStack stack = entry.inventory().getStack(entry.slot());
            if (stack.isEmpty() || !valid.test(stack)) {
                continue;
            }

            int take = Math.min(needed, stack.getCount());
            entries.add(new Entry(entry.pos(), entry.slot(), take));
            needed -= take;

            if (needed == 0) {
                return new FoodReservation(entries);
            }
        }

        return null;
    }

    public List<Entry> entries() {
        return entries;
    }
}