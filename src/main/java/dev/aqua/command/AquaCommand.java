package dev.aqua.command;

import dev.aqua.AquaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

/** Handles {@code /aqua}, which simply opens the main Aqua menu for the sender. */
public final class AquaCommand implements CommandExecutor, TabCompleter {

    private final AquaPlugin plugin;

    public AquaCommand(AquaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can use /aqua.", NamedTextColor.RED));
            return true;
        }
        plugin.getGuiManager().openMainMenu(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return Collections.emptyList();
    }
}
