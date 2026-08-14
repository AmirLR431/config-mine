package com.example.gravityflip.commands;

import com.example.gravityflip.Arena;
import com.example.gravityflip.GravityFlipPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class GravityFlipCommand implements CommandExecutor, TabCompleter {

    private final GravityFlipPlugin plugin;

    public GravityFlipCommand(GravityFlipPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§cUsage: /gravityflip <create|setpos1|setpos2|setspawn|join|leave|start|list|delete>");
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "create":
                return handleCreate(sender, args);
            case "setpos1":
                return handleSetPos1(sender, args);
            case "setpos2":
                return handleSetPos2(sender, args);
            case "setspawn":
                return handleSetSpawn(sender, args);
            case "join":
                return handleJoin(sender, args);
            case "leave":
                return handleLeave(sender, args);
            case "start":
                return handleStart(sender, args);
            case "list":
                return handleList(sender);
            case "delete":
                return handleDelete(sender, args);
            default:
                sender.sendMessage("§cUnknown subcommand.");
                return true;
        }
    }

    private boolean handleCreate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("gravityflip.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip create <name>");
            return true;
        }
        String name = args[1];
        if (plugin.getArenaManager().getArena(name) != null) {
            sender.sendMessage("§cAn arena with that name already exists.");
            return true;
        }
        plugin.getArenaManager().createArena(name);
        sender.sendMessage("§aArena '" + name + "' created. Now set pos1, pos2 and spawn points.");
        return true;
    }

    private boolean handleSetPos1(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }
        if (!sender.hasPermission("gravityflip.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip setpos1 <arena>");
            return true;
        }
        Arena arena = plugin.getArenaManager().getArena(args[1]);
        if (arena == null) {
            sender.sendMessage("§cArena not found.");
            return true;
        }
        arena.setPos1(player.getLocation());
        sender.sendMessage("§aPosition 1 set for arena '" + arena.getName() + "'.");
        return true;
    }

    private boolean handleSetPos2(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }
        if (!sender.hasPermission("gravityflip.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip setpos2 <arena>");
            return true;
        }
        Arena arena = plugin.getArenaManager().getArena(args[1]);
        if (arena == null) {
            sender.sendMessage("§cArena not found.");
            return true;
        }
        arena.setPos2(player.getLocation());
        sender.sendMessage("§aPosition 2 set for arena '" + arena.getName() + "'.");
        return true;
    }

    private boolean handleSetSpawn(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }
        if (!sender.hasPermission("gravityflip.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip setspawn <arena>");
            return true;
        }
        Arena arena = plugin.getArenaManager().getArena(args[1]);
        if (arena == null) {
            sender.sendMessage("§cArena not found.");
            return true;
        }
        arena.addSpawnPoint(player.getLocation());
        sender.sendMessage("§aSpawn point added for arena '" + arena.getName() + "' (" + arena.getSpawnPoints().size() + " total).");
        return true;
    }

    private boolean handleJoin(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip join <arena>");
            return true;
        }
        Arena arena = plugin.getArenaManager().getArena(args[1]);
        if (arena == null) {
            sender.sendMessage("§cArena not found.");
            return true;
        }
        arena.addPlayer(player);
        return true;
    }

    private boolean handleLeave(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }
        for (Arena arena : plugin.getArenaManager().getArenas().values()) {
            if (arena.isInArena(player.getUniqueId())) {
                arena.removePlayer(player);
                player.sendMessage("§aYou left the arena.");
                return true;
            }
        }
        player.sendMessage("§cYou are not in an arena.");
        return true;
    }

    private boolean handleStart(CommandSender sender, String[] args) {
        if (!sender.hasPermission("gravityflip.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip start <arena>");
            return true;
        }
        Arena arena = plugin.getArenaManager().getArena(args[1]);
        if (arena == null) {
            sender.sendMessage("§cArena not found.");
            return true;
        }
        if (arena.getPlayers().isEmpty()) {
            sender.sendMessage("§cNo players in this arena.");
            return true;
        }
        arena.startGame();
        sender.sendMessage("§aArena '" + arena.getName() + "' force-started.");
        return true;
    }

    private boolean handleList(CommandSender sender) {
        if (plugin.getArenaManager().getArenas().isEmpty()) {
            sender.sendMessage("§7No arenas created yet.");
            return true;
        }
        sender.sendMessage("§eArenas:");
        for (Arena arena : plugin.getArenaManager().getArenas().values()) {
            sender.sendMessage("§7- " + arena.getName() + " [" + arena.getState() + "] (" + arena.getPlayers().size() + " players)");
        }
        return true;
    }

    private boolean handleDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("gravityflip.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /gravityflip delete <arena>");
            return true;
        }
        boolean removed = plugin.getArenaManager().deleteArena(args[1]);
        sender.sendMessage(removed ? "§aArena deleted." : "§cArena not found.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : new String[]{"create", "setpos1", "setpos2", "setspawn", "join", "leave", "start", "list", "delete"}) {
                if (sub.startsWith(args[0].toLowerCase())) result.add(sub);
            }
        } else if (args.length == 2) {
            for (String name : plugin.getArenaManager().getArenas().keySet()) {
                if (name.startsWith(args[1].toLowerCase())) result.add(name);
            }
        }
        return result;
    }
}
