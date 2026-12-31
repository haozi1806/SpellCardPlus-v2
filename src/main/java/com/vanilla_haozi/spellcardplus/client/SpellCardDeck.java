package com.vanilla_haozi.spellcardplus.client;

import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.resources.ResourceLocation;

/** Client-thread cache of the spell cards in the active selection manager's order. */
public final class SpellCardDeck {
    private final List<Card> cards;
    private final int[] indices;
    private int selectedGlobalIndex;

    public SpellCardDeck(List<Card> cards, int optionCount) {
        this.cards = List.copyOf(cards);
        indices = new int[optionCount];
        Arrays.fill(indices, -1);
        for (int index = 0; index < cards.size(); index++) {
            indices[cards.get(index).globalIndex()] = index;
        }
    }

    public SpellCardDeck withSelection(int globalIndex) {
        selectedGlobalIndex = globalIndex;
        return this;
    }

    public int optionCount() {
        return indices.length;
    }

    public List<Card> cards() {
        return cards;
    }

    int selectedGlobalIndex() {
        return selectedGlobalIndex;
    }

    int selectedCardIndex() {
        return deckIndex(selectedGlobalIndex);
    }

    public int deckIndex(int globalIndex) {
        return globalIndex >= 0 && globalIndex < indices.length ? indices[globalIndex] : -1;
    }

    @Nullable
    public Card cardAt(int globalIndex) {
        int index = deckIndex(globalIndex);
        return index < 0 ? null : cards.get(index);
    }

    int nextSpellIndex(int direction) {
        int count = cards.size();
        if (count == 0) {
            return selectedGlobalIndex;
        }
        int selected = selectedCardIndex();
        if (selected < 0) {
            // Find the insertion point for the currently selected non-spell skill.
            int first = 0;
            int last = count;
            while (first < last) {
                int middle = (first + last) >>> 1;
                if (cards.get(middle).globalIndex() < selectedGlobalIndex) {
                    first = middle + 1;
                } else {
                    last = middle;
                }
            }
            selected = direction < 0 ? first : first - 1;
        }
        return cards.get(Math.floorMod(selected + direction, count)).globalIndex();
    }

    public record Card(Object spellOption, int globalIndex, ResourceLocation icon,
            @Nullable ResourceLocation iconSprite, boolean fromSpellbook) {
        public Card(Object spellOption, int globalIndex, ResourceLocation icon, boolean fromSpellbook) {
            this(spellOption, globalIndex, icon, SpellCardTextures.spriteId(icon), fromSpellbook);
        }

        int frameU() {
            return fromSpellbook ? 22 : 132;
        }
    }
}
