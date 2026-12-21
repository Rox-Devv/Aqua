package dev.aqua.gui.holder;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Common base for every custom inventory Aqua opens. Listeners check
 * {@code event.getInventory().getHolder() instanceof AquaInventoryHolder} (or one of the
 * concrete subclasses) to recognise and safely handle Aqua's own GUIs, instead of
 * matching on inventory titles or item names.
 */
public abstract class AquaInventoryHolder implements InventoryHolder {

    private Inventory inventory;

    /** Must be called once, right after the inventory is created with this holder. */
    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
