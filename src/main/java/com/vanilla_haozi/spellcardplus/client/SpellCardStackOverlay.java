package com.vanilla_haozi.spellcardplus.client;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vanilla_haozi.spellcardplus.api.SpellCardAnimationApi;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.client.overlays.SkillBarOverlay;
import io.redspace.skillcasting.cooldown.CooldownInstance;
import io.redspace.skillcasting.selection.SkillSelectionManager;
import io.redspace.skillcasting.selection.SkillSelectionManager.SelectionOption;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * 法术卡堆 HUD：折叠态为纵向卡堆，滚轮/键盘切换时摊开，轮盘选择时播放插入动画，
 * 并绘制当前选中法术的详细信息面板。
 */
public final class SpellCardStackOverlay {
    private static final int CARD_SIZE = 22;
    private static final int ICON_SIZE = 16;
    private static final int COLLAPSED_CARD_COUNT = 2;
    private static final float COLLAPSED_STEP = 6.0f;
    private static final float EXPANDED_STEP = 24.0f;
    private static final float SELECTED_SCALE = 1.1f;
    private static final long WHEEL_INSERT_MILLIS = 300L;
    private static final long SCROLL_SHIFT_MILLIS = 180L;
    private static final long SPREAD_HOLD_MILLIS = 620L;
    private static final long SPREAD_OUT_MILLIS = 180L;
    private static final long CONFIG_CACHE_MILLIS = 250L;
    private static LocalPlayer deckPlayer;
    private static List<SelectionOption> deckOptions = List.of();
    private static int lastIndex = Integer.MIN_VALUE;
    private static int previousIndex = Integer.MIN_VALUE;
    private static int transitionDirection = 1;
    private static SpellCardAnimationApi.SelectionSource transitionSource = SpellCardAnimationApi.SelectionSource.UNKNOWN;
    private static long transitionStartedAt = Long.MIN_VALUE;
    private static float verticalOffsetStart;
    private static long spreadStartedAt = Long.MIN_VALUE;
    private static long lastScrollChangedAt = Long.MIN_VALUE;
    private static long lastSelectionChangedAt = Long.MIN_VALUE;

    private static long configSnapshotAt = Long.MIN_VALUE;
    private static float snapshotScale = 1.0f;
    private static int snapshotPosX = 13;
    private static float snapshotCenterY = 0.5f;
    private static boolean snapshotInfoAlwaysShow;
    private static long snapshotInfoHoldMillis = 1500L;

    private static float batchedAlpha = -1.0f;

    public static final LayeredDraw.Layer OVERLAY =
            (graphics, deltaTracker) -> render(graphics, graphics.guiWidth(), graphics.guiHeight());

    private SpellCardStackOverlay() {
    }

    private static void refreshConfigSnapshot(long now) {
        if (configSnapshotAt != Long.MIN_VALUE && now - configSnapshotAt < CONFIG_CACHE_MILLIS) {
            return;
        }
        configSnapshotAt = now;
        snapshotScale = SpellCardPlusConfig.scale();
        snapshotPosX = SpellCardPlusConfig.positionX();
        snapshotCenterY = SpellCardPlusConfig.centerYFraction();
        snapshotInfoAlwaysShow = SpellCardPlusConfig.infoAlwaysShow();
        snapshotInfoHoldMillis = SpellCardPlusConfig.infoHoldMillis();
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.options.hideGui || player == null || player.isSpectator() || !SpellCardPlusConfig.enabled()) {
            reset();
            return;
        }
        SkillcastingData data = SkillcastingData.get(player);
        SkillSelectionManager manager = data.selectionManager();
        SelectionOption selectedOption = manager.getSelection();
        if (!SpellCardSelection.isSpell(selectedOption)) {
            reset();
            return;
        }
        List<SelectionOption> options = SpellCardSelection.spellOptions(manager);
        int spellCount = options.size();
        int selectionIndex = SpellCardSelection.deckIndex(options, selectedOption.globalIndex());
        if (selectionIndex < 0) {
            reset();
            return;
        }
        if (player != deckPlayer || !options.equals(deckOptions)) {
            reset();
            deckPlayer = player;
            deckOptions = options;
        }

