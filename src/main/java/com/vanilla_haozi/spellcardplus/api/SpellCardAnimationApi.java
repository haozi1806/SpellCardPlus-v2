package com.vanilla_haozi.spellcardplus.api;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 选择切换 / 施法状态的纯数据动画状态机，供 HUD 渲染层查询。
 */
@OnlyIn(Dist.CLIENT)
public final class SpellCardAnimationApi {
    private static final long PENDING_SOURCE_MILLIS = 1000L;
    private static final long MINIMUM_CAST_ANIMATION_MILLIS = 420L;

    private static SelectionSource pendingSource = SelectionSource.UNKNOWN;
    private static int pendingDirection;
    private static int pendingPreviousIndex = Integer.MIN_VALUE;
    private static int pendingSelectedIndex = Integer.MIN_VALUE;
    private static long pendingStartedAt = Long.MIN_VALUE;
    private static long pendingExpiresAt = Long.MIN_VALUE;

    private static long castingStartedAt = Long.MIN_VALUE;
    private static long castingMinimumEndAt = Long.MIN_VALUE;
    private static boolean lastCastingHint;

    private SpellCardAnimationApi() {
    }

    public static void signalWheelSelection(int previousIndex, int selectedIndex, int spellCount) {
        signalSelection(SelectionSource.WHEEL, previousIndex, selectedIndex, spellCount);
    }

    public static void signalScrollSelection(int previousIndex, int selectedIndex, int spellCount) {
        signalSelection(SelectionSource.SCROLL, previousIndex, selectedIndex, spellCount);
    }

    public static SelectionTransition consumeSelectionTransition(int previousIndex, int selectedIndex, int spellCount) {
        long now = Util.getMillis();
        boolean matchingIndices = pendingPreviousIndex == Integer.MIN_VALUE
                || (pendingPreviousIndex == previousIndex && pendingSelectedIndex == selectedIndex);
        SelectionSource source = now <= pendingExpiresAt && matchingIndices ? pendingSource : SelectionSource.UNKNOWN;
        int direction = pendingDirection;
        if (direction == 0) {
            direction = signedDistance(selectedIndex, previousIndex, spellCount) < 0 ? -1 : 1;
        }
        long startedAt = source == SelectionSource.UNKNOWN || pendingStartedAt == Long.MIN_VALUE ? now : pendingStartedAt;
        clearPendingSelection();
        return new SelectionTransition(source, direction, startedAt);
    }

    public static CastingTransform castingTransform(boolean castingHint) {
        long now = Util.getMillis();
        if (castingHint != lastCastingHint) {
            lastCastingHint = castingHint;
            if (castingHint) {
                castingStartedAt = now;
                castingMinimumEndAt = now + MINIMUM_CAST_ANIMATION_MILLIS;
            } else {
                castingMinimumEndAt = Math.max(castingMinimumEndAt, now + MINIMUM_CAST_ANIMATION_MILLIS);
            }
        }
        boolean active = castingHint || now < castingMinimumEndAt;
        if (!active) {
            castingStartedAt = Long.MIN_VALUE;
            castingMinimumEndAt = Long.MIN_VALUE;
            return CastingTransform.IDENTITY;
        }
        if (castingStartedAt == Long.MIN_VALUE) {
            castingStartedAt = now;
            castingMinimumEndAt = Math.max(castingMinimumEndAt, now + MINIMUM_CAST_ANIMATION_MILLIS);
        }
        long elapsed = Math.max(0L, now - castingStartedAt);
        float entrance = smoothstep(elapsed / 150.0f);
        float pulse = 0.5f + 0.5f * Mth.sin(elapsed * 0.012f);
        float scale = 1.0f + entrance * (0.085f + pulse * 0.032f);
        float rotationDegrees = (elapsed % 1400L) * 0.25714287f;
        return new CastingTransform(true, scale, rotationDegrees);
    }

    public static void reset() {
        pendingSource = SelectionSource.UNKNOWN;
        pendingDirection = 0;
        pendingPreviousIndex = Integer.MIN_VALUE;
        pendingSelectedIndex = Integer.MIN_VALUE;
        pendingStartedAt = Long.MIN_VALUE;
        pendingExpiresAt = Long.MIN_VALUE;
        castingStartedAt = Long.MIN_VALUE;
        castingMinimumEndAt = Long.MIN_VALUE;
        lastCastingHint = false;
    }

    private static void signalSelection(SelectionSource source, int previousIndex, int selectedIndex, int spellCount) {
        pendingSource = source;
        pendingPreviousIndex = previousIndex;
        pendingSelectedIndex = selectedIndex;
        pendingDirection = signedDistance(selectedIndex, previousIndex, spellCount) < 0 ? -1 : 1;
        pendingStartedAt = Util.getMillis();
        pendingExpiresAt = pendingStartedAt + PENDING_SOURCE_MILLIS;
    }

    private static void clearPendingSelection() {
        pendingSource = SelectionSource.UNKNOWN;
        pendingDirection = 0;
        pendingPreviousIndex = Integer.MIN_VALUE;
        pendingSelectedIndex = Integer.MIN_VALUE;
        pendingStartedAt = Long.MIN_VALUE;
        pendingExpiresAt = Long.MIN_VALUE;
    }

    public static float smoothstep(float value) {
        return (float) Mth.smoothstep(Mth.clamp(value, 0.0f, 1.0f));
    }

    public static int signedDistance(int index, int center, int count) {
        if (count <= 0) {
            return 0;
        }
        int distance = index - center;
        int half = count / 2;
        if (distance > half) {
            distance -= count;
        } else if (distance < -half) {
            distance += count;
        }
        return distance;
    }

    public enum SelectionSource {
        UNKNOWN,
        SCROLL,
        WHEEL
    }

    public record SelectionTransition(SelectionSource source, int direction, long startedAtMillis) {
    }

    public record CastingTransform(boolean active, float scale, float rotationDegrees) {
        public static final CastingTransform IDENTITY = new CastingTransform(false, 1.0f, 0.0f);
    }
}
