package com.vanilla_haozi.spellcardplus.client;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.player.ClientMagicData;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 键盘交互：HUD 总开关、上一个 / 下一个法术。
 */
@EventBusSubscriber(modid = "spellcardplus", value = Dist.CLIENT)
public final class SpellCardKeyHandler {
    private static final long CONFIG_CACHE_MILLIS = 250L;

    private static long configCacheAt = Long.MIN_VALUE;
    private static boolean cachedEnabled = true;
    private static boolean cachedAcceptsKeyboard = true;

    private SpellCardKeyHandler() {
    }

    private static void refreshConfigCache() {
        long now = Util.getMillis();
        if (configCacheAt != Long.MIN_VALUE && now - configCacheAt < CONFIG_CACHE_MILLIS) {
            return;
        }
        configCacheAt = now;
        cachedEnabled = SpellCardPlusConfig.enabled();
        cachedAcceptsKeyboard = SpellCardPlusConfig.acceptsKeyboard();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (SpellCardKeyBindings.TOGGLE_HUD.consumeClick()) {
            refreshConfigCache();
            boolean enabled = !cachedEnabled;
            SpellCardPlusConfig.setEnabled(enabled);
            cachedEnabled = enabled;
            configCacheAt = Long.MIN_VALUE;
            if (minecraft.player == null) {
                continue;
            }
            minecraft.player.displayClientMessage(
                    Component.translatable(enabled ? "message.spellcardplus.enabled" : "message.spellcardplus.disabled"), true);
        }
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        refreshConfigCache();
        if (!cachedEnabled || !cachedAcceptsKeyboard) {
            return;
        }
        boolean previous = SpellCardKeyBindings.PREVIOUS_SPELL.consumeClick();
        boolean next = !previous && SpellCardKeyBindings.NEXT_SPELL.consumeClick();
        if (!previous && !next) {
            return;
        }
        switchSpell(previous);
    }

    private static void switchSpell(boolean previous) {
        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        int count = manager.getSpellCount();
        if (count <= 1) {
            return;
        }
        int current = manager.getGlobalSelectionIndex();
        int target = Math.floorMod(current + (previous ? -1 : 1), count);
        SpellCardAnimationApi.signalScrollSelection(current, target, count);
        SpellCardStackOverlay.playSelectionSound(current, target, count);
        manager.makeSelection(target);
    }
}
