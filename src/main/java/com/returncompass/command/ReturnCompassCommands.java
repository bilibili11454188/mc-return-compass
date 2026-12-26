package com.returncompass.command;

import com.returncompass.item.ReturnCompassItem;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class ReturnCompassCommands {
    private ReturnCompassCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("returncompass")
                .then(Commands.literal("clear").executes(context -> clear(context.getSource()))));
    }

    private static int clear(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.returncompass.player_only"));
            return 0;
        }

        int cleared = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (ReturnCompassItem.clearAnchor(stack)) {
                cleared++;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (ReturnCompassItem.clearAnchor(stack)) {
                cleared++;
            }
        }

        if (cleared == 0) {
            source.sendFailure(Component.translatable("command.returncompass.no_anchor"));
            return 0;
        }

        final int count = cleared;
        source.sendSuccess(() -> Component.translatable("command.returncompass.cleared", count), false);
        return cleared;
    }
}
