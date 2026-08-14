package com.example.gravityflip.listeners;

import com.example.gravityflip.Arena;
import com.example.gravityflip.GravityFlipPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final GravityFlipPlugin plugin;

    public PlayerListener(GravityFlipPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Arena arena = findArenaOf(player);
        if (arena == null) return;

        arena.removePlayer(player);
    }

    private Arena findArenaOf(Player player) {
        for (Arena arena : plugin.getArenaManager().getArenas().values()) {
            if (arena.isInArena(player.getUniqueId())) {
                return arena;
            }
        }
        return null;
    }
}
