package dev.aqua.database;

import dev.aqua.AquaPlugin;
import dev.aqua.collection.CollectionEntry;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Thin wrapper around a single SQLite database file ({@code <plugin data folder>/aqua.db})
 * that stores, per player, which fish have been discovered and how many times each has
 * been caught.
 * <p>
 * Every public method here does blocking JDBC work. Never call these from the main
 * server thread except {@link #connect()} and {@link #close()}, which only run once,
 * during {@code onEnable}/{@code onDisable}. All other access should go through
 * {@link dev.aqua.collection.CollectionManager}, which hops to an async thread first.
 */
public final class DatabaseManager {

    private final AquaPlugin plugin;
    private Connection connection;

    public DatabaseManager(AquaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Opens the SQLite connection and creates tables if needed. Returns false if setup failed. */
    public boolean connect() {
        try {
            Class.forName("org.sqlite.JDBC");

            File dataFolder = plugin.getDataFolder();
            if (!dataFolder.exists() && !dataFolder.mkdirs()) {
                plugin.getLogger().warning("Could not create the plugin data folder.");
            }

            File dbFile = new File(dataFolder, "aqua.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            createTables();
            return true;
        } catch (ClassNotFoundException | SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not initialise the Aqua database", e);
            return false;
        }
    }

    private void createTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS fish_collection (
                        player_uuid TEXT NOT NULL,
                        fish_id TEXT NOT NULL,
                        catches INTEGER NOT NULL DEFAULT 0,
                        discovered INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (player_uuid, fish_id)
                    )
                    """);
        }
    }

    /** Blocking read: every collection row recorded for the given player, keyed by fish id. */
    public Map<String, CollectionEntry> loadCollection(UUID playerId) {
        Map<String, CollectionEntry> result = new HashMap<>();
        if (connection == null) {
            return result;
        }

        String sql = "SELECT fish_id, catches, discovered FROM fish_collection WHERE player_uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String fishId = rs.getString("fish_id");
                    int catches = rs.getInt("catches");
                    boolean discovered = rs.getInt("discovered") != 0;
                    result.put(fishId, new CollectionEntry(catches, discovered));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to load collection data for " + playerId, e);
        }
        return result;
    }

    /** Blocking write: increments the catch counter for (player, fish) and marks it discovered. */
    public void recordCatch(UUID playerId, String fishId) {
        if (connection == null) {
            return;
        }

        String sql = """
                INSERT INTO fish_collection (player_uuid, fish_id, catches, discovered)
                VALUES (?, ?, 1, 1)
                ON CONFLICT(player_uuid, fish_id)
                DO UPDATE SET catches = catches + 1, discovered = 1
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerId.toString());
            ps.setString(2, fishId);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to record catch for " + playerId, e);
        }
    }

    public void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to close the Aqua database cleanly", e);
        }
    }
}
