package com.vanilla_haozi.spellcardplus.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.skillcasting.selection.SkillSelectionManager;
import io.redspace.skillcasting.selection.SkillSelectionManager.SelectionOption;
import net.minecraft.resources.ResourceLocation;

/** Client-thread cache of the Iron's Spells entries in Skillcasting's selection order. */
public final class SpellCardDeck {
    private static SkillSelectionManager cachedManager;
    private static SpellCardDeck cachedDeck;
    private static boolean dirty;

    private final List<Card> cards;
    private final int[] indices;

    private SpellCardDeck(SkillSelectionManager manager, SpellCardDeck previous) {
        int count = manager.getSkillCount();
        indices = new int[count];
        Arrays.fill(indices, -1);
        List<Card> spells = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            SelectionOption option = manager.getOptionAt(index);
            if (SpellCardSelection.isSpell(option)) {
                indices[index] = spells.size();
                spells.add(new Card(option));
            }
        }
        cards = previous != null && spells.equals(previous.cards) ? previous.cards : List.copyOf(spells);
    }

    static SpellCardDeck get(SkillSelectionManager manager) {
        if (manager != cachedManager) {
            cachedDeck = new SpellCardDeck(manager, null);
            cachedManager = manager;
            dirty = false;
        } else if (dirty) {
            if (!cachedDeck.matches(manager)) {
                cachedDeck = new SpellCardDeck(manager, cachedDeck);
            }
            dirty = false;
        }
        return cachedDeck;
    }

    private boolean matches(SkillSelectionManager manager) {
        if (manager.getSkillCount() != indices.length) {
            return false;
        }
        for (int index = 0; index < indices.length; index++) {
            SelectionOption option = manager.getOptionAt(index);
            int cardIndex = indices[index];
            if (cardIndex < 0 ? SpellCardSelection.isSpell(option) : !cards.get(cardIndex).option().equals(option)) {
                return false;
            }
        }
        return true;
    }

    public static void invalidate(SkillSelectionManager manager) {
        if (manager == cachedManager) {
            dirty = true;
        }
    }

    static void clear() {
        cachedManager = null;
        cachedDeck = null;
        dirty = false;
    }

    List<Card> cards() {
        return cards;
    }

    int deckIndex(int globalIndex) {
        return globalIndex >= 0 && globalIndex < indices.length ? indices[globalIndex] : -1;
    }

    int nextSpellIndex(int current, int direction) {
        int count = cards.size();
        if (count == 0) {
            return current;
        }
        int selected = deckIndex(current);
        if (selected < 0) {
            // Find the insertion point for the currently selected non-spell skill.
            int first = 0;
            int last = count;
            while (first < last) {
                int middle = (first + last) >>> 1;
                if (cards.get(middle).option().globalIndex() < current) {
                    first = middle + 1;
                } else {
                    last = middle;
                }
            }
            selected = direction < 0 ? first : first - 1;
        }
        return cards.get(Math.floorMod(selected + direction, count)).option().globalIndex();
    }

    record Card(SelectionOption option, ResourceLocation icon, int frameU) {
        private Card(SelectionOption option) {
            this(option, option.getSkill().getIconLocation(),
                    Curios.SPELLBOOK_SLOT.equals(option.castSource().equipmentSlot()) ? 22 : 132);
        }
    }
}
