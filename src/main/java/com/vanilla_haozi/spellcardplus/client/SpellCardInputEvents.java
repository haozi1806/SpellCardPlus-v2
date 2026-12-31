package com.vanilla_haozi.spellcardplus.client;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.player.ClientMagicData;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * 鼠标滚轮切换法术时，向 HUD 与音效提供“上一次选择”信息。
 */
@EventBusSubscriber(modid = "spellcardplus", value = Dist.CLIENT)
public final class SpellCardInputEvents {
    private SpellCardInputEvents() {
    }

    @SubscribeEvent
    public static void onMouseScrolled(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (!SpellCardPlusConfig.enabled() || !SpellCardPlusConfig.acceptsMouseWheel()) {
            return;
        }
        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        int spellCount = manager.getSpellCount();
        if (spellCount <= 1) {
            return;
        }
        int selectedIndex = Mth.clamp(manager.getGlobalSelectionIndex(), 0, spellCount - 1);
        int previousIndex = SpellCardStackOverlay.lastSelectionIndex();
        if (previousIndex == Integer.MIN_VALUE || Math.floorMod(previousIndex, spellCount) == selectedIndex) {
            return;
        }
        previousIndex = Math.floorMod(previousIndex, spellCount);
        SpellCardAnimationApi.signalScrollSelection(previousIndex, selectedIndex, spellCount);
        SpellCardStackOverlay.playSelectionSound(previousIndex, selectedIndex, spellCount);
    }
}
