package com.vanilla_haozi.spellcardplus.mixin.skillcasting;

import com.vanilla_haozi.spellcardplus.compat.CompatRegistry;

import io.redspace.skillcasting.selection.SkillSelectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.redspace.skillcasting.selection.SkillSelectionManager", remap = false)
public abstract class SkillSelectionSyncMixin {
    @Inject(method = "replaceFrom(Lio/redspace/skillcasting/selection/SkillSelectionManager;)V",
            at = @At("RETURN"), remap = false)
    private void spellcardPlus$invalidateDeck(SkillSelectionManager incoming, CallbackInfo callbackInfo) {
        CompatRegistry.invalidateSkillcastingDeck(this);
    }
}
