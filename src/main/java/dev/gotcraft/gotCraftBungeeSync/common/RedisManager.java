package dev.gotcraft.gotCraftBungeeSync.common;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.*;

/**
 * Redis connection manager for GotCraft BungeeSync
 */
public class RedisManager {
    private JedisPool jedisPool;
    private final String keyPrefix;

    public RedisManager(String host, int port, String password, String keyPrefix) {
        this.keyPrefix = keyPrefix;

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(10);
        poolConfig.setMaxIdle(5);
        poolConfig.setMinIdle(1);
        poolConfig.setTestOnBorrow(true);

        if (password != null && !password.isEmpty()) {
            this.jedisPool = new JedisPool(poolConfig, host, port, 2000, password);
        } else {
            this.jedisPool = new JedisPool(poolConfig, host, port, 2000);
        }
    }

    /**
     * Set server information in Redis
     */
    public void setServerInfo(String serverName, int online, int max, String motd, double tps, double mspt) {
        try (Jedis jedis = jedisPool.getResource()) {
            String key = keyPrefix + ":server:" + serverName;
            Map<String, String> data = new HashMap<>();
            data.put("online", String.valueOf(online));
            data.put("max", String.valueOf(max));
            data.put("motd", motd);
            data.put("tps", String.valueOf(tps));
            data.put("mspt", String.valueOf(mspt));
            data.put("updated", String.valueOf(System.currentTimeMillis() / 1000));

            jedis.hset(key, data);
            jedis.expire(key, 15); // Expire after 15 seconds

            // Add to active servers list
            jedis.sadd(keyPrefix + ":servers", serverName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Get server information from Redis
     */
    public Map<String, String> getServerInfo(String serverName) {
        try (Jedis jedis = jedisPool.getResource()) {
            String key = keyPrefix + ":server:" + serverName;
            return jedis.hgetAll(key);
        } catch (Exception e) {
            e.printStackTrace();
            return new HashMap<>();
        }
    }

    /**
     * Set player's current server
     */
    public void setPlayerServer(UUID playerId, String serverName) {
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.setex(keyPrefix + ":player:" + playerId.toString(), 30, serverName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Remove player from tracking
     */
    public void removePlayer(UUID playerId) {
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(keyPrefix + ":player:" + playerId.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Get player's current server
     */
    public String getPlayerServer(UUID playerId) {
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.get(keyPrefix + ":player:" + playerId.toString());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Get all active servers
     */
    public Set<String> getActiveServers() {
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.smembers(keyPrefix + ":servers");
        } catch (Exception e) {
            e.printStackTrace();
            return new HashSet<>();
        }
    }

    /**
     * Get total network player count
     */
    public int getNetworkPlayerCount() {
        int total = 0;
        Set<String> servers = getActiveServers();

        for (String server : servers) {
            Map<String, String> info = getServerInfo(server);
            if (!info.isEmpty() && isServerOnline(info)) {
                try {
                    total += Integer.parseInt(info.get("online"));
                } catch (NumberFormatException ignored) {}
            }
        }

        return total;
    }

    /**
     * Check if server is online (updated within last 10 seconds)
     */
    public boolean isServerOnline(Map<String, String> serverInfo) {
        if (serverInfo == null || serverInfo.isEmpty()) {
            return false;
        }

        try {
            long updated = Long.parseLong(serverInfo.get("updated"));
            long now = System.currentTimeMillis() / 1000;
            return (now - updated) < 10; // Offline if no update for 10 seconds
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Close the Redis connection pool
     */
    public void close() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            jedisPool.close();
        }
    }

    /**
     * Test connection to Redis
     */
    public boolean testConnection() {
        try (Jedis jedis = jedisPool.getResource()) {
            return "PONG".equals(jedis.ping());
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}

