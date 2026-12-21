package dev.aqua.gui;

import dev.aqua.AquaPlugin;
import dev.aqua.collection.CollectionEntry;
import dev.aqua.fish.Fish;
import dev.aqua.fish.FishRarity;
import dev.aqua.gui.holder.AquaInventoryHolder;
import dev.aqua.gui.holder.CollectionMenuHolder;
import dev.aqua.gui.holder.MainMenuHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * Builds and handles clicks for the two "static" Aqua menus:
 * <ul>
 *     <li>the top-level {@code /aqua} menu</li>
 *     <li>the fish-collection menu it links to</li>
 * </ul>
 * The fishing minigame has its own inventory and its own listener -
 * see {@link dev.aqua.fishing.FishingMinigameManager} - because its rules
 * (constant re-rendering, different click semantics) are quite different.
 */
public final class GuiManager implements Listener {

    private static final String ACTION_OPEN_COLLECTION = "open_collection";

    private final AquaPlugin plugin;

    public GuiManager(AquaPlugin plugin) {
        this.plugin = plugin;
    }

    public void openMainMenu(Player player) {
        MainMenuHolder holder = new MainMenuHolder();
        Inventory inv = Bukkit.createInventory(holder, 27,
                Component.text("Aqua", NamedTextColor.DARK_BLUE, TextDecoration.BOLD));
        holder.setInventory(inv);

        fillBorder(inv);

        ItemStack collectionButton = namedItem(Material.NAUTILUS_SHELL,
                Component.text("Fish Collection", NamedTextColor.AQUA),
                List.of(
                        Component.text("Click to view every fish you've", NamedTextColor.GRAY),
                        Component.text("discovered so far.", NamedTextColor.GRAY)
                ));
        tagAction(collectionButton, ACTION_OPEN_COLLECTION);
        inv.setItem(13, collectionButton);

        player.openInventory(inv);
    }

    public void openCollectionMenu(Player player) {
        CollectionMenuHolder holder = new CollectionMenuHolder();
        List<Fish> allFish = plugin.getFishRegistry().getAll();
        int size = Math.max(9, ((allFish.size() - 1) / 9 + 1) * 9);

        Inventory inv = Bukkit.createInventory(holder, size,
                Component.text("Fish Collection", NamedTextColor.DARK_BLUE, TextDecoration.BOLD));
        holder.setInventory(inv);

        // Data may need a one-off async load from SQLite; populate the GUI once it's ready.
        plugin.getCollectionManager().getCollection(player.getUniqueId(), data -> {
            for (int i = 0; i < allFish.size(); i++) {
                Fish fish = allFish.get(i);
                CollectionEntry entry = data.get(fish.getId());
                inv.setItem(i, buildCollectionIcon(fish, entry));
            }
        });

        player.openInventory(inv);
    }

    private ItemStack buildCollectionIcon(Fish fish, CollectionEntry entry) {
        if (entry == null || !entry.discovered()) {
            return namedItem(Material.GRAY_DYE,
                    Component.text("??? Undiscovered", NamedTextColor.DARK_GRAY),
                    List.of(Component.text("Catch this fish to reveal it.", NamedTextColor.GRAY)));
        }

        FishRarity rarity = fish.getRarity();
        return namedItem(Material.TROPICAL_FISH,
                Component.text(fish.getDisplayName(), rarity.getColor()),
                List.of(
                        Component.text("Rarity: ", NamedTextColor.GRAY)
                                .append(Component.text(rarity.getDisplayName(), rarity.getColor())),
                        Component.text("Caught: " + entry.catches() + " time(s)", NamedTextColor.GRAY)
                ));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof AquaInventoryHolder holder)) {
            return;
        }
        if (!(holder instanceof MainMenuHolder) && !(holder instanceof CollectionMenuHolder)) {
            return; // not one of ours (e.g. the minigame, which handles its own clicks)
        }

        // These two menus are purely informational/navigational - never let items move.
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getItemMeta() == null) {
            return;
        }

        String action = clicked.getItemMeta().getPersistentDataContainer()
                .get(plugin.getKeys().guiAction(), PersistentDataType.STRING);
        if (action == null) {
            return;
        }

        if (holder instanceof MainMenuHolder && ACTION_OPEN_COLLECTION.equals(action)) {
            openCollectionMenu(player);
        }
    }

    private void fillBorder(Inventory inv) {
        ItemStack pane = namedItem(Material.BLUE_STAINED_GLASS_PANE, Component.text(" "), List.of());
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, pane);
        }
    }

    private ItemStack namedItem(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name.decoration(TextDecoration.ITALIC, false));
        if (!lore.isEmpty()) {
            meta.lore(lore.stream().map(line -> line.decoration(TextDecoration.ITALIC, false)).toList());
        }
        item.setItemMeta(meta);
        return item;
    }

    private void tagAction(ItemStack item, String action) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(plugin.getKeys().guiAction(), PersistentDataType.STRING, action);
        item.setItemMeta(meta);
    }
}
