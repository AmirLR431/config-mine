package com.example.gravityflip;

import com.example.gravityflip.commands.GravityFlipCommand;
import com.example.gravityflip.listeners.PlayerListener;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

public class GravityFlipPlugin extends JavaPlugin {

    private static GravityFlipPlugin instance;
    private ArenaManager arenaManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        arenaManager = new ArenaManager(this);

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);

        GravityFlipCommand commandExecutor = new GravityFlipCommand(this);
        getCommand("gravityflip").setExecutor(commandExecutor);
        getCommand("gravityflip").setTabCompleter(commandExecutor);

        getLogger().info("GravityFlipPlugin enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("GravityFlipPlugin disabled.");
    }

    public static GravityFlipPlugin getInstance() {
        return instance;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public Location getLobbyLocation() {
        String worldName = getConfig().getString("lobby-world", "world");
        World world = getServer().getWorld(worldName);
        if (world == null) return null;

        double x = getConfig().getDouble("lobby-x", 0);
        double y = getConfig().getDouble("lobby-y", 100);
        double z = getConfig().getDouble("lobby-z", 0);

        return new Location(world, x, y, z);
    }
}
