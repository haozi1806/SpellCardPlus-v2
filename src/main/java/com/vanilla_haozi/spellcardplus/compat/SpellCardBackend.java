package com.vanilla_haozi.spellcardplus.compat;

import javax.annotation.Nullable;

import com.vanilla_haozi.spellcardplus.client.SpellCardDeck;
import com.vanilla_haozi.spellcardplus.client.SpellCardDeck.Card;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

public interface SpellCardBackend {
    ResourceLocation cardTexture();

    ResourceLocation atlasDefinition();

    boolean hasSelectedSpell(LocalPlayer player);

    @Nullable
    SpellCardDeck currentDeck(LocalPlayer player);

    void selectSpell(LocalPlayer player, int globalIndex);

    void readSpellState(LocalPlayer player, Card card, SpellCardState state);

    SpellCardDetails details(LocalPlayer player, Card card);

    void clear();
}
