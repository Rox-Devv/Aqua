package dev.aqua;

import dev.aqua.collection.CollectionManager;
import dev.aqua.command.AquaCommand;
import dev.aqua.database.DatabaseManager;
import dev.aqua.fish.FishItemFactory;
import dev.aqua.fish.FishRegistry;
import dev.aqua.fishing.FishingListener;
import dev.aqua.fishing.FishingMinigameManager;
import dev.aqua.gui.GuiManager;
import dev.aqua.util.AquaKeys;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Aqua's bootstrap class. Its only job is to construct every manager in the right
 * order and wire listeners/commands to them - all real logic lives in the individual
 * manager/listener/registry classes so each system stays easy to find and extend.
 */
public final class AquaPlugin extends JavaPlugin {

    private AquaKeys keys;
    private FishRegistry fishRegistry;
    private FishItemFactory fishItemFactory;
    private DatabaseManager databaseManager;
    private CollectionManager collectionManager;
    private GuiManager guiManager;
    private FishingMinigameManager minigameManager;

    @Override
    public void onEnable() {
        this.keys = new AquaKeys(this);
        this.fishRegistry = new FishRegistry();
        this.fishItemFactory = new FishItemFactory(this);

        this.databaseManager = new DatabaseManager(this);
        if (!databaseManager.connect()) {
            getLogger().severe("Failed to connect to the Aqua SQLite database - collection data will not persist this session.");
        }
        this.collectionManager = new CollectionManager(this, databaseManager);

        this.guiManager = new GuiManager(this);
        this.minigameManager = new FishingMinigameManager(this);

        getServer().getPluginManager().registerEvents(new FishingListener(this), this);
        getServer().getPluginManager().registerEvents(guiManager, this);
        getServer().getPluginManager().registerEvents(minigameManager, this);

        AquaCommand aquaCommand = new AquaCommand(this);
        PluginCommand command = getCommand("aqua");
        if (command != null) {
            command.setExecutor(aquaCommand);
            command.setTabCompleter(aquaCommand);
        } else {
            getLogger().warning("Could not find the 'aqua' command - check plugin.yml.");
        }

        getLogger().info("Aqua enabled with " + fishRegistry.getAll().size() + " fish registered.");
    }

    @Override
    public void onDisable() {
        if (minigameManager != null) {
            minigameManager.shutdown();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    public AquaKeys getKeys() {
        return keys;
    }

    public FishRegistry getFishRegistry() {
        return fishRegistry;
    }

    public FishItemFactory getFishItemFactory() {
        return fishItemFactory;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public CollectionManager getCollectionManager() {
        return collectionManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public FishingMinigameManager getMinigameManager() {
        return minigameManager;
    }
}