        long now = Util.getMillis();
        refreshConfigSnapshot(now);
        updateSelection(selectionIndex, spellCount, now);
        CooldownInstance activeCooldown = data.cooldowns().get(selectedOption.skillData().getHolder());
        float cooldown = activeCooldown == null ? 0.0f : Mth.clamp(activeCooldown.getCooldownPercent(), 0.0f, 1.0f);
        boolean castingSelected = data.isCasting() && data.getActiveSkill() == selectedOption.getSkill();

        int x = snapshotPosX;
        float mainY = screenHeight * snapshotCenterY - CARD_SIZE / 2.0f;
        float spread = spreadProgress(now);
        SpellCardAnimationApi.CastingTransform castingTransform = SpellCardAnimationApi.castingTransform(castingSelected);
        boolean transitionActive = previousIndex != Integer.MIN_VALUE && now - transitionStartedAt < transitionDuration();

        float overlayScale = snapshotScale;
        PoseStack overlayPose = graphics.pose();
        boolean overlayScaled = overlayScale != 1.0f;
        if (overlayScaled) {
            overlayPose.pushPose();
            overlayPose.translate(x + 11.0f, mainY + 11.0f, 0.0f);
            overlayPose.scale(overlayScale, overlayScale, 1.0f);
            overlayPose.translate(-(x + 11.0f), -(mainY + 11.0f), 0.0f);
        }

