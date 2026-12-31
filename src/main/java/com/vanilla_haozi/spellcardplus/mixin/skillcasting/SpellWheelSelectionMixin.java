package com.vanilla_haozi.spellcardplus.mixin.skillcasting;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi.SelectionSource;
import com.vanilla_haozi.spellcardplus.client.SpellCardSelection;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "io.redspace.skillcasting.client.overlays.SkillWheelOverlay", remap = false)
public abstract class SpellWheelSelectionMixin {
    @ModifyArg(method = "close()V",
            at = @At(value = "INVOKE", target = "Lio/redspace/skillcasting/selection/SkillSelectionManager;makeSelection(I)V"),
            index = 0, remap = false)
    private int spellcardPlus$markWheelSelection(int selectedIndex) {
        if (SpellCardPlusConfig.acceptsKeyboard()) {
            SpellCardSelection.signalSelection(selectedIndex, SelectionSource.WHEEL);
        }
        return selectedIndex;
    }
}
