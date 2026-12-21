package dev.aqua.fish;

import java.util.Objects;
import java.util.Random;

/**
 * An immutable description of one kind of fish that can be caught.
 * <p>
 * To add a new fish, do NOT edit this class. Instead add another entry
 * to {@link FishRegistry}'s constructor.
 */
public final class Fish {

    private final String id;
    private final String displayName;
    private final FishRarity rarity;
    private final double minWeightKg;
    private final double maxWeightKg;

    public Fish(String id, String displayName, FishRarity rarity, double minWeightKg, double maxWeightKg) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.rarity = Objects.requireNonNull(rarity, "rarity");
        if (minWeightKg <= 0 || maxWeightKg < minWeightKg) {
            throw new IllegalArgumentException("Invalid weight range for fish '" + id + "'");
        }
        this.minWeightKg = minWeightKg;
        this.maxWeightKg = maxWeightKg;
    }

    /** Stable, lowercase identifier used in persistent data and the database. Never shown to players. */
    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public FishRarity getRarity() {
        return rarity;
    }

    public double getMinWeightKg() {
        return minWeightKg;
    }

    public double getMaxWeightKg() {
        return maxWeightKg;
    }

    /** Rolls a random weight within this fish's configured range, used each time one is caught. */
    public double rollWeightKg(Random random) {
        return minWeightKg + random.nextDouble() * (maxWeightKg - minWeightKg);
    }
}
