package com.vanilla_haozi.spellcardplus.mixin;

import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 关闭总开关时恢复铁魔法自身的法术条渲染。
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.gui.overlays.SpellBarOverlay", remap = false)
public abstract class SpellBarOverlayMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void spellcardPlus$renderSpellBookStack(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (SpellCardPlusConfig.enabled()) {
            callbackInfo.cancel();
        }
    }
}