        try {
            batchedAlpha = -1.0f;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.enableScissor(0, 0, screenWidth, screenHeight);
            try {
                if (transitionActive && transitionSource == SpellCardAnimationApi.SelectionSource.WHEEL) {
                    renderWheelDeck(graphics, options, selectionIndex, spellCount, x, mainY, castingTransform, cooldown, now);
                } else {
                    renderVerticalDeck(graphics, options, selectionIndex, spellCount, x, mainY, spread,
                            castingTransform, cooldown, transitionActive, screenHeight, now);
                }
                if (!transitionActive) {
                    previousIndex = Integer.MIN_VALUE;
                    transitionSource = SpellCardAnimationApi.SelectionSource.UNKNOWN;
                    verticalOffsetStart = 0.0f;
                }
            } finally {
                switchAlpha(graphics, 1.0f);
                graphics.disableScissor();
            }

            boolean showPersistentInfo = snapshotInfoAlwaysShow
                    || spread > 0.01f
                    || transitionActive
                    || (lastSelectionChangedAt != Long.MIN_VALUE && now - lastSelectionChangedAt < snapshotInfoHoldMillis)
                    || castingSelected;
            if (showPersistentInfo) {
                SpellCardInfo.render(graphics, x + CARD_SIZE + 13.0f, mainY - 4.0f,
                        player, selectedOption, selectionIndex, spellCount, activeCooldown, now);
            }
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            if (overlayScaled) {
                overlayPose.popPose();
            }
        }
    }

    private static float quantizeAlpha(float alpha) {
        if (alpha <= 0.001f) {
            return 0.0f;
        }
        if (alpha >= 0.999f) {
            return 1.0f;
        }
        return Math.round(alpha * 16.0f) / 16.0f;
    }

    private static void switchAlpha(GuiGraphics graphics, float alpha) {
        alpha = quantizeAlpha(alpha);
        if (alpha == batchedAlpha) {
            return;
        }
        graphics.flush();
        batchedAlpha = alpha;
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
    }

    private static void updateSelection(int selectionIndex, int spellCount, long now) {
        if (lastIndex == Integer.MIN_VALUE) {
            lastIndex = selectionIndex;
            return;
        }
        if (selectionIndex == lastIndex) {
            return;
        }
        int oldIndex = lastIndex;
        SpellCardAnimationApi.resetCasting();
        float retainedOffset = currentVerticalOffset(now);
        lastSelectionChangedAt = now;
        SpellCardAnimationApi.SelectionTransition transition =
                SpellCardAnimationApi.consumeSelectionTransition(oldIndex, selectionIndex, spellCount);
        transitionSource = transition.source();
        transitionDirection = transition.direction();
        previousIndex = oldIndex;
        lastIndex = selectionIndex;
        transitionStartedAt = now;
        if (transitionSource != SpellCardAnimationApi.SelectionSource.WHEEL) {
            verticalOffsetStart = retainedOffset + SpellCardAnimationApi.signedDistance(selectionIndex, oldIndex, spellCount);
            spreadStartedAt = now;
            lastScrollChangedAt = now;
        } else {
            verticalOffsetStart = 0.0f;
            spreadStartedAt = Long.MIN_VALUE;
            lastScrollChangedAt = Long.MIN_VALUE;
        }
    }

    private static void renderVerticalDeck(GuiGraphics graphics, List<SelectionOption> options,
            int selectionIndex, int spellCount, int x, float mainY, float spread,
            SpellCardAnimationApi.CastingTransform castingTransform, float cooldown,
            boolean transitionActive, int screenHeight, long now) {
        float offset = currentVerticalOffset(now);
        float transitionProgress = transitionActive ? transitionProgress(now) : 1.0f;
        int maxVisibleDistance = Math.max(2, screenHeight / 2 / 24 + 2);
        int maximumDistance = Math.min(spellCount / 2, maxVisibleDistance);
        for (int distance = maximumDistance; distance >= 1; distance--) {
            int lowerIndex = Math.floorMod(selectionIndex + distance, spellCount);
            int upperIndex = Math.floorMod(selectionIndex - distance, spellCount);
            drawVerticallyPositionedCard(graphics, options.get(lowerIndex), lowerIndex, selectionIndex, spellCount,
                    x, mainY, spread, offset, screenHeight, false, castingTransform, 0.0f, false, transitionProgress);
            if (upperIndex == lowerIndex) {
                continue;
            }
            drawVerticallyPositionedCard(graphics, options.get(upperIndex), upperIndex, selectionIndex, spellCount,
                    x, mainY, spread, offset, screenHeight, false, castingTransform, 0.0f, false, transitionProgress);
        }
        drawVerticallyPositionedCard(graphics, options.get(selectionIndex), selectionIndex, selectionIndex, spellCount,
                x, mainY, spread, offset, screenHeight, true, castingTransform, cooldown, transitionActive, transitionProgress);
    }

    private static void drawVerticallyPositionedCard(GuiGraphics graphics, SelectionOption option,
            int index, int selectedIndex, int spellCount, int x, float mainY, float spread, float offset,
            int screenHeight, boolean selected, SpellCardAnimationApi.CastingTransform castingTransform,
            float cooldown, boolean transitionActive, float transitionProgress) {
        float relative = SpellCardAnimationApi.signedDistance(index, selectedIndex, spellCount) + offset;
        float y = cardY(mainY, relative, EXPANDED_STEP, spread);
        if (y + CARD_SIZE < 0.0f || y > screenHeight) {
            return;
        }
        float opacity = cardOpacity(relative, spread) * Mth.lerp(spread, 1.0f, verticalFade(y, screenHeight));
        if (opacity <= 0.001f) {
            return;
        }
        float centerProximity = 1.0f - Mth.clamp(Math.abs(y - mainY) / EXPANDED_STEP, 0.0f, 1.0f);
        float emphasis = selected ? spread * centerProximity : 0.0f;
        float scale = Mth.lerp(emphasis, 1.0f, SELECTED_SCALE);
        if (selected && emphasis > 0.001f) {
            drawSelectionBackdrop(graphics, x, y, emphasis, opacity);
        }
        drawSpellCard(graphics, option, x, y, scale, opacity, selected, selected ? 42.0f : 20.0f);
        if (selected) {
            drawFixedCooldown(graphics, x, y, scale, opacity, cooldown);
            drawSelectedFrame(graphics, x, y, scale, opacity, castingTransform);
            if (transitionActive) {
                drawDirectionArrow(graphics, x, y, transitionDirection, transitionProgress, opacity);
            }
        }
    }

    private static void renderWheelDeck(GuiGraphics graphics, List<SelectionOption> options,
            int selectionIndex, int spellCount, int x, float mainY,
            SpellCardAnimationApi.CastingTransform castingTransform, float cooldown, long now) {
        int oldIndex = Math.floorMod(previousIndex, spellCount);
        float rawProgress = transitionProgress(now);
        float progress = SpellCardAnimationApi.smoothstep(rawProgress);

        int wheelRadius = 2;
        int[] wheelCandidates = new int[2 * (2 * wheelRadius + 1)];
        int wheelCandidateCount = 0;
        for (int wheelCenter : new int[] { oldIndex, selectionIndex }) {
            for (int delta = -wheelRadius; delta <= wheelRadius; delta++) {
                int candidate = Math.floorMod(wheelCenter + delta, spellCount);
                if (candidate == selectionIndex || candidate == oldIndex) {
                    continue;
                }
                boolean duplicate = false;
                for (int i = 0; i < wheelCandidateCount; i++) {
                    if (wheelCandidates[i] == candidate) {
                        duplicate = true;
                        break;
                    }
                }
                if (duplicate) {
                    continue;
                }
                wheelCandidates[wheelCandidateCount++] = candidate;
            }
        }
        for (int w = 0; w < wheelCandidateCount; w++) {
            int index = wheelCandidates[w];
            int oldRelative = SpellCardAnimationApi.signedDistance(index, oldIndex, spellCount);
            int newRelative = SpellCardAnimationApi.signedDistance(index, selectionIndex, spellCount);
            float opacity = Mth.lerp(progress, cardOpacity(oldRelative, 0.0f), cardOpacity(newRelative, 0.0f));
            if (opacity <= 0.001f) {
                continue;
            }
            float cardY = Mth.lerp(progress, cardY(mainY, oldRelative, 0.0f, 0.0f), cardY(mainY, newRelative, 0.0f, 0.0f));
            drawSpellCard(graphics, options.get(index), x, cardY, 1.0f, opacity, false, 20.0f);
        }

        int oldRelative = SpellCardAnimationApi.signedDistance(oldIndex, selectionIndex, spellCount);
        float oldTargetY = cardY(mainY, oldRelative, 0.0f, 0.0f);
        float oldEndOpacity = Math.abs(oldRelative) <= 2 ? 1.0f : 0.0f;
        float retreat = Mth.sin(progress * (float) Math.PI);
        drawSpellCard(graphics, options.get(oldIndex), x - retreat * 8.0f,
                Mth.lerp(progress, mainY, oldTargetY), 1.0f, Mth.lerp(progress, 1.0f, oldEndOpacity), false, 34.0f);

        int incomingRelative = SpellCardAnimationApi.signedDistance(selectionIndex, oldIndex, spellCount);
        float incomingStartY = cardY(mainY, incomingRelative, 0.0f, 0.0f);
        float pull = SpellCardAnimationApi.smoothstep(rawProgress / 0.38f);
        float insert = SpellCardAnimationApi.smoothstep((rawProgress - 0.38f) / 0.62f);
        float pulledX = Mth.lerp(pull, x - 6.0f, x + 16.0f);
        float pulledY = Mth.lerp(pull, incomingStartY, mainY + transitionDirection * 4.0f);
        float selectedX = Mth.lerp(insert, pulledX, x);
        float selectedY = Mth.lerp(insert, pulledY, mainY);
        float selectedScale = Mth.lerp(insert, 0.96f, 1.0f);

        SelectionOption selectedOption = options.get(selectionIndex);
        drawSpellCard(graphics, selectedOption, selectedX, selectedY, selectedScale, 1.0f, true, 46.0f);
        drawFixedCooldown(graphics, selectedX, selectedY, selectedScale, 1.0f, cooldown);
        drawSelectedFrame(graphics, selectedX, selectedY, selectedScale, 1.0f, castingTransform);
        drawDirectionArrow(graphics, selectedX, selectedY, transitionDirection, rawProgress, 1.0f);
    }

    private static void drawSpellCard(GuiGraphics graphics, SelectionOption option,
            float x, float y, float scale, float opacity, boolean selected, float z) {
        if (opacity <= 0.001f) {
            return;
        }
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(x + 11.0f, y + 11.0f, z);
        poseStack.scale(scale, scale, 1.0f);
        poseStack.translate(-11.0f, -11.0f, 0.0f);
        switchAlpha(graphics, opacity);
        graphics.blit(SkillBarOverlay.TEXTURE, 0, 0, 66, 84, CARD_SIZE, CARD_SIZE);
        if (!selected) {
            int frameU = Curios.SPELLBOOK_SLOT.equals(option.castSource().equipmentSlot()) ? 22 : 132;
            graphics.blit(SkillBarOverlay.TEXTURE, 0, 0, frameU, 84, CARD_SIZE, CARD_SIZE);
        }
        graphics.blit(option.getSkill().getIconLocation(), 3, 3, 0.0f, 0.0f, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        poseStack.popPose();
    }

    private static void drawSelectionBackdrop(GuiGraphics graphics, float x, float y, float emphasis, float opacity) {
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(x + 11.0f, y + 11.0f, 18.0f);
        switchAlpha(graphics, 1.0f);
        float backdropScale = Mth.lerp(emphasis, 0.92f, 1.0f);
        poseStack.scale(backdropScale, backdropScale, 1.0f);
        int outerAlpha = Mth.clamp(Math.round(138.0f * emphasis * opacity), 0, 255);
        int innerAlpha = Mth.clamp(Math.round(220.0f * emphasis * opacity), 0, 255);
        graphics.fill(-14, -14, 14, 14, outerAlpha << 24 | 0x55336C);
        graphics.fill(-12, -12, 12, 12, innerAlpha << 24 | 0x09060F);
        poseStack.popPose();
    }

    private static void drawFixedCooldown(GuiGraphics graphics, float x, float y, float cardScale, float opacity,
            float cooldown) {
        if (cooldown <= 0.0f) {
            return;
        }
        int cooldownHeight = Mth.ceil(ICON_SIZE * cooldown);
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(x + 11.0f, y + 11.0f, 54.0f);
        switchAlpha(graphics, 1.0f);
        poseStack.scale(cardScale, cardScale, 1.0f);
        poseStack.translate(-11.0f, -11.0f, 0.0f);
        int cooldownAlpha = Mth.clamp(Math.round(217.0f * opacity), 0, 255);
        graphics.fill(3, 19 - cooldownHeight, 19, 19, cooldownAlpha << 24 | 0x070512);
        poseStack.popPose();
    }

    private static void drawSelectedFrame(GuiGraphics graphics, float x, float y, float cardScale, float opacity,
            SpellCardAnimationApi.CastingTransform transform) {
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(x + 11.0f, y + 11.0f, 60.0f);
        float frameScale = cardScale * transform.scale();
        poseStack.scale(frameScale, frameScale, 1.0f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(transform.rotationDegrees()));
        poseStack.translate(-11.0f, -11.0f, 0.0f);
        switchAlpha(graphics, opacity);
        graphics.blit(SkillBarOverlay.TEXTURE, 0, 0, 0, 84, CARD_SIZE, CARD_SIZE);
        poseStack.popPose();
    }

    private static void drawDirectionArrow(GuiGraphics graphics, float x, float y, int direction, float progress, float opacity) {
        Font font = Minecraft.getInstance().font;
        MutableComponent arrow = Component.literal(direction < 0 ? "\u25b2" : "\u25bc");
        float pulse = Mth.sin(Mth.clamp(progress, 0.0f, 1.0f) * (float) Math.PI);
        int alpha = Mth.clamp(Math.round((0.42f + pulse * 0.58f) * opacity * 255.0f), 0, 255);
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(x + CARD_SIZE + 2.0f, y + 11.0f - 9.0f * 0.5f, 62.0f);
        poseStack.scale(0.78f + pulse * 0.14f, 0.78f + pulse * 0.14f, 1.0f);
        graphics.drawString(font, arrow, 0, 0, alpha << 24 | 0xE6B7FF, true);
        poseStack.popPose();
    }

    private static float cardY(float mainY, float relative, float expandedStep, float spread) {
        float collapsedRelative = Mth.clamp(relative, -COLLAPSED_CARD_COUNT, COLLAPSED_CARD_COUNT);
        float collapsedY = mainY + collapsedRelative * COLLAPSED_STEP;
        float expandedY = mainY + relative * expandedStep;
        return Mth.lerp(spread, collapsedY, expandedY);
    }

    private static float cardOpacity(float relative, float spread) {
        float collapsedOpacity = Math.abs(relative) <= COLLAPSED_CARD_COUNT + 0.001f ? 1.0f : 0.0f;
        return Mth.lerp(spread, collapsedOpacity, 1.0f);
    }

    private static float verticalFade(float y, int screenHeight) {
        float centerY = y + 11.0f;
        float halfHeight = Math.max(1.0f, screenHeight * 0.5f - 11.0f);
        float distance = Math.abs(centerY - screenHeight * 0.5f) / halfHeight;
        return 1.0f - SpellCardAnimationApi.smoothstep(distance);
    }

    public static void playSelectionSound(int previousIndex, int selectedIndex, int spellCount) {
        if (spellCount <= 1 || previousIndex == selectedIndex) {
            return;
        }
        playDialSound(SpellCardAnimationApi.signedDistance(selectedIndex, previousIndex, spellCount) < 0 ? -1 : 1);
    }

    private static void playDialSound(int direction) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        float variation = (player.getRandom().nextFloat() - 0.5f) * 0.1f;
        float directionPitch = direction < 0 ? 0.04f : -0.02f;
        float pitch = 1.32f + directionPitch + variation;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_BUTTON_CLICK_ON, pitch, 0.42f));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.TRIPWIRE_CLICK_ON, pitch * 1.08f, 0.14f));
    }

    private static float spreadProgress(long now) {
        if (spreadStartedAt == Long.MIN_VALUE || lastScrollChangedAt == Long.MIN_VALUE) {
            return 0.0f;
        }
        long idle = now - lastScrollChangedAt;
        float close = idle <= SPREAD_HOLD_MILLIS
                ? 1.0f
                : 1.0f - SpellCardAnimationApi.smoothstep((idle - SPREAD_HOLD_MILLIS) / (float) SPREAD_OUT_MILLIS);
        return Mth.clamp(close, 0.0f, 1.0f);
    }

    private static long transitionDuration() {
        return transitionSource == SpellCardAnimationApi.SelectionSource.WHEEL ? WHEEL_INSERT_MILLIS : SCROLL_SHIFT_MILLIS;
    }

    private static float transitionProgress(long now) {
        return Mth.clamp((now - transitionStartedAt) / (float) transitionDuration(), 0.0f, 1.0f);
    }

    private static float currentVerticalOffset(long now) {
        if (previousIndex == Integer.MIN_VALUE
                || transitionSource == SpellCardAnimationApi.SelectionSource.WHEEL
                || transitionStartedAt == Long.MIN_VALUE) {
            return 0.0f;
        }
        return verticalOffsetStart * (1.0f - SpellCardAnimationApi.smoothstep(transitionProgress(now)));
    }

    private static void reset() {
        if (deckPlayer == null) {
            return;
        }
        deckPlayer = null;
        deckOptions = List.of();
        SpellCardInfo.reset();
        SpellCardAnimationApi.reset();
        lastIndex = Integer.MIN_VALUE;
        previousIndex = Integer.MIN_VALUE;
        transitionSource = SpellCardAnimationApi.SelectionSource.UNKNOWN;
        transitionStartedAt = Long.MIN_VALUE;
        verticalOffsetStart = 0.0f;
        spreadStartedAt = Long.MIN_VALUE;
        lastScrollChangedAt = Long.MIN_VALUE;
        lastSelectionChangedAt = Long.MIN_VALUE;
    }
}
