package com.vanilla_haozi.spellcardplus.compat.legacy;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import com.vanilla_haozi.spellcardplus.client.SpellCardDeck;
import com.vanilla_haozi.spellcardplus.client.SpellCardDeck.Card;
import com.vanilla_haozi.spellcardplus.compat.SpellCardBackend;
import com.vanilla_haozi.spellcardplus.compat.SpellCardDetails;
import com.vanilla_haozi.spellcardplus.compat.SpellCardState;

import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager.SelectionOption;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.capabilities.magic.CooldownInstance;
import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.ironsspellbooks.gui.overlays.SpellBarOverlay;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class LegacySpellBackend implements SpellCardBackend {
    private SpellSelectionManager cachedManager;
    private SpellCardDeck cachedDeck;

    @Override
    public ResourceLocation cardTexture() {
        return SpellBarOverlay.TEXTURE;
    }

    @Override
    public ResourceLocation atlasDefinition() {
        return ResourceLocation.fromNamespaceAndPath("spellcardplus", "legacy_spell_cards");
    }

    @Override
    public boolean hasSelectedSpell(LocalPlayer player) {
        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        return manager != null && isSpell(manager.getSelection());
    }

    @Override
    @Nullable
    public SpellCardDeck currentDeck(LocalPlayer player) {
        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        return manager == null ? null : getDeck(manager);
    }

    SpellCardDeck getDeck(SpellSelectionManager manager) {
        // ISS 3.x replaces the manager when the equipped spells change.
        if (manager != cachedManager) {
            List<SelectionOption> options = manager.getAllSpells();
            if (cachedDeck == null || !matches(options)) {
                List<Card> cards = new ArrayList<>();
                for (SelectionOption option : options) {
                    if (isSpell(option)) {
                        cards.add(new Card(option.spellData, option.globalIndex,
                                option.spellData.getSpell().getSpellIconResource(), fromSpellbook(option)));
                    }
                }
                cachedDeck = new SpellCardDeck(cards, options.size());
            }
            cachedManager = manager;
        }
        return cachedDeck.withSelection(manager.getGlobalSelectionIndex());
    }

    private static boolean isSpell(@Nullable SelectionOption option) {
        return option != null && option.spellData != null && option.spellData != SpellData.EMPTY;
    }

    private static boolean fromSpellbook(SelectionOption option) {
        return Curios.SPELLBOOK_SLOT.equals(option.slot);
    }

    private boolean matches(List<SelectionOption> options) {
        if (options.size() != cachedDeck.optionCount()) {
            return false;
        }
        for (SelectionOption option : options) {
            Card card = cachedDeck.cardAt(option.globalIndex);
            if (card == null) {
                if (isSpell(option)) {
                    return false;
                }
            } else if (!isSpell(option) || !card.spellOption().equals(option.spellData)
                    || ((SpellData) card.spellOption()).isLocked() != option.spellData.isLocked()
                    || card.fromSpellbook() != fromSpellbook(option)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void selectSpell(LocalPlayer player, int globalIndex) {
        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        if (manager != null) {
            manager.makeSelection(globalIndex);
        }
    }

    @Override
    public void readSpellState(LocalPlayer player, Card card, SpellCardState state) {
        AbstractSpell spell = ((SpellData) card.spellOption()).getSpell();
        String spellId = spell.getSpellId();
        CooldownInstance cooldown = ClientMagicData.getCooldowns().getSpellCooldowns().get(spellId);
        state.set(ClientMagicData.isCasting() && spellId.equals(ClientMagicData.getCastingSpellId()),
                cooldown == null ? 0 : cooldown.getCooldownRemaining(), cooldown == null ? -1 : cooldown.getSpellCooldown(),
                cooldown == null ? 0.0f : cooldown.getCooldownPercent());
    }

    @Override
    public SpellCardDetails details(LocalPlayer player, Card card) {
        SpellData data = (SpellData) card.spellOption();
        AbstractSpell spell = data.getSpell();
        Component name = spell.getDisplayName(player);
        if (spell.obfuscateStats(player)) {
            return SpellCardDetails.locked(name, spell.getLockedMessage());
        }

        int level = spell.getLevelFor(data.getLevel(), player);
        return SpellCardDetails.unlocked(name, level, spell.getMaxLevel(), spell.getRarity(level).getDisplayName(),
                SpellCardDetails.mana(spell.getManaCost(level)), spell.getSpellCooldown(),
                spell.getEffectiveCastTime(level, player), spell.getSpellPower(level, player),
                spell.getRecastCount(level, player), spell.getUniqueInfo(level, player));
    }

    @Override
    public void clear() {
        cachedManager = null;
        cachedDeck = null;
    }
}
