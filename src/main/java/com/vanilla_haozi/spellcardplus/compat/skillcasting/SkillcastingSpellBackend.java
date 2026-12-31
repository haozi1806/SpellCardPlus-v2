package com.vanilla_haozi.spellcardplus.compat.skillcasting;

import java.util.ArrayList;
import java.util.List;

import com.vanilla_haozi.spellcardplus.client.SpellCardDeck;
import com.vanilla_haozi.spellcardplus.client.SpellCardDeck.Card;
import com.vanilla_haozi.spellcardplus.compat.SpellCardBackend;
import com.vanilla_haozi.spellcardplus.compat.SpellCardDetails;
import com.vanilla_haozi.spellcardplus.compat.SpellCardState;

import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.ironsspellbooks.spells.AbstractSpell;
import io.redspace.ironsspellbooks.util.TooltipsUtils;
import io.redspace.skillcasting.cast.CastContext;
import io.redspace.skillcasting.cast.CasterRef;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.cast.SkillcastingManager;
import io.redspace.skillcasting.client.overlays.SkillBarOverlay;
import io.redspace.skillcasting.cooldown.CooldownInstance;
import io.redspace.skillcasting.recast.RecastConfig;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import io.redspace.skillcasting.selection.SkillSelectionManager;
import io.redspace.skillcasting.selection.SkillSelectionManager.SelectionOption;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class SkillcastingSpellBackend implements SpellCardBackend {
    private SkillSelectionManager cachedManager;
    private SpellCardDeck cachedDeck;
    private boolean dirty;

    @Override
    public ResourceLocation cardTexture() {
        return SkillBarOverlay.TEXTURE;
    }

    @Override
    public ResourceLocation atlasDefinition() {
        return ResourceLocation.fromNamespaceAndPath("spellcardplus", "spell_cards");
    }

    @Override
    public boolean hasSelectedSpell(LocalPlayer player) {
        return isSpell(SkillcastingData.get(player).selectionManager().getSelection());
    }

    @Override
    public SpellCardDeck currentDeck(LocalPlayer player) {
        SkillSelectionManager manager = SkillcastingData.get(player).selectionManager();
        return getDeck(manager);
    }

    SpellCardDeck getDeck(SkillSelectionManager manager) {
        if (manager != cachedManager || dirty) {
            if (cachedDeck == null || !matches(manager)) {
                List<Card> cards = new ArrayList<>();
                int count = manager.getSkillCount();
                for (int index = 0; index < count; index++) {
                    SelectionOption option = manager.getOptionAt(index);
                    if (isSpell(option)) {
                        cards.add(new Card(option, index, option.getSkill().getIconLocation(),
                                Curios.SPELLBOOK_SLOT.equals(option.castSource().equipmentSlot())));
                    }
                }
                cachedDeck = new SpellCardDeck(cards, count);
            }
            cachedManager = manager;
            dirty = false;
        }
        return cachedDeck.withSelection(manager.getGlobalSelectionIndex());
    }

    private static boolean isSpell(SelectionOption option) {
        return option != null && option.getSkill() instanceof AbstractSpell;
    }

    private boolean matches(SkillSelectionManager manager) {
        if (manager.getSkillCount() != cachedDeck.optionCount()) {
            return false;
        }
        for (int index = 0; index < cachedDeck.optionCount(); index++) {
            SelectionOption option = manager.getOptionAt(index);
            Card card = cachedDeck.cardAt(index);
            if (card == null ? isSpell(option) : !card.spellOption().equals(option)) {
                return false;
            }
        }
        return true;
    }

    public void invalidate(Object manager) {
        if (manager == cachedManager) {
            dirty = true;
        }
    }

    @Override
    public void selectSpell(LocalPlayer player, int globalIndex) {
        SkillcastingData.get(player).selectionManager().makeSelection(globalIndex);
    }

    @Override
    public void readSpellState(LocalPlayer player, Card card, SpellCardState state) {
        SelectionOption option = (SelectionOption) card.spellOption();
        SkillcastingData data = SkillcastingData.get(player);
        CooldownInstance cooldown = data.cooldowns().get(option.skillData().getHolder());
        state.set(data.isCasting() && data.getActiveSkill() == option.getSkill(),
                cooldown == null ? 0 : cooldown.remainingTicks(), cooldown == null ? -1 : cooldown.totalTicks(),
                cooldown == null ? 0.0f : cooldown.getCooldownPercent());
    }

    @Override
    public SpellCardDetails details(LocalPlayer player, Card card) {
        SelectionOption option = (SelectionOption) card.spellOption();
        AbstractSpell spell = (AbstractSpell) option.getSkill();
        Component name = spell.getDisplayName(player);
        if (spell.obfuscateStats(player)) {
            return SpellCardDetails.locked(name, spell.getLockedMessage());
        }

        CastContext context = SkillcastingManager.buildCastContext(
                CasterRef.entity(player), option.skillData().getHolder(), option.getLevel(), option.castSource());
        int level = context.getSkillLevel();
        Component mana = spell.getManaCost(context) == 0 ? SpellCardDetails.mana(0)
                : TooltipsUtils.getManaCostComponent(context).orElseGet(() -> SpellCardDetails.mana(0));
        RecastConfig recast = context.getOrNull(SkillcastingComponentTypes.RECAST_CONFIG);
        return SpellCardDetails.unlocked(name, level, spell.getMaxLevel(), spell.getRarity(level).getDisplayName(),
                mana, context.getOrDefault(SkillcastingComponentTypes.COOLDOWN_TICKS, 0),
                context.getOrDefault(SkillcastingComponentTypes.CAST_TIME, 0), spell.getSpellPower(context),
                recast == null ? 0 : recast.totalCasts() - 1, spell.getUniqueInfo(context));
    }

    @Override
    public void clear() {
        cachedManager = null;
        cachedDeck = null;
        dirty = false;
    }
}
