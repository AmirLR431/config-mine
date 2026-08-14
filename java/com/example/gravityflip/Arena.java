package com.example.gravityflip;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class Arena {

    private final String name;
    private final GravityFlipPlugin plugin;
    private final Random random = new Random();

    private Location pos1;
    private Location pos2;
    private final List<Location> spawnPoints = new ArrayList<>();

    private GameState state = GameState.WAITING;
    private final List<UUID> players = new ArrayList<>();
    private final List<UUID> alive = new ArrayList<>();
    private final Map<UUID, GameMode> previousGameMode = new HashMap<>();

    private BukkitTask countdownTask;
    private BukkitTask gravityTickTask;
    private BukkitTask flipTask;
    private int countdown;

    private GravityDirection currentDirection = GravityDirection.DOWN;
    private final int minPlayers;
    private final int flipIntervalSeconds;
    private final int warningSeconds;
    private final double pullStrength;

    public Arena(String name, GravityFlipPlugin plugin) {
        this.name = name;
        this.plugin = plugin;
        this.minPlayers = plugin.getConfig().getInt("min-players", 2);
        this.flipIntervalSeconds = plugin.getConfig().getInt("flip-interval-seconds", 12);
        this.warningSeconds = plugin.getConfig().getInt("warning-seconds-before-flip", 3);
        this.pullStrength = plugin.getConfig().getDouble("pull-strength", 0.6);
    }

    public String getName() {
        return name;
    }

    public GameState getState() {
        return state;
    }

    public Location getPos1() {
        return pos1;
    }

    public void setPos1(Location pos1) {
        this.pos1 = pos1;
    }

    public Location getPos2() {
        return pos2;
    }

    public void setPos2(Location pos2) {
        this.pos2 = pos2;
    }

    public void addSpawnPoint(Location loc) {
        spawnPoints.add(loc);
    }

    public List<Location> getSpawnPoints() {
        return spawnPoints;
    }

    public boolean isReady() {
        return pos1 != null && pos2 != null && !spawnPoints.isEmpty();
    }

    public List<UUID> getPlayers() {
        return players;
    }

    public List<UUID> getAlive() {
        return alive;
    }

    public boolean isInArena(UUID uuid) {
        return players.contains(uuid);
    }

    public boolean isInBounds(Location loc) {
        if (pos1 == null || pos2 == null || loc.getWorld() == null) return false;
        if (!loc.getWorld().equals(pos1.getWorld())) return false;

        double minX = Math.min(pos1.getX(), pos2.getX());
        double maxX = Math.max(pos1.getX(), pos2.getX());
        double minY = Math.min(pos1.getY(), pos2.getY());
        double maxY = Math.max(pos1.getY(), pos2.getY());
        double minZ = Math.min(pos1.getZ(), pos2.getZ());
        double maxZ = Math.max(pos1.getZ(), pos2.getZ());

        return loc.getX() >= minX && loc.getX() <= maxX
                && loc.getY() >= minY && loc.getY() <= maxY
                && loc.getZ() >= minZ && loc.getZ() <= maxZ;
    }

    public boolean addPlayer(Player player) {
        if (state != GameState.WAITING && state != GameState.STARTING) {
            player.sendMessage("§cThis arena is currently in a game.");
            return false;
        }
        if (!isReady()) {
            player.sendMessage("§cThis arena is not fully set up yet.");
            return false;
        }
        if (players.contains(player.getUniqueId())) {
            player.sendMessage("§cYou are already in this arena.");
            return false;
        }

        players.add(player.getUniqueId());
        previousGameMode.put(player.getUniqueId(), player.getGameMode());

        Location spawn = spawnPoints.get((players.size() - 1) % spawnPoints.size());
        player.teleport(spawn);
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        player.setHealth(20.0);
        player.setFoodLevel(20);

        broadcast("§e" + player.getName() + " §7joined (" + players.size() + " players)");

        if (players.size() >= minPlayers && state == GameState.WAITING) {
            startCountdown();
        }

        return true;
    }

    public void removePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        players.remove(uuid);
        alive.remove(uuid);
        restorePlayer(player);

        if (state == GameState.IN_PROGRESS) {
            broadcast("§e" + player.getName() + " §7has left the game.");
            checkWinCondition();
        } else if (state == GameState.STARTING && players.size() < minPlayers) {
            cancelCountdown();
            broadcast("§cNot enough players, countdown cancelled.");
        }
    }

    private void restorePlayer(Player player) {
        GameMode prev = previousGameMode.remove(player.getUniqueId());
        if (prev != null) {
            player.setGameMode(prev);
        }
        Location lobby = plugin.getLobbyLocation();
        if (lobby != null) {
            player.teleport(lobby);
        }
    }

    private void startCountdown() {
        state = GameState.STARTING;
        countdown = plugin.getConfig().getInt("countdown-seconds", 10);

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (players.size() < minPlayers) {
                    cancelCountdown();
                    broadcast("§cNot enough players, countdown cancelled.");
                    return;
                }

                if (countdown <= 0) {
                    startGame();
                    cancel();
                    return;
                }

                if (countdown <= 5 || countdown % 5 == 0) {
                    broadcast("§eGame starting in §c" + countdown + "§e...");
                }
                countdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void cancelCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
        state = GameState.WAITING;
    }

    public void startGame() {
        state = GameState.IN_PROGRESS;
        alive.clear();
        alive.addAll(players);
        currentDirection = GravityDirection.DOWN;

        for (UUID uuid : players) {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p != null) {
                Location spawn = spawnPoints.get(players.indexOf(uuid) % spawnPoints.size());
                p.teleport(spawn);
            }
        }

        broadcast("§aGravity Flip has started! Stay inside the arena bounds!");
        startGravityTick();
        scheduleNextFlip();
    }

    private void startGravityTick() {
        gravityTickTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != GameState.IN_PROGRESS) {
                    cancel();
                    return;
                }
                tickGravity();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void tickGravity() {
        Vector pull = currentDirection.getPull().multiply(pullStrength);

        for (UUID uuid : new ArrayList<>(alive)) {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p == null) continue;

            p.setVelocity(p.getVelocity().add(pull));
            p.setFallDistance(0f);

            if (!isInBounds(p.getLocation())) {
                eliminate(p);
            }
        }
    }

    private void scheduleNextFlip() {
        flipTask = new BukkitRunnable() {
            int secondsLeft = flipIntervalSeconds;

            @Override
            public void run() {
                if (state != GameState.IN_PROGRESS) {
                    cancel();
                    return;
                }

                if (secondsLeft == warningSeconds) {
                    broadcast("§c§lGravity shift incoming in " + warningSeconds + " seconds!");
                }

                if (secondsLeft <= 0) {
                    flipGravity();
                    cancel();
                    scheduleNextFlip();
                    return;
                }

                secondsLeft--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void flipGravity() {
        GravityDirection next;
        do {
            next = GravityDirection.values()[random.nextInt(GravityDirection.values().length)];
        } while (next == currentDirection);

        currentDirection = next;
        broadcast("§b§lGravity shifted: " + currentDirection.display());

        for (UUID uuid : alive) {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p != null) {
                p.setVelocity(new Vector(0, 0, 0));
                p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
            }
        }
    }

    public void eliminate(Player player) {
        if (!alive.contains(player.getUniqueId())) return;

        alive.remove(player.getUniqueId());
        player.setVelocity(new Vector(0, 0, 0));
        player.setGameMode(GameMode.SPECTATOR);
        Location lobby = plugin.getLobbyLocation();
        if (lobby != null) {
            player.teleport(lobby);
        }
        broadcast("§c" + player.getName() + " §7has been eliminated! (" + alive.size() + " remaining)");
        checkWinCondition();
    }

    private void checkWinCondition() {
        if (state != GameState.IN_PROGRESS) return;

        if (alive.size() == 1) {
            UUID winnerId = alive.get(0);
            Player winner = plugin.getServer().getPlayer(winnerId);
            String winnerName = winner != null ? winner.getName() : "Unknown";
            broadcast("§6§l" + winnerName + " has won the game!");
            endGame();
        } else if (alive.isEmpty()) {
            broadcast("§7No winner this round.");
            endGame();
        }
    }

    private void endGame() {
        state = GameState.ENDING;

        if (gravityTickTask != null) {
            gravityTickTask.cancel();
            gravityTickTask = null;
        }
        if (flipTask != null) {
            flipTask.cancel();
            flipTask = null;
        }

        for (UUID uuid : new ArrayList<>(players)) {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p != null) {
                p.setVelocity(new Vector(0, 0, 0));
                restorePlayer(p);
            }
        }

        players.clear();
        alive.clear();
        previousGameMode.clear();
        currentDirection = GravityDirection.DOWN;
        state = GameState.WAITING;
    }

    public void broadcast(String message) {
        for (UUID uuid : players) {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p != null) p.sendMessage(message);
        }
    }
}
