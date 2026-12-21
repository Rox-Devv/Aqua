package dev.aqua.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Every {@link NamespacedKey} Aqua stores in a {@code PersistentDataContainer}, in one place.
 * Nothing in this plugin should identify a custom item by its display name or lore -
 * always check these keys instead.
 */
public final class AquaKeys {

    private final NamespacedKey fishId;
    private final NamespacedKey fishWeight;
    private final NamespacedKey guiAction;

    public AquaKeys(Plugin plugin) {
        this.fishId = new NamespacedKey(plugin, "fish_id");
        this.fishWeight = new NamespacedKey(plugin, "fish_weight");
        this.guiAction = new NamespacedKey(plugin, "gui_action");
    }

    /** Tags a caught-fish item with the {@link dev.aqua.fish.Fish#getId()} it represents. */
    public NamespacedKey fishId() {
        return fishId;
    }

    /** Tags a caught-fish item with its rolled weight in kg. */
    public NamespacedKey fishWeight() {
        return fishWeight;
    }

    /** Tags a clickable GUI button with an action id (see the GUI classes for the action strings used). */
    public NamespacedKey guiAction() {
        return guiAction;
    }
}
