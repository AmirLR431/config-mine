package com.example.gravityflip;

import java.util.HashMap;
import java.util.Map;

public class ArenaManager {

    private final GravityFlipPlugin plugin;
    private final Map<String, Arena> arenas = new HashMap<>();

    public ArenaManager(GravityFlipPlugin plugin) {
        this.plugin = plugin;
    }

    public Arena createArena(String name) {
        Arena arena = new Arena(name, plugin);
        arenas.put(name.toLowerCase(), arena);
        return arena;
    }

    public Arena getArena(String name) {
        return arenas.get(name.toLowerCase());
    }

    public boolean deleteArena(String name) {
        return arenas.remove(name.toLowerCase()) != null;
    }

    public Map<String, Arena> getArenas() {
        return arenas;
    }
}
