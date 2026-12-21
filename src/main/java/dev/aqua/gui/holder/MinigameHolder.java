package dev.aqua.gui.holder;

import dev.aqua.fishing.FishingSession;

/** Identifies a fishing-minigame inventory and links it back to its {@link FishingSession}. */
public final class MinigameHolder extends AquaInventoryHolder {

    private FishingSession session;

    public void setSession(FishingSession session) {
        this.session = session;
    }

    public FishingSession getSession() {
        return session;
    }
}
