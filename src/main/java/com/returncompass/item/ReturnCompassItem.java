package com.returncompass.item;

import com.returncompass.teleport.OverworldTeleporter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ReturnCompassItem extends Item {
    /** 冷却时间（tick），20 tick = 1 秒 */
    private static final int COOLDOWN_TICKS = 60;

    public ReturnCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        if (serverPlayer.level().dimension() == Level.OVERWORLD) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.returncompass.already_overworld").withStyle(ChatFormatting.GOLD),
                    true
            );
            return InteractionResultHolder.consume(stack);
        }

        serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.1F);
        spawnPortalParticles(serverPlayer);

        boolean success = OverworldTeleporter.teleportToOverworld(serverPlayer);
        if (success) {
            serverPlayer.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            serverPlayer.resetFallDistance();
            serverPlayer.swing(hand, true);
            serverPlayer.displayClientMessage(
                    Component.translatable("message.returncompass.teleport_success").withStyle(ChatFormatting.AQUA),
                    true
            );
            return InteractionResultHolder.consume(stack);
        }

        serverPlayer.displayClientMessage(
                Component.translatable("message.returncompass.teleport_failed").withStyle(ChatFormatting.RED),
                true
        );
        return InteractionResultHolder.fail(stack);
    }

    private static void spawnPortalParticles(ServerPlayer player) {
        if (player.serverLevel().getServer() == null) {
            return;
        }
        for (int i = 0; i < 24; i++) {
            double offsetX = (player.getRandom().nextDouble() - 0.5D) * 1.4D;
            double offsetY = player.getRandom().nextDouble() * 2.0D;
            double offsetZ = (player.getRandom().nextDouble() - 0.5D) * 1.4D;
            player.serverLevel().sendParticles(ParticleTypes.PORTAL,
                    player.getX() + offsetX, player.getY() + offsetY, player.getZ() + offsetZ,
                    1, 0.0D, 0.0D, 0.0D, 0.05D);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.returncompass.return_compass.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.returncompass.return_compass.tooltip2").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
