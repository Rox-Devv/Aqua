package dev.aqua.fish;

import net.kyori.adventure.text.format.NamedTextColor;

/**
 * How rare a fish is. {@code weight} is the relative chance of this rarity being
 * picked by {@link FishRegistry#getRandomFish()} (bigger = more common); the numbers
 * do not need to add up to any particular total.
 */
public enum FishRarity {

    COMMON(NamedTextColor.GRAY, 50),
    UNCOMMON(NamedTextColor.GREEN, 30),
    RARE(NamedTextColor.AQUA, 13),
    EPIC(NamedTextColor.LIGHT_PURPLE, 6),
    LEGENDARY(NamedTextColor.GOLD, 1);

    private final NamedTextColor color;
    private final int weight;

    FishRarity(NamedTextColor color, int weight) {
        this.color = color;
        this.weight = weight;
    }

    public NamedTextColor getColor() {
        return color;
    }

    /** Relative selection weight used for weighted-random fish picking. */
    public int getWeight() {
        return weight;
    }

    /** "Common", "Uncommon", etc. for display purposes. */
    public String getDisplayName() {
        String name = name();
        return name.charAt(0) + name.substring(1).toLowerCase(java.util.Locale.ROOT);
    }
}
