package com.autobreeder.command;

import com.autobreeder.AutoBreederMod;
import com.autobreeder.config.AutoBreederConfig;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class AutoBreederCommand {
    private AutoBreederCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                 net.minecraft.commands.CommandBuildContext registryAccess,
                                 net.minecraft.commands.Commands.CommandSelection environment) {
        dispatcher.register(
                Commands.literal("autobreeder")
                        .requires(source -> source.permissions().hasPermission(2))
                        .then(Commands.literal("on").executes(context -> setEnabled(context.getSource(), true)))
                        .then(Commands.literal("off").executes(context -> setEnabled(context.getSource(), false)))
                        .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                        .then(Commands.literal("debug")
                                .then(Commands.literal("on").executes(context -> setDebug(context.getSource(), true)))
                                .then(Commands.literal("off").executes(context -> setDebug(context.getSource(), false))))
                        .then(Commands.literal("status").executes(context -> status(context.getSource())))
        );
    }

    private static int setEnabled(CommandSourceStack source, boolean enabled) {
        AutoBreederConfig config = AutoBreederMod.config();
        config.enabled = enabled;
        config.save();
        source.sendSuccess(() -> Component.literal("Auto Breeder enabled: " + enabled), true);
        return 1;
    }

    private static int setDebug(CommandSourceStack source, boolean enabled) {
        AutoBreederConfig config = AutoBreederMod.config();
        config.debug = enabled;
        config.save();
        source.sendSuccess(() -> Component.literal("Auto Breeder debug: " + enabled), true);
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        AutoBreederMod.reloadConfig();
        source.sendSuccess(() -> Component.literal("Auto Breeder configuration reloaded."), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        AutoBreederConfig c = AutoBreederMod.config();
        var m = AutoBreederMod.manager();

        source.sendSuccess(() -> Component.literal(
                "Auto Breeder | Enabled: " + c.enabled
                        + " | Scan: " + c.scan_interval_ticks + " ticks"
                        + " | Cooldown: " + c.cooldown_ticks + " ticks"
                        + " | Active cooldowns: " + m.cooldowns().size()
                        + " | Pairs processed: " + m.pairsProcessed()
                        + " | Successful: " + m.pairsSucceeded()
        ), false);

        return 1;
    }
}