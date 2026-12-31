package com.vanilla_haozi.spellcardplus.mixin;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi.SelectionSource;
import com.vanilla_haozi.spellcardplus.client.SpellCardSelection;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.skillcasting.client.SkillcastingInputEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = SkillcastingInputEvents.class, remap = false)
public abstract class SkillBarScrollMixin {
    @ModifyArg(method = "handleSkillBarScrollModifier(I)Z",
            at = @At(value = "INVOKE", target = "Lio/redspace/skillcasting/selection/SkillSelectionManager;makeSelection(I)V"),
            index = 0, remap = false)
    private static int spellcardPlus$markScrollSelection(int selectedIndex) {
        if (SpellCardPlusConfig.acceptsMouseWheel()) {
            SpellCardSelection.signalSelection(selectedIndex, SelectionSource.SCROLL);
        }
        return selectedIndex;
    }
}
