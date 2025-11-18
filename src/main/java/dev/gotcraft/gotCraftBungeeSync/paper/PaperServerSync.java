package dev.gotcraft.gotCraftBungeeSync.paper;

import dev.gotcraft.gotCraftBungeeSync.GotCraftBungeeSync;
import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Handles syncing Paper server data to Redis
 */
public class PaperServerSync implements Listener {

    private final GotCraftBungeeSync plugin;
    private final RedisManager redisManager;
    private final String serverName;
    private final int updateInterval;
    private BukkitTask syncTask;

    // TPS tracking
    private double currentTPS = 20.0;
    private double currentMSPT = 0.0;

    public PaperServerSync(GotCraftBungeeSync plugin, RedisManager redisManager, String serverName, int updateInterval) {
        this.plugin = plugin;
        this.redisManager = redisManager;
        this.serverName = serverName;
        this.updateInterval = updateInterval;

        // Register events
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void start() {
        // Start periodic sync task (every X seconds, converted to ticks: X * 20)
        syncTask = plugin.getServer().getScheduler().runTaskTimerAsynchronously(
            plugin,
            this::syncServerData,
            20L, // Initial delay: 1 second
            updateInterval * 20L // Repeat interval
        );

        plugin.getLogger().info("Started server sync task (interval: " + updateInterval + "s)");
    }

    public void stop() {
        if (syncTask != null) {
            syncTask.cancel();
        }
    }

    private void syncServerData() {
        try {
            // Get current player count
            int online = Bukkit.getOnlinePlayers().size();
            int max = Bukkit.getMaxPlayers();
            String motd = Bukkit.getMotd();

            // Get TPS and MSPT
            updateTPSData();

            // Send to Redis
            redisManager.setServerInfo(serverName, online, max, motd, currentTPS, currentMSPT);

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to sync server data: " + e.getMessage());
        }
    }

    private void updateTPSData() {
        try {
            // Get TPS from server
            double[] tps = Bukkit.getTPS();
            if (tps != null && tps.length > 0) {
                currentTPS = Math.min(tps[0], 20.0); // Use 1-minute average, cap at 20
            }

            // Get MSPT (milliseconds per tick)
            long[] tickTimes = Bukkit.getServer().getTickTimes();
            if (tickTimes != null && tickTimes.length > 0) {
                long sum = 0;
                for (long tickTime : tickTimes) {
                    sum += tickTime;
                }
                // Convert nanoseconds to milliseconds
                currentMSPT = (sum / (double) tickTimes.length) / 1_000_000.0;
            }

        } catch (Exception e) {
            // Fallback values
            currentTPS = 20.0;
            currentMSPT = 0.0;
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Update player's server in Redis
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            redisManager.setPlayerServer(player.getUniqueId(), serverName);
        });

        // Trigger immediate sync
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::syncServerData);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Remove player from Redis
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            redisManager.removePlayer(player.getUniqueId());
        });

        // Trigger immediate sync
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::syncServerData);
    }
}

