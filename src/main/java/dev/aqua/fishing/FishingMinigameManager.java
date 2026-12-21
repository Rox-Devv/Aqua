package dev.aqua.fishing;

import dev.aqua.AquaPlugin;
import dev.aqua.fish.Fish;
import dev.aqua.gui.holder.MinigameHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Drives the click-timing fishing minigame.
 * <p>
 * Layout of the 27-slot inventory:
 * <pre>
 * Row 0 (slots  0- 8): progress bar - filled (lime) cells vs. empty (gray) cells.
 * Row 1 (slots  9-17): dark-blue border, with an info book in the centre (slot 13).
 * Row 2 (slots 18-26): the "track" - a moving cyan indicator over a light-blue target
 *                      zone, on a black background. This row is the only one players
 *                      can click to make an attempt.
 * </pre>
 * A {@link org.bukkit.scheduler.BukkitRunnable}-style repeating task (via
 * {@code runTaskTimer}) moves the indicator back and forth and occasionally relocates
 * the target zone, re-rendering the inventory each tick.
 */
public final class FishingMinigameManager implements Listener {

    private static final int TRACK_SIZE = 9;
    private static final int PROGRESS_SIZE = 9;
    private static final int TARGET_WIDTH = 2;
    private static final int PROGRESS_PER_HIT = 18;
    private static final int PROGRESS_PER_MISS = 14;
    private static final long TICK_PERIOD = 4L; // indicator movement speed, in server ticks
    private static final long RETARGET_EVERY_TICKS = 60L; // relocate the target roughly every 3s

    private final AquaPlugin plugin;
    private final Map<UUID, FishingSession> sessions = new ConcurrentHashMap<>();

    public FishingMinigameManager(AquaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean hasActiveSession(UUID playerId) {
        return sessions.containsKey(playerId);
    }

    public void startMinigame(Player player, Fish fish) {
        if (hasActiveSession(player.getUniqueId())) {
            return;
        }

        MinigameHolder holder = new MinigameHolder();
        Inventory inv = Bukkit.createInventory(holder, 27,
                Component.text("Reel in: ", NamedTextColor.DARK_BLUE)
                        .append(Component.text(fish.getDisplayName(), fish.getRarity().getColor())));
        holder.setInventory(inv);

        int targetStart = (int) (Math.random() * (TRACK_SIZE - TARGET_WIDTH + 1));
        FishingSession session = new FishingSession(player.getUniqueId(), fish, inv, targetStart, TARGET_WIDTH);
        holder.setSession(session);
        sessions.put(player.getUniqueId(), session);

        render(session);
        player.openInventory(inv);

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(session), TICK_PERIOD, TICK_PERIOD);
        session.setTickTask(task);
    }

    private void tick(FishingSession session) {
        int next = session.getIndicatorPos() + session.getIndicatorDirection();
        if (next < 0 || next >= TRACK_SIZE) {
            session.setIndicatorDirection(-session.getIndicatorDirection());
            next = session.getIndicatorPos() + session.getIndicatorDirection();
        }
        session.setIndicatorPos(next);

        session.setTicksAlive(session.getTicksAlive() + TICK_PERIOD);
        if (session.getTicksAlive() % RETARGET_EVERY_TICKS == 0) {
            session.setTargetStart((int) (Math.random() * (TRACK_SIZE - session.getTargetWidth() + 1)));
        }

        render(session);
    }

    private void render(FishingSession session) {
        Inventory inv = session.getInventory();

        int filledCells = Math.round(session.getProgress() * PROGRESS_SIZE / 100f);
        for (int i = 0; i < PROGRESS_SIZE; i++) {
            Material mat = i < filledCells ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            inv.setItem(i, pane(mat, "Progress: " + session.getProgress() + "%"));
        }

        for (int i = 9; i <= 17; i++) {
            inv.setItem(i, pane(Material.BLUE_STAINED_GLASS_PANE, " "));
        }
        inv.setItem(13, infoItem(session));

        for (int i = 0; i < TRACK_SIZE; i++) {
            int slot = 18 + i;
            boolean inTarget = i >= session.getTargetStart() && i < session.getTargetStart() + session.getTargetWidth();
            boolean isIndicator = i == session.getIndicatorPos();

            Material mat;
            String label;
            if (isIndicator) {
                mat = Material.CYAN_STAINED_GLASS_PANE;
                label = "Click now!";
            } else if (inTarget) {
                mat = Material.LIGHT_BLUE_STAINED_GLASS_PANE;
                label = "Target zone";
            } else {
                mat = Material.BLACK_STAINED_GLASS_PANE;
                label = " ";
            }
            inv.setItem(slot, pane(mat, label));
        }
    }

    private ItemStack infoItem(FishingSession session) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(session.getTargetFish().getDisplayName(), session.getTargetFish().getRarity().getColor())
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Click the cyan pane when it", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("lines up with the light-blue zone.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Progress: " + session.getProgress() + "%", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false)
        ));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack pane(Material material, String label) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(label, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MinigameHolder holder)) {
            return;
        }
        // Never allow items to be taken from, placed into, or shift-clicked within the minigame.
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        FishingSession session = holder.getSession();
        if (session == null || event.getClickedInventory() == null) {
            return;
        }
        // Only the track row (the minigame's own slots 18-26) registers as an attempt;
        // clicks in the player's own inventory (also cancelled above) do nothing.
        if (event.getClickedInventory() != session.getInventory() || event.getSlot() < 18) {
            return;
        }

        if (session.isIndicatorInTarget()) {
            session.setProgress(session.getProgress() + PROGRESS_PER_HIT);
        } else {
            session.setProgress(session.getProgress() - PROGRESS_PER_MISS);
        }

        if (session.getProgress() >= 100) {
            finish(player, session, true);
        } else if (session.getProgress() <= 0) {
            finish(player, session, false);
        } else {
            render(session);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MinigameHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof MinigameHolder holder)) {
            return;
        }
        FishingSession session = holder.getSession();
        if (session == null) {
            return;
        }
        // Closing the GUI early (e.g. pressing Escape) ends the attempt without a catch.
        cancelAndRemove(session);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        FishingSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null) {
            cancelAndRemove(session);
        }
    }

    private void finish(Player player, FishingSession session, boolean success) {
        cancelAndRemove(session);
        player.closeInventory();

        if (success) {
            Fish fish = session.getTargetFish();
            ItemStack reward = plugin.getFishItemFactory().create(fish);
            player.getInventory().addItem(reward);
            plugin.getCollectionManager().recordCatch(player.getUniqueId(), fish.getId());
            player.sendMessage(Component.text("You caught a ", NamedTextColor.AQUA)
                    .append(Component.text(fish.getDisplayName(), fish.getRarity().getColor()))
                    .append(Component.text("!", NamedTextColor.AQUA)));
        } else {
            player.sendMessage(Component.text("The fish got away...", NamedTextColor.GRAY));
        }
    }

    private void cancelAndRemove(FishingSession session) {
        if (session.getTickTask() != null) {
            session.getTickTask().cancel();
        }
        sessions.remove(session.getPlayerId());
    }

    /** Cancels every running minigame task. Called once from {@code onDisable}. */
    public void shutdown() {
        for (FishingSession session : sessions.values()) {
            if (session.getTickTask() != null) {
                session.getTickTask().cancel();
            }
        }
        sessions.clear();
    }
}
