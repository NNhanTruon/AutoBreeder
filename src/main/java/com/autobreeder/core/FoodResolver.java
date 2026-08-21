package com.autobreeder.core;

import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;

public final class FoodResolver {
    private FoodResolver() {}

    /**
     * Vanilla AnimalEntity.isBreedingItem() is intentionally used so mob-specific
     * food rules stay aligned with Minecraft rather than being duplicated here.
     */
    public static boolean isValid(AnimalEntity animal, ItemStack stack) {
        return !stack.isEmpty() && animal.isBreedingItem(stack);
    }
}