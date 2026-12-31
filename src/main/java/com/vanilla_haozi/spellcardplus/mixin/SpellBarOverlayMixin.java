package com.vanilla_haozi.spellcardplus.mixin;

import com.vanilla_haozi.spellcardplus.client.SpellCardSelection;

import io.redspace.skillcasting.client.overlays.SkillBarOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 卡堆正在显示法术时，隐藏 Skillcasting 的技能栏。
 */
@Mixin(value = SkillBarOverlay.class, remap = false)
public abstract class SpellBarOverlayMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void spellcardPlus$replaceSkillBar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (SpellCardSelection.replacesSkillBar(Minecraft.getInstance().player)) {
            callbackInfo.cancel();
        }
    }
}
