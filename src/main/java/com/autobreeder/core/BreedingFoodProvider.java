package com.autobreeder.core;

import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;

@FunctionalInterface
public interface BreedingFoodProvider {
    boolean accepts(AnimalEntity animal, ItemStack stack);
}