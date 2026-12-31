package com.vanilla_haozi.spellcardplus.mixin;

import com.vanilla_haozi.spellcardplus.client.SpellCardDeck;

import io.redspace.skillcasting.selection.SkillSelectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SkillSelectionManager.class, remap = false)
public abstract class SkillSelectionSyncMixin {
    @Inject(method = "replaceFrom(Lio/redspace/skillcasting/selection/SkillSelectionManager;)V",
            at = @At("RETURN"), remap = false)
    private void spellcardPlus$invalidateDeck(SkillSelectionManager incoming, CallbackInfo callbackInfo) {
        SpellCardDeck.invalidate((SkillSelectionManager) (Object) this);
    }
}
