package com.vanilla_haozi.spellcardplus.client;

import java.util.ArrayList;
import java.util.List;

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

    static List<SelectionOption> spellOptions(SkillSelectionManager manager) {
        List<SelectionOption> spells = new ArrayList<>();
        for (SelectionOption option : manager.getAllOptions()) {
            if (isSpell(option)) {
                spells.add(option);
            }
        }
        return spells;
    }

    static int deckIndex(List<SelectionOption> spells, int globalIndex) {
        for (int index = 0; index < spells.size(); index++) {
            if (spells.get(index).globalIndex() == globalIndex) {
                return index;
            }
        }
        return -1;
    }

    static int nextSpellIndex(SkillSelectionManager manager, int direction) {
        List<SelectionOption> options = manager.getAllOptions();
        int current = manager.getGlobalSelectionIndex();
        for (int offset = 1; offset <= options.size(); offset++) {
            SelectionOption option = options.get(Math.floorMod(current + direction * offset, options.size()));
            if (isSpell(option)) {
                return option.globalIndex();
            }
        }
        return current;
    }

    public static void signalSelection(int target, SpellCardAnimationApi.SelectionSource source) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!replacesSkillBar(player)) {
            return;
        }
        SkillSelectionManager manager = SkillcastingData.get(player).selectionManager();
        if (!isSpell(manager.getOptionAt(target))) {
            return;
        }
        List<SelectionOption> spells = spellOptions(manager);
        int previous = deckIndex(spells, manager.getGlobalSelectionIndex());
        int selected = deckIndex(spells, target);
        if (previous < 0 || selected < 0 || previous == selected) {
            return;
        }
        if (source == SpellCardAnimationApi.SelectionSource.WHEEL) {
            SpellCardAnimationApi.signalWheelSelection(previous, selected, spells.size());
        } else {
            SpellCardAnimationApi.signalScrollSelection(previous, selected, spells.size());
        }
        SpellCardStackOverlay.playSelectionSound(previous, selected, spells.size());
    }
}
