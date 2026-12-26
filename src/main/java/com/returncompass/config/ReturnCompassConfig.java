package com.returncompass.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * 归途罗盘通用配置。
 * 配置文件位于 config/returncompass-common.toml。
 */
public final class ReturnCompassConfig {
    private static final int DEFAULT_COOLDOWN_TICKS = 60;
    private static final boolean DEFAULT_CONSUME_ON_USE = false;
    private static final boolean DEFAULT_ENABLE_ANCHOR = true;

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue COOLDOWN_TICKS;
    public static final ForgeConfigSpec.BooleanValue CONSUME_ON_USE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_ANCHOR;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_DIMENSIONS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("归途罗盘（Return Compass）通用设置").push("general");

        COOLDOWN_TICKS = builder
                .comment("传送成功后的冷却时间，单位为 tick（20 tick = 1 秒）。设为 0 表示不启用冷却。")
                .defineInRange("cooldownTicks", DEFAULT_COOLDOWN_TICKS, 0, 72000);

        CONSUME_ON_USE = builder
                .comment("传送成功后是否消耗一个归途罗盘（创造模式不会消耗）。")
                .define("consumeOnUse", DEFAULT_CONSUME_ON_USE);

        ENABLE_ANCHOR = builder
                .comment("是否启用归途锚点：在主世界潜行 + 右键记录当前位置，之后从其他维度右键时优先返回该位置。")
                .define("enableAnchor", DEFAULT_ENABLE_ANCHOR);

        DISABLED_DIMENSIONS = builder
                .comment("禁止使用归途罗盘的维度 ID 列表，例如 \"minecraft:the_end\"。留空表示所有非主世界维度均可使用。")
                .defineListAllowEmpty("disabledDimensions", List.<String>of(),
                        element -> element instanceof String value && ResourceLocation.tryParse(value) != null);

        builder.pop();

        SPEC = builder.build();
    }

    private ReturnCompassConfig() {
    }

    public static int getCooldownTicks() {
        return SPEC.isLoaded() ? COOLDOWN_TICKS.get() : DEFAULT_COOLDOWN_TICKS;
    }

    public static boolean isConsumeOnUse() {
        return SPEC.isLoaded() ? CONSUME_ON_USE.get() : DEFAULT_CONSUME_ON_USE;
    }

    public static boolean isAnchorEnabled() {
        return SPEC.isLoaded() ? ENABLE_ANCHOR.get() : DEFAULT_ENABLE_ANCHOR;
    }

    public static boolean isDimensionDisabled(ResourceLocation dimensionId) {
        if (!SPEC.isLoaded()) {
            return false;
        }
        for (String entry : DISABLED_DIMENSIONS.get()) {
            ResourceLocation blocked = ResourceLocation.tryParse(entry);
            if (dimensionId.equals(blocked)) {
                return true;
            }
        }
        return false;
    }
}
