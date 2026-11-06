package net.guzhenren.shengxian.core;

/**
 * The human-qi scale: how large the pool is, and what the two ambient channels must reach.
 *
 * <p>Kept free of Minecraft types so the mapping can be regression-tested offline. Both functions
 * are game parameters under PROJECT-004/PROJECT-005, not canon numbers.</p>
 */
public final class HumanQiDemand {
    private HumanQiDemand() {}

    /** Pool size from the upstream renqi field. Unbounded above on purpose. */
    public static double reserve(double base, double perRenqi, double renqi) {
        if (!Double.isFinite(base) || base < 0) throw new IllegalArgumentException("Invalid base");
        if (!Double.isFinite(perRenqi) || perRenqi < 0) throw new IllegalArgumentException("Invalid ratio");
        if (!Double.isFinite(renqi) || renqi < 0) throw new IllegalArgumentException("Invalid renqi");
        return Math.max(1.0, base + perRenqi * renqi);
    }

    /** Ambient channels must reach the committed human qi, never below the configured floor. */
    public static double ambientDemand(double windowMinQi, double humanQi) {
        if (!Double.isFinite(windowMinQi) || windowMinQi <= 0) throw new IllegalArgumentException("Invalid floor");
        if (!Double.isFinite(humanQi) || humanQi < 0) throw new IllegalArgumentException("Invalid human qi");
        return Math.max(windowMinQi, humanQi);
    }
}