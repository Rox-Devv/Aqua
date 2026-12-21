package dev.aqua.fish;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * The single source of truth for every fish that exists in Aqua.
 * <p>
 * This is the ONLY place that should need to change to add a new fish.
 * Just add another {@code register(new Fish(...))} call below with a unique id.
 * Everything else (the minigame, the GUI, the collection, the database) reads
 * from this registry and needs no further changes.
 */
public final class FishRegistry {

    private final List<Fish> fish = new ArrayList<>();
    private final Random random = new Random();

    public FishRegistry() {
        register(new Fish("minnow", "Minnow", FishRarity.COMMON, 0.1, 0.5));
        register(new Fish("river_perch", "River Perch", FishRarity.UNCOMMON, 0.5, 1.5));
        register(new Fish("channel_catfish", "Channel Catfish", FishRarity.RARE, 2.0, 6.0));
        register(new Fish("golden_koi", "Golden Koi", FishRarity.EPIC, 1.0, 3.0));
        register(new Fish("leviathan_eel", "Leviathan Eel", FishRarity.LEGENDARY, 5.0, 15.0));
    }

    private void register(Fish newFish) {
        for (Fish existing : fish) {
            if (existing.getId().equals(newFish.getId())) {
                throw new IllegalStateException("Duplicate fish id: " + newFish.getId());
            }
        }
        fish.add(newFish);
    }

    /** All registered fish, in registration order. */
    public List<Fish> getAll() {
        return Collections.unmodifiableList(fish);
    }

    public Optional<Fish> getById(String id) {
        return fish.stream().filter(f -> f.getId().equals(id)).findFirst();
    }

    /** Picks one fish at random, weighted by {@link FishRarity#getWeight()}. */
    public Fish getRandomFish() {
        int totalWeight = fish.stream().mapToInt(f -> f.getRarity().getWeight()).sum();
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (Fish f : fish) {
            cumulative += f.getRarity().getWeight();
            if (roll < cumulative) {
                return f;
            }
        }
        // Should be unreachable given the loop above, but keeps the method total.
        return fish.get(fish.size() - 1);
    }
}
