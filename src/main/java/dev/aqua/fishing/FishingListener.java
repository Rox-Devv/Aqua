package dev.aqua.fishing;

import dev.aqua.AquaPlugin;
import dev.aqua.fish.Fish;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;

/**
 * Hooks into Paper's {@link PlayerFishEvent} to replace vanilla fishing entirely with
 * Aqua's own catch flow.
 * <p>
 * Flow:
 * <ol>
 *     <li>{@code State.BITE} fires the instant a fish bites. We treat this as "a fish is
 *     on the line" and immediately: (a) remove the vanilla fish hook so Minecraft's own
 *     bite/escape timer can't race against our minigame, and (b) open the Aqua minigame
 *     GUI with a randomly-chosen fish from the {@link dev.aqua.fish.FishRegistry}.</li>
 *     <li>{@code State.CAUGHT_FISH} is handled defensively as a second safety net: if it
 *     ever still fires (for example a bite we didn't intercept in time), we strip the
 *     dropped item and XP so vanilla loot can never reach the player.</li>
 * </ol>
 * See the project README for a note on why decoupling from the vanilla hook this way
 * is necessary and what its limitations are.
 */
public final class FishingListener implements Listener {

    private final AquaPlugin plugin;

    public FishingListener(AquaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();

        switch (event.getState()) {
            case BITE -> handleBite(event, player);
            case CAUGHT_FISH -> stripVanillaLoot(event);
            default -> {
                // FAILED_ATTEMPT, IN_GROUND, REEL_IN, LURED, FISHING: nothing to do.
            }
        }
    }

    private void handleBite(PlayerFishEvent event, Player player) {
        if (plugin.getMinigameManager().hasActiveSession(player.getUniqueId())) {
            // Prevent a second minigame from opening on top of an existing one.
            return;
        }

        if (event.getHook() != null) {
            event.getHook().remove();
        }

        Fish fish = plugin.getFishRegistry().getRandomFish();
        plugin.getMinigameManager().startMinigame(player, fish);
    }

    private void stripVanillaLoot(PlayerFishEvent event) {
        event.setExpToDrop(0);
        if (event.getCaught() != null) {
            event.getCaught().remove();
        }
    }
}
