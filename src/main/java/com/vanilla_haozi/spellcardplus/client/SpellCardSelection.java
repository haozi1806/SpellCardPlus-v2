package com.vanilla_haozi.spellcardplus.client;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.ironsspellbooks.spells.AbstractSpell;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.selection.SkillSelectionManager;
import io.redspace.skillcasting.selection.SkillSelectionManager.SelectionOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class SpellCardSelection {
    private SpellCardSelection() {
    }

    public static boolean replacesSkillBar(LocalPlayer player) {
        return player != null && !player.isSpectator() && SpellCardPlusConfig.enabled()
                && isSpell(SkillcastingData.get(player).selectionManager().getSelection());
    }

    static boolean isSpell(SelectionOption option) {
        return option != null && option.getSkill() instanceof AbstractSpell;
    }

    public static void signalSelection(int target, SpellCardAnimationApi.SelectionSource source) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !SpellCardPlusConfig.enabled()) {
            return;
        }
        SkillSelectionManager manager = SkillcastingData.get(player).selectionManager();
        int current = manager.getGlobalSelectionIndex();
        if (current == target || !isSpell(manager.getOptionAt(current)) || !isSpell(manager.getOptionAt(target))) {
            return;
        }
        signalSelection(SpellCardDeck.get(manager), current, target, source);
    }

    static void signalSelection(SpellCardDeck deck, int current, int target, SpellCardAnimationApi.SelectionSource source) {
        int previous = deck.deckIndex(current);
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
