package com.vanilla_haozi.spellcardplus.config;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 客户端配置：储物卡 HUD 的总开关、交互模式、布局与信息文本行为。
 */
public final class SpellCardPlusConfig {
    public static final int MODE_MOUSE_WHEEL = 1;
    public static final int MODE_KEYBOARD = 2;
    public static final int MODE_BOTH = 3;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE = BUILDER
            .comment("总开关：关闭后隐藏法术卡 HUD、恢复铁魔法自身法术列表。可按键切换。",
                    "Master switch: hides the card HUD and restores the vanilla spell bar.")
            .define("enable", true);

    public static final ModConfigSpec.IntValue INTERACTION_MODE = BUILDER
            .comment("操作模式：1=仅滚轮  2=仅键盘  3=两者（默认）",
                    "Interaction mode: 1=wheel 2=keyboard 3=both.")
            .defineInRange("interactionMode", MODE_BOTH, MODE_MOUSE_WHEEL, MODE_BOTH);

    public static final ModConfigSpec.DoubleValue SCALE = BUILDER
            .comment("法术卡缩放倍率 (0.5 - 2.0)。",
                    "Card list scale (0.5 - 2.0).")
            .defineInRange("scale", 1.0D, 0.5D, 2.0D);

    public static final ModConfigSpec.IntValue POSITION_X = BUILDER
            .comment("卡堆左边缘 X 坐标（GUI 像素）。",
                    "Card stack left X (gui px).")
            .defineInRange("positionX", 13, 0, 4000);

    public static final ModConfigSpec.DoubleValue CENTER_Y_FRACTION = BUILDER
            .comment("选中卡纵向位置：屏幕高度比例 (0=顶, 1=底)。",
                    "Selected card vertical anchor, fraction of screen height.")
            .defineInRange("centerYFraction", 0.5D, 0.0D, 1.0D);

    public static final ModConfigSpec.BooleanValue INFO_ALWAYS_SHOW = BUILDER
            .comment("始终显示法术信息文本（含折叠静止态）；关闭则仅交互时显示。",
                    "Always show the spell info text; off = only while interacting.")
            .define("spellInfoAlwaysShow", false);

    public static final ModConfigSpec.IntValue INFO_HOLD_MILLIS = BUILDER
            .comment("非始终显示时，切换法术后信息文本保持的毫秒数。",
                    "Info text hold time (ms) after a selection change, when not always shown.")
            .defineInRange("spellInfoHoldMillis", 1300, 250, 10000);

    public static final ModConfigSpec CLIENT_SPEC = BUILDER.build();

    private SpellCardPlusConfig() {
    }

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC, "spellcardplus-client.toml");
    }

    public static boolean enabled() {
        return ENABLE.get();
    }

    public static void setEnabled(boolean value) {
        try {
            ENABLE.set(value);
            CLIENT_SPEC.save();
        } catch (Throwable ignored) {
            // 配置尚未加载完成时忽略写回失败
        }
    }

    public static boolean acceptsMouseWheel() {
        int mode = INTERACTION_MODE.get();
        return mode == MODE_MOUSE_WHEEL || mode == MODE_BOTH;
    }

    public static boolean acceptsKeyboard() {
        int mode = INTERACTION_MODE.get();
        return mode == MODE_KEYBOARD || mode == MODE_BOTH;
    }

    public static float scale() {
        return SCALE.get().floatValue();
    }

    public static int positionX() {
        return POSITION_X.get();
    }

    public static float centerYFraction() {
        return CENTER_Y_FRACTION.get().floatValue();
    }

    public static boolean infoAlwaysShow() {
        return INFO_ALWAYS_SHOW.get();
    }

    public static int infoHoldMillis() {
        return INFO_HOLD_MILLIS.get();
    }
}
