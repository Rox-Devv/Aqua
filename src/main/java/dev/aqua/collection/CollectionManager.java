package dev.aqua.collection;

import dev.aqua.AquaPlugin;
import dev.aqua.database.DatabaseManager;
import org.bukkit.Bukkit;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Caches each online player's fish-collection data in memory so the GUI never has to
 * block on disk I/O, and keeps {@link DatabaseManager} updated in the background.
 * <p>
 * All database access happens on an async scheduler thread; callbacks that touch
 * players, inventories or items are always handed back to the main thread first.
 */
public final class CollectionManager {

    private final AquaPlugin plugin;
    private final DatabaseManager databaseManager;
    private final Map<UUID, Map<String, CollectionEntry>> cache = new ConcurrentHashMap<>();

    public CollectionManager(AquaPlugin plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    /**
     * Supplies the player's collection map to {@code callback} on the main thread.
     * Loads it from the database first (asynchronously) if it isn't already cached.
     */
    public void getCollection(UUID playerId, Consumer<Map<String, CollectionEntry>> callback) {
        Map<String, CollectionEntry> cached = cache.get(playerId);
        if (cached != null) {
            callback.accept(cached);
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<String, CollectionEntry> loaded = databaseManager.loadCollection(playerId);
            cache.put(playerId, loaded);
            Bukkit.getScheduler().runTask(plugin, () -> callback.accept(loaded));
        });
    }

    /**
     * Marks a fish as discovered and increments its catch count. Updates the in-memory
     * cache immediately (so the GUI is always consistent) and persists the change
     * asynchronously.
     */
    public void recordCatch(UUID playerId, String fishId) {
        Map<String, CollectionEntry> playerCache = cache.computeIfAbsent(playerId, id -> new ConcurrentHashMap<>());
        CollectionEntry current = playerCache.get(fishId);
        int newCatches = (current == null ? 0 : current.catches()) + 1;
        playerCache.put(fishId, new CollectionEntry(newCatches, true));

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> databaseManager.recordCatch(playerId, fishId));
    }
}
