package dev.gotcraft.gotCraftBungeeSync.bungee;

import dev.gotcraft.gotCraftBungeeSync.common.ConfigManager;
import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;
import net.md_5.bungee.api.plugin.Plugin;

/**
 * BungeeCord plugin for GotCraft BungeeSync
 */
public class BungeeGCBPlugin extends Plugin {

    private RedisManager redisManager;
    private ConfigManager configManager;
    private BungeePlayerTracker playerTracker;
    private BungeeServerSync serverSync;
    private BungeePlaceholderProvider placeholderProvider;

    @Override
    public void onEnable() {
        // Load configuration
        configManager = new ConfigManager(getDataFolder(), "config.yml");
        configManager.load();

        getLogger().info("Loading GotCraft BungeeSync (BungeeCord)...");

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

        // Initialize player tracker
        playerTracker = new BungeePlayerTracker(this, redisManager);
        getProxy().getPluginManager().registerListener(this, playerTracker);

        // Start server sync task
        int updateInterval = configManager.getInt("intervals.update");
        serverSync = new BungeeServerSync(this, redisManager, updateInterval);
        serverSync.start();

        // Initialize placeholder provider
        placeholderProvider = new BungeePlaceholderProvider(redisManager);

        getLogger().info("GotCraft BungeeSync (BungeeCord) enabled!");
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

        getLogger().info("GotCraft BungeeSync (BungeeCord) disabled!");
    }

    public RedisManager getRedisManager() {
        return redisManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public BungeePlaceholderProvider getPlaceholderProvider() {
        return placeholderProvider;
    }
}

