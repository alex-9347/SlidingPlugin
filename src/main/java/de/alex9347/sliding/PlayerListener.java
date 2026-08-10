package de.alex9347.sliding;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

public class PlayerListener implements Listener {

    private final SlideManager slideManager;

    public PlayerListener(SlideManager slideManager) {
        this.slideManager = slideManager;
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            slideManager.start(event.getPlayer());
        } else {
            slideManager.stop(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        slideManager.remove(event.getPlayer());
    }
}