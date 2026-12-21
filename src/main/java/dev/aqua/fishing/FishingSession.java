package dev.aqua.fishing;

import dev.aqua.fish.Fish;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;

/**
 * Mutable state for one player's in-progress fishing minigame.
 * One instance exists per active minigame and is removed as soon as it ends.
 */
public final class FishingSession {

    private final UUID playerId;
    private final Fish targetFish;
    private final Inventory inventory;
    private final int targetWidth;

    private int progress = 40; // start partway so both a quick win and a quick loss are possible
    private int indicatorPos = 0;
    private int indicatorDirection = 1;
    private int targetStart;
    private long ticksAlive = 0;

    private BukkitTask tickTask;

    public FishingSession(UUID playerId, Fish targetFish, Inventory inventory, int targetStart, int targetWidth) {
        this.playerId = playerId;
        this.targetFish = targetFish;
        this.inventory = inventory;
        this.targetStart = targetStart;
        this.targetWidth = targetWidth;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Fish getTargetFish() {
        return targetFish;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
    }

    public int getIndicatorPos() {
        return indicatorPos;
    }

    public void setIndicatorPos(int indicatorPos) {
        this.indicatorPos = indicatorPos;
    }

    public int getIndicatorDirection() {
        return indicatorDirection;
    }

    public void setIndicatorDirection(int indicatorDirection) {
        this.indicatorDirection = indicatorDirection;
    }

    public int getTargetStart() {
        return targetStart;
    }

    public void setTargetStart(int targetStart) {
        this.targetStart = targetStart;
    }

    public int getTargetWidth() {
        return targetWidth;
    }

    public boolean isIndicatorInTarget() {
        return indicatorPos >= targetStart && indicatorPos < targetStart + targetWidth;
    }

    public long getTicksAlive() {
        return ticksAlive;
    }

    public void setTicksAlive(long ticksAlive) {
        this.ticksAlive = ticksAlive;
    }

    public BukkitTask getTickTask() {
        return tickTask;
    }

    public void setTickTask(BukkitTask tickTask) {
        this.tickTask = tickTask;
    }
}
