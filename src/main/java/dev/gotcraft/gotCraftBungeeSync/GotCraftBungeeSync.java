package dev.gotcraft.gotCraftBungeeSync;

import dev.gotcraft.gotCraftBungeeSync.common.ConfigManager;
import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;
import dev.gotcraft.gotCraftBungeeSync.paper.PaperServerSync;
import dev.gotcraft.gotCraftBungeeSync.paper.GCBPlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class GotCraftBungeeSync extends JavaPlugin {

    private RedisManager redisManager;
    private ConfigManager configManager;
    private PaperServerSync serverSync;

    @Override
    public void onEnable() {
        // Load configuration
        configManager = new ConfigManager(getDataFolder(), "config.yml");
        configManager.load();

        getLogger().info("Loading GotCraft BungeeSync (Paper)...");

        // Initialize Redis
        String redisHost = configManager.getString("redis.host");
        int redisPort = configManager.getInt("redis.port");
        String redisPassword = configManager.getString("redis.password");
        String keyPrefix = configManager.getString("redis.keyPrefix");

        redisManager = new RedisManager(redisHost, redisPort, redisPassword, keyPrefix);

        // Test connection
        if (!redisManager.testConnection()) {
            getLogger().severe("Failed to connect to Redis! Plugin will not function properly.");
            getLogger().severe("Please check your Redis configuration in config.yml");
            return;
        }

        getLogger().info("Successfully connected to Redis at " + redisHost + ":" + redisPort);

        // Start server sync task
        String serverName = configManager.getString("serverName");
        int updateInterval = configManager.getInt("intervals.update");

        serverSync = new PaperServerSync(this, redisManager, serverName, updateInterval);
        serverSync.start();

        // Register PlaceholderAPI expansion
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new GCBPlaceholderExpansion(this, redisManager).register();
            getLogger().info("PlaceholderAPI expansion registered!");
        } else {
            getLogger().warning("PlaceholderAPI not found! Placeholders will not work.");
        }

        getLogger().info("GotCraft BungeeSync enabled for server: " + serverName);
    }

    @Override
    public void onDisable() {
        // Stop sync task
        if (serverSync != null) {
            serverSync.stop();
        }

        // Close Redis connection
        if (redisManager != null) {
            redisManager.close();
        }

        getLogger().info("GotCraft BungeeSync disabled!");
    }

    public RedisManager getRedisManager() {
        return redisManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }
}
