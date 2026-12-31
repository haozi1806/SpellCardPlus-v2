package com.vanilla_haozi.spellcardplus.mixin.legacy;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi.SelectionSource;
import com.vanilla_haozi.spellcardplus.client.SpellCardSelection;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.player.ClientInputEvents", remap = false)
public abstract class SpellBarScrollMixin {
    @ModifyArg(method = "handleSpellBarScrollModifier(I)Z",
            at = @At(value = "INVOKE", target = "Lio/redspace/ironsspellbooks/api/magic/SpellSelectionManager;makeSelection(I)V"),
            index = 0, remap = false)
    private static int spellcardPlus$markScrollSelection(int selectedIndex) {
        if (SpellCardPlusConfig.acceptsMouseWheel()) {
            SpellCardSelection.signalSelection(selectedIndex, SelectionSource.SCROLL);
        }
        return selectedIndex;
    }
}
