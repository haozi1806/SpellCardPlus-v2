package com.vanilla_haozi.spellcardplus.client;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi.SelectionSource;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.selection.SkillSelectionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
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
    private SpellCardKeyHandler() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        while (SpellCardKeyBindings.TOGGLE_HUD.consumeClick()) {
            boolean enabled = !SpellCardPlusConfig.enabled();
            SpellCardPlusConfig.setEnabled(enabled);
            if (player != null) {
                player.displayClientMessage(
                        Component.translatable(enabled ? "message.spellcardplus.enabled" : "message.spellcardplus.disabled"), true);
            }
        }

        boolean previous = SpellCardKeyBindings.PREVIOUS_SPELL.consumeClick();
        boolean next = SpellCardKeyBindings.NEXT_SPELL.consumeClick();
        if ((!previous && !next) || player == null || player.isSpectator() || minecraft.screen != null
                || !SpellCardPlusConfig.enabled() || !SpellCardPlusConfig.acceptsKeyboard()) {
            return;
        }

        SkillSelectionManager manager = SkillcastingData.get(player).selectionManager();
        int target = SpellCardSelection.nextSpellIndex(manager, previous ? -1 : 1);
        if (target >= 0 && target != manager.getGlobalSelectionIndex()) {
            SpellCardSelection.signalSelection(target, SelectionSource.SCROLL);
            manager.makeSelection(target);
        }
    }
}
