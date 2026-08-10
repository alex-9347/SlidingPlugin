package de.alex9347.sliding;

import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {

    private SlideManager slideManager;

    @Override
    public void onEnable() {
        slideManager = new SlideManager();
        getServer().getPluginManager().registerEvents(new PlayerListener(slideManager), this);
        getServer().getScheduler().runTaskTimer(this, slideManager, 1L, 1L);
    }

    @Override
    public void onDisable() {
    }
}