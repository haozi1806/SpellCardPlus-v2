package com.vanilla_haozi.spellcardplus.client;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi;
import com.vanilla_haozi.spellcardplus.compat.CompatRegistry;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class SpellCardSelection {
    private SpellCardSelection() {
    }

    public static boolean shouldReplaceSpellBar() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !player.isSpectator() && SpellCardPlusConfig.enabled()
                && CompatRegistry.backend().hasSelectedSpell(player);
    }

    public static void signalSelection(int target, SpellCardAnimationApi.SelectionSource source) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !SpellCardPlusConfig.enabled()) {
            return;
        }
        SpellCardDeck deck = CompatRegistry.backend().currentDeck(player);
        if (deck != null) {
            signalSelection(deck, target, source);
        }
    }

    static void signalSelection(SpellCardDeck deck, int target, SpellCardAnimationApi.SelectionSource source) {
        int previous = deck.selectedCardIndex();
        int selected = deck.deckIndex(target);
        if (previous < 0 || selected < 0 || previous == selected) {
            return;
        }
        int count = deck.cards().size();
        if (source == SpellCardAnimationApi.SelectionSource.WHEEL) {
            SpellCardAnimationApi.signalWheelSelection(previous, selected, count);
        } else {
            SpellCardAnimationApi.signalScrollSelection(previous, selected, count);
        }
        SpellCardStackOverlay.playSelectionSound(previous, selected, count);
    }
}
