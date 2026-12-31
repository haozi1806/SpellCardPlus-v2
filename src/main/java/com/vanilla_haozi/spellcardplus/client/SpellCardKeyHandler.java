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
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

/**
 * 键盘交互：HUD 总开关、上一个 / 下一个法术。
 */
@EventBusSubscriber(modid = "spellcardplus", value = Dist.CLIENT)
public final class SpellCardKeyHandler {
    private SpellCardKeyHandler() {
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_PRESS || event.getAction() == GLFW.GLFW_REPEAT) {
            handleClicks(event.getAction() == GLFW.GLFW_PRESS);
        }
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Post event) {
        if (event.getAction() == GLFW.GLFW_PRESS) {
            handleClicks(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SpellCardDeck.clear();
        SpellCardStackOverlay.reset();
    }

    private static void handleClicks(boolean initialPress) {
        // Both input events run after Minecraft updates its KeyMappings.
        boolean toggle = SpellCardKeyBindings.TOGGLE_HUD.consumeClick();
        boolean previous = SpellCardKeyBindings.PREVIOUS_SPELL.consumeClick();
        boolean next = SpellCardKeyBindings.NEXT_SPELL.consumeClick();
        if (!toggle && !previous && !next) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.screen != null || minecraft.getOverlay() != null) {
            return;
        }
        if (toggle && initialPress) {
            boolean enabled = !SpellCardPlusConfig.enabled();
            SpellCardPlusConfig.setEnabled(enabled);
            player.displayClientMessage(
                    Component.translatable(enabled ? "message.spellcardplus.enabled" : "message.spellcardplus.disabled"), true);
        }
        if (previous == next || player.isSpectator()
                || !SpellCardPlusConfig.enabled() || !SpellCardPlusConfig.acceptsKeyboard()) {
            return;
        }

        SkillSelectionManager manager = SkillcastingData.get(player).selectionManager();
        SpellCardDeck deck = SpellCardDeck.get(manager);
        int current = manager.getGlobalSelectionIndex();
        int target = deck.nextSpellIndex(current, previous ? -1 : 1);
        if (target >= 0 && target != current) {
            SpellCardSelection.signalSelection(deck, current, target, SelectionSource.SCROLL);
            manager.makeSelection(target);
        }
    }
}
