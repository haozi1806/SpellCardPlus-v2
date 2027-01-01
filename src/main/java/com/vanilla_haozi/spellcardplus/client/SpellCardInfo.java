package com.vanilla_haozi.spellcardplus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vanilla_haozi.spellcardplus.client.SpellCardDeck.Card;
import com.vanilla_haozi.spellcardplus.compat.SpellCardBackend;
import com.vanilla_haozi.spellcardplus.compat.SpellCardDetails;
import com.vanilla_haozi.spellcardplus.compat.SpellCardState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

final class SpellCardInfo {
    private static final long REFRESH_INTERVAL_MILLIS = 500L;

    private static Card cachedCard;
    private static long refreshedAt;
    private static SpellCardDetails details;
    private static Component title;
    private static Component cooldownText;
    private static int lastCooldownBucket = -1;
    private static int lastCooldownTotal = -1;

    private SpellCardInfo() {
    }

    static void render(GuiGraphics graphics, float x, float y, LocalPlayer player, SpellCardBackend backend, Card card,
            int index, int count, SpellCardState state, long now) {
        boolean refreshDetails = card != cachedCard || now - refreshedAt >= REFRESH_INTERVAL_MILLIS;
        if (refreshDetails) {
            cachedCard = card;
            refreshedAt = now;
            details = backend.details(player, card);
            title = Component.empty().append(details.name()).append("  " + (index + 1) + "/" + count);
            // Cooldown text belongs to the selected card and must not survive a details refresh.
            cooldownText = null;
            lastCooldownBucket = -1;
            lastCooldownTotal = -1;
        }
        if (details.cooldownRow() >= 0) {
            int total = state.totalCooldown() < 0 ? details.baseCooldown() : state.totalCooldown();
            int remaining = Math.max(0, state.remainingCooldown());
            int bucket = (remaining + 3) / 4;
            if (total != lastCooldownTotal || bucket != lastCooldownBucket) {
                cooldownText = total > 0 ? SpellCardDetails.cooldown(remaining, total) : null;
                lastCooldownTotal = total;
                lastCooldownBucket = bucket;
            }
        } else {
            cooldownText = null;
        }

        Font font = Minecraft.getInstance().font;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 55.0f);
            pose.scale(0.72f, 0.72f, 1.0f);
            Matrix4f matrix = pose.last().pose();
            MultiBufferSource buffer = graphics.bufferSource();
            drawLine(font, title, 0, 0xFFF4F4F4, matrix, buffer);
            int lineY = 10;
            for (int i = 0; i < details.stats().size(); i++) {
                if (i == details.cooldownRow() && cooldownText != null) {
                    drawLine(font, cooldownText, lineY, 0xFFC8C8C8, matrix, buffer);
                    lineY += 10;
                }
                drawLine(font, details.stats().get(i), lineY, 0xFFC8C8C8, matrix, buffer);
                lineY += 10;
            }
        } finally {
            pose.popPose();
            graphics.flush();
        }
    }

    private static void drawLine(Font font, Component text, int y, int color, Matrix4f matrix, MultiBufferSource buffer) {
        font.drawInBatch(text.getVisualOrderText(), 0.0f, y, color, true, matrix, buffer,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    static void reset() {
        cachedCard = null;
        details = null;
        title = null;
        cooldownText = null;
        lastCooldownBucket = -1;
        lastCooldownTotal = -1;
    }
}
