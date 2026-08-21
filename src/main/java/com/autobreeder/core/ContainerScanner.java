package com.autobreeder.core;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

public final class ContainerScanner {
    private ContainerScanner() {}

    public static InventoryView scan(ServerWorld world, AnimalEntity anchor, int radius) {
        BlockPos center = anchor.getBlockPos();
        List<InventoryView.Entry> entries = new ArrayList<>();

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.add(x, y, z);

                    if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                        continue;
                    }

                    Block block = world.getBlockState(pos).getBlock();
                    if (!isSupportedContainer(block)) {
                        continue;
                    }

                    BlockEntity blockEntity = world.getBlockEntity(pos);
                    if (blockEntity instanceof Inventory inventory) {
                        for (int slot = 0; slot < inventory.size(); slot++) {
                            entries.add(new InventoryView.Entry(pos.toImmutable(), inventory, slot));
                        }
                    }
                }
            }
        }

        return new InventoryView(entries);
    }

    private static boolean isSupportedContainer(Block block) {
        return block == Blocks.CHEST
                || block == Blocks.TRAPPED_CHEST
                || block == Blocks.BARREL
                || block == Blocks.SHULKER_BOX;
    }
}