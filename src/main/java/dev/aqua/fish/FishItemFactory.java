package dev.aqua.fish;

import dev.aqua.AquaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Builds the actual {@link ItemStack} a player receives when they land a fish:
 * a named, coloured-by-rarity item carrying the fish's id and rolled weight in its PDC.
 */
public final class FishItemFactory {

    private final AquaPlugin plugin;
    private final Random random = new Random();

    public FishItemFactory(AquaPlugin plugin) {
        this.plugin = plugin;
    }

    public ItemStack create(Fish fish) {
        double weight = fish.rollWeightKg(random);

        ItemStack item = new ItemStack(Material.TROPICAL_FISH);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(fish.getDisplayName(), fish.getRarity().getColor())
                .decoration(TextDecoration.ITALIC, false));

        meta.lore(List.of(
                Component.text("Rarity: ", NamedTextColor.GRAY)
                        .append(Component.text(fish.getRarity().getDisplayName(), fish.getRarity().getColor()))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text(String.format(Locale.US, "Weight: %.2f kg", weight), NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        ));

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(plugin.getKeys().fishId(), PersistentDataType.STRING, fish.getId());
        pdc.set(plugin.getKeys().fishWeight(), PersistentDataType.DOUBLE, weight);

        item.setItemMeta(meta);
        return item;
    }
}
