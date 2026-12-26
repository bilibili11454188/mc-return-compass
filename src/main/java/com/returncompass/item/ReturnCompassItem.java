package com.returncompass.item;

import com.returncompass.config.ReturnCompassConfig;
import com.returncompass.teleport.OverworldTeleporter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
    /** 归途锚点数据在物品 NBT 中的根标签 */
    public static final String TAG_ANCHOR = "ReturnAnchor";
    private static final String TAG_X = "X";
    private static final String TAG_Y = "Y";
    private static final String TAG_Z = "Z";
    private static final String TAG_YAW = "Yaw";

    public ReturnCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 客户端只负责发送使用请求，动画与结果完全由服务端决定
        if (level.isClientSide) {
            return InteractionResultHolder.pass(stack);
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        if (level.dimension().equals(Level.OVERWORLD)) {
            if (serverPlayer.isShiftKeyDown() && ReturnCompassConfig.isAnchorEnabled()) {
                return recordAnchor(serverPlayer, stack, hand);
            }
            serverPlayer.displayClientMessage(
                    Component.translatable(ReturnCompassConfig.isAnchorEnabled()
                                    ? "message.returncompass.already_overworld_hint"
                                    : "message.returncompass.already_overworld")
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
            return InteractionResultHolder.consume(stack);
        }

        ResourceLocation dimensionId = level.dimension().location();
        if (ReturnCompassConfig.isDimensionDisabled(dimensionId)) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.returncompass.dimension_disabled").withStyle(ChatFormatting.RED),
                    true
            );
            return InteractionResultHolder.consume(stack);
        }

        Anchor anchor = ReturnCompassConfig.isAnchorEnabled() ? getAnchor(stack) : null;
        boolean success = OverworldTeleporter.teleportToOverworld(
                serverPlayer,
                anchor == null ? null : anchor.pos(),
                anchor == null ? 0.0F : anchor.yaw()
        );

        if (!success) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.returncompass.teleport_failed").withStyle(ChatFormatting.RED),
                    true
            );
            return InteractionResultHolder.fail(stack);
        }

        serverPlayer.swing(hand, true);

        if (ReturnCompassConfig.isConsumeOnUse() && !serverPlayer.isCreative()) {
            stack.shrink(1);
            serverPlayer.setItemInHand(hand, stack);
        } else {
            int cooldown = ReturnCompassConfig.getCooldownTicks();
            if (cooldown > 0) {
                serverPlayer.getCooldowns().addCooldown(this, cooldown);
            }
        }

        serverPlayer.displayClientMessage(
                Component.translatable("message.returncompass.teleport_success").withStyle(ChatFormatting.AQUA),
                true
        );
        return InteractionResultHolder.consume(stack);
    }

    private static InteractionResultHolder<ItemStack> recordAnchor(ServerPlayer player, ItemStack stack, InteractionHand hand) {
        BlockPos pos = player.blockPosition();
        setAnchor(stack, pos, player.getYRot());

        player.swing(hand, true);
        player.level().playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(
                Component.translatable("message.returncompass.anchor_recorded",
                        pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GREEN),
                true
        );
        return InteractionResultHolder.consume(stack);
    }

    public static void setAnchor(ItemStack stack, BlockPos pos, float yaw) {
        CompoundTag anchor = new CompoundTag();
        anchor.putInt(TAG_X, pos.getX());
        anchor.putInt(TAG_Y, pos.getY());
        anchor.putInt(TAG_Z, pos.getZ());
        anchor.putFloat(TAG_YAW, yaw);
        stack.getOrCreateTag().put(TAG_ANCHOR, anchor);
    }

    @Nullable
    public static Anchor getAnchor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_ANCHOR, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag anchor = tag.getCompound(TAG_ANCHOR);
        if (!anchor.contains(TAG_X, Tag.TAG_INT)
                || !anchor.contains(TAG_Y, Tag.TAG_INT)
                || !anchor.contains(TAG_Z, Tag.TAG_INT)) {
            return null;
        }
        return new Anchor(
                new BlockPos(anchor.getInt(TAG_X), anchor.getInt(TAG_Y), anchor.getInt(TAG_Z)),
                anchor.getFloat(TAG_YAW)
        );
    }

    public static boolean hasAnchor(ItemStack stack) {
        return getAnchor(stack) != null;
    }

    public static boolean clearAnchor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_ANCHOR)) {
            return false;
        }
        tag.remove(TAG_ANCHOR);
        if (tag.isEmpty()) {
            stack.setTag(null);
        }
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return hasAnchor(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.returncompass.return_compass.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.returncompass.return_compass.tooltip2").withStyle(ChatFormatting.DARK_AQUA));

        Anchor anchor = getAnchor(stack);
        if (anchor != null) {
            BlockPos pos = anchor.pos();
            tooltip.add(Component.translatable("item.returncompass.return_compass.anchor",
                    pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GREEN));
        } else if (ReturnCompassConfig.isAnchorEnabled()) {
            tooltip.add(Component.translatable("item.returncompass.return_compass.anchor_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        super.appendHoverText(stack, level, tooltip, flag);
    }

    public record Anchor(BlockPos pos, float yaw) {
    }
}
