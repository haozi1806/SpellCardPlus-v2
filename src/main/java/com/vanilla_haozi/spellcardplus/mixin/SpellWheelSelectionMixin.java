package com.vanilla_haozi.spellcardplus.mixin;

import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi;
import com.vanilla_haozi.spellcardplus.client.SpellCardStackOverlay;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.player.ClientMagicData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 轮盘选择关闭时记录一次选择切换，供 HUD 播放轮盘插入动画。
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.gui.overlays.SpellWheelOverlay", remap = false)
public abstract class SpellWheelSelectionMixin {
    @ModifyArg(method = "close()V",
            at = @At(value = "INVOKE", target = "Lio/redspace/ironsspellbooks/api/magic/SpellSelectionManager;makeSelection(I)V"),
            index = 0, require = 1, remap = false)
    private int spellcardPlus$markWheelSelection(int selectedIndex) {
        if (!SpellCardPlusConfig.enabled() || !SpellCardPlusConfig.acceptsKeyboard()) {
            return selectedIndex;
        }
        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        int previousIndex = manager.getGlobalSelectionIndex();
        SpellCardAnimationApi.signalWheelSelection(previousIndex, selectedIndex, manager.getSpellCount());
        SpellCardStackOverlay.playSelectionSound(previousIndex, selectedIndex, manager.getSpellCount());
        return selectedIndex;
    }
}
